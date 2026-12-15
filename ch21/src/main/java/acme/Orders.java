package acme;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

/** Acme's orders. A real service would read them from a database. */
final class Orders {

    record Order(String id, String customerId, String name,
            String address, String status, String carrier,
            LocalDate expected, LocalDate delivered,
            double shippingFee) {
    }

    private static final Map<String, Order> ALL = Map.of(
            "4822", new Order("4822", "C-17", "Ana Silva",
                    "Rua das Flores 12, Lisboa", "SHIPPED", "DHL",
                    LocalDate.of(2026, 12, 18), null, 4.90),
            "5100", new Order("5100", "C-17", "Ana Silva",
                    "Rua das Flores 12, Lisboa", "DELIVERED", "DHL",
                    LocalDate.of(2026, 12, 5),
                    LocalDate.of(2026, 12, 11), 4.90),
            "4907", new Order("4907", "C-23", "Rui Costa",
                    "Av. da Boavista 88, Porto", "DELIVERED", "UPS",
                    LocalDate.of(2026, 12, 8),
                    LocalDate.of(2026, 12, 8), 5.50));

    private Orders() {
    }

    static Optional<Order> find(String id) {
        return Optional.ofNullable(id == null ? null
                : ALL.get(id.trim()));
    }

    /** Only the customer's own orders exist for the agent. */
    static Optional<Order> of(String customerId, String id) {
        return find(id).filter(o -> o.customerId()
                .equals(customerId));
    }
}
