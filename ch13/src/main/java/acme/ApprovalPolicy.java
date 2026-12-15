package acme;

import acme.Plan.Step;
import java.math.BigDecimal;

/** Which steps a person must approve, and what that person sees. */
public final class ApprovalPolicy {

    static final BigDecimal REFUND_LIMIT = new BigDecimal("10.00");

    private ApprovalPolicy() {
    }

    /** Why this step needs a person; null if it may just run. */
    static String reason(Step step, Orders.Order order) {
        return switch (step.action()) {
            case CHECK_STATUS, OPEN_TICKET -> null;
            case CHANGE_ADDRESS ->
                    "address changes are checked for fraud";
            case REFUND_SHIPPING ->
                    order.shippingFee().compareTo(REFUND_LIMIT) > 0
                            ? "refund over " + REFUND_LIMIT + " EUR"
                            : null;
        };
    }

    /** Written by our code from the step itself, not by the model. */
    static String describe(Step step, Orders.Order order) {
        return switch (step.action()) {
            case CHANGE_ADDRESS -> "Change the address of order "
                    + order.id() + " from '" + order.address()
                    + "' to '" + step.detail() + "'";
            case REFUND_SHIPPING -> "Refund the shipping fee of "
                    + "order " + order.id() + ": "
                    + order.shippingFee() + " EUR";
            default -> step.action() + " for order " + order.id();
        };
    }
}
