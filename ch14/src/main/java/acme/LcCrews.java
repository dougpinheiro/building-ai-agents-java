package acme;

import static dev.langchain4j.agentic.AgenticServices.agentBuilder;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.supervisor.SupervisorAgent;
import dev.langchain4j.agentic.supervisor.SupervisorResponseStrategy;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.tool.ToolArgumentsErrorHandler;
import dev.langchain4j.service.tool.ToolExecutionErrorHandler;

/** The two LangChain4j crews of this chapter. */
final class LcCrews {

    private LcCrews() {
    }

    /** A fixed order: orders, then policy, then the writer. */
    static SupportCrew sequence(ChatModel model, Trace trace) {
        var orders = orderAgent(model);
        var policy = agentBuilder(PolicyAgent.class)
                .chatModel(model).build();
        var writer = agentBuilder(WriterAgent.class)
                .chatModel(model).build();
        return AgenticServices.sequenceBuilder(SupportCrew.class)
                .subAgents(orders, policy, writer)
                .outputKey("reply")
                .listener(trace)
                .build();
    }

    /** The same order, with the lookup done by code. */
    static SupportCrew trimmed(ChatModel model, Trace trace) {
        var policy = agentBuilder(PolicyAgent.class)
                .chatModel(model).build();
        var writer = agentBuilder(WriterAgent.class)
                .chatModel(model).build();
        return AgenticServices.sequenceBuilder(SupportCrew.class)
                .subAgents(new OrderLookup(), policy, writer)
                .outputKey("reply")
                .listener(trace)
                .build();
    }

    /** A supervisor model picks the next agent each turn. */
    static SupervisorAgent supervisor(ChatModel model,
            Trace trace) {
        var orders = orderAgent(model);
        var policy = agentBuilder(PolicyAgent.class)
                .chatModel(model).build();
        var writer = agentBuilder(WriterAgent.class)
                .chatModel(model).build();
        return AgenticServices.supervisorBuilder()
                .chatModel(model)
                .subAgents(orders, policy, writer)
                .supervisorContext("The policy is: " + Policy.TEXT)
                .responseStrategy(SupervisorResponseStrategy.LAST)
                .maxAgentsInvocations(6)
                .listener(trace)
                .build();
    }

    static OrderAgent orderAgent(ChatModel model) {
        return agentBuilder(OrderAgent.class)
                .chatModel(model)
                .tools(new LcOrderTools())
                .toolArgumentsErrorHandler(ToolArgumentsErrorHandler
                        .sendExceptionMessageToLlm())
                .toolExecutionErrorHandler(ToolExecutionErrorHandler
                        .failInvocationUnlessVisibleToLlm())
                .build();
    }
}
