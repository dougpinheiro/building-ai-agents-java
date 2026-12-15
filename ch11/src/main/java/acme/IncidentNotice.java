package acme;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.ai.chat.client.ChatClient;

import static org.springframework.ai.chat.client.AdvisorParams
        .ENABLE_NATIVE_STRUCTURED_OUTPUT;

/** Prompt chaining: extract the facts, check them, then write. */
public class IncidentNotice {

    public record Facts(String hub, String cause,
                        LocalDate newDate, List<String> orders) {}

    public record Result(Facts facts, List<String> problems,
                         String notice) {}

    static final String EXTRACT = "Extract the facts of this "
            + "incident report. Use null for anything the report "
            + "does not say. Never guess.";

    static final String WRITE = "You write short notices for "
            + "customers of Acme Logistics. Use only the facts "
            + "given. Plain text, at most four sentences, no "
            + "promises of money.";

    private final ChatClient chat;

    public IncidentNotice(ChatClient chat) {
        this.chat = chat;
    }

    public Result run(String report) {
        // Step 1: the model turns free text into a record
        Facts facts = chat.prompt().system(EXTRACT).user(report)
                .advisors(ENABLE_NATIVE_STRUCTURED_OUTPUT)
                .call().entity(Facts.class);
        // Gate: our code decides whether step 2 may run
        List<String> problems = check(facts, report);
        if (!problems.isEmpty()) {
            return new Result(facts, problems, null);
        }
        // Step 2: the model writes, from the checked facts only
        String notice = chat.prompt().system(WRITE)
                .user("Facts: " + facts).call().content();
        return new Result(facts, problems, notice);
    }

    static List<String> check(Facts f, String report) {
        var problems = new ArrayList<String>();
        if (f == null) {
            return List.of("no facts");
        }
        if (blank(f.hub())) problems.add("no hub");
        if (blank(f.cause())) problems.add("no cause");
        if (f.newDate() == null) {
            problems.add("no new date");
        } else if (!report.contains(f.newDate().toString())) {
            problems.add("date " + f.newDate() + " not in report");
        }
        if (f.orders() == null || f.orders().isEmpty()) {
            problems.add("no orders");
        } else {
            for (String o : f.orders()) {
                if (!report.contains(o)) {
                    problems.add("order " + o + " not in report");
                }
            }
        }
        return problems;
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
