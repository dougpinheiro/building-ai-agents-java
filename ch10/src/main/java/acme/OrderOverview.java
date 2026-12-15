package acme;

import java.util.List;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;

/** Second version: everything a "which orders" question needs. */
public class OrderOverview {

    private final Orders orders;

    public OrderOverview(Orders orders) {
        this.orders = orders;
    }

    @Tool(description = "All of the customer's orders with their "
            + "status. Use it when the customer gives no order "
            + "number.")
    public List<OrderTools.OrderStatus> listMyOrders(
            ToolContext context) {
        Object customer = context.getContext().get("customerId");
        return orders.ofCustomer(String.valueOf(customer)).stream()
                .map(o -> new OrderTools.OrderStatus(o.id(),
                        o.status(), o.promisedFor(), o.lastEvent()))
                .toList();
    }
}
