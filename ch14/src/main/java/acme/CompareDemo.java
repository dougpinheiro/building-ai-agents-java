package acme;

import java.util.Map;
import java.util.function.Function;
import org.springframework.ai.chat.client.ChatClient;

/** Each crew on each task, a few times: right, calls, seconds. */
public class CompareDemo {

    public static void main(String[] args) {
        int runs = args.length > 0 ? Integer.parseInt(args[0]) : 3;
        var lc = LcModels.llama(0.2);
        var spring = Llama.model(0.2);
        var chat = ChatClient.create(spring);
        var team = new Specialists(chat);

        Map<String, Function<String, String>> crews =
                new java.util.LinkedHashMap<>();
        crews.put("lc4j sequence", r -> LcCrews
                .sequence(lc, new Trace()).answer(r, Policy.TEXT));
        crews.put("lc4j trimmed", r -> LcCrews
                .trimmed(lc, new Trace()).answer(r, Policy.TEXT));
        crews.put("lc4j supervisor", r -> LcCrews
                .supervisor(lc, new Trace()).invoke(r));
        crews.put("spring lead", r -> SpringCrews
                .lead(chat, team, r));
        crews.put("spring sequence", r -> SpringCrews
                .sequence(team, r));

        var only = args.length > 1 ? args[1] : "";  // e.g. "3"
        for (int t = 0; t < Tasks.ALL.size(); t++) {
            if (!only.isEmpty() && !only.contains("" + (t + 1))) {
                continue;
            }
            var task = Tasks.ALL.get(t);
            for (var crew : crews.entrySet()) {
                for (int i = 1; i <= runs; i++) {
                    LcModels.CALLS.set(0);
                    spring.calls.set(0);
                    long start = System.nanoTime();
                    String reply;
                    try {
                        reply = crew.getValue().apply(task.request());
                    } catch (RuntimeException e) {
                        reply = "ERROR "
                                + e.getClass().getSimpleName();
                    }
                    double secs = (System.nanoTime() - start) / 1e9;
                    int calls = LcModels.CALLS.get()
                            + spring.calls.get();
                    System.out.printf("%d|%s|%d|%s|%d|%.1f|%s%n",
                            t + 1, crew.getKey(), i,
                            task.passes(reply) ? "PASS" : "FAIL",
                            calls, secs,
                            reply.replace("\n", " ").strip());
                }
            }
        }
    }
}
