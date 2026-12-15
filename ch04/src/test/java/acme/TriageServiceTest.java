package acme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import acme.Triage.Category;
import acme.Triage.Priority;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

class TriageServiceTest {

    static final String MSG = "Order #4822 never arrived!";
    static final String GOOD = """
            {"category":"DELIVERY","priority":"HIGH",
             "orderId":"4822","summary":"Parcel 4822 missing"}""";

    static TriageService service(ScriptedModel model) {
        return new TriageService(ChatClient.builder(model));
    }

    @Test
    void readsCleanJson() {
        Triage t = service(new ScriptedModel(GOOD)).triage(MSG);
        assertEquals(Category.DELIVERY, t.category());
        assertEquals(Priority.HIGH, t.priority());
        assertEquals("4822", t.orderId());
    }

    @Test
    void readsJsonInsideAMarkdownFence() {
        ScriptedModel model =
                new ScriptedModel("```json\n" + GOOD + "\n```");
        assertEquals("4822", service(model).triage(MSG).orderId());
    }

    @Test
    void sendsRulesAndFormatInstructions() {
        ScriptedModel model = new ScriptedModel(GOOD);
        service(model).triage(MSG);
        String sent = model.received.get(0).getContents();
        assertTrue(sent.contains("triage assistant of Acme"));
        assertTrue(sent.contains("JSON Schema"));
    }

    @Test
    void retriesOnceWhenTheSchemaIsBroken() {
        ScriptedModel model = new ScriptedModel(
                GOOD.replace("HIGH", "URGENT"), GOOD);
        Triage t = service(model).triage(MSG);
        assertEquals(Priority.HIGH, t.priority());
        assertEquals(2, model.received.size());
    }

    @Test
    void fallsBackWhenTheAnswerIsProse() {
        ScriptedModel model = new ScriptedModel(
                "Here is the triage: it is a delivery problem.");
        Triage t = service(model).triage(MSG);
        assertEquals(TriageService.NEEDS_HUMAN, t);
    }

    @Test
    void dropsAnInventedOrderNumber() {
        ScriptedModel model = new ScriptedModel(
                GOOD.replace("4822", "9999"));
        assertEquals("", service(model).triage(MSG).orderId());
    }
}
