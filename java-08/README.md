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
| `Optional` + method reference | `TaskRepository.patch`: `Optional.ofNullable(patch.getTitle()).ifPresent(existing::setTitle)` |
| `java.util.function` | `Predicate<Task>` in `TaskRepository.findAll` |

Java EE 8 parts:

- JAX-RS 2.1 (`@Path`, `@GET`, `Response`) for the REST endpoints; `@PATCH` is new in 2.1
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
  TaskPatch.java         body of a PATCH request, all fields optional
  TaskRepository.java    in-memory storage, streams and Optional
  TaskResource.java      REST endpoints for /tasks
  InfoResource.java      GET /info, shows the running Java version
src/test/java/com/example/tasks/
  TaskRepositoryTest.java  unit tests, no server
  TaskApiIT.java           API tests over HTTP, same file in every version
src/test/http/
  http-client.env.json     environments for the IntelliJ HTTP Client (baseUrl)
  post.http, get.http, put.http, patch.http, delete.http, head-options.http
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

## Run the IntelliJ IDEA HTTP requests

`src/test/http/` has one `.http` file per HTTP method. Every request has a small
response check, so the files work as tests too.

1. Start the server.
2. Open a `.http` file in IntelliJ IDEA.
3. Select the `local` environment (from `http-client.env.json`) at the top of the editor.
4. Click the run icon next to a request, or "Run All" for the whole file.

Without IntelliJ, the same files run with the HTTP Client CLI in Docker:

```sh
docker run --rm --network host -v "$PWD/src/test/http":/workdir jetbrains/intellij-http-client \
  --env-file http-client.env.json --env local \
  post.http get.http put.http patch.http delete.http head-options.http
```

`--network host` works on Linux. On macOS or Windows, drop `--network host` and use
`--env docker`, which points to `host.docker.internal`.

## Versions

| Component | Version |
|-----------|---------|
| JDK       | Temurin 8 |
| Java EE   | 8 (`javax:javaee-api:8.0.1`) |
| WildFly   | 26.1.3.Final |
| Maven     | 3.9.11 (via wrapper) |
| JUnit     | 5.10.3 |
| REST Assured | 5.3.2 |
