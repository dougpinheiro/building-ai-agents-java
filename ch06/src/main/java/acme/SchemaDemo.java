package acme;

import org.springframework.ai.support.ToolCallbacks;

/** Prints what the model is told about one tool. */
public class SchemaDemo {

    public static void main(String[] args) {
        var tools = ToolCallbacks.from(new OrderTools(new Orders()));
        for (var tool : tools) {
            var d = tool.getToolDefinition();
            if (!d.name().equals("getOrderStatus")) continue;
            System.out.println("name: " + d.name());
            System.out.println("description: " + d.description());
            System.out.println("input schema: " + d.inputSchema());
        }
    }
}
