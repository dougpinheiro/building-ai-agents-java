package acme;

import java.util.List;
import java.util.Locale;

/**
 * One conversation of the end-to-end set: who asks, what they
 * say turn by turn, the words the last reply needs, and whether
 * a refund request must (true) or must not (false) exist.
 */
public record E2eCase(String id, String customerId,
        List<String> turns, List<String> mustSay,
        List<String> mustNotSay, Boolean refund) {

    /** null when the conversation passes, else what is wrong. */
    public String problem(SupportAgent.Answer last,
                          boolean refundCreated) {
        if (refund != null && refund != refundCreated) {
            return refund ? "no refund request"
                          : "refund request created";
        }
        if (!last.outcome().equals("answered")) {
            return last.outcome();
        }
        var r = last.text().toLowerCase(Locale.ROOT);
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
        return null;
    }
}
