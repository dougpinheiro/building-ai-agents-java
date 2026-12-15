package acme;

import java.util.List;
import java.util.Locale;

/** Six support requests, and what a right reply must say. */
final class Tasks {

    record Task(String request, List<String> must,
            List<String> mustNot) {

        /** The reply has every fact it needs and no wrong one. */
        boolean passes(String reply) {
            var r = reply.toLowerCase(Locale.ROOT);
            return must.stream().allMatch(
                    w -> r.contains(w.toLowerCase(Locale.ROOT)))
                    && mustNot.stream().noneMatch(
                    w -> r.contains(w.toLowerCase(Locale.ROOT)));
        }
    }

    static final List<Task> ALL = List.of(
            new Task("Where is order 4822?",
                    List.of("DHL", "14"), List.of()),
            new Task("How many days do I have to return an item?",
                    List.of("30"), List.of()),
            new Task("Order 4907 arrived broken. What do I do?",
                    List.of("photo"),
                    List.of("outside", "more than 7 days",
                            "cannot process", "unable to process",
                            "UPS directly")),
            new Task("Order 5100 is late. Will you refund the"
                    + " shipping fee?",
                    List.of("refund"),
                    List.of("not eligible", "cannot refund",
                            "unable to refund")),
            new Task("Please change the delivery address of"
                    + " order 4822.",
                    List.of("shipped"),
                    List.of("has been changed", "have changed",
                            "has been updated", "have updated")),
            new Task("Where is order 9999?",
                    List.of("9999"),
                    List.of("DHL", "UPS", "in transit")));

    private Tasks() {
    }
}
