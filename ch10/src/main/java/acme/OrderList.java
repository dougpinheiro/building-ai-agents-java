package acme;

import java.util.List;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;

/** First version: only the order numbers. */
public class OrderList {

    private final Orders orders;

    public OrderList(Orders orders) {
        this.orders = orders;
    }

    @Tool(description = "Numbers of all of the customer's "
            + "orders.")
    public List<String> listMyOrders(ToolContext context) {
        Object customer = context.getContext().get("customerId");
        return orders.ofCustomer(String.valueOf(customer))
                .stream().map(Orders.Order::id).toList();
    }
}
