import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;

/**
 * Small command-line client for the task service.
 *
 * <p>Creates a task, marks it done, reads it back and prints the statistics.
 *
 * <p>[Java 11] Two Java 11 features in one file:
 * <ul>
 *   <li>{@code java.net.http.HttpClient} (JEP 321): the standard HTTP client, replacing
 *       {@code HttpURLConnection} or third-party libraries.</li>
 *   <li>Single-file source-code programs (JEP 330): {@code java TaskClient.java <base-url>}
 *       compiles and runs this file without {@code javac}, a build tool or a package declaration.</li>
 * </ul>
 *
 * <p>Usage: {@code java client/TaskClient.java http://localhost:8011}
 * <br>The JSON bodies are plain strings; this file needs nothing but the JDK.
 * java-25 shows the same client as a compact source file.
 */
public class TaskClient {

    private static final String JSON = "application/json";

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.err.println("Usage: java TaskClient.java <base-url>   e.g. http://localhost:8011");
            System.exit(2);
        }
        var tasksUri = URI.create(args[0].replaceAll("/+$", "") + "/api/tasks");

        // [Java 11] Immutable, thread-safe client built once and reused for all requests.
        // HTTP/1.1 is set explicitly: the default HTTP/2 would try an h2c upgrade on plain http.
        var client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        // 1. Create a task.
        var create = HttpRequest.newBuilder(tasksUri)
                .header("Content-Type", JSON)
                .POST(BodyPublishers.ofString("{\"title\":\"Try the Java 11 HttpClient\",\"dueDate\":\"2027-01-15\"}"))
                .build();
        var created = send(client, create, 201);
        // [Java 10] Optional.orElseThrow() without argument; HttpHeaders look up names case-insensitively.
        var taskUri = URI.create(created.headers().firstValue("Location").orElseThrow());
        System.out.println("Created  " + taskUri);
        System.out.println("         " + created.body());

        // 2. Mark it done. The builder has GET(), POST(), PUT() and DELETE(), but no PATCH():
        //    other methods go through method(name, body).
        var markDone = HttpRequest.newBuilder(taskUri)
                .header("Content-Type", JSON)
                .method("PATCH", BodyPublishers.ofString("{\"done\":true}"))
                .build();
        System.out.println("Patched  " + send(client, markDone, 200).body());

        // 3. Read it back.
        var read = HttpRequest.newBuilder(taskUri).GET().build();
        System.out.println("Read     " + send(client, read, 200).body());

        // 4. Statistics of all tasks in the running service.
        var stats = HttpRequest.newBuilder(URI.create(tasksUri + "/stats")).GET().build();
        System.out.println("Stats    " + send(client, stats, 200).body());
    }

    /**
     * Sends a request synchronously and checks the status code.
     * ({@code client.sendAsync(...)} would return a {@code CompletableFuture} instead.)
     */
    private static HttpResponse<String> send(HttpClient client, HttpRequest request, int expectedStatus)
            throws Exception {
        var response = client.send(request, BodyHandlers.ofString());
        if (response.statusCode() != expectedStatus) {
            throw new IllegalStateException(request.method() + " " + request.uri()
                    + " returned " + response.statusCode() + ", expected " + expectedStatus
                    + ": " + response.body());
        }
        return response;
    }
}
