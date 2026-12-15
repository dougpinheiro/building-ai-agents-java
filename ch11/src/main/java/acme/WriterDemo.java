package acme;

/** Draft, review, rewrite: one trace, then ten runs. */
public class WriterDemo {

    static final String MESSAGE = "Order 4822 is late again! "
            + "I want my money back.";

    static final String FACTS = "Order 4822 is in transit. It "
            + "left the Porto hub on 11 Dec. New delivery date: "
            + "14 Dec. Refunds are decided by the billing team "
            + "after a ticket is opened.";

    public static void main(String[] args) {
        int runs = Integer.parseInt(args[0]);
        String model = args.length > 2 ? args[2] : "llama3.2";
        ReplyWriter.Reviewer reviewer = args[1].equals("list")
                ? new ListReviewer(Llama.chat(model, 0.0))
                : new ChecklistReviewer(Llama.chat(model, 0.0));
        var writer = new ReplyWriter(Llama.chat(0.7), reviewer, 3);
        for (int i = 1; i <= runs; i++) {
            long t0 = System.currentTimeMillis();
            var r = writer.run(MESSAGE, FACTS);
            double s = (System.currentTimeMillis() - t0) / 1000.0;
            if (i == 1) {
                int n = 1;
                for (var round : r.rounds()) {
                    System.out.println("Round " + n++ + ": "
                            + round.reply());
                    System.out.println("  problems: "
                            + round.problems());
                }
            }
            System.out.printf("run %d: %s after %d rounds, %.1f s"
                    + "%s%n", i, r.ok() ? "passed" : "to a person",
                    r.rounds().size(), s, r.ok() ? ""
                    : " " + r.rounds().getLast().problems());
        }
    }
}
