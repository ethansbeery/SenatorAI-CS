
import com.sun.net.httpserver.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.io.*;
import java.util.concurrent.TimeUnit;

public class Server {

    private static final int MAX_REQUESTS = 60;

    private static long windowStart = System.nanoTime();

    private static int requests = 0;

    // Basic global request limit for the online demonstration.
    private static synchronized boolean allowRequest() {

        long now = System.nanoTime();

        if (now - windowStart >= TimeUnit.MINUTES.toNanos(1)) {

            windowStart = now;

            requests = 0;
        }

        if (requests >= MAX_REQUESTS) return false;

        requests++;

        return true;
    }

    public static void main(String[] args) throws Exception {

        // Automatically detect Render hosting.
        String renderPort = System.getenv("PORT");

        boolean hosted = renderPort != null;

        int port = hosted
            ? Integer.parseInt(renderPort)
            : Integer.getInteger("senator.port", 8080);

        String host = hosted
            ? "0.0.0.0"
            : "127.0.0.1";

        // Load website.
        String html = Files.readString(
            Path.of("web", "index.html"), StandardCharsets.UTF_8
        );

        // Create HTTP server.
        HttpServer server = HttpServer.create(

            new InetSocketAddress(host, port), 32

        );

        // Display the website.
        server.createContext("/", exchange -> {

            try {

                if (!exchange.getRequestURI()
                        .getPath().equals("/")) {

                    send(exchange, 404, "text/plain",
                        "Not found.");

                    return;
                }

                if (!exchange.getRequestMethod().equals("GET")) {

                    send(exchange, 405, "text/plain",
                        "Method not allowed.");

                    return;
                }

                send(exchange, 200, "text/html", html);

            } finally {

                exchange.close();
            }
        });

        // Receive questions from the website.
        server.createContext("/ask", exchange -> {

            try {

                if (!exchange.getRequestURI()
                        .getPath().equals("/ask")) {

                    send(exchange, 404, "text/plain",
                        "Not found.");

                    return;
                }

                if (!exchange.getRequestMethod().equals("POST")) {

                    send(exchange, 405, "text/plain",
                        "Method not allowed.");

                    return;
                }

                // Maintain compatibility with the web interface.
                // This header is not authentication.
                if (!"1".equals(exchange.getRequestHeaders()
                        .getFirst("X-SenatorAI"))) {

                    send(exchange, 403, "text/plain",
                        "Invalid request.");

                    return;
                }

                // Limit excessive requests when hosted online.
                if (hosted && !allowRequest()) {

                    exchange.getResponseHeaders().set(
                        "Retry-After", "60"
                    );

                    send(exchange, 429, "text/plain",
                        "Too many requests. "
                        + "Please try again in a minute.");

                    return;
                }

                // Limit question length.
                byte[] body = exchange.getRequestBody()
                    .readNBytes(4001);

                if (body.length > 4000) {

                    send(exchange, 413, "text/plain",
                        "Question is too long.");

                    return;
                }

                String question = new String(

                    body, StandardCharsets.UTF_8

                ).strip();

                if (question.isBlank()) {

                    send(exchange, 400, "text/plain",
                        "Please enter a question.");

                    return;
                }

                // Process each website question independently.
                String answer = AI.askFresh(question);

                send(exchange, 200, "text/plain", answer);

            } catch (Exception e) {

                System.err.println(
                    "Request failed: "
                    + e.getClass().getSimpleName()
                );

                send(exchange, 500, "text/plain",
                    "Unable to process your question.");

            } finally {

                exchange.close();
            }
        });

        // Start the web server.
        server.start();

        System.out.println("SenatorAI-CS website is running.");

        if (hosted) {

            System.out.println(
                "Listening on port " + port
            );

            System.out.println(
                "Hosted demo: cloud AI uses configured environment variables."
            );

        } else {

            System.out.println(
                "Open http://localhost:" + port
            );
        }
    }

    // Send an HTTP response.
    private static void send(

            HttpExchange exchange,
            int status,
            String type,
            String response) throws IOException {

        byte[] bytes = response.getBytes(
            StandardCharsets.UTF_8
        );

        exchange.getResponseHeaders().set(

            "Content-Type", type + "; charset=UTF-8"

        );

        exchange.getResponseHeaders().set(

            "Cache-Control", "no-store"

        );

        exchange.getResponseHeaders().set(

            "X-Content-Type-Options", "nosniff"

        );

        exchange.sendResponseHeaders(
            status, bytes.length
        );

        try (OutputStream out = exchange.getResponseBody()) {

            out.write(bytes);
        }
    }
}
