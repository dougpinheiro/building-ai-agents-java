package acme;

import java.util.ArrayList;
import java.util.List;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import reactor.core.publisher.Flux;

/** A fake model: prepared turns, and a record of each prompt. */
public class ScriptedModel implements ChatModel {

    private final List<AssistantMessage> turns;
    public final List<Prompt> received = new ArrayList<>();

    public ScriptedModel(AssistantMessage... turns) {
        this.turns = List.of(turns);
    }

    /** A turn where the model answers in words. */
    public static AssistantMessage say(String text) {
        return new AssistantMessage(text);
    }

    /** A turn where the model asks for a tool instead. */
    public static AssistantMessage use(String tool, String json) {
        var call = new ToolCall("call-" + tool, "function", tool,
                json);
        return AssistantMessage.builder().content("")
                .toolCalls(List.of(call)).build();
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        received.add(prompt);
        int i = Math.min(received.size(), turns.size()) - 1;
        return new ChatResponse(
                List.of(new Generation(turns.get(i))));
    }

    /** Options that can carry tools, as real models have. */
    @Override
    public ChatOptions getOptions() {
        return ToolCallingChatOptions.builder().build();
    }

    /** Streams a text turn word by word, like a real model. */
    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        String text = call(prompt).getResult().getOutput().getText();
        return Flux.fromArray(text.split("(?<= )"))
                .map(w -> new ChatResponse(List.of(
                        new Generation(new AssistantMessage(w)))));
    }
}
