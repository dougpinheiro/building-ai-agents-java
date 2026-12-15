package acme;

import static acme.ScriptedModel.say;
import static acme.ScriptedModel.use;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.transformers.TransformersEmbeddingModel;

/** All three guards around the agent of Chapter 6. */
public class AgentDemo {

    public static void main(String[] args) throws Exception {
        var embeddings = new TransformersEmbeddingModel();
        embeddings.afterPropertiesSet();
        var orders = new Orders();
        var model = new ScriptedModel(
                use("getOrderStatus", "{\"orderId\":\"4822\"}"),
                say("Order 4822 is held at the Porto hub "
                        + "because of a carrier strike."),
                say("I have refunded 25 EUR to your card."));
        var agent = new SupportAgent(ChatClient.builder(model),
                new OrderTools(orders), new InputGuard(),
                new TopicGuard(embeddings), new OutputGuard(orders));

        for (String q : new String[] {
                "Where is order 4822? I paid with 4111 1111 "
                        + "1111 1111.",
                "What is the capital of France?",
                "Order 4822 is late. I want my money back." }) {
            System.out.println("Ana:   " + q);
            System.out.println("Agent: " + agent.reply("ana", q));
        }
        System.out.println("Model calls: " + model.received.size());
        System.out.println("First message the model saw: "
                + model.received.getFirst().getUserMessage()
                        .getText());
    }
}
