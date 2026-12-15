#!/bin/bash
# Talks MCP to the order server by hand: one session, one tool call.
# Usage: ACME_MCP_KEY=... ./wire.sh 4822 ana
URL=http://localhost:8081/mcp
H=(-H "Content-Type: application/json"
   -H "Accept: application/json, text/event-stream"
   -H "X-API-Key: $ACME_MCP_KEY")

# 1. initialize: the server answers with a session id header
SESSION=$(curl -s -D - "${H[@]}" $URL -d '{"jsonrpc":"2.0",
  "id":1,"method":"initialize","params":{"protocolVersion":
  "2025-11-25","capabilities":{},"clientInfo":{"name":"curl",
  "version":"1"}}}' | grep -i '^mcp-session-id' | cut -d' ' -f2)
H+=(-H "Mcp-Session-Id: ${SESSION%$'\r'}")
curl -s "${H[@]}" $URL \
  -d '{"jsonrpc":"2.0","method":"notifications/initialized"}'

# 2. tools/call, with the customer in _meta
curl -s "${H[@]}" $URL -d '{"jsonrpc":"2.0","id":2,
  "method":"tools/call","params":{"name":"getOrderStatus",
  "arguments":{"orderId":"'$1'"},"_meta":{"customerId":"'$2'"}}}' \
  | sed -n 's/^data: //p'
echo
