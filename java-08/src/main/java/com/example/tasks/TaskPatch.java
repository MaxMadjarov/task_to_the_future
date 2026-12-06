package com.example.tasks;

import java.time.LocalDate;

import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * Body of a PATCH request. Every field is optional: a field that is missing (null)
 * keeps its current value. That is why "done" is a Boolean object here, not a boolean.
 */
public class TaskPatch {

    /** If given, the title must contain at least one non-space character. */
    @Pattern(regexp = ".*\\S.*")
    @Size(max = 200)
    private String title;

    private String description;

    private Boolean done;

    private LocalDate dueDate;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Boolean getDone() {
        return done;
    }

    public void setDone(Boolean done) {
        this.done = done;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }
}
