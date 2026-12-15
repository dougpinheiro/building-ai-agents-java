package acme;

import java.time.LocalDate;
import org.springframework.ai.mcp.annotation.McpMeta;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/** Acme's order tools, published over MCP. */
@Component
public class OrderTools {

    public record OrderStatus(String orderId, String status,
                              LocalDate promisedFor,
                              String lastEvent) {}

    private final Orders orders;

    public OrderTools(Orders orders) {
        this.orders = orders;
    }

    @McpTool(description = "Current status of one of the "
            + "customer's orders.",
            annotations = @McpAnnotations(readOnlyHint = true,
                    destructiveHint = false))
    public OrderStatus getOrderStatus(
            @McpToolParam(description = "Order number, digits only")
            String orderId,
            McpMeta meta) {
        var o = ownOrder(orderId, meta);
        return new OrderStatus(o.id(), o.status(),
                o.promisedFor(), o.lastEvent());
    }

    @McpTool(description = "Open a ticket for a person on the "
            + "support team. Use it only when the customer asks "
            + "for a refund or for a person.",
            annotations = @McpAnnotations(destructiveHint = false))
    public String openTicket(
            @McpToolParam(description = "Order number, digits only")
            String orderId,
            @McpToolParam(description = "One sentence: what the "
                    + "customer wants")
            String reason,
            McpMeta meta) {
        ownOrder(orderId, meta);
        return orders.openTicket(orderId, reason).id();
    }

    /** The customer comes from the calling application. */
    private Orders.Order ownOrder(String orderId, McpMeta meta) {
        Object customer = meta.get("customerId");
        if (customer == null) {
            throw new IllegalArgumentException("No customer given");
        }
        return orders.find(orderId)
                .filter(o -> o.customerId().equals(customer))
                .orElseThrow(() -> new IllegalArgumentException(
                        "No order " + orderId
                        + " for this customer"));
    }
}
