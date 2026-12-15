package acme;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Sealed types, pattern matching, var and virtual threads. */
public final class Replies {

    private Replies() {
    }

    // region:sealed
    /** Only these three kinds of reply exist. */
    public sealed interface Reply
            permits Answer, Handoff, Refused { }

    public record Answer(String text) implements Reply { }

    public record Handoff(String reason) implements Reply { }

    public record Refused(String rule) implements Reply { }

    /** Pattern matching: the compiler checks every case. */
    public static String show(Reply r) {
        return switch (r) {
            case Answer a -> a.text();
            case Handoff h -> "A person will reply (" + h.reason()
                    + ").";
            case Refused f -> "Sorry, " + f.rule() + ".";
        };
    }
    // endregion:sealed

    // region:threads
    /** Many slow calls at once, one virtual thread each. */
    public static List<String> lookUpAll(List<String> ids)
            throws Exception {
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var futures = new ArrayList<Future<String>>();
            for (var id : ids) {      // var: the type is inferred
                futures.add(pool.submit(() -> slowLookUp(id)));
            }
            var results = new ArrayList<String>();
            for (var f : futures) {
                results.add(f.get());
            }
            return results;
        }   // try-with-resources: the pool closes and waits here
    }
    // endregion:threads

    static String slowLookUp(String id) throws InterruptedException {
        Thread.sleep(200);   // stands in for a model or HTTP call
        return Orders.find(id).map(Orders::describe)
                .orElse("No order " + id);
    }
}
