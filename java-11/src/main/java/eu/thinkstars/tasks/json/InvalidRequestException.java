package eu.thinkstars.tasks.json;

/**
 * Signals invalid client input (malformed JSON, wrong field type, unknown field, malformed ID).
 * Mapped to HTTP 400 by {@code InvalidRequestExceptionMapper}.
 */
public class InvalidRequestException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidRequestException(String message) {
        super(message);
    }
}
