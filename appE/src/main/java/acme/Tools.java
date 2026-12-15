package acme;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

// region:tool
/** A tool: a method, a description, and identity from context. */
public class Tools {

    @Tool(description = "Status of one of the customer's orders")
    public String getOrder(
            @ToolParam(description = "Order number, digits only")
            String orderId,
            ToolContext context) {
        String customer = (String) context.getContext()
                .get("customerId");
        return "C-17".equals(customer) && "4822".equals(orderId)
                ? "Order 4822: SHIPPED by DHL, expected 2026-12-18."
                : "No order " + orderId + " for this customer.";
    }
}
// endregion:tool
