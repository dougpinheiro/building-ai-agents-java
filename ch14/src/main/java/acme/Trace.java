package acme;

import dev.langchain4j.agentic.observability.AgentListener;
import dev.langchain4j.agentic.observability.AgentRequest;
import dev.langchain4j.agentic.observability.AgentResponse;
import java.util.ArrayList;
import java.util.List;

/** Writes down each agent call: who, with what, and the result. */
public class Trace implements AgentListener {

    public final List<String> lines = new ArrayList<>();

    @Override
    public void beforeAgentInvocation(AgentRequest r) {
        var in = new StringBuilder();
        r.inputs().forEach((k, v) -> {
            if (!k.equals("policy")) {
                in.append(" ").append(k).append("=")
                        .append(cut(String.valueOf(v)));
            }
        });
        lines.add("-> " + r.agentName() + in);
    }

    @Override
    public void afterAgentInvocation(AgentResponse r) {
        lines.add("<- " + r.agentName() + ": "
                + cut(String.valueOf(r.output())));
    }

    private static String cut(String s) {
        s = s.replace("\n", " ").strip();
        return s.length() <= 70 ? s : s.substring(0, 67) + "...";
    }

    @Override
    public boolean inheritedBySubagents() {
        return true;
    }
}
