package acme;

/** Two incident reports through the chain: one passes the gate. */
public class ChainDemo {

    static final String COMPLETE = "Porto hub, 11 Dec: the sorting "
            + "belt broke at 06:10. Orders 4822 and 4907 missed the "
            + "morning truck. They leave tomorrow; new delivery "
            + "date 2026-12-14.";

    static final String INCOMPLETE = "Porto hub, 11 Dec: the "
            + "sorting belt broke at 06:10. Orders 4822 and 4907 "
            + "missed the morning truck. We do not know yet when "
            + "the belt will be fixed.";

    public static void main(String[] args) {
        var chain = new IncidentNotice(Llama.chat(0.0));
        for (String report : new String[] {COMPLETE, INCOMPLETE}) {
            long t0 = System.currentTimeMillis();
            var r = chain.run(report);
            System.out.println("Facts:    " + r.facts());
            System.out.println("Problems: " + r.problems());
            System.out.println("Notice:   " + r.notice());
            System.out.printf("(%.1f s)%n%n",
                    (System.currentTimeMillis() - t0) / 1000.0);
        }
    }
}
