package acme;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.ai.chat.client.ChatClient;

import static org.springframework.ai.chat.client.AdvisorParams
        .ENABLE_NATIVE_STRUCTURED_OUTPUT;

/** Orchestrator and workers: the model plans, workers write. */
public class WeeklyReport {

    public record Section(String title, List<String> incidents) {}

    public record Plan(List<Section> sections) {}

    static final String PLAN = "You plan a weekly incident report "
            + "for Acme Logistics. Group the incidents into two to "
            + "four sections with short titles. Every incident id "
            + "must be in exactly one section.";

    /** What we added after the first run: ids only. */
    static final String PLAN_IDS = PLAN + " In incidents, list "
            + "only the ids, such as I-3.";

    static final String WRITE = "Write one paragraph of a weekly "
            + "report, at most three sentences, about these "
            + "incidents only. Plain text.";

    private final ChatClient chat;
    private final String instructions;

    public WeeklyReport(ChatClient chat, String instructions) {
        this.chat = chat;
        this.instructions = instructions;
    }

    public Plan plan(List<String> incidents) {
        return chat.prompt().system(instructions)
                .user(String.join("\n", incidents))
                .advisors(ENABLE_NATIVE_STRUCTURED_OUTPUT)
                .call().entity(Plan.class);
    }

    /** Every incident in exactly one section, and no others. */
    static List<String> check(Plan plan, List<String> incidents) {
        var problems = new ArrayList<String>();
        Set<String> ids = new HashSet<>();
        for (String line : incidents) {
            ids.add(line.substring(0, line.indexOf(' ')));
        }
        Set<String> seen = new HashSet<>();
        for (Section s : plan.sections()) {
            for (String id : s.incidents()) {
                if (!ids.contains(id)) problems.add("unknown " + id);
                if (!seen.add(id)) problems.add("twice " + id);
            }
        }
        for (String id : ids) {
            if (!seen.contains(id)) problems.add("missing " + id);
        }
        return problems;
    }

    public String write(Plan plan, List<String> incidents) {
        var report = new StringBuilder();
        for (Section s : plan.sections()) {
            List<String> lines = incidents.stream()
                    .filter(l -> s.incidents().contains(
                            l.substring(0, l.indexOf(' '))))
                    .toList();
            String text = chat.prompt().system(WRITE)
                    .user(String.join("\n", lines))
                    .call().content();
            report.append(s.title()).append("\n")
                    .append(text).append("\n\n");
        }
        return report.toString();
    }
}
