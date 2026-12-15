package acme;

import java.util.regex.Pattern;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/** The two Spring AI crews of this chapter. */
final class SpringCrews {

    private static final Pattern ID = Pattern.compile("\\b\\d{4}\\b");

    private SpringCrews() {
    }

    /** Plain Java decides the order: no framework needed. */
    static String sequence(Specialists team, String request) {
        var m = ID.matcher(request);
        String orders = m.find() ? Orders.describe(m.group())
                : "NONE";
        String policy = team.policy(request);
        return team.write(request, orders, policy);
    }

    /** The lead agent calls the others as if they were tools. */
    static String lead(ChatClient chat, Specialists team,
            String request) {
        return chat.prompt()
                .system(Specialists.WRITER + """

                        Ask the order agent about any order id,
                        and the policy agent about any rule,
                        before you reply.""")
                .user(request)
                .tools(new Delegation(team))
                .call().content();
    }

    /** Each tool hands one question to one specialist. */
    static class Delegation {

        private final Specialists team;

        Delegation(Specialists team) {
            this.team = team;
        }

        @Tool(description = "Ask the order agent about an order")
        public String askOrderAgent(
                @ToolParam(description = "the question, with the id")
                String question) {
            return team.orders(question);
        }

        @Tool(description = "Ask the policy agent about a rule")
        public String askPolicyAgent(
                @ToolParam(description = "the question")
                String question) {
            return team.policy(question);
        }
    }
}
