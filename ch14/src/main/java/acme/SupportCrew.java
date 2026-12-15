package acme;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.V;

/** The whole crew, seen from outside as one agent. */
public interface SupportCrew {

    @Agent
    String answer(@V("request") String request,
            @V("policy") String policy);
}
