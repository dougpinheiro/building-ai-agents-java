package acme;

import java.nio.file.Path;

/** The process dies after a ticket is opened, before the save. */
public class CrashDemo {

    public static void main(String[] args) {
        var orders = new Orders();      // the real systems survive
        var store = new RunStore(Path.of("runs"));
        var planner = new Planner(Llama.chat(0.0));
        var first = new PlanRunner(orders, planner,
                Llama.chat(0.3), store);
        first.beforeSave = s -> {
            if (s.outcomes().getLast().action()
                    == Plan.Action.OPEN_TICKET) {
                throw new IllegalStateException("power cut");
            }
        };
        try {
            first.start("run-3", "ana", PlanDemo.REQUESTS.get(1));
        } catch (IllegalStateException e) {
            System.out.println("crashed: " + e.getMessage());
        }
        var saved = store.load("run-3").orElseThrow();
        System.out.println("saved steps: " + saved.outcomes().size()
                + " of " + saved.plan().steps().size());
        // A new process: a new runner, the same store
        var second = new PlanRunner(orders, planner,
                Llama.chat(0.3), store);
        var state = second.resume(saved);
        state.outcomes().forEach(o -> System.out.println(
                o.step() + ". " + o.action() + " " + o.result()));
        System.out.println("tickets: " + orders.tickets);
        System.out.println(state.status() + ": " + state.reply());
    }
}
