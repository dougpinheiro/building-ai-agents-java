package acme;

import java.time.Duration;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** A ChatClient on the local Ollama, for the offline runs. */
final class Llama {

    static final String URL = "http://localhost:11434";

    private Llama() {
    }

    static ChatClient.Builder client() {
        return ChatClient.builder(model());
    }

    static OllamaChatModel model() {
        var factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofMinutes(2));
        var api = OllamaApi.builder().restClientBuilder(
                RestClient.builder().requestFactory(factory))
                .build();
        return OllamaChatModel.builder().ollamaApi(api).build();
    }

    /** "acme-v1:llama3.1:8b" is prompt acme-v1, model 8B */
    static AgentVersion version(String spec) {
        int i = spec.indexOf(':');
        String prompt = spec.substring(0, i);
        String model = spec.substring(i + 1);
        return new AgentVersion(PromptCatalog.load(prompt), model,
                ModelDigests.of(URL, model), 0.2);
    }
}
