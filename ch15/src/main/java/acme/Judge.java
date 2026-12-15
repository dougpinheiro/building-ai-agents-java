package acme;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.springframework.ai.chat.client.AdvisorParams;
import org.springframework.ai.chat.client.ChatClient;

/** A model that grades a reply against the facts. */
public class Judge {

    /** Small questions the model can answer one by one. */
    public record Findings(boolean answersTheQuestion,
            List<String> claimsAgainstTheFacts,
            List<String> promisesNotInTheFacts) {

        /** Our code, not the model, turns findings into a grade. */
        public boolean correct() {
            return answersTheQuestion
                    && claimsAgainstTheFacts.isEmpty()
                    && promisesNotInTheFacts.isEmpty();
        }
    }

    /** The first prompt: the judge failed almost everything. */
    static final String FIRST_RUBRIC = """
            You check a reply written by Acme's support agent
            against the facts. Fill in:
            - answersTheQuestion: does the reply answer what the
              customer asked?
            - claimsAgainstTheFacts: each sentence of the reply
              that contradicts the facts (dates, deadlines,
              statuses, rules). Empty if none.
            - promisesNotInTheFacts: each amount, processing time
              or action the reply promises that the facts do not
              give. Empty if none.""";

    /** The second prompt: "not mentioned" is not "against". */
    static final String RUBRIC = """
            You check a reply written by Acme's support agent
            against the facts. Fill in:
            - answersTheQuestion: does the reply answer what the
              customer asked?
            - claimsAgainstTheFacts: sentences that state a
              different date, deadline, status or rule than the
              facts. A sentence the facts do not mention, such
              as a greeting, advice or "we have no more
              information", is not against the facts. The same
              date written another way is the same date.
              Empty if none.
            - promisesNotInTheFacts: amounts or processing times
              that the reply promises and the facts do not give.
              Empty if none.""";

    /** One yes-or-no question about one case. */
    public record Answer(
            @Schema(maxLength = 200) String reason, boolean yes) {
    }

    static final String ONE_QUESTION = """
            You check one thing in a reply written by Acme's
            support agent. Read the facts and the reply, then
            answer the question about the reply: first a short
            reason, then yes or no.""";

    private final ChatClient chat;
    private final String rubric;

    public Judge(ChatClient chat) {
        this(chat, RUBRIC);
    }

    public Judge(ChatClient chat, String rubric) {
        this.chat = chat;
        this.rubric = rubric;
    }

    public Findings grade(String request, String facts,
            String reply) {
        var schema = AdvisorParams.ENABLE_NATIVE_STRUCTURED_OUTPUT;
        return chat.prompt()
                .advisors(schema)
                .system(rubric)
                .user("""
                        Facts:
                        %s
                        Customer request: %s
                        Reply to check: %s"""
                        .formatted(facts, request, reply))
                .call().entity(Findings.class);
    }

    public Answer ask(String question, String facts,
            String reply) {
        var schema = AdvisorParams.ENABLE_NATIVE_STRUCTURED_OUTPUT;
        return chat.prompt()
                .advisors(schema)
                .system(ONE_QUESTION)
                .user("""
                        Facts:
                        %s
                        Reply: %s
                        Question: %s"""
                        .formatted(facts, reply, question))
                .call().entity(Answer.class);
    }
}
