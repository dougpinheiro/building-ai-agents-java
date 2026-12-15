package acme;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Java 21 in one file: the features this book uses. */
public final class Orders {

    // region:record
    /** A record: final fields, constructor, equals, toString. */
    public record Order(String id, String customerId,
            Status status, LocalDate expected, double shippingFee) {

        // A compact constructor checks the values
        public Order {
            if (shippingFee < 0) {
                throw new IllegalArgumentException("fee < 0");
            }
        }
    }

    public enum Status { SHIPPED, DELIVERED, LOST }
    // endregion:record

    private static final Map<String, Order> ALL = Map.of(
            "4822", new Order("4822", "C-17", Status.SHIPPED,
                    LocalDate.of(2026, 12, 18), 4.90),
            "5100", new Order("5100", "C-17", Status.DELIVERED,
                    LocalDate.of(2026, 12, 5), 4.90),
            "4907", new Order("4907", "C-23", Status.LOST,
                    LocalDate.of(2026, 12, 8), 5.50));

    private Orders() {
    }

    // region:optional
    /** Optional: "maybe an order", instead of null. */
    public static Optional<Order> find(String id) {
        return Optional.ofNullable(ALL.get(id));
    }
    // endregion:optional

    // region:stream
    /** A stream: filter, sort and collect, without loops. */
    public static List<String> idsOf(String customerId) {
        return ALL.values().stream()
                .filter(o -> o.customerId().equals(customerId))
                .map(Order::id)
                .sorted()
                .toList();
    }
    // endregion:stream

    // region:switch
    /** A switch expression: every enum value must be handled. */
    public static String describe(Order o) {
        String when = switch (o.status()) {
            case SHIPPED -> "expected " + o.expected();
            case DELIVERED -> "delivered";
            case LOST -> "lost; we are looking for it";
        };
        // A text block keeps line breaks, without \n
        return """
                Order %s
                %s""".formatted(o.id(), when);
    }
    // endregion:switch
}
