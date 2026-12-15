package acme;

import static acme.ScriptedModel.say;
import static acme.ScriptedModel.use;
import static org.assertj.core.api.Assertions.assertThat;

import dev.langchain4j.data.message.UserMessage;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

class CrewTest {

    @Test
    void theScopeCarriesFactsFromCodeToTheWriter() {
        var model = new LcScriptedModel(
                "Damaged items: report within 7 days.",
                "Sorry! Send us a photo within 7 days.");
        var crew = LcCrews.trimmed(model, new Trace());

        String reply = crew.answer(
                "Order 4907 arrived broken.", Policy.TEXT);

        assertThat(reply).isEqualTo(
                "Sorry! Send us a photo within 7 days.");
        assertThat(model.received).hasSize(2);
        var toWriter = (UserMessage) model.received.get(1)
                .messages().getLast();
        assertThat(toWriter.singleText()).contains(
                "Order 4907: DELIVERED, UPS, delivered 2026-12-08.");
    }

    @Test
    void theOrderStepNeedsNoModel() {
        var lookup = new OrderLookup();
        assertThat(lookup.lookUp("Where is 9999?"))
                .isEqualTo("No order 9999 exists.");
        assertThat(lookup.lookUp("Hello")).isEqualTo("NONE");
    }

    @Test
    void theLeadSeesOnlyTheSpecialistsAnswer() {
        var model = new ScriptedModel(
                use("askOrderAgent",
                        "{\"question\":\"Status of order 4822?\"}"),
                use("getOrder", "{\"id\":\"4822\"}"),
                say("Order 4822: SHIPPED, DHL, expected 2026-12-14."),
                say("Your order ships with DHL by 14 December."));
        var chat = ChatClient.create(model);

        String reply = SpringCrews.lead(chat,
                new Specialists(chat), "Where is order 4822?");

        assertThat(reply).contains("DHL");
        String specialist = model.received.get(1)
                .getInstructions().toString();
        assertThat(specialist).contains("You look up Acme orders")
                .doesNotContain("Ask the order agent");
        String leadAgain = model.received.get(3)
                .getInstructions().toString();
        assertThat(leadAgain).contains("Order 4822: SHIPPED")
                .doesNotContain("You look up Acme orders");
    }

    @Test
    void theCheckWantsFactsAndNoWrongOnes() {
        var unknown = Tasks.ALL.get(5);
        assertThat(unknown.passes("We found no order 9999."))
                .isTrue();
        assertThat(unknown.passes("Order 9999 is with DHL."))
                .isFalse();
    }
}
