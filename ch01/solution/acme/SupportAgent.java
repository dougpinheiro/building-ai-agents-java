package acme;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Chapter 1: the smallest agent loop. No LLM, no network. */
public class SupportAgent {

    // What the "brain" can decide at each step.
    sealed interface Decision permits CallTool, Finish {}
    record CallTool(String tool, String input) implements Decision {}
    record Finish(String answer) implements Decision {}

    // One line in the agent's notebook.
    record Step(String tool, String input, String result) {}

    // The agent's tools: plain Java functions with a name.
    static final Map<String, Function<String, String>> TOOLS = Map.of(
            "findOrderId", SupportAgent::findOrderId,
            "getOrderStatus", SupportAgent::getOrderStatus,
            "createTicket", SupportAgent::createTicket,
            "getRefundPolicy",
            goal -> "Refunds are possible within 30 days.");

    static String findOrderId(String text) {
        Matcher m = Pattern.compile("#(\\d+)").matcher(text);
        return m.find() ? m.group(1) : "NOT_FOUND";
    }

    static String getOrderStatus(String orderId) {
        return switch (orderId) {
            case "4821" -> "SHIPPED|2026-12-10";
            case "4822" -> "DELAYED|carrier strike";
            default -> "UNKNOWN";
        };
    }

    static String createTicket(String details) {
        return "T-1001";
    }

    /** A stand-in for an LLM: fixed rules instead of language. */
    static Decision think(String goal, List<Step> notebook) {
        if (notebook.isEmpty()
                && goal.toLowerCase().contains("refund")) {
            return new CallTool("getRefundPolicy", goal);
        }
        if (notebook.isEmpty()) {
            return new CallTool("findOrderId", goal);
        }
        Step last = notebook.getLast();
        if (last.tool().equals("getRefundPolicy")) {
            return new Finish(last.result());
        }
        if (last.result().startsWith("ERROR")) {
            return new Finish("Something went wrong. "
                    + "A human will check this.");
        }
        String orderId = notebook.getFirst().result();
        return switch (last.tool()) {
            case "findOrderId" -> orderId.equals("NOT_FOUND")
                    ? new Finish("Could you send me your order "
                            + "number?")
                    : new CallTool("getOrderStatus", orderId);
            case "getOrderStatus" -> {
                String[] parts = last.result().split("\\|");
                yield switch (parts[0]) {
                    case "SHIPPED" -> new Finish("Order " + orderId
                            + " has shipped and arrives on "
                            + parts[1] + ".");
                    case "DELAYED" -> new CallTool("createTicket",
                            orderId + ": " + parts[1]);
                    default -> new Finish("I could not find that "
                            + "order. A human will check it.");
                };
            }
            case "createTicket" -> new Finish("Order " + orderId
                    + " is delayed. I opened ticket "
                    + last.result() + ".");
            default -> new Finish("I am not sure what to do next.");
        };
    }

    /** The agent loop: think, act, observe, repeat. */
    static String run(String goal, int maxSteps) {
        List<Step> notebook = new ArrayList<>();
        for (int i = 1; i <= maxSteps; i++) {
            Decision decision = think(goal, notebook);
            switch (decision) {
                case Finish f -> {
                    System.out.println("Step " + i + ": FINISH -> "
                            + f.answer());
                    return f.answer();
                }
                case CallTool c -> {
                    var tool = TOOLS.get(c.tool());
                    String result = tool == null
                            ? "ERROR: unknown tool"
                            : tool.apply(c.input());
                    System.out.println("Step " + i + ": " + c.tool()
                            + "(\"" + c.input() + "\") -> " + result);
                    notebook.add(
                            new Step(c.tool(), c.input(), result));
                }
            }
        }
        return "I could not finish in " + maxSteps
                + " steps. Handing over to a human.";
    }

    public static void main(String[] args) {
        String[] goals = {
            "Where is my order #4821?",
            "Order #4822 never arrived!",
            "My package is late."
        };
        for (String goal : goals) {
            System.out.println("\nGoal: " + goal);
            run(goal, 5);
        }
        System.out.println(
                "\nGoal: Order #4822 never arrived! (max 2 steps)");
        System.out.println(run("Order #4822 never arrived!", 2));
    }
}
