package eu.thinkstars.tasks.rest.error;

import eu.thinkstars.tasks.json.InvalidRequestException;
import eu.thinkstars.tasks.json.TaskJsonWriter;

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/**
 * Invalid client input -> 400 with {@code {"error": "..."}}.
 */
@Provider
public class InvalidRequestExceptionMapper implements ExceptionMapper<InvalidRequestException> {

    private final TaskJsonWriter writer = new TaskJsonWriter();

    @Override
    public Response toResponse(InvalidRequestException exception) {
        return Response.status(Response.Status.BAD_REQUEST)
                .type(MediaType.APPLICATION_JSON)
                .entity(writer.error(exception.getMessage()))
                .build();
    }
}
