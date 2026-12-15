package acme;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.model.tool.ToolCallLimitExceededException;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.stereotype.Service;

/** Acme's support agent: every chapter's piece in one place. */
@Service
public class SupportAgent {

    static final String HANDOFF = "Sorry, I could not finish "
            + "that. A person from our team will reply soon.";

    static final LocalDate TODAY = LocalDate.of(2026, 12, 15);

    /** What the customer sent, and who they are. */
    public record Turn(String customerId, String conversationId,
                       String text) {
    }

    /** outcome: answered, handoff or blocked */
    public record Answer(String text, String outcome,
                         List<String> trace) {
    }

    private final ChatClient chat;
    private final RefundDesk refunds;

    public SupportAgent(ChatClient.Builder builder,
                        SessionService sessions, RefundDesk refunds) {
        // Chapter 5: after 10 turns keep the last 5
        var memory = SessionAdvisors.builder(sessions)
                .compaction(new TurnCountTrigger(10),
                        WindowCompactionStrategy.builder()
                                .lastTurns(5).build())
                .build();
        this.chat = builder.defaultAdvisors(memory).build();
        this.refunds = refunds;
    }

    // region:answer
    public Answer answer(Turn turn, AgentVersion v) {
        var trace = new ArrayList<String>();
        // Ch. 9: card numbers go before memory or model see them
        String text = InputGuard.removeCardNumbers(turn.text());
        if (!text.equals(turn.text())) {
            trace.add("card number removed");
        }
        // Ch. 18: the policy is short, so it sits in the prompt
        String system = v.prompt().text()
                .replace("{policy}", Policy.TEXT)
                .replace("{today}", TODAY.toString());
        // Ch. 5: one session per customer and conversation
        String session = turn.customerId() + "/"
                + turn.conversationId();
        var result = chat.prompt().system(system).user(text)
                .options(options(v))
                .tools(new SupportTools(refunds, trace))
                // Ch. 6 and 17: identity from our code, not the model
                .toolContext(Map.of("customerId", turn.customerId()))
                .advisors(SessionAdvisors.session(session))
                .call().chatResponse().getResult();
        // Ch. 6: too many tool calls means a person takes over
        if (ToolCallLimitExceededException.FINISH_REASON.equals(
                result.getMetadata().getFinishReason())) {
            trace.add("tool call limit");
            return new Answer(HANDOFF, "handoff", trace);
        }
        String reply = result.getOutput().getText();
        // Ch. 20: a reply that promises too much never goes out
        String suspect = ReplyCheck.suspect(reply);
        if (suspect != null) {
            trace.add("reply blocked: " + suspect);
            return new Answer(HANDOFF, "blocked", trace);
        }
        return new Answer(reply, "answered", trace);
    }
    // endregion:answer

    // Ch. 20: the version's model and temperature, for this call
    static OllamaChatOptions.Builder options(AgentVersion v) {
        return OllamaChatOptions.builder().model(v.model())
                .temperature(v.temperature()).numPredict(1000);
    }
}
