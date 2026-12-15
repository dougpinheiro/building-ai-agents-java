package acme;

import java.nio.file.Files;
import java.nio.file.Path;

/** One request from plan to reply; the carrier fails twice. */
public class RunDemo {

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("runs");
        var orders = new FlakyOrders(2);
        var runner = new PlanRunner(orders,
                new Planner(Llama.chat(0.0)), Llama.chat(0.3),
                new RunStore(dir));
        var state = runner.start("run-1", "ana",
                PlanDemo.REQUESTS.get(1));
        System.out.print(runner.log);
        for (var o : state.outcomes()) {
            System.out.println(o.step() + ". " + o.action() + " "
                    + (o.ok() ? "ok: " : "FAILED: ") + o.result());
        }
        System.out.println(state.status() + ": " + state.reply());
        System.out.println();
        System.out.println(Files.readString(
                dir.resolve("run-1.json")));
    }
}
