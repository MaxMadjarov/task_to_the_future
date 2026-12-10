package eu.thinkstars.tasks.rest;

import eu.thinkstars.tasks.domain.Task;
import eu.thinkstars.tasks.domain.TaskDraft;
import eu.thinkstars.tasks.domain.TaskPatch;
import eu.thinkstars.tasks.json.TaskJsonReader;
import eu.thinkstars.tasks.json.TaskJsonWriter;
import eu.thinkstars.tasks.service.TaskService;

import javax.enterprise.context.RequestScoped;
import javax.inject.Inject;
import javax.json.JsonArray;
import javax.json.JsonObject;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.PATCH;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;
import java.net.URI;
import java.util.UUID;

/**
 * HTTP endpoints for tasks. Request bodies arrive as raw text and are parsed by
 * {@link TaskJsonReader}, so malformed JSON is handled in one place.
 */
@Path("/tasks")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
public class TaskResource {

    @Inject
    TaskService service;

    @Inject
    TaskJsonReader reader;

    @Inject
    TaskJsonWriter writer;

    @GET
    public JsonArray list() {
        return writer.toJson(service.findAll());
    }

    /** Literal path segment; takes precedence over {@code {id}}. */
    @GET
    @Path("stats")
    public JsonObject stats() {
        return writer.toJson(service.stats());
    }

    @GET
    @Path("{id}")
    public JsonObject get(@PathParam("id") String id) {
        return writer.toJson(service.findById(TaskIds.parse(id)));
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response create(String body, @Context UriInfo uriInfo) {
        TaskDraft draft = reader.readCreate(body);
        Task task = service.create(draft);
        URI location = uriInfo.getAbsolutePathBuilder().path(task.getId().toString()).build();
        return Response.created(location).entity(writer.toJson(task)).build();
    }

    @PUT
    @Path("{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    public JsonObject replace(@PathParam("id") String id, String body) {
        UUID taskId = TaskIds.parse(id);
        TaskDraft draft = reader.readReplace(body);
        return writer.toJson(service.replace(taskId, draft));
    }

    @PATCH
    @Path("{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    public JsonObject patch(@PathParam("id") String id, String body) {
        UUID taskId = TaskIds.parse(id);
        TaskPatch patch = reader.readPatch(body);
        return writer.toJson(service.patch(taskId, patch));
    }

    @DELETE
    @Path("{id}")
    public Response delete(@PathParam("id") String id) {
        service.delete(TaskIds.parse(id));
        return Response.noContent().build();
    }
}
