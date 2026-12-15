package acme;

import java.util.List;

/** Exercise solution: the cost of many runs. */
public class Ch02Solution {

    static double costOfRuns(int runs) {
        long in = 0;
        long out = 0;
        List<ContextGrowthDemo.Round> rounds =
                ContextGrowthDemo.simulate();
        for (ContextGrowthDemo.Round r : rounds) {
            in += r.inputTokens();
            out += r.outputTokens();
        }
        return ContextGrowthDemo.cost(in, out) * runs;
    }

    public static void main(String[] args) {
        double c = costOfRuns(400);
        System.out.printf("400 runs: $%.2f%n", c);
        if (Math.abs(c - 0.80) > 0.005) {
            throw new AssertionError("expected about $0.80");
        }
        System.out.println("PASS costOfRuns(400) is about $0.80");
    }
}
