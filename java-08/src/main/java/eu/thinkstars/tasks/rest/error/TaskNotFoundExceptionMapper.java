package eu.thinkstars.tasks.rest.error;

import eu.thinkstars.tasks.json.TaskJsonWriter;
import eu.thinkstars.tasks.service.TaskNotFoundException;

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/**
 * Unknown task ID -> 404 with {@code {"error": "..."}}.
 */
@Provider
public class TaskNotFoundExceptionMapper implements ExceptionMapper<TaskNotFoundException> {

    private final TaskJsonWriter writer = new TaskJsonWriter();

    @Override
    public Response toResponse(TaskNotFoundException exception) {
        return Response.status(Response.Status.NOT_FOUND)
                .type(MediaType.APPLICATION_JSON)
                .entity(writer.error(exception.getMessage()))
                .build();
    }
}
