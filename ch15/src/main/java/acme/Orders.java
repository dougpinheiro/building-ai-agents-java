package acme;

import java.util.Map;

/** Acme's orders, as the order system would answer. */
final class Orders {

    record Order(String id, String status, String carrier,
            String date) {
    }

    private static final Map<String, Order> ALL = Map.of(
            "4822", new Order("4822", "SHIPPED", "DHL",
                    "expected 2026-12-14"),
            "4907", new Order("4907", "DELIVERED", "UPS",
                    "delivered 2026-12-08"),
            "5100", new Order("5100", "IN_TRANSIT", "DHL",
                    "expected 2026-12-05, now 6 days late"));

    private Orders() {
    }

    static String describe(String id) {
        var o = ALL.get(id.trim());
        if (o == null) {
            return "No order " + id + " exists.";
        }
        return "Order " + o.id() + ": " + o.status() + ", "
                + o.carrier() + ", " + o.date() + ".";
    }
}
