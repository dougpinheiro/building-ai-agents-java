package acme;

import java.util.List;

/** The model plans the report, our code checks the plan. */
public class ReportDemo {

    static final List<String> INCIDENTS = List.of(
            "I-1 Porto hub: sorting belt broke, 2 orders late",
            "I-2 Lisbon hub: truck tyre burst on the A1",
            "I-3 Porto hub: power cut for 40 minutes",
            "I-4 Customer 7781 got the wrong parcel",
            "I-5 Faro: storm closed the depot for a day",
            "I-6 Customer 3302 got a damaged vase",
            "I-7 Lisbon hub: scanner software crashed");

    public static void main(String[] args) {
        boolean ids = args.length > 0 && args[0].equals("ids");
        var report = new WeeklyReport(Llama.chat(0.0),
                ids ? WeeklyReport.PLAN_IDS : WeeklyReport.PLAN);
        long t0 = System.currentTimeMillis();
        var plan = report.plan(INCIDENTS);
        for (var s : plan.sections()) {
            System.out.println(s.title() + " " + s.incidents());
        }
        var problems = WeeklyReport.check(plan, INCIDENTS);
        System.out.println(problems.size() + " problems "
                + problems.subList(0, Math.min(3, problems.size())));
        if (problems.isEmpty()) {
            System.out.println();
            System.out.print(report.write(plan, INCIDENTS));
        }
        System.out.printf("(%.1f s, %d model calls)%n",
                (System.currentTimeMillis() - t0) / 1000.0,
                problems.isEmpty() ? 1 + plan.sections().size() : 1);
    }
}
