package acme;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Checks the three things Chapter 3 installs. No libraries. */
public class EnvCheck {

    static int problems = 0;

    static void report(boolean ok, String what, String detail) {
        System.out.printf("[%s] %-14s %s%n",
                ok ? " OK " : "FAIL", what, detail);
        if (!ok) {
            problems++;
        }
    }

    static void checkJava() {
        Runtime.Version v = Runtime.version();
        report(v.feature() >= 21, "Java", "version " + v.feature()
                + "." + v.interim() + "." + v.update()
                + " (need 21 or later)");
    }

    static void checkOllama() {
        String base = System.getenv()
                .getOrDefault("OLLAMA_BASE_URL",
                        "http://localhost:11434");
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2)).build();
        HttpRequest request = HttpRequest
                .newBuilder(URI.create(base + "/api/tags"))
                .timeout(Duration.ofSeconds(5)).build();
        try {
            HttpResponse<String> response = http.send(request,
                    HttpResponse.BodyHandlers.ofString());
            report(response.statusCode() == 200, "Ollama",
                    base + " answered " + response.statusCode());
        } catch (Exception e) {
            report(false, "Ollama", base + " is not answering");
        }
    }

    static void checkKey(String name) {
        String value = System.getenv(name);
        boolean set = value != null && !value.isBlank();
        // Never print the key itself, not even in a check.
        System.out.printf("[%s] %-14s %s%n", set ? " OK " : "INFO",
                name, set ? "set (" + value.length()
                        + " characters)" : "not set (optional)");
    }

    public static void main(String[] args) {
        checkJava();
        checkOllama();
        checkKey("OPENAI_API_KEY");
        System.out.println(problems == 0 ? "Ready for Chapter 4."
                : problems + " problem(s) to fix, see Section 3.8.");
    }
}
