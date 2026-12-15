package acme;

import java.util.ArrayList;
import java.util.List;
import org.springframework.ai.chat.client.ChatClient;

import static org.springframework.ai.chat.client.AdvisorParams
        .ENABLE_NATIVE_STRUCTURED_OUTPUT;

/** One narrow yes/no question per rule; our code writes the list. */
public class ChecklistReviewer implements ReplyWriter.Reviewer {

    public record Checklist(boolean answersTheRequest,
                            boolean onlyGivenFacts,
                            boolean polite) {}

    static final String CHECK = "You check a reply of Acme "
            + "Logistics. Answer true or false. answersTheRequest: "
            + "does the reply say what happens with what the "
            + "customer asked for? onlyGivenFacts: is every "
            + "statement in the reply backed by the facts? polite: "
            + "is the reply polite?";

    private final ChatClient chat;

    public ChecklistReviewer(ChatClient chat) {
        this.chat = chat;
    }

    @Override
    public List<String> problems(String message, String facts,
                                 String reply) {
        Checklist c = chat.prompt().system(CHECK)
                .user("Customer: " + message + "\nFacts: " + facts
                        + "\nReply: " + reply)
                .advisors(ENABLE_NATIVE_STRUCTURED_OUTPUT)
                .call().entity(Checklist.class);
        var problems = new ArrayList<String>();
        if (!c.answersTheRequest()) {
            problems.add("say what happens with the request");
        }
        if (!c.onlyGivenFacts()) {
            problems.add("remove what the facts do not say");
        }
        if (!c.polite()) {
            problems.add("be polite");
        }
        return problems;
    }
}
