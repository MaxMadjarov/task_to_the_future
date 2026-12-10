package eu.thinkstars.tasks.json;

import eu.thinkstars.tasks.domain.TaskDraft;
import eu.thinkstars.tasks.domain.TaskPatch;

import javax.enterprise.context.ApplicationScoped;
import javax.json.Json;
import javax.json.JsonException;
import javax.json.JsonObject;
import javax.json.JsonString;
import javax.json.JsonValue;
import javax.json.stream.JsonParser;
import java.io.StringReader;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Reads and validates request bodies. The whole body is validated before anything is stored,
 * so a rejected request never changes a task.
 *
 * <p>Malformed JSON is translated into {@link InvalidRequestException} here, at the read boundary.
 * The body must contain exactly one JSON object; trailing content such as a second object is rejected.
 */
@ApplicationScoped
public class TaskJsonReader {

    static final String TITLE = "title";
    static final String DESCRIPTION = "description";
    static final String DUE_DATE = "dueDate";
    static final String DONE = "done";

    /**
     * Fields a PUT body must contain, in the order they are checked.
     * [Java 9] List.of: immutable list factory; a List keeps the check order (and the error message) stable.
     */
    private static final List<String> REQUIRED_FOR_REPLACE = List.of(TITLE, DESCRIPTION, DUE_DATE, DONE);

    // [Java 10] Set.copyOf: immutable set from an existing collection; the four names are listed only once.
    // Replaces unmodifiableSet(new HashSet<>(Arrays.asList(...))). The set only answers contains(),
    // so its unspecified iteration order does not matter.
    private static final Set<String> WRITABLE_FIELDS = Set.copyOf(REQUIRED_FOR_REPLACE);

    // [Java 9] Set.of: immutable set of fixed values in one expression.
    private static final Set<String> SERVER_FIELDS = Set.of("id", "createdAt");

    /**
     * Exactly YYYY-MM-DD. {@link LocalDate#parse(CharSequence)} alone would also accept
     * extended years such as {@code +10000-01-01} or {@code -0001-01-01}.
     */
    private static final Pattern DATE_FORMAT = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");

    private static final String NOT_A_SINGLE_OBJECT = "Request body must be a single JSON object.";
    private static final String INVALID_DATE = "Field 'dueDate' must be a valid date in the format YYYY-MM-DD.";

    /**
     * Reads a POST body: {@code title} is required, all other fields are optional.
     */
    public TaskDraft readCreate(String body) {
        // [Java 10] var: local variable type inference; the type is still static (JsonObject).
        var json = parseObject(body);
        checkFieldNames(json);
        requireField(json, TITLE);
        return new TaskDraft(
                readTitle(json.get(TITLE)),
                json.containsKey(DESCRIPTION) ? readDescription(json.get(DESCRIPTION)) : "",
                json.containsKey(DUE_DATE) ? readDueDate(json.get(DUE_DATE)) : null,
                json.containsKey(DONE) && readDone(json.get(DONE)));
    }

    /**
     * Reads a PUT body: all four writable fields are required, {@code dueDate} may be {@code null}.
     */
    public TaskDraft readReplace(String body) {
        var json = parseObject(body);
        checkFieldNames(json);
        for (var field : REQUIRED_FOR_REPLACE) {
            requireField(json, field);
        }
        return new TaskDraft(
                readTitle(json.get(TITLE)),
                readDescription(json.get(DESCRIPTION)),
                readDueDate(json.get(DUE_DATE)),
                readDone(json.get(DONE)));
    }

    /**
     * Reads a PATCH body: a non-empty object with any subset of the writable fields.
     */
    public TaskPatch readPatch(String body) {
        var json = parseObject(body);
        checkFieldNames(json);
        if (json.isEmpty()) {
            throw new InvalidRequestException("Patch must contain at least one field.");
        }
        var patch = TaskPatch.builder();
        if (json.containsKey(TITLE)) {
            patch.title(readTitle(json.get(TITLE)));
        }
        if (json.containsKey(DESCRIPTION)) {
            patch.description(readDescription(json.get(DESCRIPTION)));
        }
        if (json.containsKey(DUE_DATE)) {
            patch.dueDate(readDueDate(json.get(DUE_DATE)));
        }
        if (json.containsKey(DONE)) {
            patch.done(readDone(json.get(DONE)));
        }
        return patch.build();
    }

    private JsonObject parseObject(String body) {
        // [Java 8] try-with-resources (Java 7) closes the parser.
        try (JsonParser parser = Json.createParser(new StringReader(body))) {
            if (parser.next() != JsonParser.Event.START_OBJECT) {
                throw new InvalidRequestException(NOT_A_SINGLE_OBJECT);
            }
            var json = parser.getObject();
            // Anything but whitespace after the object (e.g. a second object) is invalid.
            if (parser.hasNext()) {
                throw new InvalidRequestException(NOT_A_SINGLE_OBJECT);
            }
            return json;
        } catch (JsonException e) {
            // Covers JsonParsingException: syntax errors, empty body, unexpected trailing tokens.
            throw new InvalidRequestException(NOT_A_SINGLE_OBJECT);
        } catch (NoSuchElementException e) {
            // next() on an empty body, depending on the JSON-P implementation.
            throw new InvalidRequestException(NOT_A_SINGLE_OBJECT);
        }
    }

    private void checkFieldNames(JsonObject json) {
        for (var name : json.keySet()) {
            if (SERVER_FIELDS.contains(name)) {
                throw new InvalidRequestException("Field '" + name + "' is set by the server.");
            }
            if (!WRITABLE_FIELDS.contains(name)) {
                throw new InvalidRequestException("Unknown field '" + name + "'.");
            }
        }
    }

    private void requireField(JsonObject json, String name) {
        if (!json.containsKey(name)) {
            throw new InvalidRequestException("Field '" + name + "' is required.");
        }
    }

    private String readTitle(JsonValue value) {
        var title = readString(value, TITLE);
        // [Java 11] String.isBlank(): true if empty or only whitespace code points (Character.isWhitespace).
        // Same rule as the Java 8 predicate codePoints().allMatch(Character::isWhitespace) in java-08.
        // Not the same as trim().isEmpty(): trim() only removes chars up to U+0020 (strip() would match).
        if (title.isBlank()) {
            throw new InvalidRequestException("Title must contain text.");
        }
        return title;
    }

    private String readDescription(JsonValue value) {
        return readString(value, DESCRIPTION);
    }

    private LocalDate readDueDate(JsonValue value) {
        if (value == JsonValue.NULL) {
            return null;
        }
        var text = readString(value, DUE_DATE);
        if (!DATE_FORMAT.matcher(text).matches()) {
            throw new InvalidRequestException(INVALID_DATE);
        }
        try {
            // The pattern checks the shape, LocalDate.parse the calendar (e.g. 2027-02-29 is rejected).
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new InvalidRequestException(INVALID_DATE);
        }
    }

    private boolean readDone(JsonValue value) {
        // [Java 8] JSON-P models true/false as the constants JsonValue.TRUE and JsonValue.FALSE.
        if (value == JsonValue.TRUE) {
            return true;
        }
        if (value == JsonValue.FALSE) {
            return false;
        }
        throw new InvalidRequestException("Field 'done' must be a JSON boolean.");
    }

    private String readString(JsonValue value, String field) {
        // [Java 8] instanceof check and cast are two separate steps.
        // java-21 replaces this with pattern matching for switch.
        if (!(value instanceof JsonString)) {
            throw new InvalidRequestException("Field '" + field + "' must be a JSON string.");
        }
        return ((JsonString) value).getString();
    }
}
