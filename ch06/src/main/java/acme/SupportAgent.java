package acme;

import java.util.Map;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.model.tool.*;
import org.springframework.stereotype.Service;

/** A support assistant that can look things up and act. */
@Service
public class SupportAgent {

    static final String INSTRUCTIONS =
            "You are the support assistant of Acme Logistics. "
            + "Be polite and brief. Use the tools to look up "
            + "orders; never guess a status or a date.";

    static final String HANDOFF = "Sorry, I could not finish "
            + "that. A person from our team will reply soon.";

    private final ChatClient chat;

    public SupportAgent(ChatClient.Builder builder,
                        OrderTools tools) {
        this.chat = builder.defaultSystem(INSTRUCTIONS)
                .defaultTools(tools)
                .build();
    }

    /** The whole response, tool rounds included. */
    ChatResponse ask(String customerId, String text) {
        return chat.prompt()
                .user(text)
                .toolContext(Map.of("customerId", customerId))
                .call()
                .chatResponse();
    }

    /** Only text that is safe to show the customer. */
    public String reply(String customerId, String text) {
        var result = ask(customerId, text).getResult();
        String reason = result.getMetadata().getFinishReason();
        if (ToolCallLimitExceededException.FINISH_REASON
                .equals(reason)) {
            return HANDOFF;
        }
        return result.getOutput().getText();
    }
}
