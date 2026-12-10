package eu.thinkstars.tasks.json;

import eu.thinkstars.tasks.domain.Task;
import eu.thinkstars.tasks.domain.TaskStats;

import javax.enterprise.context.ApplicationScoped;
import javax.json.Json;
import javax.json.JsonArray;
import javax.json.JsonArrayBuilder;
import javax.json.JsonObject;
import javax.json.JsonObjectBuilder;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Writes tasks, statistics and errors as JSON. Every field is written explicitly, so the wire
 * format stays identical in all modules, whether {@code Task} is a class or a record.
 */
@ApplicationScoped
public class TaskJsonWriter {

    /**
     * ISO-8601 in UTC with exactly three fraction digits, e.g. {@code 2026-12-10T10:00:00.000Z}.
     * A fixed pattern keeps the output identical across Java versions.
     */
    private static final DateTimeFormatter CREATED_AT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);

    public JsonObject toJson(Task task) {
        JsonObjectBuilder json = Json.createObjectBuilder()
                .add("id", task.getId().toString())
                .add("title", task.getTitle())
                .add("description", task.getDescription())
                .add("createdAt", CREATED_AT_FORMAT.format(task.getCreatedAt()));
        if (task.getDueDate() == null) {
            json.addNull("dueDate");
        } else {
            json.add("dueDate", task.getDueDate().toString());
        }
        return json.add("done", task.isDone()).build();
    }

    public JsonArray toJson(List<Task> tasks) {
        JsonArrayBuilder array = Json.createArrayBuilder();
        // [Java 8] Iterable.forEach with a lambda.
        tasks.forEach(task -> array.add(toJson(task)));
        return array.build();
    }

    public JsonObject toJson(TaskStats stats) {
        return Json.createObjectBuilder()
                .add("total", stats.getTotal())
                .add("open", stats.getOpen())
                .add("done", stats.getDone())
                .add("overdue", stats.getOverdue())
                .build();
    }

    public JsonObject error(String message) {
        return Json.createObjectBuilder().add("error", message).build();
    }
}
