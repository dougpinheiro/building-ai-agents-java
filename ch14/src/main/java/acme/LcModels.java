package acme;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.chat.listener.ChatModelRequestContext;
import dev.langchain4j.model.ollama.OllamaChatModel;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** llama3.2 through LangChain4j, with a count of calls. */
final class LcModels {

    static final AtomicInteger CALLS = new AtomicInteger();

    private LcModels() {
    }

    static ChatModel llama(double temperature) {
        ChatModelListener counter = new ChatModelListener() {
            @Override
            public void onRequest(ChatModelRequestContext c) {
                CALLS.incrementAndGet();
            }
        };
        return OllamaChatModel.builder()
                .baseUrl("http://localhost:11434")
                .modelName("llama3.2")
                .temperature(temperature)
                .numPredict(1000)
                .timeout(Duration.ofMinutes(2))
                .listeners(List.of(counter))
                .build();
    }
}
