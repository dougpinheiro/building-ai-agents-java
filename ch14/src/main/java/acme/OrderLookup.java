package acme;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.V;
import java.util.regex.Pattern;

/** The order step as plain code: an agent with no model. */
public class OrderLookup {

    private static final Pattern ID = Pattern.compile("\\b\\d{4}\\b");

    @Agent(description = "Finds the status of an order by id",
            outputKey = "orderFacts")
    public String lookUp(@V("request") String request) {
        var m = ID.matcher(request);
        return m.find() ? Orders.describe(m.group()) : "NONE";
    }
}
