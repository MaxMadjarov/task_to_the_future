package com.example.tasks;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javax.enterprise.context.ApplicationScoped;

/**
 * Stores tasks in memory. One instance for the whole application (@ApplicationScoped),
 * so the map must be thread safe.
 */
@ApplicationScoped
public class TaskRepository {

    private final Map<Long, Task> tasks = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);
    private final Clock clock;

    public TaskRepository() {
        this(Clock.systemDefaultZone());
    }

    /** A Clock can be passed in so tests control "now" (java.time, Java 8). */
    public TaskRepository(Clock clock) {
        this.clock = clock;
    }

    /** All tasks, optionally filtered by done state, ordered by id. Uses a stream and a lambda. */
    public List<Task> findAll(Optional<Boolean> done) {
        Predicate<Task> matchesDone = task -> !done.isPresent() || task.isDone() == done.get();
        return tasks.values().stream()
                .filter(matchesDone)
                .sorted(Comparator.comparing(Task::getId))
                .collect(Collectors.toList());
    }

    /** Open tasks whose due date is before today. */
    public List<Task> findOverdue() {
        LocalDate today = LocalDate.now(clock);
        return tasks.values().stream()
                .filter(task -> !task.isDone())
                .filter(task -> task.getDueDate() != null && task.getDueDate().isBefore(today))
                .sorted(Comparator.comparing(Task::getDueDate).thenComparing(Task::getId))
                .collect(Collectors.toList());
    }

    /** Optional (Java 8) says "there may be no task" instead of returning null. */
    public Optional<Task> findById(long id) {
        return Optional.ofNullable(tasks.get(id));
    }

    public Task create(Task task) {
        task.setId(nextId.getAndIncrement());
        task.setCreatedAt(LocalDateTime.now(clock));
        tasks.put(task.getId(), task);
        return task;
    }

    /** Replaces title, description, done and dueDate. Keeps id and createdAt. */
    public Optional<Task> update(long id, Task changes) {
        return findById(id).map(existing -> {
            existing.setTitle(changes.getTitle());
            existing.setDescription(changes.getDescription());
            existing.setDone(changes.isDone());
            existing.setDueDate(changes.getDueDate());
            return existing;
        });
    }

    /** Changes only the fields that are present in the patch. */
    public Optional<Task> patch(long id, TaskPatch patch) {
        return findById(id).map(existing -> {
            // Optional + method reference: "if there is a value, pass it to the setter"
            Optional.ofNullable(patch.getTitle()).ifPresent(existing::setTitle);
            Optional.ofNullable(patch.getDescription()).ifPresent(existing::setDescription);
            Optional.ofNullable(patch.getDone()).ifPresent(existing::setDone);
            Optional.ofNullable(patch.getDueDate()).ifPresent(existing::setDueDate);
            return existing;
        });
    }

    public boolean delete(long id) {
        return tasks.remove(id) != null;
    }
}
