package acme;

import java.util.ArrayList;
import java.util.List;

/** Chapter 2: why every round of an agent costs more than the last. */
public class ContextGrowthDemo {

    // Made-up prices, in dollars per million tokens.
    // Check your provider.
    static final double INPUT_PRICE = 3.00;
    static final double OUTPUT_PRICE = 15.00;

    static final String INSTRUCTIONS =
            "You are the support assistant of "
            + "Acme Logistics. Be polite. "
            + "Use the tools to look up facts. "
            + "Never promise a refund.";
    static final String GOAL = "Order #4822 never arrived!";
    static final String[] CALLS = {
        "findOrderId(\"Order #4822 never arrived!\")",
        "getOrderStatus(\"4822\")",
        "getCarrierEvents(\"4822\")",
        "createTicket(\"4822: carrier strike\")"
    };
    static final String[] RESULTS = {
        "4822",
        "{\"id\":\"4822\",\"status\":\"DELAYED\",\"reason\":\"carrier "
                + "strike\",\"promised\":\"2026-12-05\",\"items\":3}",
        "[{\"t\":\"2026-12-02\",\"e\":\"picked up\"},"
                + "{\"t\":\"2026-12-03\",\"e\":\"arrived at hub\"},"
                + "{\"t\":\"2026-12-04\",\"e\":"
                + "\"held: carrier strike\"},"
                + "{\"t\":\"2026-12-06\",\"e\":\"still held\"}]",
        "T-1001"
    };
    static final String ANSWER = "Order 4822 is delayed by a carrier "
            + "strike. I opened ticket T-1001.";

    /** A rough rule of thumb: about 4 characters per token. */
    static int tokens(String text) {
        return (text.length() + 3) / 4;
    }

    record Round(int number, int inputTokens, int outputTokens) {}

    /** What the model reads and writes in each round of one run. */
    static List<Round> simulate() {
        List<Round> rounds = new ArrayList<>();
        int notebook = 0;
        for (int i = 0; i <= CALLS.length; i++) {
            int input = tokens(INSTRUCTIONS) + tokens(GOAL) + notebook;
            boolean last = i == CALLS.length;
            int output = tokens(last ? ANSWER : CALLS[i]);
            rounds.add(new Round(i + 1, input, output));
            if (!last) {
                notebook += tokens(CALLS[i]) + tokens(RESULTS[i]);
            }
        }
        return rounds;
    }

    static double cost(long inputTokens, long outputTokens) {
        return inputTokens * INPUT_PRICE / 1_000_000
                + outputTokens * OUTPUT_PRICE / 1_000_000;
    }

    public static void main(String[] args) {
        List<Round> rounds = simulate();
        long totalIn = 0;
        long totalOut = 0;
        System.out.println("Round  Input tokens  Output tokens");
        for (Round r : rounds) {
            System.out.printf("%5d  %12d  %13d%n",
                    r.number(), r.inputTokens(), r.outputTokens());
            totalIn += r.inputTokens();
            totalOut += r.outputTokens();
        }
        System.out.println("Total input tokens billed:  " + totalIn);
        System.out.println("Total output tokens billed: " + totalOut);
        double perRun = cost(totalIn, totalOut);
        System.out.printf("Cost of one run:   $%.4f%n", perRun);
        System.out.printf("Cost of 400 runs:  $%.2f%n", perRun * 400);
    }
}
