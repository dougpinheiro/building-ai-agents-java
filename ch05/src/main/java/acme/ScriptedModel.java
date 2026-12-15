package acme;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import reactor.core.publisher.Flux;

/** A fake model: prepared answers, and a record of each prompt. */
public class ScriptedModel implements ChatModel {

    private final List<String> answers;
    private final Duration delayPerWord;
    public final List<Prompt> received = new ArrayList<>();

    public ScriptedModel(Duration delayPerWord, String... answers) {
        this.delayPerWord = delayPerWord;
        this.answers = List.of(answers);
    }

    public ScriptedModel(String... answers) {
        this(Duration.ZERO, answers);
    }

    private String next(Prompt prompt) {
        received.add(prompt);
        int i = Math.min(received.size(), answers.size()) - 1;
        return answers.get(i);
    }

    private static ChatResponse response(String text) {
        return new ChatResponse(
                List.of(new Generation(new AssistantMessage(text))));
    }

    /** Waits as long as streaming would, then answers at once. */
    @Override
    public ChatResponse call(Prompt prompt) {
        String text = next(prompt);
        int words = text.split(" ").length;
        try {
            Thread.sleep(delayPerWord.multipliedBy(words));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return response(text);
    }

    /** Streams the answer word by word, like a real model. */
    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        String[] words = next(prompt).split("(?<= )");
        return Flux.fromArray(words)
                .delayElements(delayPerWord)
                .map(ScriptedModel::response);
    }
}
