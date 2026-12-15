package acme;

import static acme.ScriptedModel.say;
import static acme.ScriptedModel.use;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.annotation.Tool;

/** Exercise solution: a tool that lists the customer's orders. */
class Ch06SolutionTest {

    static class MyOrders {
        private final Orders orders;

        MyOrders(Orders orders) {
            this.orders = orders;
        }

        @Tool(description = "Order numbers of the customer "
                + "in this conversation.")
        public List<String> listMyOrders(ToolContext context) {
            Object customer = context.getContext().get("customerId");
            return orders.ofCustomer(String.valueOf(customer))
                    .stream().map(Orders.Order::id).toList();
        }
    }

    String listFor(String customerId) {
        var model = new ScriptedModel(use("listMyOrders", "{}"),
                say("OK"));
        ChatClient.builder(model)
                .defaultTools(new MyOrders(new Orders()))
                .build().prompt().user("Which orders do I have?")
                .toolContext(Map.of("customerId", customerId))
                .call().content();
        var sent = model.received.get(1).getInstructions();
        var tool = (ToolResponseMessage) sent.get(sent.size() - 1);
        return tool.getResponses().get(0).responseData();
    }

    @Test
    void listsOnlyTheCustomersOwnOrders() {
        var schema = ToolCallbacks.from(new MyOrders(new Orders()))[0]
                .getToolDefinition().inputSchema();
        String ana = listFor("ana");
        String nobody = listFor("nobody");
        System.out.println("PASS ana " + ana + ", nobody " + nobody);
        assertEquals("[\"4822\"]", ana);
        assertEquals("[]", nobody);
        assertTrue(schema.contains("\"properties\" : { }"));
    }
}
