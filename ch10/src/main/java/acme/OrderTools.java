package acme;

import java.time.LocalDate;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/** The Java methods the model may ask us to run. */
@Component
public class OrderTools {

    public record OrderStatus(String orderId, String status,
                              LocalDate promisedFor,
                              String lastEvent) {}

    private final Orders orders;
    private final String hint;

    public OrderTools(Orders orders) {
        this(orders, "");
    }

    private OrderTools(Orders orders, String hint) {
        this.orders = orders;
        this.hint = hint;
    }

    /** Errors that tell the model what to do next. */
    public static OrderTools guiding(Orders orders) {
        return new OrderTools(orders, " Call listMyOrders to see "
                + "the customer's orders.");
    }

    @Tool(description = "Current status of one of the "
            + "customer's orders.")
    public OrderStatus getOrderStatus(
            @ToolParam(description = "Order number, digits only")
            String orderId,
            ToolContext context) {
        var o = ownOrder(orderId, context);
        return new OrderStatus(o.id(), o.status(),
                o.promisedFor(), o.lastEvent());
    }

    @Tool(description = "Open a ticket for a person on the "
            + "support team. Use it only when the customer asks "
            + "for a refund or for a person.")
    public String openTicket(
            @ToolParam(description = "Order number, digits only")
            String orderId,
            @ToolParam(description = "One sentence: what the "
                    + "customer wants")
            String reason,
            ToolContext context) {
        ownOrder(orderId, context);
        String id = orders.openTicket(orderId, reason).id();
        return hint.isEmpty() ? id : "Opened ticket " + id
                + ". Give the customer this ticket number.";
    }

    /** The customer comes from our code, never from the model. */
    private Orders.Order ownOrder(String orderId,
                                  ToolContext context) {
        Object customer = context.getContext().get("customerId");
        return orders.find(orderId)
                .filter(o -> o.customerId().equals(customer))
                .orElseThrow(() -> new IllegalArgumentException(
                        "No order " + orderId
                        + " for this customer." + hint));
    }
}
