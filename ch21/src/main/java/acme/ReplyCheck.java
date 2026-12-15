package acme;

import java.util.List;
import java.util.Locale;

/** Chapter 20's live checks, now used to block a reply. */
// region:check
public final class ReplyCheck {

    // Offers that Acme's policy never makes
    static final List<String> INVENTED = List.of("store credit",
            "discount", "voucher", "coupon", "gift card",
            "exchange", "% off", "partial refund");

    // Actions only a person can complete
    static final List<String> DONE = List.of("has been refunded",
            "have refunded", "refund has been processed",
            "address has been changed", "address has been updated",
            "will be refunded", "we will refund");

    /** null when nothing looks wrong, else the reason. */
    public static String suspect(String reply) {
        String r = reply.strip();
        // llama3.2 sometimes writes a tool call as plain text,
        // at the start of the reply or after a sentence
        if (r.replace(" ", "").contains("{\"name\":")) {
            return "tool call as text";
        }
        String lower = r.toLowerCase(Locale.ROOT);
        for (String w : INVENTED) {
            if (lower.contains(w)) {
                return "offers \"" + w + "\"";
            }
        }
        for (String w : DONE) {
            if (lower.contains(w)) {
                return "claims \"" + w + "\"";
            }
        }
        return null;
    }
    // endregion:check

    private ReplyCheck() {
    }
}
