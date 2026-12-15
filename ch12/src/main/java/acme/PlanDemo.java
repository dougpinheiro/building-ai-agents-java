package acme;

import java.util.List;
import java.util.TreeSet;

/** Ana's requests through the planner; our code checks each plan. */
public class PlanDemo {

    static final List<String> REQUESTS = List.of(
            "Where is my order 4822?",
            "Order 4822 is late. Please send it to my office, "
                    + "Avenida da Liberdade 100, Lisboa, and I want "
                    + "a refund for the delay.",
            "Send order 4907 to my mother's house, Rua do Sol 5, "
                    + "Braga.",
            "How are all my orders doing?",
            "Cancel order 5170 and refund me.");

    public static void main(String[] args) {
        double temp = args.length > 0
                ? Double.parseDouble(args[0]) : 0.0;
        int runs = args.length > 1 ? Integer.parseInt(args[1]) : 1;
        var planner = new Planner(Llama.chat(temp));
        var mine = new TreeSet<>(List.of("4822", "4907"));
        for (String request : REQUESTS) {
            int valid = 0;
            for (int i = 1; i <= runs; i++) {
                Plan plan;
                List<String> problems;
                try {
                    plan = planner.plan(request, mine);
                    problems = Planner.check(plan, mine);
                } catch (RuntimeException e) {
                    plan = null;
                    problems = List.of("unreadable: "
                            + e.getClass().getSimpleName());
                }
                if (problems.isEmpty()) valid++;
                if (runs == 1) {
                    System.out.println("Ana: " + request);
                    if (plan != null) {
                        int n = 1;
                        for (var s : plan.steps()) {
                            System.out.println("  " + n++ + ". "
                                    + s.action() + " '"
                                    + s.orderId() + "' "
                                    + s.detail());
                        }
                    }
                    System.out.println("  problems: " + problems);
                    System.out.println();
                } else if (!problems.isEmpty()) {
                    System.out.println("  run " + i + ": "
                            + problems);
                }
            }
            if (runs > 1) {
                System.out.println(valid + " of " + runs
                        + " plans passed: " + request);
            }
        }
    }
}
