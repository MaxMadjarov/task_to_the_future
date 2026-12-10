# Task To The Future

## Description
The main goal of this project is to help students see and learn the changes introduced in Java from version 8 to version 25 through hands-on examples.

To achieve this, this simple Java EE task management application was created to help users organize and prioritize their work. It provides a user-friendly interface for creating, editing, deleting, and completing tasks, as well as setting due dates and reminders.

## Project Structure
The repository contains one independent project per Java LTS version. Every project implements the same task REST service with the same HTTP API and the same JSON format; only the Java code changes. This makes it possible to send the same request to two versions, get the same response, and then compare the corresponding source files.

```
task_to_the_future/
├── README.md               this file
├── docker-compose.yml      one service per module
├── http/                   IntelliJ IDEA HTTP client tests, valid for every module
│   ├── http-client.env.json   one environment per module (base URL)
│   ├── tasks-crud.http        create, read, patch, replace, list, delete
│   ├── tasks-errors.http      400 and 404 cases, failed edits leave tasks unchanged
│   └── tasks-stats.http       statistics before/after creating tasks
├── scripts/
│   └── contract-check.sh   checks the HTTP contract of a running module (bash, curl, jq)
├── java-08/                Java 8  - baseline
├── java-11/                Java 11 - String.isBlank(), HttpClient, var, collection factories
├── java-17/                Java 17 (planned)
├── java-21/                Java 21 (planned)
├── java-25/                Java 25 (planned)
└── jakarta-migration/      appendix: javax -> jakarta migration (planned)
```

| Module    | Java | Enterprise API          | Host port | Status      |
|-----------|------|-------------------------|-----------|-------------|
| `java-08` | 8    | Java EE 8 (`javax.*`)   | 8008      | implemented |
| `java-11` | 11   | Java EE 8 (`javax.*`)   | 8011      | implemented |
| `java-17` | 17   | Java EE 8 (`javax.*`)   | 8017      | planned     |
| `java-21` | 21   | Java EE 8 (`javax.*`)   | 8021      | planned     |
| `java-25` | 25   | Java EE 8 (`javax.*`)   | 8025      | planned     |
| `jakarta-migration` | 21 or 25 | Jakarta EE (`jakarta.*`) | 8125 | planned |

All main modules deliberately use the same Java EE 8 APIs (JAX-RS 2.1, CDI 2.0, JSON-P 1.1) and the same runtime (Open Liberty), so the differences between them are Java differences only. The `javax` to `jakarta` change is shown separately in the appendix.

### Layout of a module
Each module is a standalone Maven WAR project. It can be opened directly in IntelliJ IDEA or built with Docker from its own directory.

```
java-XX/
├── README.md                    what changed compared to the previous LTS version
├── pom.xml                      Maven build, packaging war, final name "tasks"
├── Dockerfile                   build with Maven on JDK XX, run on Open Liberty with Java XX
├── .dockerignore
├── client/TaskClient.java       standalone HTTP client (java-11 and java-25 only)
└── src/
    ├── main/
    │   ├── java/eu/thinkstars/tasks/
    │   ├── liberty/config/server.xml
    │   └── webapp/WEB-INF/beans.xml
    └── test/java/eu/thinkstars/tasks/
```

### Package structure
The same packages and class names are used in every module, so a file can be compared directly with its counterpart in another module (for example `diff java-08/src/main/java/eu/thinkstars/tasks/domain/Task.java java-17/src/main/java/eu/thinkstars/tasks/domain/Task.java`).

```
eu.thinkstars.tasks
├── TaskApplication       registers the JAX-RS application at /api
├── domain                Task, TaskDraft, TaskPatch, TaskStats - immutable values
├── json                  TaskJsonReader, TaskJsonWriter, InvalidRequestException
├── repository            TaskRepository - in-memory ConcurrentHashMap, atomic updates
├── service               TaskService, ClockProducer, TaskNotFoundException
└── rest                  TaskResource, TaskIds
    └── error             exception mappers -> {"error": "..."}
```

Request flow: `TaskResource` -> `TaskJsonReader` (parse and validate) -> `TaskService` -> `TaskRepository`, and back through `TaskJsonWriter`.

### HTTP API
The API is identical in all modules.

| Request                  | Success          | Description |
|--------------------------|------------------|-------------|
| `GET /api/tasks`         | 200              | all tasks, ordered by creation time |
| `POST /api/tasks`        | 201 + `Location` | create a task |
| `GET /api/tasks/{id}`    | 200              | read one task |
| `PUT /api/tasks/{id}`    | 200              | replace all writable fields |
| `PATCH /api/tasks/{id}`  | 200              | change some fields |
| `DELETE /api/tasks/{id}` | 204              | delete a task |
| `GET /api/tasks/stats`   | 200              | counts: total, open, done, overdue |

Invalid input returns `400`, an unknown task `404`; the body is `{"error":"..."}`. Tasks are kept in memory only, so each container starts empty and loses its tasks on restart.

## Running the modules

