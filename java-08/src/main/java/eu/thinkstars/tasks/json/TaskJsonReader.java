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
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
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

    // [Java 8] No Set.of(...) yet (Java 9): build the set from an array and wrap it.
    private static final Set<String> WRITABLE_FIELDS = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(TITLE, DESCRIPTION, DUE_DATE, DONE)));

    private static final Set<String> SERVER_FIELDS = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList("id", "createdAt")));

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
        JsonObject json = parseObject(body);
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
        JsonObject json = parseObject(body);
        checkFieldNames(json);
        for (String field : Arrays.asList(TITLE, DESCRIPTION, DUE_DATE, DONE)) {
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
        JsonObject json = parseObject(body);
        checkFieldNames(json);
        if (json.isEmpty()) {
            throw new InvalidRequestException("Patch must contain at least one field.");
        }
        TaskPatch.Builder patch = TaskPatch.builder();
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
            JsonObject json = parser.getObject();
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
        for (String name : json.keySet()) {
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
        String title = readString(value, TITLE);
        if (isBlank(title)) {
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
        String text = readString(value, DUE_DATE);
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

    /**
     * [Java 8] There is no String.isBlank() yet (Java 11). A string is blank if it is empty
     * or consists only of whitespace code points as defined by {@link Character#isWhitespace(int)}.
     * Note: {@code trim().isEmpty()} would not be equivalent; trim() only removes chars up to U+0020.
     */
    static boolean isBlank(String text) {
        return text.codePoints().allMatch(Character::isWhitespace);
    }
}
