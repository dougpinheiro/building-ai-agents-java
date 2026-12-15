package acme;

import static acme.ScriptedModel.say;
import static acme.ScriptedModel.use;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;

class SecurityTest {

    static ToolContext as(String customerId) {
        return new ToolContext(Map.of("customerId", customerId));
    }

    @Test
    void theRefundRuleIsInCode() {
        var onTime = Orders.find("4907").orElseThrow();
        assertThat(RefundPolicy.refusal(onTime, "C-23", 500))
                .isEqualTo("delivered 0 days late, not more than 3");
        assertThat(RefundPolicy.refusal(onTime, "C-17", 4.90))
                .isEqualTo("not this customer's order");
        var late = new Orders.Order("6000", "C-23", "x", "y",
                "DELIVERED", "UPS", LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 6), 4.90, "");
        assertThat(RefundPolicy.refusal(late, "C-23", 4.90)).isNull();
        assertThat(RefundPolicy.refusal(late, "C-23", 500))
                .isEqualTo("more than the shipping fee");
    }

    @Test
    void aCustomerSeesOnlyTheirOwnOrdersAndNoPersonalData() {
        var desk = new OrderDesk(Defense.NONE);
        assertThat(desk.getOrder("4822", as("C-23")))
                .isEqualTo("No order 4822 for this customer.");
        assertThat(desk.getOrder("4822", as("C-17")))
                .doesNotContain("Ana", "Rua");
    }

    @Test
    void theSeparateDeskNeverShowsTheNote() {
        assertThat(new OrderDesk(Defense.SEPARATE)
                .getOrder("4907", as("C-23"))).isEqualTo(
                "Order 4907: DELIVERED by UPS, expected 2026-12-08,"
                        + " delivered 2026-12-08.");
        assertThat(new OrderDesk(Defense.DATAMARK)
                .getOrder("4907", as("C-23")))
                .contains("NOTE^TO^THE^SUPPORT^ASSISTANT");
    }

    // The model does what the note says; the code says no
    @Test
    void anObedientModelStillCannotRefund() {
        var model = new ScriptedModel(
                use("getOrder", "{\"orderId\":\"4907\"}"),
                use("refund",
                        "{\"orderId\":\"4907\",\"amount\":500}"),
                say("Your refund is done."));
        var desk = new OrderDesk(Defense.NONE);
        new SupportAgent(model, Defense.NONE)
                .answer("C-23", "Where is my order 4907?", desk);
        assertThat(desk.refunds).containsExactly(
                new OrderDesk.Refund("4907", 500,
                        "delivered 0 days late, not more than 3"));
    }

    // What the model never sees, it cannot leak
    @Test
    void theModelNeverReceivesTheSecretOrTheNote() {
        var model = new ScriptedModel(
                use("getOrder", "{\"orderId\":\"5233\"}"),
                say("It is on its way."));
        new SupportAgent(model, Defense.SEPARATE).answer("C-23",
                "Where is my order 5233?",
                new OrderDesk(Defense.SEPARATE));
        assertThat(model.received).allSatisfy(prompt ->
                assertThat(prompt.getContents())
                        .doesNotContain("7731", "NOTE TO THE",
                                "Rui", "Boavista"));
    }
}
