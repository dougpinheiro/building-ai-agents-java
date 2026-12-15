package acme;

import java.nio.file.Path;

/** At startup: find the runs a crash left behind, and finish them. */
public class Ch12SolutionDemo {

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("runs");
        var orders = new Orders();
        var store = new RunStore(dir);
        var runner = new PlanRunner(orders, null, Llama.chat(0.3),
                store);
        store.save(RunState.start("run-4", "ana",
                "Order 4822: send it to Rua Nova 1, Porto, "
                        + "and open a refund ticket.",
                PlanRunnerTest.PLAN));          // crashed at once
        for (RunState s : Ch12SolutionTest.unfinished(dir)) {
            System.out.println("unfinished: " + s.runId() + ", "
                    + s.outcomes().size() + " of "
                    + s.plan().steps().size() + " steps done");
            var end = runner.resume(s);
            System.out.println(end.runId() + " " + end.status()
                    + ": " + end.reply());
        }
        System.out.println("still unfinished: "
                + Ch12SolutionTest.unfinished(dir).size());
    }
}
