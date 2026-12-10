# java-08 – Baseline

The task REST service implemented with **Java 8** and **Java EE 8**
(JAX-RS 2.1, CDI 2.0, JSON-P 1.1) on Open Liberty.

This module is the baseline for the comparison. All later modules (java-11, java-17,
java-21, java-25) provide exactly the same HTTP API and JSON format; only the Java code
changes. Every version-specific construct is marked in the source with a comment such as
`// [Java 8] ...`.

## Run

Docker is the only prerequisite.

```bash
# from the repository root
docker compose up --build java-08
```

The service listens on `http://localhost:8008/api/tasks`. The Liberty startup log shows the
Java version the server runs on.

Run the contract check against the fresh instance (needs bash, curl and jq):

```bash
scripts/contract-check.sh http://localhost:8008
```

Or without any local tools, from a container:

```bash
docker run --rm --add-host=host.docker.internal:host-gateway \
  -v "$PWD/scripts:/scripts:ro" alpine:3 \
  sh -c "apk add --no-cache bash curl jq >/dev/null && bash /scripts/contract-check.sh http://host.docker.internal:8008"
```

Unit tests run during the Docker build (`mvn package` on JDK 8).

## API

| Request                     | Success          | Notes |
|-----------------------------|------------------|-------|
| `GET /api/tasks`            | 200              | Ordered by `createdAt`, then `id` |
| `POST /api/tasks`           | 201 + `Location` | `title` required; `description`, `dueDate`, `done` optional |
| `GET /api/tasks/{id}`       | 200              | |
| `PUT /api/tasks/{id}`       | 200              | All four writable fields required, `dueDate` may be `null` |
| `PATCH /api/tasks/{id}`     | 200              | Any non-empty subset; `"dueDate": null` clears the due date |
| `DELETE /api/tasks/{id}`    | 204              | |
| `GET /api/tasks/stats`      | 200              | `total`, `open`, `done`, `overdue` (open and due before today, UTC) |

Errors: `400` for invalid input (malformed JSON, unknown or server-set fields, wrong types,
blank title, malformed UUID), `404` for an unknown task. Body: `{"error":"..."}`.

Only `dueDate` accepts JSON `null`; a due date must be exactly `YYYY-MM-DD` and a real
calendar date. The body must contain exactly one JSON object. A failed request never changes a task.

```bash
curl -i -X POST http://localhost:8008/api/tasks \
  -H 'Content-Type: application/json' \
  -d '{"title":"Compare Java records","dueDate":"2027-01-15"}'
```

```json
{"id":"11043171-e938-45ec-8d35-f4ab1bd99530","title":"Compare Java records","description":"",
 "createdAt":"2026-12-10T10:00:00.000Z","dueDate":"2027-01-15","done":false}
```

## Source structure

```
eu.thinkstars.tasks
├── TaskApplication              @ApplicationPath("/api")
├── domain        Task, TaskDraft, TaskPatch, TaskStats     immutable values
├── json          TaskJsonReader, TaskJsonWriter, InvalidRequestException
├── repository    TaskRepository                            ConcurrentHashMap, atomic updates
├── service       TaskService, ClockProducer, TaskNotFoundException
└── rest          TaskResource, TaskIds
    └── error     InvalidRequestExceptionMapper, TaskNotFoundExceptionMapper
```

The same packages and class names are used in every module, so files can be compared
directly (`diff -r java-08 java-11`).

## What to look at

| File | Java 8 style shown |
|------|--------------------|
| `domain/Task.java` | Immutable value class written by hand: final fields, constructor, getters, `equals`/`hashCode`/`toString`. Replaced by a record in java-17. |
| `domain/TaskPatch.java` | Builder for an immutable class with optional parts; `Optional` getters. |
| `domain/TaskStats.java` | Another hand-written value class, including a manual `hashCode`. |
| `json/TaskJsonReader.java` | No `String.isBlank()` yet: `codePoints().allMatch(Character::isWhitespace)`. `instanceof` check followed by a cast. Sets built with `new HashSet<>(Arrays.asList(...))` because `Set.of` does not exist. |
| `service/TaskService.java` | Streams, `Collectors.toList()` + `Collections.unmodifiableList`, `Collectors.partitioningBy(…, counting())`, `Comparator.comparing(...).thenComparing(...)`, `Optional.orElseThrow(Supplier)`, method references. |
| `repository/TaskRepository.java` | `ConcurrentHashMap.computeIfPresent` with a lambda for atomic updates. |
| `pom.xml` | `maven.compiler.source`/`target` = `1.8`; the `release` option only exists from Java 9 on. |

Language and API features introduced in Java 8 and used here: lambdas, method references,
streams, `Optional`, `java.time`, default and static interface methods (in the JDK API),
`ConcurrentHashMap.computeIfPresent`, `String.codePoints()` (via `CharSequence`).

## Design notes

- `Task` is immutable. Every change creates a new value; `TaskRepository.update` replaces it
  atomically per ID, so two concurrent patches of different fields both survive.
- Malformed JSON is handled in `TaskJsonReader`: resources receive the body as `String`, so
  invalid client input can never be confused with an internal serialization error.
- The body is read with a `JsonParser`: exactly one JSON object, then only whitespace.
  `{"done":true}{}` is rejected; a `JsonReader` would stop after the first object.
- `dueDate` is checked against `[0-9]{4}-[0-9]{2}-[0-9]{2}` before `LocalDate.parse`, which alone
  would also accept extended years such as `+10000-01-01`. `LocalDate.parse` then rejects
  non-existing dates such as `2027-02-29`.
- `createdAt` is stored with millisecond precision and written as
  `yyyy-MM-dd'T'HH:mm:ss.SSS'Z'`. Since Java 9 the system clock can deliver microseconds;
  truncating keeps the output identical in all modules.
- Task IDs are validated against the canonical UUID format before `UUID.fromString`, which
  also accepts some non-canonical forms (e.g. `1-1-1-1-1`).
- Data lives in memory only: each container starts empty and loses its tasks on restart.
