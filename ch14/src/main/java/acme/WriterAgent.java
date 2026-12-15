package acme;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface WriterAgent {

    @SystemMessage("""
            You write short replies to Acme customers.
            Use only the facts you are given. Never promise
            an action that the facts do not show as done.""")
    @UserMessage("""
            Customer request: {{request}}
            Order facts: {{orderFacts}}
            Policy facts: {{policyFacts}}
            Write the reply in at most four sentences.""")
    @Agent(description = "Writes the reply to the customer",
            outputKey = "reply")
    String write(@V("request") String request,
            @V("orderFacts") String orderFacts,
            @V("policyFacts") String policyFacts);
}
