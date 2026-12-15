package acme;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** In-memory orders and tickets: stands in for the real systems. */
public class Orders {

    public record Order(String id, String customerId, String status,
                        String address) {}

    public record Ticket(String id, String orderId, String reason) {}

    /** A failure that will not go away if we try again. */
    public static class Refused extends RuntimeException {
        public Refused(String message) {
            super(message);
        }
    }

    private final Map<String, Order> orders = new HashMap<>(Map.of(
            "4822", new Order("4822", "ana", "HELD_AT_HUB",
                    "Rua das Flores 12, Porto"),
            "4907", new Order("4907", "ana", "OUT_FOR_DELIVERY",
                    "Rua das Flores 12, Porto"),
            "5170", new Order("5170", "bruno", "DELIVERED",
                    "Av. da Boavista 900, Porto")));

    public final List<Ticket> tickets = new ArrayList<>();
    private final Map<String, Ticket> byKey = new HashMap<>();

    public Optional<Order> find(String orderId) {
        return Optional.ofNullable(orders.get(orderId));
    }

    public List<Order> ofCustomer(String customerId) {
        return orders.values().stream()
                .filter(o -> o.customerId().equals(customerId))
                .sorted(java.util.Comparator.comparing(Order::id))
                .toList();
    }

    public Order changeAddress(String orderId, String address) {
        Order o = orders.get(orderId);
        if (!o.status().equals("HELD_AT_HUB")) {
            throw new Refused("Order " + orderId + " is "
                    + o.status() + "; the address can no longer "
                    + "be changed.");
        }
        Order changed = new Order(o.id(), o.customerId(),
                o.status(), address);
        orders.put(orderId, changed);
        return changed;
    }

    /** The same key always gives the same ticket. */
    public Ticket openTicket(String orderId, String reason,
                             String key) {
        return byKey.computeIfAbsent(key, k -> {
            var t = new Ticket("T-" + (1001 + tickets.size()),
                    orderId, reason);
            tickets.add(t);
            return t;
        });
    }
}
