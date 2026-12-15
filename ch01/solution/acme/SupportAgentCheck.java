package acme;

/** A test with no libraries: run with "java -ea". */
public class SupportAgentCheck {

    static void check(String name, String expected, String actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError(name + ": expected <"
                    + expected + "> but got <" + actual + ">");
        }
        System.out.println("PASS " + name);
    }

    public static void main(String[] args) {
        check("shipped order",
                "Order 4821 has shipped and arrives on 2026-12-10.",
                SupportAgent.run("Where is my order #4821?", 5));
        check("delayed order",
                "Order 4822 is delayed. I opened ticket T-1001.",
                SupportAgent.run("Order #4822 never arrived!", 5));
        check("missing order number",
                "Could you send me your order number?",
                SupportAgent.run("My package is late.", 5));
        check("refund policy",
                "Refunds are possible within 30 days.",
                SupportAgent.run("Can I get a refund?", 5));
        check("unknown tool",
                "Finish[answer=Something went wrong. "
                        + "A human will check this.]",
                SupportAgent.think("x", java.util.List.of(
                        new SupportAgent.Step("bogus", "",
                                "ERROR: unknown tool"))).toString());
        check("step limit",
                "I could not finish in 2 steps. "
                        + "Handing over to a human.",
                SupportAgent.run("Order #4822 never arrived!", 2));
    }
}
