package acme;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface OrderAgent {

    @SystemMessage("""
            You look up Acme orders. If the request has a
            4-digit order id, call getOrder with it, then copy
            the tool's answer word for word as your reply.
            If the request has no order id, reply NONE.""")
    @UserMessage("Request: {{request}}")
    @Agent(description = "Finds the status of an order by id",
            outputKey = "orderFacts")
    String lookUp(@V("request") String request);
}
