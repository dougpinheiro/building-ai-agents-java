package acme;

import java.nio.file.Path;

/** A step fails for good: the planner gets one more chance. */
public class ReplanDemo {

    public static void main(String[] args) {
        var runner = new PlanRunner(new Orders(),
                new Planner(Llama.chat(0.0)), Llama.chat(0.3),
                new RunStore(Path.of("runs")));
        var state = runner.start("run-2", "ana",
                PlanDemo.REQUESTS.get(2));
        System.out.print(runner.log);
        for (var o : state.outcomes()) {
            System.out.println("plan " + o.plan() + ", step "
                    + o.step() + ". " + o.action() + " "
                    + (o.ok() ? "ok: " : "FAILED: ") + o.result());
        }
        System.out.println(state.status() + " after "
                + state.replans() + " new plan(s): "
                + state.reply());
    }
}
