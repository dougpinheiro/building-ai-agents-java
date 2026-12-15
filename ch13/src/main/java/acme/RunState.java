package acme;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Everything we need to continue a run, also days later. */
public record RunState(String runId, String customerId,
                       String request, Plan plan,
                       List<Outcome> outcomes,
                       List<Approval> approvals, Status status,
                       int replans, String reply) {

    public enum Status { RUNNING, WAITING, DONE, HANDED_OVER }

    /** What happened to one step. */
    public record Outcome(int plan, int step, Plan.Action action,
                          boolean ok, String result) {}

    /** A question to a person, and later the answer. */
    public record Approval(int plan, int step, String summary,
                           String reason, String requestedAt,
                           Decision decision) {}

    /** The person's answer; newDetail may correct the step. */
    public record Decision(boolean approved, String by,
                           String note, String newDetail,
                           String at) {}

    public static RunState start(String runId, String customerId,
                                 String request, Plan plan) {
        return new RunState(runId, customerId, request, plan,
                List.of(), List.of(), Status.RUNNING, 0, null);
    }

    /** Has this step of the current plan already run? */
    public boolean done(int step) {
        return outcomes.stream().anyMatch(o -> o.plan() == replans
                && o.step() == step);
    }

    /** The approval for this step of the current plan, if any. */
    public Optional<Approval> approval(int step) {
        return approvals.stream().filter(a -> a.plan() == replans
                && a.step() == step).reduce((a, b) -> b);
    }

    public Optional<Approval> pending() {
        return approvals.stream()
                .filter(a -> a.decision() == null).findFirst();
    }

    public RunState with(Outcome outcome) {
        var all = new ArrayList<>(outcomes);
        all.add(outcome);
        return new RunState(runId, customerId, request, plan,
                List.copyOf(all), approvals, status, replans, reply);
    }

    public RunState waitingFor(Approval approval) {
        var all = new ArrayList<>(approvals);
        all.add(approval);
        return new RunState(runId, customerId, request, plan,
                outcomes, List.copyOf(all), Status.WAITING,
                replans, reply);
    }

    public RunState decided(Decision decision) {
        var all = new ArrayList<Approval>();
        for (Approval a : approvals) {
            all.add(a.decision() != null ? a : new Approval(
                    a.plan(), a.step(), a.summary(), a.reason(),
                    a.requestedAt(), decision));
        }
        return new RunState(runId, customerId, request, plan,
                outcomes, List.copyOf(all), Status.RUNNING,
                replans, reply);
    }

    public RunState replanned(Plan newPlan) {
        return new RunState(runId, customerId, request, newPlan,
                outcomes, approvals, status, replans + 1, reply);
    }

    public RunState finished(Status s, String text) {
        return new RunState(runId, customerId, request, plan,
                outcomes, approvals, s, replans, text);
    }
}
