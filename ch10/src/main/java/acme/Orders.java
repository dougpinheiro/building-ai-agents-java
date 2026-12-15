package acme;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** In-memory orders and tickets: stands in for the real systems. */
@Component
public class Orders {

    public record Order(String id, String customerId, String status,
                        LocalDate promisedFor, String lastEvent) {}

    public record Ticket(String id, String orderId, String reason) {}

    private final Map<String, Order> orders = Map.of(
            "4822", new Order("4822", "ana", "DELAYED",
                    LocalDate.of(2026, 12, 5),
                    "Held at Porto hub: carrier strike"),
            "4907", new Order("4907", "ana", "IN_TRANSIT",
                    LocalDate.of(2026, 12, 12),
                    "Left Lisbon hub"),
            "5170", new Order("5170", "bruno", "DELIVERED",
                    LocalDate.of(2026, 12, 2),
                    "Delivered, signed by B. Costa"));

    public final List<Ticket> tickets = new ArrayList<>();

    public Optional<Order> find(String orderId) {
        return Optional.ofNullable(orders.get(orderId));
    }

    public List<Order> ofCustomer(String customerId) {
        return orders.values().stream()
                .filter(o -> o.customerId().equals(customerId))
                .sorted(java.util.Comparator.comparing(Order::id))
                .toList();
    }

    public Ticket openTicket(String orderId, String reason) {
        var t = new Ticket("T-" + (1001 + tickets.size()),
                orderId, reason);
        tickets.add(t);
        return t;
    }
}
