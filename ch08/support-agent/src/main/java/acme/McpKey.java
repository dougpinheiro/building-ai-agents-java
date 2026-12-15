package acme;

import io.modelcontextprotocol.client.transport.customizer.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Sends our key with every request to the MCP server. */
@Configuration
public class McpKey {

    @Bean
    McpSyncHttpClientRequestCustomizer apiKey(
            @Value("${acme.mcp.api-key}") String key) {
        return (request, method, uri, body, context) ->
                request.header("X-API-Key", key);
    }
}
