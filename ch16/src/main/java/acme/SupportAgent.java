package acme;

import java.util.regex.Pattern;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.model.tool.ToolCallLimitExceededException;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

/** The lead agent of Chapter 14: a tool and a policy agent. */
@Service
public class SupportAgent {

    static final String LEAD = """
            You write short replies to Acme customers.
            %s
            Use only the facts you get. Never promise an action
            that the facts do not show as done.""";

    // Naming the argument made llama3.2 stop sending order_id
    static final String ORDER_STEP = """
            Call getOrder with orderId for the order, ask the
            policy agent about any rule, before you reply.""";

    static final String POLICY_STEP =
            "Ask the policy agent about any rule before you reply.";

    static final String POLICY = """
            You know Acme's support policy:
            %s
            Quote only the rules that apply to the question.
            """.formatted(Policy.TEXT);

    static final String HANDOFF = "Sorry, I could not finish "
            + "that. A person from our team will reply soon.";

    private final ChatClient chat;

    // The builder from Spring Boot is already observed
    public SupportAgent(ChatClient.Builder builder) {
        this.chat = builder.build();
    }

    // The trace showed the model inventing order 12345 again
    // and again: offer getOrder only when there is a number
    static final Pattern ORDER_NUMBER =
            Pattern.compile("\\b\\d{4}\\b");

    public String answer(String request) {
        boolean order = ORDER_NUMBER.matcher(request).find();
        Object tools = order ? new Tools() : new PolicyTool();
        String system = LEAD.formatted(
                order ? ORDER_STEP : POLICY_STEP);
        var result = chat.prompt().system(system).user(request)
                .tools(tools)
                .call().chatResponse().getResult();
        // Chapter 6: the limit message is not for the customer
        if (ToolCallLimitExceededException.FINISH_REASON.equals(
                result.getMetadata().getFinishReason())) {
            return HANDOFF;
        }
        return result.getOutput().getText();
    }

    class Tools {

        @Tool(description = "Status and details of one order")
        public String getOrder(
                @ToolParam(description = "Order number, digits only")
                String orderId) {
            return Orders.describe(orderId);
        }

        @Tool(description = "Ask the policy agent about a rule")
        public String askPolicyAgent(
                @ToolParam(description = "the question")
                String question) {
            return new PolicyTool().askPolicyAgent(question);
        }
    }

    class PolicyTool {

        @Tool(description = "Ask the policy agent about a rule")
        public String askPolicyAgent(
                @ToolParam(description = "the question")
                String question) {
            return chat.prompt().system(POLICY).user(question)
                    .call().content();
        }
    }
}
