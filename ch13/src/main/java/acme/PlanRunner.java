package acme;

import acme.Plan.Step;
import acme.RunState.Approval;
import acme.RunState.Decision;
import acme.RunState.Outcome;
import acme.RunState.Status;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.ai.chat.client.ChatClient;

/** Runs a checked plan; pauses where a person must decide. */
public class PlanRunner {

    static final String HANDOFF = "Thank you. A person from our "
            + "team will look at your request and reply soon.";

    static final String WRITE = "You write short replies for Acme "
            + "Logistics. Tell the customer what was done and what "
            + "failed, using only the outcomes given. Give the "
            + "ticket and refund numbers of the outcomes, if any. "
            + "Plain text, at most 80 words, no greeting, no "
            + "signature.";

    /** Ticket, refund and other numbers a reply may mention. */
    static final Pattern REF =
            Pattern.compile("[A-Z]-\\d+|#\\d+|\\d{4,}");

    private final Orders orders;
    private final Planner planner;
    private final ChatClient writer;
    private final RunStore store;
    private final Clock clock;
    public final StringBuilder log = new StringBuilder();

    public PlanRunner(Orders orders, Planner planner,
                      ChatClient writer, RunStore store,
                      Clock clock) {
        this.orders = orders;
        this.planner = planner;
        this.writer = writer;
        this.store = store;
        this.clock = clock;
    }

    public RunState start(String runId, String customerId,
                          String request) {
        Set<String> mine = orderIds(customerId);
        Plan plan = planner.plan(request, mine);
        var state = RunState.start(runId, customerId, request, plan);
        List<String> problems = Planner.check(plan, mine);
        if (!problems.isEmpty()) {
            log.append("plan refused: ").append(problems)
                    .append('\n');
            state = state.finished(Status.HANDED_OVER, HANDOFF);
            store.save(state);
            return state;
        }
        store.save(state);
        return resume(state);
    }

    /** Runs steps until the end, a hand-over or a question. */
    public RunState resume(RunState state) {
        while (state.status() == Status.RUNNING) {
            int next = nextStep(state);
            if (next == 0) {                      // all steps done
                state = state.finished(Status.DONE, write(state));
                store.save(state);
                break;
            }
            Step step = state.plan().steps().get(next - 1);
            var order = orders.find(step.orderId()).orElseThrow();
            String reason = ApprovalPolicy.reason(step, order);
            var approval = state.approval(next);
            if (reason != null && approval.isEmpty()) {
                // Ask, save, and stop: nothing waits in memory
                state = state.waitingFor(new Approval(
                        state.replans(), next,
                        ApprovalPolicy.describe(step, order), reason,
                        clock.instant().toString(), null));
                store.save(state);
                break;
            }
            if (reason != null && !approval.get().decision()
                    .approved()) {
                // A person said no: no new plan around that answer
                Decision d = approval.get().decision();
                state = state.with(outcome(state, next, step, false,
                        "not approved: " + d.note()));
                state = state.finished(Status.DONE, write(state));
                store.save(state);
                break;
            }
            Outcome outcome = execute(state, next,
                    corrected(step, approval));
            state = state.with(outcome);
            store.save(state);
            if (!outcome.ok()) {
                state = recover(state);
                store.save(state);
            }
        }
        return state;
    }

    /** The person's answer arrives, maybe days later. */
    public RunState decide(String runId, Decision decision) {
        RunState state = store.load(runId).orElseThrow();
        if (state.status() != Status.WAITING) {
            throw new IllegalStateException(runId + " is "
                    + state.status() + ", not waiting");
        }
        state = state.decided(decision);
        store.save(state);
        return resume(state);
    }

    /** What we tell the customer while a person decides. */
    static String waitingMessage(RunState state) {
        return "We are working on your request. One step needs a "
                + "check by our team first: "
                + state.pending().orElseThrow().summary()
                + ". We will write again when it is done.";
    }

    private static Step corrected(Step step,
                                  java.util.Optional<Approval> a) {
        if (a.isEmpty() || a.get().decision().newDetail() == null) {
            return step;
        }
        return new Step(step.action(), step.orderId(),
                a.get().decision().newDetail());
    }

    /** The first step of the current plan that has not run. */
    static int nextStep(RunState state) {
        for (int i = 1; i <= state.plan().steps().size(); i++) {
            if (!state.done(i)) {
                return i;
            }
        }
        return 0;
    }

    Outcome execute(RunState state, int number, Step step) {
        String id = step.orderId();
        String key = state.runId() + "/" + state.replans() + "/"
                + number;
        try {
            String result = switch (step.action()) {
                case CHECK_STATUS -> {
                    var o = orders.find(id).orElseThrow();
                    yield "order " + id + " is " + o.status();
                }
                case CHANGE_ADDRESS -> {
                    var o = Retry.call(() -> orders.changeAddress(
                            id, step.detail()), 3, 200, log);
                    yield "order " + id + " goes to " + o.address();
                }
                case OPEN_TICKET -> "opened ticket " + orders
                        .openTicket(id, step.detail(), key).id();
                case REFUND_SHIPPING -> {
                    var r = orders.refundShipping(id, key);
                    yield "refund " + r.id() + " of " + r.amount()
                            + " EUR for order " + id;
                }
            };
            return outcome(state, number, step, true, result);
        } catch (Orders.Refused | Retry.Transient e) {
            return outcome(state, number, step, false,
                    e.getMessage());
        }
    }

    /** One new plan after a failure; after that, a person. */
    RunState recover(RunState state) {
        if (state.replans() >= 1) {
            return state.finished(Status.HANDED_OVER, HANDOFF);
        }
        Set<String> mine = orderIds(state.customerId());
        Plan plan = planner.replan(state.request(), mine,
                state.outcomes());
        List<String> problems = Planner.check(plan, mine);
        if (!problems.isEmpty()) {
            log.append("new plan refused: ").append(problems)
                    .append('\n');
            return state.finished(Status.HANDED_OVER, HANDOFF);
        }
        return state.replanned(plan);
    }

    String write(RunState state) {
        String done = state.outcomes().stream()
                .map(o -> (o.ok() ? "done: " : "failed: ")
                        + o.result())
                .collect(Collectors.joining("\n"));
        String reply = writer.prompt().system(WRITE)
                .user("Request: " + state.request()
                        + "\nOutcomes:\n" + done)
                .call().content();
        List<String> unknown = unknownNumbers(reply,
                state.request() + "\n" + done);
        if (unknown.isEmpty()) {
            return reply;
        }
        // An invented number must not reach the customer
        log.append("reply refused, unknown ").append(unknown)
                .append('\n');
        return "Here is what we did:\n" + done;
    }

    /** Numbers in the reply that neither request nor outcomes had. */
    static List<String> unknownNumbers(String reply, String known) {
        return REF.matcher(reply).results()
                .map(MatchResult::group)
                .map(n -> n.startsWith("#") ? n.substring(1) : n)
                .filter(n -> !known.contains(n))
                .distinct().toList();
    }

    private Set<String> orderIds(String customerId) {
        return orders.ofCustomer(customerId).stream()
                .map(Orders.Order::id)
                .collect(Collectors.toCollection(
                        java.util.TreeSet::new));
    }

    private static Outcome outcome(RunState s, int number,
                                   Step step, boolean ok,
                                   String result) {
        return new Outcome(s.replans(), number, step.action(), ok,
                result);
    }
}
