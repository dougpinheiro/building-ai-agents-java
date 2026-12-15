package acme;

import static acme.ScriptedModel.say;
import static acme.ScriptedModel.use;
import static org.junit.jupiter.api.Assertions.*;

import java.net.ConnectException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;

/** The agent with a stand-in for the MCP server's tools. */
class SupportAgentTest {

    final List<ToolContext> contexts = new ArrayList<>();

    /** One tool named like the server's, answering from code. */
    ToolCallbackProvider server(boolean up) {
        ToolCallback tool = new ToolCallback() {
            public ToolDefinition getToolDefinition() {
                return ToolDefinition.builder()
                        .name("getOrderStatus")
                        .description("Order status")
                        .inputSchema("{\"type\":\"object\"}")
                        .build();
            }

            public String call(String input) {
                return call(input, null);
            }

            public String call(String input, ToolContext context) {
                contexts.add(context);
                if (!up) {
                    throw new RuntimeException(
                            new ConnectException());
                }
                return "{\"status\":\"DELAYED\"}";
            }
        };
        return () -> new ToolCallback[] {tool};
    }

    final ScriptedModel model = new ScriptedModel(
            use("getOrderStatus", "{\"orderId\":\"4822\"}"),
            say("It is delayed."));

    @Test
    void passesTheCustomerToTheTool() {
        var agent = new SupportAgent(ChatClient.builder(model),
                server(true));
        assertEquals("It is delayed.",
                agent.reply("ana", "Where is 4822?"));
        assertEquals("ana",
                contexts.get(0).getContext().get("customerId"));
    }

    @Test
    void handsOverWhenTheServerIsDown() {
        var agent = new SupportAgent(ChatClient.builder(model),
                server(false));
        assertEquals(SupportAgent.HANDOFF,
                agent.reply("ana", "Where is 4822?"));
    }
}