### Prerequisites
- Docker with Docker Compose (for example Docker Desktop). No local JDK, Maven or application server is needed.
- For the contract check: `bash`, `curl` and `jq` (e.g. `brew install jq` on macOS), or Docker only (see below).

### Start a module with Docker Compose
Run the commands from the repository root.

```bash
# build and start one module
docker compose up --build java-08

# start two modules side by side to compare them (once they exist)
docker compose up --build java-08 java-17

# stop and remove the containers
docker compose down
```

The image build compiles the code and runs the unit tests with the module's JDK. The Liberty startup log shows the Java version the server runs on. Each module is available on its own host port, e.g. `http://localhost:8008/api/tasks` for `java-08`.

### Start a module with Docker only
```bash
cd java-08
docker build -t task-to-the-future/java-08 .
docker run --rm -p 8008:9080 task-to-the-future/java-08
```

### Try the API
```bash
# create a task
curl -i -X POST http://localhost:8008/api/tasks \
  -H 'Content-Type: application/json' \
  -d '{"title":"Compare Java records","dueDate":"2027-01-15"}'

# list all tasks
curl http://localhost:8008/api/tasks

# mark a task as done (use the URL from the Location header)
curl -X PATCH http://localhost:8008/api/tasks/<id> \
  -H 'Content-Type: application/json' -d '{"done":true}'

# statistics
curl http://localhost:8008/api/tasks/stats
```

To compare two versions, send the same requests to both ports (e.g. 8008 and 8017) and compare the responses; only the generated `id` and `createdAt` differ.

### Check the HTTP contract
`scripts/contract-check.sh` runs the reference scenario and all error cases against one module and prints `PASS`/`FAIL` per check. It needs a fresh instance with an empty store, so start or restart the container first.

```bash
scripts/contract-check.sh http://localhost:8008
```

The script parses the JSON responses with `jq` and compares field values and types, independent of the field order. Without local `bash`/`curl`/`jq`, run it from a container:

```bash
docker run --rm --add-host=host.docker.internal:host-gateway \
  -v "$PWD/scripts:/scripts:ro" alpine:3 \
  sh -c "apk add --no-cache bash curl jq >/dev/null && bash /scripts/contract-check.sh http://host.docker.internal:8008"
```

### HTTP tests (IntelliJ IDEA HTTP Client)
The `http/` directory contains HTTP request files with built-in tests for the IntelliJ IDEA HTTP Client. The REST API is identical in all modules, so the same files test every Java version; only the selected environment (base URL) changes.

| File | What it tests |
|------|---------------|
| `http-client.env.json` | Environments `java-08`, `java-11`, `java-17`, `java-21`, `java-25`, `jakarta-migration` with the `baseUrl` of each module (ports 8008 … 8125) |
| `tasks-crud.http` | Lifecycle of one task: create (201, `Location`, defaults, six fields), read, mark done, clear the due date, replace with PUT (id and `createdAt` kept), list order, delete, 404 afterwards |
| `tasks-errors.http` | All 400 cases (blank or missing title, wrong types, invalid dates such as `+10000-01-01` or `2027-02-29`, unknown or server fields, malformed JSON, arrays, two JSON objects, empty patch, incomplete PUT, malformed UUID), checks that failed edits leave the task unchanged, accepts the leap day `2028-02-29`, 404 for unknown IDs with GET/PUT/PATCH/DELETE |
| `tasks-stats.http` | Statistics: reads the counts, creates an overdue open task, an open task without due date and a done task, checks the difference (+3 total, +2 open, +1 done, +1 overdue), deletes the tasks and checks that the counts are restored |

Every request has a response handler (`> {% ... %}`) with `client.test(...)` / `client.assert(...)` checks.

The tests do not need an empty store and can be run at any time: each file creates its own tasks, checks only those (or the difference in the statistics) and deletes them at the end. Run one file at a time, without other clients changing tasks in parallel. Checks of the empty-store state of a fresh instance are covered by `scripts/contract-check.sh`.

#### Run in IntelliJ IDEA
1. Start a module, e.g. `docker compose up --build java-08`.
2. Open a file in `http/`.
3. Select the environment of the running module (e.g. `java-08`) in the editor toolbar.
4. Run all requests in the file (*Run All Requests in File*). The test results are shown in the Services tool window.

To compare two versions, start both modules and run the same file once with each environment.

#### Run from the command line (HTTP Client CLI)
The same files run without the IDE with the JetBrains HTTP Client CLI, either installed locally (`brew install ijhttp`) or as a Docker image:

```bash
# local CLI, from the repository root
ijhttp --env-file http/http-client.env.json --env java-08 \
  http/tasks-crud.http http/tasks-errors.http http/tasks-stats.http

# Docker image; -D sends requests for localhost to the host machine
docker run --rm -i -t -v "$PWD/http:/workdir" jetbrains/intellij-http-client -D \
  --env-file http-client.env.json --env java-08 \
  tasks-crud.http tasks-errors.http tasks-stats.http
```

