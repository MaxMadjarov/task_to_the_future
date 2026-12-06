package com.example.tasks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Unit tests for the repository. No server needed: run with "mvn test". */
class TaskRepositoryTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 1, 15);

    private TaskRepository repository;

    @BeforeEach
    void setUp() {
        Clock fixed = Clock.fixed(
                ZonedDateTime.of(TODAY.atTime(10, 0), ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);
        repository = new TaskRepository(fixed);
    }

    @Test
    void createAssignsIdAndCreatedAt() {
        Task task = repository.create(new Task("Write README", null, null));

        assertEquals(Long.valueOf(1), task.getId());
        assertEquals(TODAY.atTime(10, 0), task.getCreatedAt());
    }

    @Test
    void findAllFiltersByDone() {
        repository.create(new Task("Open", null, null));
        Task closed = repository.create(new Task("Closed", null, null));
        closed.setDone(true);

        assertEquals(2, repository.findAll(Optional.empty()).size());
        assertEquals(1, repository.findAll(Optional.of(true)).size());
        assertEquals("Open", repository.findAll(Optional.of(false)).get(0).getTitle());
    }

    @Test
    void findOverdueReturnsOpenTasksBeforeToday() {
        repository.create(new Task("Late", null, TODAY.minusDays(1)));
        repository.create(new Task("Due today", null, TODAY));
        repository.create(new Task("No date", null, null));
        Task lateButDone = repository.create(new Task("Late but done", null, TODAY.minusDays(5)));
        lateButDone.setDone(true);

        List<Task> overdue = repository.findOverdue();

        assertEquals(1, overdue.size());
        assertEquals("Late", overdue.get(0).getTitle());
    }

    @Test
    void updateKeepsIdAndCreatedAt() {
        Task original = repository.create(new Task("Old", null, null));
        Task changes = new Task("New", "desc", TODAY);
        changes.setDone(true);

        Task updated = repository.update(original.getId(), changes).get();

        assertEquals(original.getId(), updated.getId());
        assertEquals(original.getCreatedAt(), updated.getCreatedAt());
        assertEquals("New", updated.getTitle());
        assertTrue(updated.isDone());
    }

    @Test
    void patchChangesOnlyGivenFields() {
        Task original = repository.create(new Task("Title", "Description", TODAY));
        TaskPatch patch = new TaskPatch();
        patch.setDone(true);

        Task patched = repository.patch(original.getId(), patch).get();

        assertTrue(patched.isDone());
        assertEquals("Title", patched.getTitle());
        assertEquals("Description", patched.getDescription());
        assertEquals(TODAY, patched.getDueDate());
    }

    @Test
    void updateAndDeleteOfMissingTask() {
        assertFalse(repository.update(99, new Task("x", null, null)).isPresent());
        assertFalse(repository.patch(99, new TaskPatch()).isPresent());
        assertFalse(repository.delete(99));
    }
}
