package acme;

/** One request through one LangChain4j crew, with a trace. */
public class LcDemo {

    public static void main(String[] args) {
        String crewName = args.length > 0 ? args[0] : "sequence";
        String request = args.length > 1 ? args[1]
                : "Order 4907 arrived broken. What do I do?";
        var model = LcModels.llama(0.2);
        var trace = new Trace();

        String reply = switch (crewName) {
            case "sequence" -> LcCrews.sequence(model, trace)
                    .answer(request, Policy.TEXT);
            case "trimmed" -> LcCrews.trimmed(model, trace)
                    .answer(request, Policy.TEXT);
            default -> LcCrews.supervisor(model, trace)
                    .invoke(request);
        };
        trace.lines.forEach(System.out::println);
        System.out.println("REPLY: " + reply);
        System.out.println("model calls: " + LcModels.CALLS);
    }
}
