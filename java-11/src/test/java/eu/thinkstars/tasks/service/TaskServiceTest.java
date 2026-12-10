package eu.thinkstars.tasks.service;

import eu.thinkstars.tasks.domain.Task;
import eu.thinkstars.tasks.domain.TaskDraft;
import eu.thinkstars.tasks.domain.TaskPatch;
import eu.thinkstars.tasks.domain.TaskStats;
import eu.thinkstars.tasks.repository.TaskRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskServiceTest {

    /** 2026-12-10, one minute before midnight UTC: "today" must still be the 10th. */
    private static final Instant NOW = Instant.parse("2026-12-10T23:59:00.123456Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    private final TaskRepository repository = new TaskRepository();
    private final TaskService service = new TaskService(repository, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void createSetsIdAndCreationTimeInMilliseconds() {
        Task task = service.create(new TaskDraft("T", "", null, false));

        assertEquals(Instant.parse("2026-12-10T23:59:00.123Z"), task.getCreatedAt());
        assertEquals(task, service.findById(task.getId()));
    }

    @Test
    void listIsOrderedByCreationTimeThenIdString() {
        // Fixed clock: all tasks share the same creation time, so the ID string decides.
        service.create(new TaskDraft("a", "", null, false));
        service.create(new TaskDraft("b", "", null, false));
        service.create(new TaskDraft("c", "", null, false));

        var tasks = service.findAll();

        assertEquals(3, tasks.size());
        assertTrue(tasks.get(0).getId().toString().compareTo(tasks.get(1).getId().toString()) < 0);
        assertTrue(tasks.get(1).getId().toString().compareTo(tasks.get(2).getId().toString()) < 0);
    }

    @Test
    void listOrderUsesCreationTimeFirst() {
        Task later = new Task(UUID.fromString("00000000-0000-0000-0000-000000000001"),
                "later", "", NOW.plusSeconds(1), null, false);
        Task earlier = new Task(UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff"),
                "earlier", "", NOW, null, false);
        repository.add(later);
        repository.add(earlier);

        List<Task> tasks = service.findAll();

        assertEquals("earlier", tasks.get(0).getTitle());
        assertEquals("later", tasks.get(1).getTitle());
    }

    @Test
    void replaceKeepsIdAndCreationTime() {
        Task task = service.create(new TaskDraft("old", "", TODAY, false));

        Task replaced = service.replace(task.getId(), new TaskDraft("new", "D", null, true));

        assertEquals(new Task(task.getId(), "new", "D", task.getCreatedAt(), null, true), replaced);
    }

    @Test
    void patchChangesOnlyPresentFields() {
        Task task = service.create(new TaskDraft("T", "D", TODAY, false));

        Task done = service.patch(task.getId(), TaskPatch.builder().done(true).build());
        Task cleared = service.patch(task.getId(), TaskPatch.builder().dueDate(null).build());

        assertEquals(new Task(task.getId(), "T", "D", task.getCreatedAt(), TODAY, true), done);
        assertNull(cleared.getDueDate());
        assertTrue(cleared.isDone());
    }

    @Test
    void listIsReadOnly() {
        service.create(new TaskDraft("T", "", null, false));

        // Collectors.toUnmodifiableList() (Java 10) rejects changes.
        assertThrows(UnsupportedOperationException.class, () -> service.findAll().clear());
    }

    @Test
    void missingTaskIsReported() {
        UUID id = UUID.randomUUID();
        TaskDraft draft = new TaskDraft("T", "", null, false);

        assertThrows(TaskNotFoundException.class, () -> service.findById(id));
        assertThrows(TaskNotFoundException.class, () -> service.replace(id, draft));
        assertThrows(TaskNotFoundException.class, () -> service.patch(id, TaskPatch.builder().done(true).build()));
        assertThrows(TaskNotFoundException.class, () -> service.delete(id));
        assertTrue(service.findAll().isEmpty());
    }

    @Test
    void statsAtUtcDateBoundary() {
        service.create(new TaskDraft("due yesterday", "", TODAY.minusDays(1), false));
        service.create(new TaskDraft("due today", "", TODAY, false));
        service.create(new TaskDraft("due tomorrow", "", TODAY.plusDays(1), false));
        service.create(new TaskDraft("no due date", "", null, false));
        service.create(new TaskDraft("done, due yesterday", "", TODAY.minusDays(1), true));

        assertEquals(new TaskStats(5, 4, 1, 1), service.stats());
    }

    @Test
    void statsOfEmptyStore() {
        assertEquals(new TaskStats(0, 0, 0, 0), service.stats());
    }
}
