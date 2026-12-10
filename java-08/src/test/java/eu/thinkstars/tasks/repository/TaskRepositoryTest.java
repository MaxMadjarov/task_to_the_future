package eu.thinkstars.tasks.repository;

import eu.thinkstars.tasks.domain.Task;
import eu.thinkstars.tasks.domain.TaskPatch;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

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

        Optional<Task> updated = repository.update(id, current -> current);

        assertFalse(updated.isPresent());
        assertFalse(repository.findById(id).isPresent());
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void deleteRemovesTask() {
        Task task = task("T");
        repository.add(task);

        assertTrue(repository.delete(task.getId()));
        assertFalse(repository.delete(task.getId()));
        assertFalse(repository.findById(task.getId()).isPresent());
    }

    @Test
    void concurrentPatchesOfDifferentFieldsBothSurvive() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            for (int round = 0; round < 200; round++) {
                Task task = task("old");
                repository.add(task);
                TaskPatch titlePatch = TaskPatch.builder().title("new").build();
                TaskPatch donePatch = TaskPatch.builder().done(true).build();
                CountDownLatch start = new CountDownLatch(1);

                List<Callable<Optional<Task>>> patches = new ArrayList<>();
                patches.add(() -> {
                    start.await();
                    return repository.update(task.getId(), titlePatch::applyTo);
                });
                patches.add(() -> {
                    start.await();
                    return repository.update(task.getId(), donePatch::applyTo);
                });
                List<Future<Optional<Task>>> results = new ArrayList<>();
                for (Callable<Optional<Task>> patch : patches) {
                    results.add(executor.submit(patch));
                }
                start.countDown();
                for (Future<Optional<Task>> result : results) {
                    result.get(5, TimeUnit.SECONDS);
                }

                Task stored = repository.findById(task.getId()).get();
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
