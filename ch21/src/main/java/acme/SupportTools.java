package acme;

import java.util.List;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/** The agent's tools. Who the customer is comes from our code. */
// region:tools
class SupportTools {

    private final RefundDesk refunds;
    private final List<String> trace;

    SupportTools(RefundDesk refunds, List<String> trace) {
        this.refunds = refunds;
        this.trace = trace;
    }

    @Tool(description = "Status and dates of one of the customer's"
            + " orders")
    public String getOrder(
            @ToolParam(description = "Order number, digits only")
            String orderId,
            ToolContext context) {
        // The model sometimes sends a placeholder: say what to do
        if (orderId == null || !orderId.strip().matches("\\d+")) {
            trace.add("getOrder " + orderId + ": not a number");
            return "That is not an order number. If the customer "
                    + "asks about the policy, answer from the "
                    + "policy.";
        }
        var order = Orders.of(customer(context), orderId);
        if (order.isEmpty()) {
            trace.add("getOrder " + orderId + ": not found");
            return "No order " + orderId + " for this customer.";
        }
        trace.add("getOrder " + orderId);
        var o = order.get();
        // No name, no address: the agent does not need them
        return "Order %s: %s by %s, expected %s%s. Shipping fee "
                .formatted(o.id(), o.status(), o.carrier(),
                        o.expected(), o.delivered() == null ? ""
                                : ", delivered " + o.delivered())
                + "%.2f EUR.".formatted(o.shippingFee());
    }

    @Tool(description = "Ask for a refund of the shipping fee of a"
            + " late order. A person approves every refund.")
    public String requestShippingRefund(
            @ToolParam(description = "Order number, digits only")
            String orderId,
            ToolContext context) {
        String result = refunds.request(customer(context), orderId);
        trace.add("refund " + orderId + ": " + result);
        return result;
    }

    private static String customer(ToolContext context) {
        return (String) context.getContext().get("customerId");
    }
}
// endregion:tools
