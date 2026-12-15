package acme;

import java.util.ArrayList;
import java.util.List;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

/** A fake model that gives prepared answers, one per call. */
public class ScriptedModel implements ChatModel {

    private final List<String> answers;
    public final List<Prompt> received = new ArrayList<>();

    public ScriptedModel(String... answers) {
        this.answers = List.of(answers);
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        received.add(prompt);
        String text = answers.get(
                Math.min(received.size(), answers.size()) - 1);
        return new ChatResponse(
                List.of(new Generation(new AssistantMessage(text))));
    }
}
