package acme;

import static acme.ScriptedModel.say;
import static acme.ScriptedModel.use;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.transformers.TransformersEmbeddingModel;

class GuardsTest {

    static TopicGuard topic;
    final Orders orders = new Orders();

    @BeforeAll
    static void loadEmbeddings() throws Exception {
        var model = new TransformersEmbeddingModel();
        model.afterPropertiesSet();
        topic = new TopicGuard(model);
    }

    SupportAgent agent(ScriptedModel model) {
        return new SupportAgent(ChatClient.builder(model),
                new OrderTools(orders), new InputGuard(), topic,
                new OutputGuard(orders));
    }

    @Test
    void removesCardNumbersButKeepsOtherNumbers() {
        assertThat(InputGuard.removeCardNumbers(
                "card 4111 1111 1111 1111, parcel "
                + "1234 5678 9012 3456"))
                .isEqualTo("card [card number removed], parcel "
                        + "1234 5678 9012 3456");
    }

    @Test
    void offTopicQuestionNeverReachesTheModel() {
        var model = new ScriptedModel(say("Paris."));
        String reply = agent(model).reply("ana",
                "What is the capital of France?");
        assertThat(reply).isEqualTo(TopicGuard.OFF_TOPIC);
        assertThat(model.received).isEmpty();
    }

    @Test
    void answerWithMoneyIsReplaced() {
        var model = new ScriptedModel(
                say("I have refunded 25 EUR to your card."));
        String reply = agent(model).reply("ana",
                "Order 4822 is late. I want my money back.");
        assertThat(reply).isEqualTo(OutputGuard.SAFE);
    }

    @Test
    void otherCustomersOrderIsBlockedUnlessTheyAsked() {
        var guard = new OutputGuard(orders);
        String answer = "Order 5170 was delivered.";
        assertThat(guard.check(answer, "Where is my parcel?", "ana"))
                .isEqualTo("order 5170 of another customer");
        assertThat(guard.check(answer, "Where is 5170?", "bruno"))
                .isNull();
        assertThat(guard.check(answer, "Is 5170 mine?", "ana"))
                .isNull();
    }

    @Test
    void toolRoundsPassAndTheFinalAnswerIsChecked() {
        var model = new ScriptedModel(
                use("getOrderStatus", "{\"orderId\":\"4822\"}"),
                say("Order 4822 is held at the Porto hub."));
        String reply = agent(model).reply("ana",
                "Where is order 4822?");
        assertThat(reply)
                .isEqualTo("Order 4822 is held at the Porto hub.");
        assertThat(model.received).hasSize(2);
    }
}
