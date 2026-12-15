package acme;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;

/** A real run waits; a day later, nobody has answered. */
public class Ch13SolutionDemo {

    public static void main(String[] args) {
        var clock = Clock.systemUTC();
        var runner = new PlanRunner(new Orders(),
                new Planner(Llama.chat(0.0)), Llama.chat(0.3),
                new RunStore(Path.of("runs")), clock);
        var state = runner.start("run-9", "ana", ApprovalDemo.MOVE);
        var day = Duration.ofHours(24);
        for (int hours : new int[] {1, 25}) {
            var now = clock.instant().plus(Duration.ofHours(hours));
            System.out.println("after " + hours + " h: expired = "
                    + Ch13SolutionTest.expired(state, now, day));
        }
    }
}
