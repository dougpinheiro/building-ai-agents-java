package acme;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.springframework.ai.chat.client.ChatClient;

import static org.springframework.ai.chat.client.AdvisorParams
        .ENABLE_NATIVE_STRUCTURED_OUTPUT;

/** Parallel sections: three independent checks of one draft. */
public class ReplyReview {

    public record Verdict(boolean ok, String reason) {}

    public record Check(String name, String instruction) {}

    static final List<Check> CHECKS = List.of(
        new Check("facts", "Does the reply agree with the facts? "
                + "ok=false if it states anything the facts do "
                + "not say."),
        new Check("tone", "Is the reply polite and calm? ok=false "
                + "if it blames the customer or sounds rude."),
        new Check("promises", "Does the reply promise money, a "
                + "refund or a date? ok=false if it does."));

    private final ChatClient chat;

    public ReplyReview(ChatClient chat) {
        this.chat = chat;
    }

    Verdict check(Check c, String facts, String reply) {
        return chat.prompt()
                .system("You review replies of Acme Logistics. "
                        + c.instruction())
                .user("Facts: " + facts + "\nReply: " + reply)
                .advisors(ENABLE_NATIVE_STRUCTURED_OUTPUT)
                .call().entity(Verdict.class);
    }

    /** One check after the other. */
    public List<Verdict> sequential(String facts, String reply) {
        return CHECKS.stream()
                .map(c -> check(c, facts, reply)).toList();
    }

    /** All checks at once, one virtual thread each. */
    public List<Verdict> parallel(String facts, String reply)
            throws Exception {
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Verdict>> futures = CHECKS.stream()
                    .map(c -> pool.submit(
                            () -> check(c, facts, reply)))
                    .toList();
            var verdicts = new java.util.ArrayList<Verdict>();
            for (var f : futures) {
                verdicts.add(f.get());
            }
            return verdicts;
        }
    }
}
