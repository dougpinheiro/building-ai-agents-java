package acme;

import java.util.Random;

/** Chapter 2: how temperature reshapes next-word probabilities. */
public class TemperatureDemo {

    // A toy model that must complete: "Your order has been ..."
    static final String[] WORDS =
            {"shipped", "delayed", "lost", "banana"};
    static final double[] SCORES = {3.0, 2.2, 0.8, -3.0};

    /** Turns raw scores into probabilities that add up to 1. */
    static double[] probabilities(double[] scores, double temperature) {
        double[] p = new double[scores.length];
        double sum = 0;
        for (int i = 0; i < scores.length; i++) {
            p[i] = Math.exp(scores[i] / temperature);
            sum += p[i];
        }
        for (int i = 0; i < p.length; i++) {
            p[i] = p[i] / sum;
        }
        return p;
    }

    /** Picks an index at random, following the probabilities. */
    static int pick(double[] p, Random random) {
        double r = random.nextDouble();
        double running = 0;
        for (int i = 0; i < p.length; i++) {
            running += p[i];
            if (r < running) {
                return i;
            }
        }
        return p.length - 1;
    }

    public static void main(String[] args) {
        double[] temperatures = {0.2, 1.0, 2.0};
        for (double t : temperatures) {
            double[] p = probabilities(SCORES, t);
            System.out.println("Temperature " + t);
            for (int i = 0; i < WORDS.length; i++) {
                System.out.printf("  %-8s %5.1f%%%n",
                        WORDS[i], p[i] * 100);
            }
            Random random = new Random(42);
            StringBuilder draws = new StringBuilder("  10 draws:");
            for (int k = 0; k < 10; k++) {
                if (k == 5) {
                    draws.append("\n           ");
                }
                draws.append(' ').append(WORDS[pick(p, random)]);
            }
            System.out.println(draws);
        }
    }
}
