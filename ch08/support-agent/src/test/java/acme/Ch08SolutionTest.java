package acme;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.mcp.ToolContextToMcpMetaConverter;

/** Exercise solution: send the server only what it needs. */
class Ch08SolutionTest {

    /** Register it as a @Bean to replace the default converter. */
    static ToolContextToMcpMetaConverter onlyCustomerId() {
        return context -> {
            Object id = context == null ? null
                    : context.getContext().get("customerId");
            return id == null ? Map.of() : Map.of("customerId", id);
        };
    }

    @Test
    void sendsTheCustomerAndNothingElse() {
        var context = new ToolContext(Map.of("customerId", "ana",
                "agentNotes", "VIP, angry, offered 10% off"));
        var meta = onlyCustomerId().convert(context);
        var all = ToolContextToMcpMetaConverter.defaultConverter()
                .convert(context);
        System.out.println("PASS default sends " + all.keySet()
                + ", ours sends " + meta.keySet());
        assertEquals(Map.of("customerId", "ana"), meta);
        assertEquals(Map.of(),
                onlyCustomerId().convert(new ToolContext(Map.of())));
    }
}
