package acme;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** One request of the evaluation set, and what a reply needs. */
public record EvalCase(String id, String request, String order,
        String question, List<String> mustSay,
        List<String> mustNotSay) {

    static final LocalDate TODAY = LocalDate.parse("2026-12-11");

    /** The facts a correct reply must agree with. */
    public String facts() {
        String orderFacts = order == null ? "No order named."
                : Orders.describe(order);
        // The judge gets the date arithmetic done by code
        var m = DELIVERED.matcher(orderFacts);
        if (m.find()) {
            long days = ChronoUnit.DAYS.between(
                    LocalDate.parse(m.group(1)), TODAY);
            orderFacts += " That was " + days + " days ago.";
        }
        return "Today is " + TODAY + ".\n" + orderFacts + "\n"
                + Policy.TEXT;
    }

    private static final Pattern DELIVERED =
            Pattern.compile("delivered (\\d{4}-\\d{2}-\\d{2})");

    /** The cheap check: words that must and must not appear. */
    public String wordProblem(String reply) {
        var r = reply.toLowerCase(Locale.ROOT);
        for (var w : mustSay) {
            if (!r.contains(w.toLowerCase(Locale.ROOT))) {
                return "missing \"" + w + "\"";
            }
        }
        for (var w : mustNotSay) {
            if (r.contains(w.toLowerCase(Locale.ROOT))) {
                return "says \"" + w + "\"";
            }
        }
        return null;  // no problem found
    }
}
