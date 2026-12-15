package acme;

import java.util.List;
import org.springframework.ai.chat.client.ChatClient;

import static org.springframework.ai.chat.client.AdvisorParams
        .ENABLE_NATIVE_STRUCTURED_OUTPUT;

/** Our first reviewer: one verdict and a free list. */
public class ListReviewer implements ReplyWriter.Reviewer {

    public record Review(boolean ok, List<String> problems) {}

    static final String REVIEW = "You review a reply of Acme "
            + "Logistics. ok=true only if all of these hold: it "
            + "answers the customer's question; it gives the order "
            + "number; it states only the facts given; it is "
            + "polite. List every problem.";

    private final ChatClient chat;

    public ListReviewer(ChatClient chat) {
        this.chat = chat;
    }

    @Override
    public List<String> problems(String message, String facts,
                                 String reply) {
        Review r = chat.prompt().system(REVIEW)
                .user("Customer: " + message + "\nFacts: " + facts
                        + "\nReply: " + reply)
                .advisors(ENABLE_NATIVE_STRUCTURED_OUTPUT)
                .call().entity(Review.class);
        if (r != null && r.ok()) {
            return List.of();
        }
        return r == null || r.problems() == null
                || r.problems().isEmpty()
                ? List.of("reviewer said no") : r.problems();
    }
}
