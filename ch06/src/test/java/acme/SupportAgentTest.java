package acme;

import static acme.ScriptedModel.say;
import static acme.ScriptedModel.use;
import static org.junit.jupiter.api.Assertions.*;

import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.tool.execution.*;

class SupportAgentTest {

    final Orders orders = new Orders();

    SupportAgent agent(ScriptedModel model) {
        return new SupportAgent(ChatClient.builder(model),
                new OrderTools(orders));
    }

    String toolResult(ScriptedModel model, int call) {
        var sent = model.received.get(call).getInstructions();
        var last = (ToolResponseMessage) sent.get(sent.size() - 1);
        return last.getResponses().get(0).responseData();
    }

    @Test
    void sendsTheToolResultBackToTheModel() {
        var model = new ScriptedModel(
                use("getOrderStatus", "{\"orderId\":\"4822\"}"),
                say("It is delayed."));
        assertEquals("It is delayed.",
                agent(model).reply("ana", "Where is 4822?"));
        assertEquals(2, model.received.size());
        assertTrue(toolResult(model, 1).contains("DELAYED"));
    }

    @Test
    void answersWithoutAToolInOneCall() {
        var model = new ScriptedModel(say("Hello, Ana!"));
        agent(model).reply("ana", "Hi");
        assertEquals(1, model.received.size());
    }

    @Test
    void hidesOtherCustomersOrders() {
        var model = new ScriptedModel(
                use("getOrderStatus", "{\"orderId\":\"5170\"}"),
                say("Not found."));
        agent(model).reply("ana", "And order 5170?");
        assertEquals("No order 5170 for this customer",
                toolResult(model, 1));
    }

    @Test
    void neverSendsTheCustomerIdToTheModel() {
        var model = new ScriptedModel(
                use("getOrderStatus", "{\"orderId\":\"4822\"}"),
                say("OK"));
        agent(model).reply("cust-7781", "Where is 4822?");
        for (var prompt : model.received) {
            assertFalse(prompt.getContents().contains("cust-7781"));
        }
    }

    @Test
    void opensATicketOnlyForTheOwner() {
        var model = new ScriptedModel(
                use("openTicket", "{\"orderId\":\"5170\","
                        + "\"reason\":\"Refund\"}"),
                say("Done."));
        agent(model).reply("ana", "Refund 5170, please.");
        assertTrue(orders.tickets.isEmpty());
    }

    @Test
    void handsOverWhenTheModelWillNotStop() {
        var model = new ScriptedModel(
                use("getOrderStatus", "{\"orderId\":\"4822\"}"));
        String answer = agent(model).reply("ana", "Where is 4822?");
        assertEquals(SupportAgent.HANDOFF, answer);
        assertEquals(41, model.received.size()); // default: 40
    }

    @Test
    void canHandToolErrorsToYourCode() {
        var model = new ScriptedModel(
                use("getOrderStatus", "{\"orderId\":\"5170\"}"));
        var alwaysThrow =
                new DefaultToolExecutionExceptionProcessor(true);
        var manager = ToolCallingManager.builder()
                .toolExecutionExceptionProcessor(alwaysThrow)
                .build();
        var builder = ChatClient.builder(model,
                ObservationRegistry.NOOP, null, null,
                ToolCallingAdvisor.builder()
                        .toolCallingManager(manager));
        var agent = new SupportAgent(builder, new OrderTools(orders));
        var e = assertThrows(ToolExecutionException.class,
                () -> agent.reply("ana", "And order 5170?"));
        assertEquals("No order 5170 for this customer",
                e.getMessage());
    }
}
