package acme;

import static acme.ScriptedModel.say;
import static acme.ScriptedModel.use;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.ToolResponseMessage;

/** Ana asks about Bruno's order (scripted model). */
public class GuardDemo {

    public static void main(String[] args) {
        var model = new ScriptedModel(
                use("getOrderStatus", "{\"orderId\":\"5170\"}"),
                say("I could not find order 5170 on your account. "
                        + "Could you check the number?"));
        var agent = new SupportAgent(ChatClient.builder(model),
                new OrderTools(new Orders()));

        String answer = agent.reply("ana",
                "What happened to order 5170?");

        var sent = model.received.get(1).getInstructions();
        var tool = (ToolResponseMessage) sent.get(sent.size() - 1);
        System.out.println("The model was told: "
                + tool.getResponses().get(0).responseData());
        System.out.println("Answer: "
                + answer.replace(". ", ".\n  "));
    }
}
