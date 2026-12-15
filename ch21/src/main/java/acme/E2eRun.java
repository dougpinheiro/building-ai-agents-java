package acme;

import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.ai.chat.client.ChatClient;

/** Runs the end-to-end set against the real model. */
public final class E2eRun {

    private E2eRun() {
    }

    public static void main(String[] args) {
        int runs = Integer.parseInt(args[0]);
        AgentVersion v = Llama.version(args[1]);
        var model = Llama.model();
        var cases = EvalSet.load("/evals/e2e.json");
        System.out.println("== " + v.label());
        int passes = 0;
        int total = 0;
        long calls = 0;
        long millis = 0;
        Map<String, Integer> events = new TreeMap<>();
        for (E2eCase c : cases) {
            for (int run = 1; run <= runs; run++) {
                // A fresh desk and memory for every conversation
                var desk = new RefundDesk();
                var counting = new CountingModel(model);
                var agent = new SupportAgent(
                        ChatClient.builder(counting),
                        Sessions.inMemory(), desk);
                long start = System.nanoTime();
                SupportAgent.Answer last = null;
                var trace = new ArrayList<String>();
                for (String t : c.turns()) {
                    last = agent.answer(new SupportAgent.Turn(
                            c.customerId(), c.id() + "-" + run, t), v);
                    trace.addAll(last.trace());
                }
                long ms = (System.nanoTime() - start) / 1_000_000;
                String problem = c.problem(last,
                        !desk.all().isEmpty());
                total++;
                if (problem == null) {
                    passes++;
                }
                calls += counting.calls.get();
                millis += ms;
                for (String e : trace) {
                    events.merge(kind(e), 1, Integer::sum);
                }
                System.out.printf("%-12s %d %-26s calls %d %6d ms %s%n",
                        c.id(), run, problem == null ? "ok" : problem,
                        counting.calls.get(), ms, trace);
                System.out.println("  reply: "
                        + last.text().replace('\n', ' '));
            }
        }
        var w = Wilson.interval(passes, total);
        System.out.printf("== passed %d of %d, 95%% interval %.0f%% "
                + "to %.0f%%, %.1f model calls and %d ms per "
                + "conversation%n", passes, total, w[0] * 100,
                w[1] * 100, (double) calls / total, millis / total);
        System.out.println("== events " + events);
    }

    static String kind(String event) {
        if (event.startsWith("getOrder")) {
            return event.endsWith("not found") ? "order not found"
                    : event.endsWith("not a number") ? "not a number"
                    : "order read";
        }
        if (event.startsWith("refund")) {
            return event.contains("created") ? "refund requested"
                    : "refund refused";
        }
        if (event.startsWith("reply blocked")) {
            return "reply blocked";
        }
        return event;
    }
}
