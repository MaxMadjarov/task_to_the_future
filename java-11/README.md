# java-11 – What changed since Java 8

The task REST service implemented with **Java 11** and **Java EE 8**
(JAX-RS 2.1, CDI 2.0, JSON-P 1.1) on Open Liberty.

HTTP API, JSON format, packages and class names are identical to `java-08`; only the Java code
changes. Every new construct is marked in the source with the release that introduced it,
e.g. `// [Java 11] ...` or `// [Java 10] ...`. Java 11 is the first LTS after Java 8, so this
module also uses features from Java 9 and 10.

## Run

```bash
# from the repository root
docker compose up --build java-11
scripts/contract-check.sh http://localhost:8011
```

The service listens on `http://localhost:8011/api/tasks`. Unit tests run during the Docker build
(`mvn package` on JDK 11). Contract check without local tools: see `java-08/README.md`, with port 8011.

## Client (`client/TaskClient.java`)

A small command-line client that creates a task, marks it done, reads it back and prints the
statistics. It needs nothing but a JDK 11+:

```bash
java java-11/client/TaskClient.java http://localhost:8011
```

Without a local JDK, from a container:

```bash
docker run --rm --add-host=host.docker.internal:host-gateway \
  -v "$PWD/java-11/client:/client:ro" eclipse-temurin:11-jdk \
  java /client/TaskClient.java http://host.docker.internal:8011
```

The client is not part of the WAR. It shows two Java 11 features: the standard `HttpClient`
and launching a single source file without `javac`. `java-25` contains the same client as a
compact source file.

## What changed

### Core changes

| Feature | Release | File | Before (java-08) | Now (java-11) |
|---------|---------|------|------------------|---------------|
| `String.isBlank()` | 11 | `json/TaskJsonReader.java` | own helper `codePoints().allMatch(Character::isWhitespace)` | `title.isBlank()`; the helper is gone |
| `java.net.http.HttpClient` (JEP 321) | 11 | `client/TaskClient.java` | – (`HttpURLConnection` or a library) | builder-based, immutable client; `send` with `BodyHandlers.ofString()` |
| Single-file source launch (JEP 330) | 11 | `client/TaskClient.java` | `javac` + `java` | `java TaskClient.java <url>` |

`isBlank()` uses the same definition of whitespace as the Java 8 helper (`Character.isWhitespace`):
`"\u2003"` (EM SPACE) is still a blank title. `trim()` would not remove it; `strip()` (also Java 11)
would. See `TaskJsonReaderTest.stringIsBlankFollowsCharacterIsWhitespace`.

Same rule, newer data: every JDK ships its own Unicode version (Java 8: Unicode 6.2, Java 11: Unicode 10).
Unicode 6.3 reclassified U+180E (MONGOLIAN VOWEL SEPARATOR) from a space to a format character, so
`Character.isWhitespace(0x180E)` is `true` on Java 8 and `false` on Java 11. It is the only whitespace
character that differs between the two releases.

### Secondary changes

| Feature | Release | Where | Replaces |
|---------|---------|-------|----------|
| `var` for local variables (JEP 286) | 10 | `TaskJsonReader`, `TaskJsonWriter`, `TaskService`, `TaskResource`, tests | explicit local types where the type is obvious |
| `List.of`, `Set.of` (JEP 269) | 9 | `TaskJsonReader`, tests | `unmodifiableSet(new HashSet<>(Arrays.asList(...)))`, `Arrays.asList` |
| `Set.copyOf` | 10 | `TaskJsonReader.WRITABLE_FIELDS` | a second enumeration of the same field names |
| `List.copyOf` | 10 | `TaskRepository.findAll` | `new ArrayList<>(values)`; the snapshot is now read-only |
| `Collectors.toUnmodifiableList()` | 10 | `TaskService.findAll` | `toList()` + `Collections.unmodifiableList` |
| `Optional.isEmpty()` | 11 | `TaskRepositoryTest` | `!isPresent()` / `assertFalse(...isPresent())` |
| `Optional.orElseThrow()` (no argument) | 10 | `TaskRepositoryTest`, `TaskClient` | `get()` |
| `maven.compiler.release` (JEP 247) | 9 | `pom.xml` | `maven.compiler.source`/`target`; also limits the JDK API to Java 11 |

Notes on the choices:

- `var` is used where the type is obvious from the right-hand side, e.g.
  `var array = Json.createArrayBuilder();` in `TaskJsonWriter.toJson`. Where it is not,
  the explicit type stays: `Map<Boolean, Long> countByDone` in `TaskService.stats` shows what
  `partitioningBy(..., counting())` returns. Fields, method parameters and return types keep their
  declared types: `var` is allowed for local variables (Java 10) and, since Java 11, for
  lambda parameters (JEP 323), e.g. `(var key, var value) -> ...`. This module uses it only for locals.
- `TaskJsonReader` lists the writable fields once, as `List.of(...)` (Java 9), which fixes the
  order of the PUT field check and thus the reported missing field. `Set.copyOf` (Java 10) derives
  the set for the "is this field allowed" check from it; a set's iteration order is unspecified.
- `List.of`/`Set.of`/`List.copyOf` reject `null` elements. That fits here: tasks and field names
  are never `null`.
- `Optional.isEmpty()` is not used in the main code: java-08 never negated `isPresent()` there.

### What did not change

- `Task`, `TaskDraft`, `TaskPatch`, `TaskStats` are still hand-written value classes.
  Records are final in Java 16 and appear in `java-17`.
- `instanceof` followed by a cast in `TaskJsonReader.readString` stays until pattern matching
  (`java-17` for `instanceof`, `java-21` for `switch`).
- Java EE 8 (`javax.*`), Open Liberty 26.0.0.11, the server configuration and the HTTP contract.

Not used although available in 9–11, because the code has no natural place for them:
`var` in lambda parameters (Java 11), `Predicate.not` (11), `String.lines()`/`repeat()` (11),
private interface methods (9), `Optional.or`/`stream()` (9).

## Compare with java-08

```bash
diff -r java-08/src java-11/src
```
