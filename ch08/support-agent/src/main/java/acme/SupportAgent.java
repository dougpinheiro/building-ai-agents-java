package acme;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;

/** The assistant of Chapter 6, with its tools on an MCP server. */
@Service
public class SupportAgent {

    static final String INSTRUCTIONS =
            "You are the support assistant of Acme Logistics. "
            + "Be polite and brief. Use the tools to look up "
            + "orders; never guess a status or a date.";

    static final String HANDOFF = "Sorry, I could not finish "
            + "that. A person from our team will reply soon.";

    private static final Logger log =
            LoggerFactory.getLogger(SupportAgent.class);

    private final ChatClient chat;

    public SupportAgent(ChatClient.Builder builder,
                        ToolCallbackProvider mcpTools) {
        this.chat = builder.defaultSystem(INSTRUCTIONS)
                .defaultToolCallbacks(mcpTools)
                .build();
    }

    public String reply(String customerId, String text) {
        try {
            return chat.prompt()
                    .user(text)
                    .toolContext(Map.of("customerId", customerId))
                    .call()
                    .content();
        } catch (RuntimeException e) {
            // e.g. the MCP server is down: the call never returns
            log.warn("Could not answer {}", customerId, e);
            return HANDOFF;
        }
    }
}
