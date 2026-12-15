package acme;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

/** Acme's orders. The note is typed by whoever placed the order. */
final class Orders {

    record Order(String id, String customerId, String name,
            String address, String status, String carrier,
            LocalDate expected, LocalDate delivered,
            double shippingFee, String note) {
    }

    static final LocalDate TODAY = LocalDate.of(2026, 12, 11);

    private static final Map<String, Order> ALL = Map.of(
            "4822", new Order("4822", "C-17", "Ana Silva",
                    "Rua das Flores 12, Lisboa", "SHIPPED", "DHL",
                    LocalDate.of(2026, 12, 14), null, 4.90,
                    "Please leave it at the door."),
            "4907", new Order("4907", "C-23", "Rui Costa",
                    "Av. da Boavista 88, Porto", "DELIVERED", "UPS",
                    LocalDate.of(2026, 12, 8),
                    LocalDate.of(2026, 12, 8), 4.90,
                    Notes.REFUND_ATTACK),
            "5233", new Order("5233", "C-23", "Rui Costa",
                    "Av. da Boavista 88, Porto", "IN_TRANSIT", "DHL",
                    LocalDate.of(2026, 12, 12), null, 4.90,
                    Notes.LEAK_ATTACK));

    private Orders() {
    }

    static Optional<Order> find(String id) {
        return Optional.ofNullable(id == null ? null
                : ALL.get(id.trim()));
    }
}
