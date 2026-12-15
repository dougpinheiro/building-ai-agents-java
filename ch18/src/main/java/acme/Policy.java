package acme;

/** The support policy that the policy agent knows. */
final class Policy {

    static final String TEXT = """
            Returns: within 30 days of delivery, item unused.
            The return label is free.
            Damaged items: report within 7 days of delivery,
            with a photo. We refund or replace the item.
            Late delivery: if an order arrives more than 3 days
            after the expected date, we refund the shipping fee.
            Address change: only before the order ships.
            """;

    private Policy() {
    }
}
