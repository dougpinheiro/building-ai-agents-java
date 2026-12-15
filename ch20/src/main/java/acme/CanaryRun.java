package acme;

import java.util.List;

/** Simulated traffic through a real rollout, with the judge. */
public class CanaryRun {

    // region:run
    public static void main(String[] args) {
        int requests = Integer.parseInt(args[0]);
        var rollout = new Rollout(Llama.version(args[1]),
                Llama.version(args[2]), Integer.parseInt(args[3]));
        var agent = new SupportAgent(Llama.client());
        List<EvalCase> pool = EvalSet.load("/evals/support.json");
        int[] n = new int[2];
        int[] bad = new int[2];
        for (int i = 0; i < requests; i++) {
            String customer = "c%03d".formatted(i);
            var v = rollout.choose(customer);
            int k = v == rollout.stable() ? 0 : 1;
            var c = pool.get(i % pool.size());
            String reply = agent.answer(c.request(), v);
            String why = ReplyCheck.suspect(reply);
            n[k]++;
            if (why != null || SupportAgent.HANDOFF.equals(reply)) {
                bad[k]++;
            }
            var d = CanaryJudge.decide(bad[0], n[0], bad[1], n[1]);
            System.out.printf("%3d %s %-7s %-13s %-22s stable %d/%d"
                    + " canary %d/%d -> %s%n", i + 1, customer,
                    k == 0 ? "stable" : "canary", c.id(),
                    why == null ? "ok" : why, bad[0], n[0],
                    bad[1], n[1], d);
            if (d == CanaryJudge.Decision.ROLLBACK
                    && rollout.percent() > 0) {
                rollout.setPercent(0);  // the kill switch
                System.out.println("*** rolled back to stable");
            }
        }
    }
    // endregion:run
}