On Linux, add `--add-host host.docker.internal:host-gateway` to the `docker run` command. Use `-L VERBOSE` to log request and response details.

### Build without Docker (optional)
Each module can also be built with a local Maven installation and the matching JDK:

```bash
cd java-08
mvn package          # requires JDK 8; produces target/tasks.war
```

The WAR can then be deployed to any Java EE 8 server with the context root `/`; the module's `src/main/liberty/config/server.xml` shows the required features.

Each module's own `README.md` describes what changed compared to the previous LTS version and which files to look at.

## Java EE - REST WebServices

Let's start with Java 8, the fundamental principles of REST, and how applications communicate with each other over HTTP. We will then look at practical Java implementations using JAX-RS.

### What is a Web Service?
A Web Service is a software interface that allows two independent applications to communicate with each other over a network.

### What is REST?
Representational State Transfer (REST) is an **architectural style** for designing networked applications. It is a set of constraints and properties that can be used to design distributed systems. RESTful systems are designed to be scalable, maintainable, and easy to use.

### How do Web Services communicate over HTTP?
Web Services communicate with each other over the Hypertext Transfer Protocol (HTTP). HTTP is a protocol used for transmitting data over the internet. It defines a set of rules for how clients and servers should interact with each other. Web Services use HTTP methods such as GET, POST, PUT, and DELETE to perform operations on resources.

### What is JAX-RS?
Java API for RESTful Web Services (JAX-RS) is a **Java API** for developing RESTful web services. It provides a set of annotations and interfaces that can be used to create RESTful web services. JAX-RS is part of the Java EE specification and is supported by most Java EE application servers.

#### Versions since Java 8
| **JAX-RS** | **Platform** | **Year** | **Main additions** |
|----------|------------|----------|--------------------|
| JAX-RS 2.0 | Java EE 7 | 2013 | Client API, filters/interceptors, async, bean validation |
| JAX-RS 2.1 | Java EE 8 | 2017 | Server-Sent Events, reactive client (CompletionStage), JSON-B |
| JAX-RS 2.2 | Java EE 9 | 2018 | Package renamed javax.ws.rs to jakarta.ws.rs, no new features |
| JAX-RS 3.0 | Java EE 10 | 2020 | Java SE bootstrap API, multipart support, Support for HTTP/2 and WebSocket |

#### Implementations
- Jersey: the reference implementation, and the one WebLogic uses
- RESTEasy: used by WildFly/JBoss
- Apache CXF

### What it is good for and where to use it
Typical uses: 
- A backend for web frontends (like Angular, React) and mobile apps
- Communication between microservices
- Public APIs for partners or customers
- Integration between systems (ERP talking to a webshop)

Use REST when the client needs simple, stateless access to data over HTTP and JSON is enough.

### The principles REST is based on
REST comes from Roy Fielding's dissertation and rests on six constrains:
- Client-server: the client and server are separate and can evolve independently
- Stateless: every request carries everything the server needs, and the server keeps no session per client. This is what makes scaling easy.
- Cacheable: responses state whether they may be cached.
- Uniform interface: resources are identified by URLs, and you act on them through standard HTTP methods.
- Layered system: proxies, load balancers and gateways can sit in between without the client noticing.
- Code on demand (optional): the server may send executable code to the client. This is rarely used.

The central idea is that everything is a **__resource__**, named with a **__noun__**:
- >**Good:**  GET /tasks/1
- >**Bad:**  GET /getTasks?id=1

### What is a REST resource?
A resource is a logical entity that can be identified through a URI.
A resource does not necessarily corresponding to a database table or java entity. It represents something meaningful to API consumer.

#### Resource vs. representation
A Task in our application is a resource. A representation is a specific format of a resource, such as JSON or XML.

JSON:
```JSON
{
    "id": 1,
    "name": "Task 1"
}
```
or XML:
```XML
<task>
    <id>1</id>
    <name>Task 1</name>
</task>
```

### HTTP Methods
| **Method** | **Purpose** | **Example** | **Safe** | **Idempotent** |
|------------|-------------|-------------|----------|----------------|
| **GET**    | Retrieve/Read a resource | GET /tasks/1 | Yes | Yes |
| **POST**   | Create a new resource | POST /tasks | No | No |
| **PUT**    | Update an existing resource | PUT /tasks/1 | No | Yes |
| **PATCH**  | Partially update an existing resource | PATCH /tasks/1 | No | No (not guaranteed)|
| **DELETE** | Delete a resource | DELETE /tasks/1 | No | Yes |
| **HEAD**   | Retrieve metadata about a resource (like GET, but headers only) | HEAD /tasks/1 | Yes | Yes |
| **OPTIONS**| Retrieve supported HTTP methods for a resource | OPTIONS /tasks/1 | Yes | Yes |

- **Safe** means the request changes nothing on the server.
- **Idempotent** means sending the same request twice has the same effect as sending it once. This matters when a client retries after a network error: retrying a PUT is harmless, retrying a POST or DELETE are not.

