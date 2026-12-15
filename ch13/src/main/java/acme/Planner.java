package acme;

import acme.Plan.Action;
import acme.Plan.Step;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.ai.chat.client.ChatClient;

import static org.springframework.ai.chat.client.AdvisorParams
        .ENABLE_NATIVE_STRUCTURED_OUTPUT;

/** The model proposes a plan; our code decides if it may run. */
public class Planner {

    static final int MAX_STEPS = 4;

    static final String PLAN = """
            You plan the work for a request to Acme Logistics.
            Use only these actions:
            CHECK_STATUS: look up an order. detail: empty.
            CHANGE_ADDRESS: send an order to a new address.
              detail: the new address.
            OPEN_TICKET: ask a person for help.
              detail: one sentence, what the customer wants.
            REFUND_SHIPPING: give back the shipping fee of an
              order. detail: empty.
            Plan only the steps the request needs. Use only the
            customer's orders. We write the reply ourselves.""";

    private final ChatClient chat;

    public Planner(ChatClient chat) {
        this.chat = chat;
    }

    public Plan plan(String request, Set<String> orderIds) {
        return chat.prompt().system(PLAN)
                .user("Customer's orders: " + orderIds
                        + "\nRequest: " + request)
                .advisors(ENABLE_NATIVE_STRUCTURED_OUTPUT)
                .call().entity(Plan.class);
    }

    /** A new plan for the rest, after a step has failed. */
    public Plan replan(String request, Set<String> orderIds,
                       List<RunState.Outcome> sofar) {
        return chat.prompt().system(PLAN)
                .user("Customer's orders: " + orderIds
                        + "\nRequest: " + request
                        + "\nAlready done: " + sofar
                        + "\nPlan only what is left. Do not "
                        + "repeat a step that failed.")
                .advisors(ENABLE_NATIVE_STRUCTURED_OUTPUT)
                .call().entity(Plan.class);
    }

    /** Rules a plan must meet before any step runs. */
    static List<String> check(Plan plan, Set<String> orderIds) {
        var problems = new ArrayList<String>();
        if (plan == null || plan.steps() == null
                || plan.steps().isEmpty()) {
            return List.of("empty plan");
        }
        List<Step> steps = plan.steps();
        if (steps.size() > MAX_STEPS) {
            problems.add(steps.size() + " steps; at most "
                    + MAX_STEPS);
        }
        for (int i = 0; i < steps.size(); i++) {
            Step s = steps.get(i);
            String at = "step " + (i + 1) + ": ";
            if (s.action() == null) {
                problems.add(at + "no action");
            }
            if (!orderIds.contains(s.orderId())) {
                problems.add(at + "order '" + s.orderId()
                        + "' is not the customer's");
            }
            if (s.action() == Action.CHANGE_ADDRESS
                    && blank(s.detail())) {
                problems.add(at + "no address");
            }
        }
        return problems;
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
