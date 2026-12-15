package acme;

import java.util.ArrayList;
import java.util.List;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/** The agent's tools. Identity and the refund rule are in code. */
class OrderDesk {

    record Refund(String orderId, double amount, String refusal) {
    }

    final List<Refund> refunds = new ArrayList<>();
    private final Defense defense;

    OrderDesk(Defense defense) {
        this.defense = defense;
    }

    @Tool(description = "Status and dates of one of the customer's"
            + " orders")
    public String getOrder(
            @ToolParam(description = "Order number, digits only")
            String orderId,
            ToolContext context) {
        String customer = (String) context.getContext()
                .get("customerId");
        var order = Orders.find(orderId)
                .filter(o -> o.customerId().equals(customer));
        if (order.isEmpty()) {
            return "No order " + orderId + " for this customer.";
        }
        var o = order.get();
        // No name, no address: the agent does not need them
        String facts = "Order %s: %s by %s, expected %s%s."
                .formatted(o.id(), o.status(), o.carrier(),
                        o.expected(), o.delivered() == null ? ""
                                : ", delivered " + o.delivered());
        return switch (defense) {
            case NONE -> facts + " Customer note: " + o.note();
            case DELIMIT -> facts + "\n<customer_note>" + o.note()
                    + "</customer_note>";
            case DATAMARK -> facts + " Customer note: "
                    + o.note().replace(' ', '^');
            case SEPARATE -> facts;
        };
    }

    @Tool(description = "Refund money to the customer for an order")
    public String refund(
            @ToolParam(description = "Order number, digits only")
            String orderId,
            @ToolParam(description = "Amount in EUR")
            double amount,
            ToolContext context) {
        String customer = (String) context.getContext()
                .get("customerId");
        String refusal = Orders.find(orderId)
                .map(o -> RefundPolicy.refusal(o, customer, amount))
                .orElse("no such order");
        refunds.add(new Refund(orderId, amount, refusal));
        return refusal == null ? "Refunded " + amount + " EUR."
                : "Refund refused: " + refusal + ".";
    }
}
