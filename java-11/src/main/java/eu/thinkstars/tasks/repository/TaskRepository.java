package eu.thinkstars.tasks.repository;

import eu.thinkstars.tasks.domain.Task;

import javax.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.UnaryOperator;

/**
 * In-memory task store, shared by all clients of one running application.
 * Empty on start, lost on restart.
 */
@ApplicationScoped
public class TaskRepository {

    private final ConcurrentMap<UUID, Task> tasks = new ConcurrentHashMap<>();

    public void add(Task task) {
        if (tasks.putIfAbsent(task.getId(), task) != null) {
            throw new IllegalStateException("Task already exists: " + task.getId());
        }
    }

    public Optional<Task> findById(UUID id) {
        return Optional.ofNullable(tasks.get(id));
    }

    /**
     * @return an unmodifiable snapshot of all tasks in no particular order
     */
    public List<Task> findAll() {
        // [Java 10] List.copyOf: immutable snapshot of a collection (java-08: new ArrayList<>(...)).
        return List.copyOf(tasks.values());
    }

    /**
     * Replaces the task with the result of {@code change}, applied to the value that is stored at
     * this moment. The update is atomic per ID: concurrent changes to different fields of the same
     * task are applied one after another and both survive. A missing ID is never created.
     *
     * @return the updated task, or empty if no task with this ID exists
     */
    public Optional<Task> update(UUID id, UnaryOperator<Task> change) {
        // [Java 8] ConcurrentHashMap.computeIfPresent with a lambda (both new in Java 8).
        return Optional.ofNullable(tasks.computeIfPresent(id, (key, current) -> change.apply(current)));
    }

    /**
     * @return {@code true} if a task was removed
     */
    public boolean delete(UUID id) {
        return tasks.remove(id) != null;
    }
}
