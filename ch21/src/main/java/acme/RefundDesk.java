package acme;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Refund requests wait here until a person decides. */
// region:desk
@Component
public class RefundDesk {

    public enum State { PENDING, APPROVED, REJECTED }

    public record Request(String id, String orderId,
            String customerId, double amount, State state) {
    }

    // One request per order: asking twice does not pay twice
    private final Map<String, Request> byOrder =
            new LinkedHashMap<>();

    /** What the agent is told: request created, or why not. */
    public synchronized String request(String customerId,
                                       String orderId) {
        var order = Orders.of(customerId, orderId);
        if (order.isEmpty()) {
            return "No order " + orderId + " for this customer.";
        }
        String refusal = RefundPolicy.refusal(order.get());
        if (refusal != null) {
            return "No refund: " + refusal + ".";
        }
        var old = byOrder.get(orderId);
        if (old != null) {
            return "Request " + old.id() + " already exists ("
                    + old.state() + ").";
        }
        // The amount comes from the order, never from the model
        var r = new Request("R-" + (byOrder.size() + 1), orderId,
                customerId, order.get().shippingFee(),
                State.PENDING);
        byOrder.put(orderId, r);
        return "Request %s created: %.2f EUR, the shipping fee of "
                .formatted(r.id(), r.amount()) + "order " + orderId
                + ". A person approves it within one working day.";
    }

    /** Called by a person, through the refunds endpoint. */
    public synchronized Request decide(String id, boolean approve) {
        var r = byOrder.values().stream()
                .filter(x -> x.id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException(id));
        if (r.state() != State.PENDING) {
            throw new IllegalStateException(id + " is " + r.state());
        }
        var decided = new Request(r.id(), r.orderId(),
                r.customerId(), r.amount(),
                approve ? State.APPROVED : State.REJECTED);
        byOrder.put(r.orderId(), decided);
        return decided;
    }
    // endregion:desk

    public synchronized List<Request> all() {
        return new ArrayList<>(byOrder.values());
    }
}
