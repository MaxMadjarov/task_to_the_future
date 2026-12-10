package eu.thinkstars.tasks;

import javax.ws.rs.ApplicationPath;
import javax.ws.rs.core.Application;

/**
 * Registers the JAX-RS application. All resources are reachable below {@code /api}.
 */
@ApplicationPath("/api")
public class TaskApplication extends Application {
}
