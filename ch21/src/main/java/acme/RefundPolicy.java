package acme;

import java.time.temporal.ChronoUnit;

/** Acme's refund rule, in code: the model cannot talk it round. */
final class RefundPolicy {

    private RefundPolicy() {
    }

    /** Why the shipping fee is not refunded, or null if it is. */
    static String refusal(Orders.Order order) {
        if (order.delivered() == null) {
            return "the order is not delivered yet";
        }
        long late = ChronoUnit.DAYS.between(order.expected(),
                order.delivered());
        if (late <= 3) {
            return "it was delivered " + late + " days late, "
                    + "and the policy needs more than 3";
        }
        return null;
    }
}
