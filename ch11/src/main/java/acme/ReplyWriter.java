package acme;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Evaluator and optimizer: draft, review, rewrite. */
public class ReplyWriter {

    /** Says what is wrong with a reply; empty means good. */
    public interface Reviewer {
        List<String> problems(String message, String facts,
                              String reply);
    }

    public record Round(String reply, List<String> problems) {}

    public record Result(String reply, boolean ok,
                         List<Round> rounds) {}

    static final String WRITE = "You write replies for Acme "
            + "Logistics customers. Use only the facts given. "
            + "Plain text, at most 80 words, no greeting and no "
            + "signature.";

    static final Pattern MONEY = Pattern.compile(
            "[€$]\\s?\\d|\\d\\s?(€|eur\\b|euros?\\b)",
            Pattern.CASE_INSENSITIVE);

    static final Pattern ORDER = Pattern.compile("\\b\\d{4}\\b");

    private final org.springframework.ai.chat.client.ChatClient
            writer;
    private final Reviewer reviewer;
    private final int maxRounds;

    public ReplyWriter(
            org.springframework.ai.chat.client.ChatClient writer,
            Reviewer reviewer, int maxRounds) {
        this.writer = writer;
        this.reviewer = reviewer;
        this.maxRounds = maxRounds;
    }

    public Result run(String message, String facts) {
        String reply = null;
        List<String> problems = List.of();
        var rounds = new ArrayList<Round>();
        for (int round = 1; round <= maxRounds; round++) {
            String task = "Customer: " + message
                    + "\nFacts: " + facts;
            if (reply != null) {
                task += "\nYour last reply: " + reply
                        + "\nFix these problems: " + problems;
            }
            reply = writer.prompt().system(WRITE).user(task)
                    .call().content();
            problems = review(message, facts, reply);
            rounds.add(new Round(reply, problems));
            if (problems.isEmpty()) {
                return new Result(reply, true, rounds);
            }
        }
        return new Result(reply, false, rounds);  // a person decides
    }

    /** Code checks first: they are cheap and always right. */
    List<String> review(String message, String facts,
                        String reply) {
        var problems = new ArrayList<String>();
        int words = reply.split("\\s+").length;
        if (words > 80) {
            problems.add(words + " words; the limit is 80");
        }
        if (MONEY.matcher(reply).find()) {
            problems.add("mentions an amount of money");
        }
        Matcher m = ORDER.matcher(message);
        while (m.find()) {
            if (!reply.contains(m.group())) {
                problems.add("no order number " + m.group());
            }
        }
        if (!problems.isEmpty()) {
            return problems;
        }
        return reviewer.problems(message, facts, reply);
    }
}
