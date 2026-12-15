package acme;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

class Ch21SolutionTest {

    @Test
    void theRefundConfirmationIsWrittenByCode() {
        // the model's own words, as in the real run
        var model = new ScriptedModel(
                ScriptedModel.use("requestShippingRefund",
                        "{\"orderId\":\"5100\"}"),
                ScriptedModel.say("A refund of 4.90 EUR has been "
                        + "approved for order 5100."));
        var agent = new SupportAgent(ChatClient.builder(model),
                Sessions.inMemory(), new RefundDesk());
        var answer = RefundReply.confirm(agent.answer(
                SupportAgentTest.turn("C-17", "Order 5100 was a "
                        + "week late. Shipping fee back?"),
                SupportAgentTest.v1()));
        assertThat(answer.text()).isEqualTo("I have asked for a "
                + "refund. Request R-1 created: 4.90 EUR, the "
                + "shipping fee of order 5100. A person approves it "
                + "within one working day.");
        assertThat(answer.text()).doesNotContain("approved for");
    }

    @Test
    void otherAnswersStayAsTheyAre() {
        var a = new SupportAgent.Answer("Order 4822 ships with DHL.",
                "answered", List.of("getOrder 4822"));
        assertThat(RefundReply.confirm(a)).isSameAs(a);
    }
}
