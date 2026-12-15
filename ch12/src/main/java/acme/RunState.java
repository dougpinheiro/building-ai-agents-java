package acme;

import java.util.ArrayList;
import java.util.List;

/** Everything we need to continue a run after a restart. */
public record RunState(String runId, String customerId,
                       String request, Plan plan,
                       List<Outcome> outcomes, Status status,
                       int replans, String reply) {

    public enum Status { RUNNING, DONE, HANDED_OVER }

    /** What happened to one step. */
    public record Outcome(int plan, int step, Plan.Action action,
                          boolean ok, String result) {}

    public static RunState start(String runId, String customerId,
                                 String request, Plan plan) {
        return new RunState(runId, customerId, request, plan,
                List.of(), Status.RUNNING, 0, null);
    }

    public RunState with(Outcome outcome) {
        var all = new ArrayList<>(outcomes);
        all.add(outcome);
        return new RunState(runId, customerId, request, plan,
                List.copyOf(all), status, replans, reply);
    }

    /** Has this step of the current plan already run? */
    public boolean done(int step) {
        return outcomes.stream().anyMatch(o -> o.plan() == replans
                && o.step() == step);
    }

    public RunState replanned(Plan newPlan) {
        return new RunState(runId, customerId, request, newPlan,
                outcomes, status, replans + 1, reply);
    }

    public RunState finished(Status s, String text) {
        return new RunState(runId, customerId, request, plan,
                outcomes, s, replans, text);
    }
}
