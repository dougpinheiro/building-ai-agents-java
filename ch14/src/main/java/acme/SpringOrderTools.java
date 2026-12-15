package acme;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/** The same order tool, in Spring AI's annotations. */
public class SpringOrderTools {

    @Tool(description = "Status, carrier and date of one order")
    public String getOrder(
            @ToolParam(description = "the 4-digit order id")
            String id) {
        return Orders.describe(id);
    }
}
