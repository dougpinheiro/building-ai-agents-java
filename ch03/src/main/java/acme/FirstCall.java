package acme;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Component;

/** The first real call to a model: one question, one answer. */
@Component
public class FirstCall {

    static final String INSTRUCTIONS =
            "You are the support assistant of Acme Logistics. "
            + "Be polite and answer in at most two sentences. "
            + "You cannot look up orders yet, so say that a "
            + "colleague will check the order.";

    /** The text of the answer and the tokens it used. */
    public record Reply(String text, int inputTokens,
                        int outputTokens) {}

    private final ChatClient chat;

    public FirstCall(ChatClient.Builder builder) {
        this.chat = builder.defaultSystem(INSTRUCTIONS).build();
    }

    public Reply ask(String customerMessage) {
        ChatResponse response = chat.prompt()
                .user(customerMessage)
                .call()
                .chatResponse();
        String text = response.getResult().getOutput().getText();
        Usage usage = response.getMetadata().getUsage();
        return new Reply(text, usage.getPromptTokens(),
                usage.getCompletionTokens());
    }
}
