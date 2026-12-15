package acme;

import static acme.ScriptedModel.say;
import static acme.ScriptedModel.use;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.*;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

/** One question, traced round by round (scripted model). */
public class ToolLoopDemo {

    public static void main(String[] args) {
        var model = new ScriptedModel(
                use("getOrderStatus", "{\"orderId\":\"4822\"}"),
                say("Order 4822 is delayed. It is held at our "
                        + "Porto hub because of a carrier strike. "
                        + "It was due on 5 December."));
        var agent = new SupportAgent(ChatClient.builder(model),
                new OrderTools(new Orders()));

        String answer = agent.reply("ana",
                "Where is my order 4822?");

        var first = (ToolCallingChatOptions)
                model.received.get(0).getOptions();
        System.out.println("Tools offered to the model:");
        for (var tool : first.getToolCallbacks()) {
            var definition = tool.getToolDefinition();
            System.out.println("  " + definition.name());
        }
        for (int r = 0; r < model.received.size(); r++) {
            System.out.println("Round " + (r + 1) + ", sent:");
            var prompt = model.received.get(r);
            for (Message m : prompt.getInstructions()) {
                System.out.println("  " + describe(m));
            }
        }
        System.out.println("Answer: "
                + answer.replace(". ", ".\n  "));
    }

    static String describe(Message m) {
        if (m instanceof AssistantMessage a && a.hasToolCalls()) {
            var c = a.getToolCalls().get(0);
            return "ASSISTANT asks " + c.name() + c.arguments();
        }
        if (m instanceof ToolResponseMessage t) {
            var r = t.getResponses().get(0);
            return "TOOL " + r.name() + " returns\n    "
                    + r.responseData().replace(",\"", ",\n    \"");
        }
        String text = m.getText();
        if (text.length() > 40) text = text.substring(0, 40) + "...";
        return m.getMessageType() + " " + text;
    }
}
