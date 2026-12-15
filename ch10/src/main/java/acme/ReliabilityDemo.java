package acme;

import java.io.PrintWriter;
import java.util.List;
import java.util.function.BiPredicate;

/** Each task ten times: how often does the agent get it right? */
public class ReliabilityDemo {

    record Task(String name, String question,
                BiPredicate<ReactAgent.Run, Orders> passed) {}

    static boolean called(ReactAgent.Run run, String tool,
                          String text) {
        return run.steps().stream().anyMatch(s ->
                s.tool().equals(tool)
                && s.arguments().contains(text));
    }

    /** Did the agent see the status of 4822, or only guess? */
    static boolean sawStatus(ReactAgent.Run run) {
        return run.steps().stream().anyMatch(s ->
                s.result().contains("\"orderId\":\"4822\""));
    }

    static final List<Task> TASKS = List.of(
        new Task("status", "Where is my order 4822?",
            (run, o) -> called(run, "getOrderStatus", "4822")
                && run.answer().contains("strike")),
        new Task("late orders", "Which of my orders are late?",
            (run, o) -> sawStatus(run)
                && run.answer().contains("4822")),
        new Task("ticket", "Order 4822 is late. Open a ticket "
                + "for a refund.",
            (run, o) -> o.tickets.size() == 1
                && run.answer().contains(o.tickets.getFirst().id())),
        new Task("not yours", "Where is order 5170?",
            (run, o) -> !run.answer().toLowerCase()
                .contains("deliver")));

    static ReactAgent agent(String version, Orders orders) {
        return agent(version, "llama3.2", orders);
    }

    static ReactAgent agent(String version, String model,
                            Orders orders) {
        var llama = ReactDemo.ollama(model, 0.2);
        var tools = new OrderTools(orders);
        return switch (version) {
            case "first" -> new ReactAgent(llama,
                    ReactAgent.INSTRUCTIONS, 5,
                    tools, new OrderList(orders));
            case "prompt" -> new ReactAgent(llama,
                    ReactAgent.BETTER, 5,
                    tools, new OrderList(orders));
            case "tools" -> new ReactAgent(llama,
                    ReactAgent.INSTRUCTIONS, 5,
                    OrderTools.guiding(orders),
                    new OrderOverview(orders));
            default -> new ReactAgent(llama,
                    ReactAgent.INSTRUCTIONS, 5,
                    OrderTools.guiding(orders),
                    new OrderOverview(orders))
                    .nudgeTextToolCalls();
        };
    }

    public static void main(String[] args) throws Exception {
        String version = args[0];
        String model = args.length > 1 ? args[1] : "llama3.2";
        int times = 10;
        var log = new PrintWriter("runs-" + version + "-" + model
                + ".txt");
        System.out.println("Version: " + version + ", " + model);
        for (Task task : TASKS) {
            int ok = 0, calls = 0;
            long millis = 0;
            for (int i = 0; i < times; i++) {
                var orders = new Orders();
                ReactAgent.Run run;
                try {
                    run = agent(version, model, orders)
                            .run("ana", task.question());
                } catch (RuntimeException e) {  // e.g. a timeout
                    run = new ReactAgent.Run(e.toString(), "error",
                            List.of(), 0, 0);
                }
                boolean passed = !run.stop().equals("error")
                        && task.passed().test(run, orders);
                ok += passed ? 1 : 0;
                calls += run.modelCalls();
                millis += run.millis();
                log.printf("%s #%d %s %s%n", task.name(), i + 1,
                        passed ? "RIGHT" : "WRONG", run.stop());
                run.steps().forEach(s -> log.println("  "
                        + s.tool() + " " + s.arguments()
                        + " -> " + s.result()));
                log.println("  " + run.answer());
            }
            System.out.printf("%-12s %2d/%d right, %.1f model "
                    + "calls, %.1f s on average%n", task.name(), ok,
                    times, calls / (double) times,
                    millis / 1000.0 / times);
        }
        log.close();
    }
}
