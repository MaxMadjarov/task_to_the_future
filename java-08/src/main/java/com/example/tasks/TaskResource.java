package com.example.tasks;

import java.net.URI;
import java.util.List;
import java.util.Optional;

import javax.enterprise.context.RequestScoped;
import javax.inject.Inject;
import javax.validation.Valid;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.NotFoundException;
import javax.ws.rs.PATCH;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;

/**
 * REST endpoints for tasks.
 *
 * GET    /api/tasks            list (optional ?done=true|false)
 * GET    /api/tasks/overdue    open tasks past their due date
 * GET    /api/tasks/{id}       one task, 404 if missing
 * POST   /api/tasks            create, 201 + Location header
 * PUT    /api/tasks/{id}       replace all fields, 404 if missing
 * PATCH  /api/tasks/{id}       change only the given fields, 404 if missing
 * DELETE /api/tasks/{id}       delete, 204, or 404 if missing
 */
@Path("tasks")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TaskResource {

    @Inject
    private TaskRepository repository;

    @Context
    private UriInfo uriInfo;

    @GET
    public List<Task> list(@QueryParam("done") Boolean done) {
        return repository.findAll(Optional.ofNullable(done));
    }

    @GET
    @Path("overdue")
    public List<Task> overdue() {
        return repository.findOverdue();
    }

    @GET
    @Path("{id}")
    public Task get(@PathParam("id") long id) {
        return repository.findById(id)
                .orElseThrow(() -> notFound(id));
    }

    @POST
    public Response create(@Valid Task task) {
        Task created = repository.create(task);
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(created.getId())).build();
        return Response.created(location).entity(created).build();
    }

    @PUT
    @Path("{id}")
    public Task update(@PathParam("id") long id, @Valid Task task) {
        return repository.update(id, task)
                .orElseThrow(() -> notFound(id));
    }

    /** @PATCH is new in JAX-RS 2.1 (Java EE 8). */
    @PATCH
    @Path("{id}")
    public Task patch(@PathParam("id") long id, @Valid TaskPatch patch) {
        return repository.patch(id, patch)
                .orElseThrow(() -> notFound(id));
    }

    @DELETE
    @Path("{id}")
    public Response delete(@PathParam("id") long id) {
        if (!repository.delete(id)) {
            throw notFound(id);
        }
        return Response.noContent().build();
    }

    private static NotFoundException notFound(long id) {
        return new NotFoundException("Task " + id + " not found");
    }
}
