package acme;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Is the model server up, and does it have our model? */
// region:health
@Component("ollama")
public class OllamaHealth implements HealthIndicator {

    private final AgentProperties props;
    private final HttpClient http;
    private final JsonMapper json = JsonMapper.builder().build();

    public OllamaHealth(AgentProperties props) {
        this.props = props;
        this.http = HttpClient.newBuilder()
                .connectTimeout(props.healthTimeout()).build();
    }

    @Override
    public Health health() {
        var request = HttpRequest.newBuilder(
                URI.create(props.ollamaUrl() + "/api/tags"))
                .timeout(props.healthTimeout()).build();
        try {
            var body = http.send(request,
                    HttpResponse.BodyHandlers.ofString()).body();
            String model = props.model();
            if (hasModel(json.readTree(body), model)) {
                return Health.up().withDetail("model", model)
                        .build();
            }
            return Health.down().withDetail("model", model)
                    .withDetail("error", "model not pulled")
                    .build();
        } catch (Exception e) {
            return Health.down().withDetail("error",
                    e.getClass().getSimpleName()).build();
        }
    }
    // endregion:health

    // "llama3.2" is listed as "llama3.2:latest"
    static boolean hasModel(JsonNode tags, String model) {
        String wanted = model.contains(":")
                ? model : model + ":latest";
        for (JsonNode m : tags.path("models")) {
            if (wanted.equals(m.path("name").asString())) {
                return true;
            }
        }
        return false;
    }
}
