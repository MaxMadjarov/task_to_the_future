package eu.thinkstars.tasks.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable task value.
 *
 * <p>[Java 8] An immutable value class has to be written by hand: private final fields,
 * a constructor, getters and {@code equals}/{@code hashCode}/{@code toString}.
 * From java-17 on this whole class is replaced by a record.
 *
 * <p>A change never modifies a task; it creates a new {@code Task} that replaces the old one
 * in the repository.
 */
public final class Task {

    private final UUID id;
    private final String title;
    private final String description;
    private final Instant createdAt;
    private final LocalDate dueDate;
    private final boolean done;

    /**
     * @param dueDate may be {@code null} (no due date)
     */
    public Task(UUID id, String title, String description, Instant createdAt, LocalDate dueDate, boolean done) {
        this.id = Objects.requireNonNull(id, "id");
        this.title = Objects.requireNonNull(title, "title");
        this.description = Objects.requireNonNull(description, "description");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.dueDate = dueDate;
        this.done = done;
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * @return the due date or {@code null} if the task has none
     */
    public LocalDate getDueDate() {
        return dueDate;
    }

    public boolean isDone() {
        return done;
    }

    /**
     * A task is overdue if it is still open and its due date lies strictly before {@code today}.
     */
    public boolean isOverdue(LocalDate today) {
        return !done && dueDate != null && dueDate.isBefore(today);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Task)) {
            return false;
        }
        Task that = (Task) other;
        return done == that.done
                && id.equals(that.id)
                && title.equals(that.title)
                && description.equals(that.description)
                && createdAt.equals(that.createdAt)
                && Objects.equals(dueDate, that.dueDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, description, createdAt, dueDate, done);
    }

    @Override
    public String toString() {
        return "Task[id=" + id
                + ", title=" + title
                + ", description=" + description
                + ", createdAt=" + createdAt
                + ", dueDate=" + dueDate
                + ", done=" + done + "]";
    }
}
