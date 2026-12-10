package eu.thinkstars.tasks.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Validated input of a create (POST) or replace (PUT) request: all four writable fields.
 *
 * <p>[Java 8] Hand-written immutable value class; becomes a record in java-17.
 */
public final class TaskDraft {

    private final String title;
    private final String description;
    private final LocalDate dueDate;
    private final boolean done;

    /**
     * @param dueDate may be {@code null} (no due date)
     */
    public TaskDraft(String title, String description, LocalDate dueDate, boolean done) {
        this.title = Objects.requireNonNull(title, "title");
        this.description = Objects.requireNonNull(description, "description");
        this.dueDate = dueDate;
        this.done = done;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public boolean isDone() {
        return done;
    }

    /**
     * Creates a new task from this draft.
     */
    public Task toTask(UUID id, Instant createdAt) {
        return new Task(id, title, description, createdAt, dueDate, done);
    }

    /**
     * Replaces all writable fields of {@code current}; id and creation time are kept.
     */
    public Task applyTo(Task current) {
        return new Task(current.getId(), title, description, current.getCreatedAt(), dueDate, done);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TaskDraft)) {
            return false;
        }
        TaskDraft that = (TaskDraft) other;
        return done == that.done
                && title.equals(that.title)
                && description.equals(that.description)
                && Objects.equals(dueDate, that.dueDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(title, description, dueDate, done);
    }

    @Override
    public String toString() {
        return "TaskDraft[title=" + title
                + ", description=" + description
                + ", dueDate=" + dueDate
                + ", done=" + done + "]";
    }
}
