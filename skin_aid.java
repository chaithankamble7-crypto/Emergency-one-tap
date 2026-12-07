import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

public class skin_aid {
    public static void main(String[] args) throws Exception {
        String key = System.getenv("GEMINI_API_KEY");
        if (key == null || key.isBlank()) {
            System.out.println("Set GEMINI_API_KEY first.");
            return;
        }

        HttpClient client = HttpClient.newHttpClient();
        HttpServer server = HttpServer.create(new InetSocketAddress(5000), 0);

        // Shows the web page
        server.createContext("/", ex -> {
            try {
                byte[] page = Files.readAllBytes(Path.of("index.html"));
                ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
                ex.sendResponseHeaders(200, page.length);
                try (OutputStream o = ex.getResponseBody()) { o.write(page); }
            } catch (Exception e) {
                send(ex, 500, "{\"error\":{\"message\":\"index.html not found in this folder\"}}");
            }
        });

        // Gets the photo request from the page, adds your secret key, sends it to Gemini
        server.createContext("/analyze", ex -> {
            try {
                byte[] body = ex.getRequestBody().readAllBytes();
                HttpRequest req = HttpRequest.newBuilder(URI.create(
                        "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"))
                        .header("content-type", "application/json")
                        .header("x-goog-api-key", key)
                        .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                        .build();
                HttpResponse<byte[]> res = client.send(req, HttpResponse.BodyHandlers.ofByteArray());
                ex.getResponseHeaders().set("Content-Type", "application/json");
                ex.sendResponseHeaders(res.statusCode(), res.body().length);
                try (OutputStream o = ex.getResponseBody()) { o.write(res.body()); }
            } catch (Exception e) {
                send(ex, 500, "{\"error\":{\"message\":\"Server error. Check your internet and API key.\"}}");
            }
        });

        server.start();
        System.out.println("Running at http://localhost:5000");
    }

    static void send(com.sun.net.httpserver.HttpExchange ex, int code, String json) {
        try {
            byte[] b = json.getBytes();
            ex.getResponseHeaders().set("Content-Type", "application/json");
            ex.sendResponseHeaders(code, b.length);
            try (OutputStream o = ex.getResponseBody()) { o.write(b); }
        } catch (Exception ignored) { }
    }
}