package eu.thinkstars.tasks.repository;

import eu.thinkstars.tasks.domain.Task;
import eu.thinkstars.tasks.domain.TaskPatch;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskRepositoryTest {

    private static final Instant CREATED_AT = Instant.parse("2026-12-10T10:00:00Z");

    private final TaskRepository repository = new TaskRepository();

    @Test
    void addAndFind() {
        Task task = task("T");
        repository.add(task);

        assertEquals(Optional.of(task), repository.findById(task.getId()));
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void addingTheSameIdTwiceFails() {
        Task task = task("T");
        repository.add(task);

        assertThrows(IllegalStateException.class, () -> repository.add(task));
    }

    @Test
    void updateReplacesStoredValue() {
        Task task = task("old");
        repository.add(task);

        Optional<Task> updated = repository.update(task.getId(),
                TaskPatch.builder().title("new").build()::applyTo);

        assertEquals("new", updated.get().getTitle());
        assertEquals("new", repository.findById(task.getId()).get().getTitle());
    }

    @Test
    void updateOfMissingIdCreatesNothing() {
        UUID id = UUID.randomUUID();

        var updated = repository.update(id, current -> current);

        // [Java 11] Optional.isEmpty() instead of !isPresent().
        assertTrue(updated.isEmpty());
        assertTrue(repository.findById(id).isEmpty());
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void deleteRemovesTask() {
        Task task = task("T");
        repository.add(task);

        assertTrue(repository.delete(task.getId()));
        assertFalse(repository.delete(task.getId()));
        assertTrue(repository.findById(task.getId()).isEmpty());
    }

    @Test
    void concurrentPatchesOfDifferentFieldsBothSurvive() throws Exception {
        // [Java 10] var also shortens generic types such as ExecutorService or List<Future<Optional<Task>>>.
        var executor = Executors.newFixedThreadPool(2);
        try {
            for (var round = 0; round < 200; round++) {
                var task = task("old");
                repository.add(task);
                var titlePatch = TaskPatch.builder().title("new").build();
                var donePatch = TaskPatch.builder().done(true).build();
                var start = new CountDownLatch(1);

                // [Java 9] List.of; the explicit type is kept so both lambdas are typed as Callable.
                List<Callable<Optional<Task>>> patches = List.of(
                        () -> {
                            start.await();
                            return repository.update(task.getId(), titlePatch::applyTo);
                        },
                        () -> {
                            start.await();
                            return repository.update(task.getId(), donePatch::applyTo);
                        });
                var results = patches.stream().map(executor::submit).collect(Collectors.toList());
                start.countDown();
                for (var result : results) {
                    result.get(5, TimeUnit.SECONDS);
                }

                // [Java 10] Optional.orElseThrow() without argument: same as get(), but with a clear name.
                var stored = repository.findById(task.getId()).orElseThrow();
                assertEquals("new", stored.getTitle());
                assertTrue(stored.isDone());
            }
        } finally {
            executor.shutdownNow();
        }
    }

    private static Task task(String title) {
        return new Task(UUID.randomUUID(), title, "", CREATED_AT, null, false);
    }
}
