package acme;

import java.util.List;
import java.util.Random;

/** Checks for Chapter 2. Run with "java -ea". */
public class Ch02Check {

    static void check(String name, boolean ok) {
        if (!ok) {
            throw new AssertionError(name);
        }
        System.out.println("PASS " + name);
    }

    public static void main(String[] args) {
        check("four characters are one token",
                ContextGrowthDemo.tokens("abcd") == 1);
        check("five characters are two tokens",
                ContextGrowthDemo.tokens("abcde") == 2);

        double[] p = TemperatureDemo.probabilities(
                TemperatureDemo.SCORES, 1.0);
        double sum = 0;
        for (double x : p) {
            sum += x;
        }
        check("probabilities add up to 1", Math.abs(sum - 1) < 1e-9);

        double[] cold = TemperatureDemo.probabilities(
                TemperatureDemo.SCORES, 0.2);
        double[] hot = TemperatureDemo.probabilities(
                TemperatureDemo.SCORES, 2.0);
        check("low temperature favors the top word", cold[0] > p[0]);
        check("high temperature flattens the choice", hot[0] < p[0]);

        Random random = new Random(1);
        int top = 0;
        for (int i = 0; i < 1000; i++) {
            if (TemperatureDemo.pick(cold, random) == 0) {
                top++;
            }
        }
        check("cold sampling almost always picks the top word",
                top > 900);

        List<ContextGrowthDemo.Round> rounds =
                ContextGrowthDemo.simulate();
        boolean growing = true;
        for (int i = 1; i < rounds.size(); i++) {
            growing &= rounds.get(i).inputTokens()
                    > rounds.get(i - 1).inputTokens();
        }
        check("the input grows in every round", growing);
        check("one million input tokens cost the input price",
                Math.abs(ContextGrowthDemo.cost(1_000_000, 0) - 3.00)
                        < 1e-9);
    }
}
