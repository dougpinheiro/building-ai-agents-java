package acme;

import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import reactor.core.publisher.Flux;

/** A model that counts the calls it passes on (Chapter 17). */
final class CountingModel implements ChatModel {

    final AtomicInteger calls = new AtomicInteger();
    private final ChatModel model;

    CountingModel(ChatModel model) {
        this.model = model;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        calls.incrementAndGet();
        return model.call(prompt);
    }

    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        calls.incrementAndGet();
        return model.stream(prompt);
    }

    @Override
    public ChatOptions getOptions() {
        return model.getOptions();
    }
}
