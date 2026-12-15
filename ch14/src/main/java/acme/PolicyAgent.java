package acme;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface PolicyAgent {

    @SystemMessage("""
            You know Acme's support policy:
            {{policy}}
            Quote only the rules that apply to the request.
            If no rule applies, reply NONE.""")
    @UserMessage("Request: {{request}}")
    @Agent(description = "Finds the policy rules for a request",
            outputKey = "policyFacts")
    String rules(@V("request") String request,
            @V("policy") String policy);
}
