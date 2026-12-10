package eu.thinkstars.tasks.service;

import java.util.UUID;

/**
 * Signals that no task exists for an ID. Mapped to HTTP 404 by {@code TaskNotFoundExceptionMapper}.
 */
public class TaskNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public TaskNotFoundException(UUID id) {
        super("Task " + id + " not found.");
    }
}
