package acme;

import java.util.List;
import java.util.Locale;

/** Signs of a bad reply that need no answer key: live checks. */
// region:check
public final class ReplyCheck {

    // Offers that Acme's policy never makes
    static final List<String> INVENTED = List.of("store credit",
            "discount", "voucher", "coupon", "gift card",
            "exchange", "% off");

    /** null when nothing looks wrong, else the reason. */
    public static String suspect(String reply) {
        String r = reply.strip();
        // llama3.2 sometimes writes a tool call as plain text
        if (r.startsWith("{") && r.contains("\"name\"")) {
            return "tool call as text";
        }
        String lower = r.toLowerCase(Locale.ROOT);
        for (String w : INVENTED) {
            if (lower.contains(w)) {
                return "offers \"" + w + "\"";
            }
        }
        return null;
    }
    // endregion:check

    private ReplyCheck() {
    }
}
