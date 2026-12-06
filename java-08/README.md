# Java 8 - Task API on Java EE 8

The starting point. A JAX-RS REST service on Java 8, Java EE 8 (`javax.*` packages)
and WildFly 26.1, the last WildFly release for Java EE 8.

## What this step shows

Java 8 (2014) brought functional style programming to Java. The code uses:

| Feature | Where |
|---------|-------|
| Lambdas | `TaskRepository.findAll` (`task -> ...`), `TaskResource.get` (`() -> notFound(id)`) |
| Method references | `Comparator.comparing(Task::getId)` |
| Streams | `TaskRepository.findAll`, `TaskRepository.findOverdue` |
| `Optional` | `TaskRepository.findById` returns `Optional<Task>` instead of `null`; `orElseThrow` in `TaskResource` |
| `java.time` | `LocalDate dueDate`, `LocalDateTime createdAt`, `Clock` for testable "now" |
| `java.util.function` | `Predicate<Task>` in `TaskRepository.findAll` |

Java EE 8 parts:

- JAX-RS 2.1 (`@Path`, `@GET`, `Response`) for the REST endpoints
- CDI 2.0 (`@ApplicationScoped`, `@RequestScoped`, `@Inject`)
- Bean Validation 2.0 (`@NotBlank`, `@Valid`): a task without a title gives 400
- JSON-B 1.0: converts `Task` to and from JSON, including `java.time` types

Things that are clumsy in Java 8 and improve later: `Task` is a long class with
getters and setters (records arrive in Java 16/17), and `Optional` has no
`isEmpty()` yet (added in Java 11).

## Code

```
src/main/java/com/example/tasks/
  TaskApplication.java   activates JAX-RS under /api
  Task.java              the data class
  TaskRepository.java    in-memory storage, streams and Optional
  TaskResource.java      REST endpoints for /tasks
  InfoResource.java      GET /info, shows the running Java version
src/test/java/com/example/tasks/
  TaskRepositoryTest.java  unit tests, no server
  TaskApiIT.java           API tests over HTTP, same file in every version
```

## Run with Docker

```sh
docker build -t tasks:java-08 .
docker run --rm -p 8080:8080 tasks:java-08
```

Then:

```sh
curl http://localhost:8080/tasks/api/info
curl -X POST -H "Content-Type: application/json" \
     -d '{"title":"Learn lambdas","dueDate":"2030-01-31"}' \
     http://localhost:8080/tasks/api/tasks
curl http://localhost:8080/tasks/api/tasks
```

## Build locally

Needs a JDK 8. With SDKMAN!, `sdk env install` in this folder installs and selects
the version in `.sdkmanrc`.

```sh
./mvnw package          # builds target/tasks.war and runs the unit tests
```

Deploy `target/tasks.war` by copying it into `standalone/deployments/` of a
WildFly 26.1 installation.

## Run the API tests

Start the server (for example with Docker, above), then:

```sh
./mvnw verify -Pit
# another host or port:
./mvnw verify -Pit -Dapi.url=http://localhost:9090/tasks/api
```

## Versions

| Component | Version |
|-----------|---------|
| JDK       | Temurin 8 |
| Java EE   | 8 (`javax:javaee-api:8.0.1`) |
| WildFly   | 26.1.3.Final |
| Maven     | 3.9.11 (via wrapper) |
| JUnit     | 5.10.3 |
| REST Assured | 5.3.2 |
