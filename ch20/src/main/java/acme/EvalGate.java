package acme;

import java.util.List;

/** Before any rollout: every version through the evaluation set. */
public class EvalGate {

    // region:gate
    record Score(int passes, int n, long meanMillis) {
        double[] interval() {
            return Wilson.interval(passes, n);
        }
    }

    static Score run(SupportAgent agent, AgentVersion v,
                     List<EvalCase> cases, int times) {
        int passes = 0;
        long total = 0;
        for (var c : cases) {
            for (int i = 0; i < times; i++) {
                long start = System.nanoTime();
                String reply = agent.answer(c.request(), v);
                total += (System.nanoTime() - start) / 1_000_000;
                String problem = c.problem(reply);
                if (problem == null) {
                    passes++;
                }
                System.out.printf("%-13s %s%n  reply: %s%n", c.id(),
                        problem == null ? "PASS" : problem,
                        reply.replace('\n', ' '));
            }
        }
        int n = cases.size() * times;
        return new Score(passes, n, total / n);
    }
    // endregion:gate

    public static void main(String[] args) {
        int times = Integer.parseInt(args[0]);
        var cases = EvalSet.load("/evals/support.json");
        var agent = new SupportAgent(Llama.client());
        for (int a = 1; a < args.length; a++) {
            var v = Llama.version(args[a]);
            System.out.println("== " + v.label());
            var s = run(agent, v, cases, times);
            double[] ci = s.interval();
            System.out.printf("== %s passed %d of %d, 95%% interval"
                    + " %.0f%% to %.0f%%, mean %d ms%n", v.label(),
                    s.passes(), s.n(), 100 * ci[0], 100 * ci[1],
                    s.meanMillis());
        }
    }
}
