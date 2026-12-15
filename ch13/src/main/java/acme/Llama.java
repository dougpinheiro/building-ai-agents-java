package acme;

import java.time.Duration;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** The local model of Chapter 3, for the demos of this chapter. */
final class Llama {

    private Llama() {
    }

    static ChatClient chat(double temperature) {
        return chat("llama3.2", temperature);
    }

    static ChatClient chat(String name, double temperature) {
        // A long plan on a CPU can take more than the default
        // ten seconds, so we wait up to two minutes
        var factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofMinutes(2));
        var api = OllamaApi.builder().restClientBuilder(
                RestClient.builder().requestFactory(factory))
                .build();
        var model = OllamaChatModel.builder()
                .ollamaApi(api)
                .options(OllamaChatOptions.builder()
                        .model(name)
                        .temperature(temperature)
                        .numPredict(1000)  // a cap on every answer
                        .build())
                .build();
        return ChatClient.create(model);
    }
}
