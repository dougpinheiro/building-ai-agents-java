package acme;

import java.util.Map;
import org.springframework.ai.chat.client.AdvisorParams;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.model.tool.ToolCallLimitExceededException;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import reactor.core.publisher.Flux;

/** Appendix E: the calls of the book, compiled and tested. */
public final class Recipes {

    private Recipes() {
    }

    // region:call
    // A call: system and user messages, text back
    static String ask(ChatClient chat, String question) {
        return chat.prompt()
                .system("You are Acme's support assistant.")
                .user(question)
                .call()
                .content();
    }
    // endregion:call

    // region:options
    // Options for this call only: a builder, not built options
    static String askWith(ChatClient chat, String model,
                          String question) {
        return chat.prompt().user(question)
                .options(OllamaChatOptions.builder().model(model)
                        .temperature(0.2).numPredict(500))
                .call().content();
    }
    // endregion:options

    // region:entity
    // Structured output: the schema goes to the model server
    public record Triage(String category, String orderId) {
    }

    static Triage triage(ChatClient chat, String message) {
        return chat.prompt()
                .system("Classify the message: DELIVERY, BILLING "
                        + "or OTHER; orderId as digits or \"\".")
                .user(message)
                .advisors(AdvisorParams.ENABLE_NATIVE_STRUCTURED_OUTPUT)
                .call()
                .entity(Triage.class);
    }
    // endregion:entity

    // region:tools
    // Tools, identity from our code, and the call limit
    static String withTools(ChatClient chat, Object tools,
                            String customerId, String question) {
        var result = chat.prompt().user(question)
                .tools(tools)
                .toolContext(Map.of("customerId", customerId))
                .call().chatResponse().getResult();
        if (ToolCallLimitExceededException.FINISH_REASON.equals(
                result.getMetadata().getFinishReason())) {
            return "A person from our team will reply soon.";
        }
        return result.getOutput().getText();
    }
    // endregion:tools

    // region:memory
    // Memory: one session per customer and conversation
    static ChatClient withMemory(ChatClient.Builder builder,
                                 SessionService sessions) {
        return builder.defaultAdvisors(SessionAdvisors
                        .builder(sessions)
                        .compaction(new TurnCountTrigger(10),
                                WindowCompactionStrategy.builder()
                                        .lastTurns(5).build())
                        .build())
                .build();
    }

    static String turn(ChatClient chat, String sessionId,
                       String text) {
        return chat.prompt().user(text)
                .advisors(SessionAdvisors.session(sessionId))
                .call().content();
    }
    // endregion:memory

    // region:stream
    // Streaming: the text arrives in pieces
    static Flux<String> stream(ChatClient chat, String question) {
        return chat.prompt().user(question).stream().content();
    }
    // endregion:stream
}
