# Task to the Future

Learn what changed in Java from version 8 to 25 by building one small REST service
and migrating it, one LTS version at a time: 8, 11, 17, 21, 25.

The service is the same in every step: an in-memory Task API (create, read, update,
delete, filter, overdue list) written with JAX-RS and deployed as a WAR on WildFly.
Only the Java version, the Java EE / Jakarta EE APIs and the code idioms change.

## Layout

Each folder is a standalone Maven project. There is no parent POM, so you can open,
build and run any folder on its own.

| Folder               | Java | Platform                          | Status  |
|----------------------|------|-----------------------------------|---------|
| [java-08](java-08)   | 8    | Java EE 8 (`javax.*`), WildFly 26 | Done    |
| java-11              | 11   |                                   | Planned |
| java-17              | 17   |                                   | Planned |
| java-21              | 21   |                                   | Planned |
| java-25              | 25   |                                   | Planned |

Every folder contains:

- `pom.xml` and the Maven Wrapper (`mvnw`, `mvnw.cmd`)
- `Dockerfile` that builds the WAR and runs it on WildFly with the matching JDK
- `.sdkmanrc` to switch to the matching JDK with [SDKMAN!](https://sdkman.io) (`sdk env`)
- `README.md` with what changed in that version and how to run it

## Language features per step

| Version | Features used in the code |
|---------|---------------------------|
| 8       | Lambdas, method references, streams, `Optional`, `java.time` |
| 11      | Planned |
| 17      | Planned |
| 21      | Planned |
| 25      | Planned |

## The API

Base URL: `http://localhost:8080/tasks/api`

| Method | Path                 | Result                                   |
|--------|----------------------|------------------------------------------|
| GET    | `/info`              | Java version the server runs on          |
| GET    | `/tasks`             | All tasks, optional `?done=true\|false`  |
| GET    | `/tasks/overdue`     | Open tasks with a due date before today  |
| GET    | `/tasks/{id}`        | One task, or 404                         |
| POST   | `/tasks`             | Create, 201 with `Location` header; 400 without `title` |
| PUT    | `/tasks/{id}`        | Replace all fields, or 404               |
| PATCH  | `/tasks/{id}`        | Change only the given fields, or 404     |
| DELETE | `/tasks/{id}`        | Delete, 204, or 404                      |
| HEAD, OPTIONS | any path      | Provided by JAX-RS automatically         |

A task looks like this:

```json
{
  "id": 1,
  "title": "Learn lambdas",
  "description": "Java 8",
  "done": false,
  "dueDate": "2030-01-31",
  "createdAt": "2026-12-06T14:23:30.836"
}
```

## Quick start

With Docker only (no local JDK or Maven needed):

```sh
cd java-08
docker build -t tasks:java-08 .
docker run --rm -p 8080:8080 tasks:java-08
curl http://localhost:8080/tasks/api/info
```

## Tests

- Unit tests (`*Test.java`): `./mvnw test`
- API tests (`TaskApiIT.java`): start the server, then `./mvnw verify -Pit`.
  The API test file is identical in every folder, so it proves that each
  migration keeps the API working.
- IntelliJ IDEA HTTP Client files in `src/test/http/`, one per HTTP method.
  Open a `.http` file, choose the `local` environment and click the run icon.
