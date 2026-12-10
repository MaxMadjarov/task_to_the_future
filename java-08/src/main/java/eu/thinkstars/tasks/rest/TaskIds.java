package eu.thinkstars.tasks.rest;

import eu.thinkstars.tasks.json.InvalidRequestException;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Parses the {@code {id}} path parameter.
 */
final class TaskIds {

    /**
     * Canonical 8-4-4-4-12 hex form. Checked explicitly because {@link UUID#fromString(String)}
     * also accepts some non-canonical forms such as {@code 1-1-1-1-1}.
     */
    private static final Pattern UUID_FORMAT = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private TaskIds() {
    }

    static UUID parse(String id) {
        if (!UUID_FORMAT.matcher(id).matches()) {
            throw new InvalidRequestException("Task ID must be a UUID.");
        }
        return UUID.fromString(id);
    }
}
