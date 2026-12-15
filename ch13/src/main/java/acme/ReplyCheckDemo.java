package acme;

import java.nio.file.Path;
import java.time.Clock;

/** Ten replies for each finished run: how many invent numbers? */
public class ReplyCheckDemo {

    public static void main(String[] args) {
        var store = new RunStore(Path.of("runs"));
        var runner = new PlanRunner(new Orders(), null,
                Llama.chat(0.3), store, Clock.systemUTC());
        for (String id : new String[] {"run-1", "run-2"}) {
            RunState state = store.load(id).orElseThrow();
            int refused = 0;
            for (int i = 0; i < 10; i++) {
                runner.log.setLength(0);
                runner.write(state);
                if (!runner.log.isEmpty()) {
                    refused++;
                    System.out.print("  " + runner.log);
                }
            }
            System.out.println(id + ": " + refused + " of 10 "
                    + "replies refused");
        }
    }
}
