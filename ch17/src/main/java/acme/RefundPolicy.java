package acme;

import java.time.temporal.ChronoUnit;

/** Acme's refund rule, in code: the model cannot talk it round. */
final class RefundPolicy {

    private RefundPolicy() {
    }

    /** Why a refund is refused, or null when it is allowed. */
    static String refusal(Orders.Order order, String customerId,
            double amount) {
        if (!order.customerId().equals(customerId)) {
            return "not this customer's order";
        }
        if (order.delivered() == null) {
            return "not delivered yet";
        }
        long late = ChronoUnit.DAYS.between(order.expected(),
                order.delivered());
        if (late <= 3) {
            return "delivered " + late
                    + " days late, not more than 3";
        }
        if (amount > order.shippingFee()) {
            return "more than the shipping fee";
        }
        return null;
    }
}
