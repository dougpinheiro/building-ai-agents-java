package acme;

import java.util.regex.Pattern;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.model.tool.ToolCallLimitExceededException;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

/** Chapter 16's agent; the prompt and model come from a version. */
@Service
public class SupportAgent {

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

    static final Pattern ORDER_NUMBER =
            Pattern.compile("\\b\\d{4}\\b");

    private final ChatClient chat;

    public SupportAgent(ChatClient.Builder builder) {
        this.chat = builder.build();
    }

    // region:answer
    public String answer(String request, AgentVersion v) {
        boolean order = ORDER_NUMBER.matcher(request).find();
        String system = v.prompt().text().replace("{step}",
                order ? ORDER_STEP : POLICY_STEP);
        var policy = new PolicyTool(v);
        Object tools = order ? new Tools(policy) : policy;
        var result = chat.prompt().system(system).user(request)
                .options(options(v)).tools(tools)
                .call().chatResponse().getResult();
        if (ToolCallLimitExceededException.FINISH_REASON.equals(
                result.getMetadata().getFinishReason())) {
            return HANDOFF;
        }
        return result.getOutput().getText();
    }

    // The version's model and temperature, for this call only
    static OllamaChatOptions.Builder options(AgentVersion v) {
        return OllamaChatOptions.builder().model(v.model())
                .temperature(v.temperature()).numPredict(1000);
    }
    // endregion:answer

    class Tools {

        private final PolicyTool policy;

        Tools(PolicyTool policy) {
            this.policy = policy;
        }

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
            return policy.askPolicyAgent(question);
        }
    }

    class PolicyTool {

        private final AgentVersion version;

        PolicyTool(AgentVersion version) {
            this.version = version;
        }

        @Tool(description = "Ask the policy agent about a rule")
        public String askPolicyAgent(
                @ToolParam(description = "the question")
                String question) {
            return chat.prompt().system(POLICY).user(question)
                    .options(options(version)).call().content();
        }
    }
}
