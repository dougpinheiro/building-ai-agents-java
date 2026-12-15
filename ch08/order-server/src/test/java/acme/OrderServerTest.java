package acme;

import static org.junit.jupiter.api.Assertions.*;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.*;
import io.modelcontextprotocol.spec.McpSchema.*;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/** A real MCP client against the real server, over HTTP. */
@SpringBootTest(webEnvironment =
        SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "acme.mcp.api-key=test-key")
class OrderServerTest {

    @LocalServerPort
    int port;

    McpSyncClient client(String key) {
        var transport = HttpClientStreamableHttpTransport
                .builder("http://localhost:" + port)
                .httpRequestCustomizer((request, m, u, b, c) ->
                        request.header("X-API-Key", key))
                .build();
        var client = McpClient.sync(transport).build();
        client.initialize();
        return client;
    }

    CallToolResult status(McpSyncClient client, String order,
                          String customer) {
        return client.callTool(CallToolRequest
                .builder("getOrderStatus")
                .arguments(Map.of("orderId", order))
                .meta(Map.of("customerId", customer))
                .build());
    }

    String text(CallToolResult result) {
        return ((TextContent) result.content().get(0)).text();
    }

    @Test
    void publishesBothTools() {
        try (var client = client("test-key")) {
            var names = client.listTools().tools().stream()
                    .map(Tool::name).sorted().toList();
            assertEquals(List.of("getOrderStatus",
                    "openTicket"), names);
        }
    }

    @Test
    void givesAnaHerOwnOrder() {
        try (var client = client("test-key")) {
            var result = status(client, "4822", "ana");
            assertFalse(result.isError());
            assertTrue(text(result).contains("DELAYED"));
        }
    }

    @Test
    void hidesBrunosOrderFromAna() {
        try (var client = client("test-key")) {
            var result = status(client, "5170", "ana");
            assertTrue(result.isError());
            assertTrue(text(result)
                    .contains("No order 5170 for this customer"));
        }
    }

    @Test
    void refusesAClientWithoutTheKey() {
        assertThrows(RuntimeException.class,
                () -> client("wrong-key"));
    }
}
