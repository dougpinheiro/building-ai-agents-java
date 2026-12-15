# Chapter 8 code: MCP between two applications

Two Maven projects, both on Spring Boot 4.2.0 and Spring AI 2.1.0 (BOM), Java 21:

- order-server: publishes getOrderStatus and openTicket with @McpTool
  (spring-ai-starter-mcp-server-webmvc), Streamable HTTP on http://localhost:8081/mcp.
  ApiKeyFilter rejects requests without the right X-API-Key header (401).
- support-agent: the Chapter 6 support agent, now taking its tools from the
  order server (spring-ai-starter-mcp-client); McpKey adds the X-API-Key header.

Both read the shared key from the environment variable ACME_MCP_KEY:

    export ACME_MCP_KEY=$(openssl rand -hex 24)

Run (start the server first; the agent asks for the tool list at start-up):

    cd order-server  && mvn spring-boot:run          # terminal 1
    cd order-server  && ./wire.sh 4822 ana           # raw MCP over curl
    cd support-agent && mvn -q compile exec:java -Dexec.mainClass=acme.McpDemo
                                                     # real MCP, scripted model
    cd support-agent && mvn spring-boot:run          # real MCP, llama3.2 (Ollama)

Tests (no network, no Ollama):

    cd order-server  && mvn test     # 4 tests: server on a random port, SDK client
    cd support-agent && mvn test     # 3 tests, including the exercise solution
