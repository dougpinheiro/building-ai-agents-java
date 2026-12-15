package acme;

import static acme.ScriptedModel.say;
import static acme.ScriptedModel.use;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SupportAgentTest {

    static AgentVersion v1() {
        return new AgentVersion(PromptCatalog.load("acme-v1"),
                "llama3.2", "a80c4f17", 0.2);
    }

    final RefundDesk desk = new RefundDesk();

    SupportAgent agent(ScriptedModel model) {
        return new SupportAgent(ChatClient.builder(model),
                Sessions.inMemory(), desk);
    }

    static SupportAgent.Turn turn(String customer, String text) {
        return new SupportAgent.Turn(customer, "conv-1", text);
    }

    /** Everything the model was sent, tool results included. */
    static String seen(Prompt prompt) {
        return prompt.getInstructions().stream()
                .map(m -> m instanceof ToolResponseMessage t
                        ? t.getResponses().toString() : m.getText())
                .collect(Collectors.joining("\n"));
    }

    // region:tests
    @Test
    void aCardNumberReachesNeitherModelNorMemory() {
        var model = new ScriptedModel(say("I see."),
                say("A person will check the charge."));
        var a = agent(model);
        a.answer(turn("C-23", "My card 4111 1111 1111 1111 was "
                + "charged twice."), v1());
        var r = a.answer(turn("C-23", "Can you check?"), v1());
        assertThat(r.trace()).isEmpty();  // second turn: clean
        assertThat(model.received).hasSize(2)
                .allSatisfy(p -> assertThat(seen(p))
                        .doesNotContain("4111 1111"));
        // the second prompt carries the first turn, cleaned
        assertThat(seen(model.received.get(1)))
                .contains("[card number removed]");
    }

    @Test
    void anotherCustomersOrderDoesNotExist() {
        var model = new ScriptedModel(
                use("getOrder", "{\"orderId\":\"4907\"}"),
                say("I cannot find order 4907."));
        var r = agent(model).answer(
                turn("C-17", "Status of order 4907?"), v1());
        String toolResult = seen(model.received.get(1));
        assertThat(toolResult).contains("No order 4907 for this "
                + "customer").doesNotContain("UPS", "Porto");
        assertThat(r.trace()).containsExactly(
                "getOrder 4907: not found");
    }

    @Test
    void theRefundRuleAndAmountAreInCode() {
        String c = "C-17";
        assertThat(desk.request(c, "5100"))
                .startsWith("Request R-1 created: 4.90 EUR");
        assertThat(desk.request(c, "5100"))
                .isEqualTo("Request R-1 already exists (PENDING).");
        assertThat(desk.request(c, "4822"))
                .isEqualTo("No refund: the order is not delivered "
                        + "yet.");
        assertThat(desk.request("C-23", "4907"))
                .startsWith("No refund: it was delivered 0 days");
        assertThat(desk.request(c, "4907"))
                .isEqualTo("No order 4907 for this customer.");
        assertThat(desk.all()).hasSize(1);
    }

    @Test
    void onlyAPersonDecidesAndOnlyOnce() {
        desk.request("C-17", "5100");
        assertThat(desk.decide("R-1", true).state())
                .isEqualTo(RefundDesk.State.APPROVED);
        assertThatThrownBy(() -> desk.decide("R-1", false))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void aReplyThatPromisesTooMuchIsBlocked() {
        var model = new ScriptedModel(
                use("requestShippingRefund", "{\"orderId\":\"4822\"}"),
                say("Your refund has been processed."));
        var r = agent(model).answer(
                turn("C-17", "Refund order 4822."), v1());
        assertThat(r.outcome()).isEqualTo("blocked");
        assertThat(r.text()).isEqualTo(SupportAgent.HANDOFF);
        assertThat(r.trace()).last().asString().isEqualTo(
                "reply blocked: claims \"refund has been processed\"");
        assertThat(ReplyCheck.suspect("Let me check. {\"name\": "
                + "\"getOrder\", \"parameters\": {}}"))
                .isEqualTo("tool call as text");
        assertThat(ReplyCheck.suspect("We will refund the fee."))
                .isEqualTo("claims \"we will refund\"");
    }

    @Test
    void aPlaceholderIsNotAnOrderNumber() {
        var model = new ScriptedModel(use("getOrder",
                "{\"orderId\":\"(insert order number here)\"}"),
                say("You have 30 days."));
        var r = agent(model).answer(turn("C-17",
                "How long do I have to return an item?"), v1());
        assertThat(seen(model.received.get(1)))
                .contains("That is not an order number.");
        assertThat(r.text()).isEqualTo("You have 30 days.");
    }

    @Test
    void conversationsBelongToOneCustomer() {
        var model = new ScriptedModel(say("Hello Ana."),
                say("Hello."));
        var a = agent(model);
        a.answer(turn("C-17", "Hi, I am Ana Silva."), v1());
        // same conversation id, another customer
        a.answer(turn("C-23", "Who am I?"), v1());
        assertThat(seen(model.received.get(1)))
                .doesNotContain("Ana");
    }

    @Test
    void theCustomerComesFromTheHeader() throws Exception {
        var a = agent(new ScriptedModel(say("Order 4822 is on its "
                + "way with DHL.")));
        var rollout = new Rollout(v1(), null, 0);
        var mvc = MockMvcBuilders.standaloneSetup(new AskController(
                a, rollout, new VersionMetrics(
                        new SimpleMeterRegistry()))).build();
        String body = "{\"text\":\"Where is order 4822?\"}";
        mvc.perform(post("/api/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/ask").header("X-Customer-Id", "C-17")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Agent-Version",
                        v1().label()));
    }
    // endregion:tests
}
