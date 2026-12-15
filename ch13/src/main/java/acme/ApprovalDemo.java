package acme;

import acme.RunState.Decision;
import java.nio.file.Path;
import java.time.Clock;

/** Pause for a person, then continue when the decision arrives. */
public class ApprovalDemo {

    static final String MOVE = "Order 4822 is late. Please send it "
            + "to my office, Avenida da Liberdade 100, Lisboa, and "
            + "give me back the shipping fee.";

    static final String REFUND = "Order 4907 is late again. I want "
            + "the shipping fee back.";

    public static void main(String[] args) {
        var orders = new Orders();
        var store = new RunStore(Path.of("runs"));
        var planner = new Planner(Llama.chat(0.0));
        var clock = Clock.systemUTC();

        // Process 1: Ana's request arrives
        var runner = new PlanRunner(orders, planner,
                Llama.chat(0.3), store, clock);
        var state = runner.start("run-1", "ana", MOVE);
        print(state);
        System.out.println("To Ana: "
                + PlanRunner.waitingMessage(state));

        // Process 2, later: Carla approves, with the postcode
        System.out.println();
        var later = new PlanRunner(orders, planner,
                Llama.chat(0.3), store, clock);
        state = later.decide("run-1", new Decision(true, "carla",
                "Checked with Ana by phone.",
                "Avenida da Liberdade 100, 1250-145 Lisboa",
                clock.instant().toString()));
        print(state);

        // A refund over the limit, and Carla says no
        System.out.println();
        state = runner.start("run-2", "ana", REFUND);
        print(state);
        state = later.decide("run-2", new Decision(false, "carla",
                "4907 is out for delivery today and not late.",
                null, clock.instant().toString()));
        print(state);
        System.out.print(runner.log);
        System.out.print(later.log);
    }

    static void print(RunState s) {
        for (var o : s.outcomes()) {
            System.out.println("plan " + o.plan() + ", step "
                    + o.step() + ". " + o.action() + " "
                    + (o.ok() ? "ok: " : "FAILED: ") + o.result());
        }
        s.pending().ifPresent(a -> System.out.println(
                "WAITING (" + a.reason() + "): " + a.summary()));
        if (s.status() != RunState.Status.WAITING) {
            System.out.println(s.status() + ": " + s.reply());
        }
    }
}
