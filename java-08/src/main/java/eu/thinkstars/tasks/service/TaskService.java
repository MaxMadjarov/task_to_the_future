package eu.thinkstars.tasks.service;

import eu.thinkstars.tasks.domain.Task;
import eu.thinkstars.tasks.domain.TaskDraft;
import eu.thinkstars.tasks.domain.TaskPatch;
import eu.thinkstars.tasks.domain.TaskStats;
import eu.thinkstars.tasks.repository.TaskRepository;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Task use cases: generates IDs and creation times, coordinates storage, sorts and counts.
 */
@ApplicationScoped
public class TaskService {

    /** List order: creation time, then ID string as tie-breaker. */
    // [Java 8] Comparator.comparing/thenComparing with method references and lambdas.
    private static final Comparator<Task> LIST_ORDER = Comparator
            .comparing(Task::getCreatedAt)
            .thenComparing(task -> task.getId().toString());

    private TaskRepository repository;
    private Clock clock;

    /** Required by CDI to create the client proxy of an application-scoped bean. */
    protected TaskService() {
    }

    @Inject
    public TaskService(TaskRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public List<Task> findAll() {
        // [Java 8] Stream pipeline; the result is wrapped to make it read-only.
        List<Task> sorted = repository.findAll().stream()
                .sorted(LIST_ORDER)
                .collect(Collectors.toList());
        return Collections.unmodifiableList(sorted);
    }

    public Task findById(UUID id) {
        // [Java 8] Optional.orElseThrow with a Supplier.
        return repository.findById(id).orElseThrow(() -> new TaskNotFoundException(id));
    }

    public Task create(TaskDraft draft) {
        // Millisecond precision: since Java 9 the system clock may deliver microseconds.
        // Truncating keeps the stored values identical in all modules.
        Instant createdAt = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
        Task task = draft.toTask(UUID.randomUUID(), createdAt);
        repository.add(task);
        return task;
    }

    public Task replace(UUID id, TaskDraft draft) {
        // [Java 8] Method reference to an instance method of a particular object.
        return repository.update(id, draft::applyTo).orElseThrow(() -> new TaskNotFoundException(id));
    }

    public Task patch(UUID id, TaskPatch patch) {
        return repository.update(id, patch::applyTo).orElseThrow(() -> new TaskNotFoundException(id));
    }

    public void delete(UUID id) {
        if (!repository.delete(id)) {
            throw new TaskNotFoundException(id);
        }
    }

    public TaskStats stats() {
        // "today" is determined once per request, in UTC.
        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        List<Task> tasks = repository.findAll();

        // [Java 8] Collectors.partitioningBy + counting: one pass, two counts.
        Map<Boolean, Long> countByDone = tasks.stream()
                .collect(Collectors.partitioningBy(Task::isDone, Collectors.counting()));
        long overdue = tasks.stream()
                .filter(task -> task.isOverdue(today))
                .count();

        return new TaskStats(tasks.size(), countByDone.get(false), countByDone.get(true), overdue);
    }
}
