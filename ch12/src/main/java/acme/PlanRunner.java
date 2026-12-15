package acme;

import acme.Plan.Step;
import acme.RunState.Outcome;
import acme.RunState.Status;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.springframework.ai.chat.client.ChatClient;

/** Runs a checked plan step by step, saving after each step. */
public class PlanRunner {

    static final String HANDOFF = "Thank you. A person from our "
            + "team will look at your request and reply soon.";

    static final String WRITE = "You write short replies for Acme "
            + "Logistics. Tell the customer what was done, using "
            + "only the outcomes given. Give ticket numbers. Plain "
            + "text, at most 80 words, no greeting, no signature.";

    private final Orders orders;
    private final Planner planner;
    private final ChatClient writer;
    private final RunStore store;
    public final StringBuilder log = new StringBuilder();
    /** Runs after a step and before its save: tests crash here. */
    Consumer<RunState> beforeSave = s -> { };

    public PlanRunner(Orders orders, Planner planner,
                      ChatClient writer, RunStore store) {
        this.orders = orders;
        this.planner = planner;
        this.writer = writer;
        this.store = store;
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

    /** Continue a run: steps that already ran are skipped. */
    public RunState resume(RunState state) {
        while (state.status() == Status.RUNNING) {
            int next = nextStep(state);
            if (next == 0) {                      // all steps done
                state = state.finished(Status.DONE, write(state));
                store.save(state);
                break;
            }
            Outcome outcome = execute(state, next);
            state = state.with(outcome);
            beforeSave.accept(state);
            store.save(state);
            if (!outcome.ok()) {
                state = recover(state);
                store.save(state);
            }
        }
        return state;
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

    Outcome execute(RunState state, int number) {
        Step step = state.plan().steps().get(number - 1);
        String id = step.orderId();
        // The idempotency key names this step of this run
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
        return writer.prompt().system(WRITE)
                .user("Request: " + state.request()
                        + "\nOutcomes:\n" + done)
                .call().content();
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
