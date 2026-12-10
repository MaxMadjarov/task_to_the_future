package eu.thinkstars.tasks.json;

import eu.thinkstars.tasks.domain.TaskDraft;
import eu.thinkstars.tasks.domain.TaskPatch;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskJsonReaderTest {

    private static final String NOT_A_SINGLE_OBJECT = "Request body must be a single JSON object.";

    private final TaskJsonReader reader = new TaskJsonReader();

    @Test
    void createAppliesDefaults() {
        var draft = reader.readCreate("{\"title\":\"Compare Java records\"}");

        assertEquals(new TaskDraft("Compare Java records", "", null, false), draft);
    }

    @Test
    void createReadsAllFields() {
        TaskDraft draft = reader.readCreate(
                "{\"title\":\"T\",\"description\":\"D\",\"dueDate\":\"2027-01-15\",\"done\":true}");

        assertEquals(new TaskDraft("T", "D", LocalDate.of(2027, 1, 15), true), draft);
    }

    @Test
    void titleIsKeptAsSubmitted() {
        assertEquals("  padded  ", reader.readCreate("{\"title\":\"  padded  \"}").getTitle());
    }

    @Test
    void createRequiresTitle() {
        assertInvalid("Field 'title' is required.", () -> reader.readCreate("{\"description\":\"D\"}"));
    }

    @Test
    void blankTitlesAreRejected() {
        assertInvalid("Title must contain text.", () -> reader.readCreate("{\"title\":\"\"}"));
        assertInvalid("Title must contain text.", () -> reader.readCreate("{\"title\":\" \\t \\n\"}"));
        // U+2003 EM SPACE is whitespace for Character.isWhitespace, but not removed by trim().
        assertInvalid("Title must contain text.", () -> reader.readCreate("{\"title\":\"\\u2003\"}"));
    }

    @Test
    void doneMustBeJsonBoolean() {
        assertInvalid("Field 'done' must be a JSON boolean.",
                () -> reader.readCreate("{\"title\":\"T\",\"done\":\"true\"}"));
    }

    @Test
    void titleMustBeString() {
        assertInvalid("Field 'title' must be a JSON string.", () -> reader.readCreate("{\"title\":42}"));
    }

    @Test
    void dueDateMustBeIsoDate() {
        String message = "Field 'dueDate' must be a valid date in the format YYYY-MM-DD.";
        assertInvalid(message, () -> reader.readCreate("{\"title\":\"T\",\"dueDate\":\"15.01.2027\"}"));
        // Accepted by LocalDate.parse, but not YYYY-MM-DD:
        assertInvalid(message, () -> reader.readCreate("{\"title\":\"T\",\"dueDate\":\"+10000-01-01\"}"));
        assertInvalid(message, () -> reader.readCreate("{\"title\":\"T\",\"dueDate\":\"-0001-01-01\"}"));
        // Right shape, but not a calendar date:
        assertInvalid(message, () -> reader.readCreate("{\"title\":\"T\",\"dueDate\":\"2027-02-29\"}"));
    }

    @Test
    void leapDayIsAccepted() {
        assertEquals(LocalDate.of(2028, 2, 29),
                reader.readCreate("{\"title\":\"T\",\"dueDate\":\"2028-02-29\"}").getDueDate());
    }

    @Test
    void pastDueDateIsAllowed() {
        assertEquals(LocalDate.of(2000, 1, 1),
                reader.readCreate("{\"title\":\"T\",\"dueDate\":\"2000-01-01\"}").getDueDate());
    }

    @Test
    void unknownFieldIsRejected() {
        assertInvalid("Unknown field 'priority'.", () -> reader.readCreate("{\"title\":\"T\",\"priority\":1}"));
    }

    @Test
    void serverFieldsAreRejected() {
        assertInvalid("Field 'id' is set by the server.",
                () -> reader.readCreate("{\"title\":\"T\",\"id\":\"11043171-e938-45ec-8d35-f4ab1bd99530\"}"));
        assertInvalid("Field 'createdAt' is set by the server.",
                () -> reader.readPatch("{\"createdAt\":\"2026-12-10T10:00:00.000Z\"}"));
    }

    @Test
    void malformedJsonIsRejected() {
        assertInvalid(NOT_A_SINGLE_OBJECT, () -> reader.readCreate("{\"title\":"));
        assertInvalid(NOT_A_SINGLE_OBJECT, () -> reader.readCreate(""));
    }

    @Test
    void bodyMustBeObject() {
        assertInvalid(NOT_A_SINGLE_OBJECT, () -> reader.readCreate("[]"));
        assertInvalid(NOT_A_SINGLE_OBJECT, () -> reader.readCreate("\"text\""));
    }

    @Test
    void trailingContentIsRejected() {
        assertInvalid(NOT_A_SINGLE_OBJECT, () -> reader.readPatch("{\"done\":true}{}"));
        assertInvalid(NOT_A_SINGLE_OBJECT, () -> reader.readPatch("{\"done\":true} x"));
        assertInvalid(NOT_A_SINGLE_OBJECT, () -> reader.readCreate("{\"title\":\"T\"}[]"));
    }

    @Test
    void trailingWhitespaceIsAccepted() {
        assertEquals(Optional.of(true), reader.readPatch("{\"done\":true}\n").getDone());
        assertEquals("T", reader.readCreate(" {\"title\":\"T\"} \r\n\t").getTitle());
    }

    @Test
    void replaceRequiresAllFourFields() {
        assertInvalid("Field 'dueDate' is required.",
                () -> reader.readReplace("{\"title\":\"T\",\"description\":\"\",\"done\":false}"));
    }

    @Test
    void replaceAcceptsNullDueDate() {
        TaskDraft draft = reader.readReplace(
                "{\"title\":\"T\",\"description\":\"D\",\"dueDate\":null,\"done\":true}");

        assertEquals(new TaskDraft("T", "D", null, true), draft);
    }

    @Test
    void patchDistinguishesAbsentAndNullDueDate() {
        TaskPatch absent = reader.readPatch("{\"done\":true}");
        TaskPatch cleared = reader.readPatch("{\"dueDate\":null}");

        assertFalse(absent.isDueDatePresent());
        assertEquals(Optional.of(true), absent.getDone());
        assertTrue(cleared.isDueDatePresent());
        assertNull(cleared.getDueDate());
        assertEquals(Optional.empty(), cleared.getDone());
    }

    @Test
    void emptyPatchIsRejected() {
        assertInvalid("Patch must contain at least one field.", () -> reader.readPatch("{}"));
    }

    @Test
    void stringIsBlankFollowsCharacterIsWhitespace() {
        // [Java 11] String.isBlank() replaces the hand-written helper of java-08.
        assertTrue("".isBlank());
        assertTrue(" \t\n\u2003".isBlank());
        assertFalse(" x ".isBlank());
        // [Java 11] strip() uses the same whitespace definition; trim() does not remove U+2003.
        assertEquals("", "\u2003".strip());
        assertEquals("\u2003", "\u2003".trim());
    }

    private static void assertInvalid(String expectedMessage, Runnable action) {
        // [Java 8] Lambda passed as Runnable; JUnit 5 takes it as Executable.
        InvalidRequestException exception = assertThrows(InvalidRequestException.class, action::run);
        assertEquals(expectedMessage, exception.getMessage());
    }
}
