package eu.thinkstars.tasks.json;

import eu.thinkstars.tasks.domain.Task;
import eu.thinkstars.tasks.domain.TaskStats;
import org.junit.jupiter.api.Test;

import javax.json.JsonArray;
import javax.json.JsonObject;
import javax.json.JsonValue;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TaskJsonWriterTest {

    private static final UUID ID = UUID.fromString("11043171-e938-45ec-8d35-f4ab1bd99530");
    private static final Instant CREATED_AT = Instant.parse("2026-12-10T10:00:00Z");

    private final TaskJsonWriter writer = new TaskJsonWriter();

    @Test
    void writesAllSixFields() {
        Task task = new Task(ID, "Compare Java records", "", CREATED_AT, LocalDate.of(2027, 1, 15), false);

        JsonObject json = writer.toJson(task);

        assertEquals(6, json.size());
        assertEquals(ID.toString(), json.getString("id"));
        assertEquals("Compare Java records", json.getString("title"));
        assertEquals("", json.getString("description"));
        assertEquals("2026-12-10T10:00:00.000Z", json.getString("createdAt"));
        assertEquals("2027-01-15", json.getString("dueDate"));
        assertEquals(JsonValue.FALSE, json.get("done"));
    }

    @Test
    void writesNullForMissingDueDate() {
        Task task = new Task(ID, "T", "", CREATED_AT, null, true);

        JsonObject json = writer.toJson(task);

        assertEquals(JsonValue.NULL, json.get("dueDate"));
        assertEquals(JsonValue.TRUE, json.get("done"));
    }

    @Test
    void writesCreatedAtWithMilliseconds() {
        Task task = new Task(ID, "T", "", Instant.parse("2026-12-10T10:00:00.123Z"), null, false);

        assertEquals("2026-12-10T10:00:00.123Z", writer.toJson(task).getString("createdAt"));
    }

    @Test
    void writesListInGivenOrder() {
        Task first = new Task(ID, "first", "", CREATED_AT, null, false);
        Task second = new Task(UUID.randomUUID(), "second", "", CREATED_AT, null, false);

        // [Java 9] List.of instead of Arrays.asList.
        JsonArray json = writer.toJson(List.of(first, second));

        assertEquals(2, json.size());
        assertEquals("first", json.getJsonObject(0).getString("title"));
        assertEquals("second", json.getJsonObject(1).getString("title"));
    }

    @Test
    void writesStats() {
        JsonObject json = writer.toJson(new TaskStats(5, 4, 1, 1));

        assertEquals(5, json.getInt("total"));
        assertEquals(4, json.getInt("open"));
        assertEquals(1, json.getInt("done"));
        assertEquals(1, json.getInt("overdue"));
    }

    @Test
    void writesError() {
        assertEquals("Title must contain text.", writer.error("Title must contain text.").getString("error"));
    }
}
