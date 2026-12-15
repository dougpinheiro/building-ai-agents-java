package acme;

import java.time.Duration;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** llama3.2 through Spring AI, with a count of calls. */
final class Llama {

    private Llama() {
    }

    static CountingModel model(double temperature) {
        return model("llama3.2", temperature);
    }

    static CountingModel model(String name, double temperature) {
        var factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofMinutes(2));
        var api = OllamaApi.builder().restClientBuilder(
                RestClient.builder().requestFactory(factory))
                .build();
        return new CountingModel(OllamaChatModel.builder()
                .ollamaApi(api)
                .options(OllamaChatOptions.builder()
                        .model(name)
                        .temperature(temperature)
                        .numPredict(1000)
                        .build())
                .build());
    }
}
