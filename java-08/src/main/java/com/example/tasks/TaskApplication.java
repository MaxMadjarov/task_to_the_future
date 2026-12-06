package com.example.tasks;

import javax.ws.rs.ApplicationPath;
import javax.ws.rs.core.Application;

/**
 * Activates JAX-RS. All resources are served under /api.
 * With the WAR named tasks.war the full base URL is http://localhost:8080/tasks/api
 */
@ApplicationPath("api")
public class TaskApplication extends Application {
}
