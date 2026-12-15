package acme;

import static acme.ScriptedModel.say;
import static acme.ScriptedModel.use;

import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.*;

/** The real MCP client and server, with a scripted chat model. */
@EnableAutoConfiguration
@Import({SupportAgent.class, McpKey.class})
public class McpDemo {

    @Bean @Primary
    ChatModel scripted() {
        return new ScriptedModel(
                use("getOrderStatus", "{\"orderId\":\"4822\"}"),
                say("Order 4822 is delayed by a carrier strike."));
    }

    public static void main(String[] args) {
        var context = SpringApplication.run(McpDemo.class,
                "--logging.level.root=ERROR");
        var tools = context.getBean(ToolCallbackProvider.class);
        System.out.println("Tools found on the MCP server:");
        for (var t : tools.getToolCallbacks()) {
            System.out.println("  " + t.getToolDefinition().name());
        }
        var agent = context.getBean(SupportAgent.class);
        String answer = agent.reply("ana", "Where is order 4822?");

        var model = (ScriptedModel) context.getBean("scripted");
        var sent = model.received.get(1).getInstructions();
        var tool = (ToolResponseMessage) sent.get(sent.size() - 1);
        System.out.println("Result from the server:");
        String data = tool.getResponses().get(0).responseData();
        for (int i = 0; i < data.length(); i += 60) {  // fit the page
            System.out.println("  " + data.substring(i,
                    Math.min(i + 60, data.length())));
        }
        System.out.println("Answer: " + answer);
        context.close();
    }
}
