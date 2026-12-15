package acme;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

/** The order tool, in LangChain4j's annotations. */
public class LcOrderTools {

    @Tool("Status, carrier and date of one order")
    public String getOrder(@P("the 4-digit order id") String id) {
        return Orders.describe(id);
    }
}
