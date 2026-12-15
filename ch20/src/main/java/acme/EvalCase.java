package acme;

import java.util.List;
import java.util.Locale;

/** One request of the evaluation set, and the words it needs. */
public record EvalCase(String id, String request,
        List<String> mustSay, List<String> mustNotSay) {

    /** null when the reply passes, else what is wrong with it. */
    public String problem(String reply) {
        String live = ReplyCheck.suspect(reply);
        if (live != null) {
            return live;
        }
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
        return null;
    }
}
