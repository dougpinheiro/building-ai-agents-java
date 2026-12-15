package acme;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Which exact model file does Ollama serve under a name? */
final class ModelDigests {

    private ModelDigests() {
    }

    // A tag like llama3.2 can point to new weights after a pull;
    // the digest cannot
    static String of(String ollamaUrl, String model) {
        String wanted = model.contains(":") ? model
                : model + ":latest";
        try {
            var http = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(2)).build();
            var req = HttpRequest.newBuilder(
                    URI.create(ollamaUrl + "/api/tags"))
                    .timeout(Duration.ofSeconds(2)).build();
            JsonNode tags = JsonMapper.builder().build().readTree(
                    http.send(req, HttpResponse.BodyHandlers
                            .ofString()).body());
            for (JsonNode m : tags.path("models")) {
                if (wanted.equals(m.path("name").asString())) {
                    return m.path("digest").asString()
                            .substring(0, 8);
                }
            }
            return "missing";
        } catch (Exception e) {
            return "unknown";
        }
    }
}
