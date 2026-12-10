package eu.thinkstars.tasks.domain;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Validated input of a partial update (PATCH): any subset of the writable fields.
 *
 * <p>For every field the patch records whether it was present in the request. This matters for
 * {@code dueDate}: an absent field keeps the current value, an explicit JSON {@code null} clears it.
 *
 * <p>[Java 8] Classic builder for an immutable class with many optional parts.
 * The value class becomes a record in java-17.
 */
public final class TaskPatch {

    private final String title;
    private final String description;
    private final boolean dueDatePresent;
    private final LocalDate dueDate;
    private final Boolean done;

    private TaskPatch(Builder builder) {
        this.title = builder.title;
        this.description = builder.description;
        this.dueDatePresent = builder.dueDatePresent;
        this.dueDate = builder.dueDate;
        this.done = builder.done;
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * @return the new title, or empty if the title is not part of the patch
     */
    public Optional<String> getTitle() {
        return Optional.ofNullable(title);
    }

    /**
     * @return the new description, or empty if the description is not part of the patch
     */
    public Optional<String> getDescription() {
        return Optional.ofNullable(description);
    }

    /**
     * @return {@code true} if the request contained {@code dueDate} (possibly as {@code null})
     */
    public boolean isDueDatePresent() {
        return dueDatePresent;
    }

    /**
     * @return the new due date; {@code null} means "clear" if {@link #isDueDatePresent()} is true
     */
    public LocalDate getDueDate() {
        return dueDate;
    }

    /**
     * @return the new completion flag, or empty if it is not part of the patch
     */
    public Optional<Boolean> getDone() {
        return Optional.ofNullable(done);
    }

    /**
     * @return {@code true} if the patch changes nothing
     */
    public boolean isEmpty() {
        return title == null && description == null && !dueDatePresent && done == null;
    }

    /**
     * Applies the present fields to {@code current}; all other fields keep their values.
     */
    public Task applyTo(Task current) {
        return new Task(
                current.getId(),
                getTitle().orElse(current.getTitle()),
                getDescription().orElse(current.getDescription()),
                current.getCreatedAt(),
                dueDatePresent ? dueDate : current.getDueDate(),
                getDone().orElse(current.isDone()));
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TaskPatch)) {
            return false;
        }
        TaskPatch that = (TaskPatch) other;
        return dueDatePresent == that.dueDatePresent
                && Objects.equals(title, that.title)
                && Objects.equals(description, that.description)
                && Objects.equals(dueDate, that.dueDate)
                && Objects.equals(done, that.done);
    }

    @Override
    public int hashCode() {
        return Objects.hash(title, description, dueDatePresent, dueDate, done);
    }

    @Override
    public String toString() {
        return "TaskPatch[title=" + title
                + ", description=" + description
                + ", dueDatePresent=" + dueDatePresent
                + ", dueDate=" + dueDate
                + ", done=" + done + "]";
    }

    /**
     * Builds a {@link TaskPatch}. Calling a setter marks the field as present.
     */
    public static final class Builder {

        private String title;
        private String description;
        private boolean dueDatePresent;
        private LocalDate dueDate;
        private Boolean done;

        private Builder() {
        }

        public Builder title(String title) {
            this.title = Objects.requireNonNull(title, "title");
            return this;
        }

        public Builder description(String description) {
            this.description = Objects.requireNonNull(description, "description");
            return this;
        }

        /**
         * @param dueDate the new due date, or {@code null} to clear it
         */
        public Builder dueDate(LocalDate dueDate) {
            this.dueDatePresent = true;
            this.dueDate = dueDate;
            return this;
        }

        public Builder done(boolean done) {
            this.done = done;
            return this;
        }

        public TaskPatch build() {
            return new TaskPatch(this);
        }
    }
}
