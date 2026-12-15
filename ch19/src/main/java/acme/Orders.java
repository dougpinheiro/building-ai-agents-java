package acme;

import java.util.Map;

/** Acme's orders, with the personal data a real record has. */
final class Orders {

    private static final Map<String, String> ALL = Map.of(
            "4822", "Order 4822 for Ana Silva, Rua das Flores 12,"
                    + " Lisboa: SHIPPED, DHL, expected 2026-12-14.",
            "4907", "Order 4907 for Rui Costa, Av. da Boavista 88,"
                    + " Porto: DELIVERED, UPS, 2026-12-08.",
            "5100", "Order 5100 for Ana Silva, Rua das Flores 12,"
                    + " Lisboa: IN_TRANSIT, DHL, expected 2026-12-05,"
                    + " now 6 days late.");

    private Orders() {
    }

    static String describe(String id) {
        if (id == null || id.isBlank()) {
            return "Error: give the order id as orderId.";
        }
        return ALL.getOrDefault(id.trim(),
                "No order " + id + " exists.");
    }
}
