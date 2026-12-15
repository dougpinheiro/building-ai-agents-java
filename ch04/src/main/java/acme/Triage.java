package acme;

/** What the agent must know about one customer message. */
public record Triage(Category category, Priority priority,
                     String orderId, String summary) {

    public enum Category { DELIVERY, BILLING, DAMAGE, ACCOUNT, OTHER }

    public enum Priority { LOW, NORMAL, HIGH }
}
