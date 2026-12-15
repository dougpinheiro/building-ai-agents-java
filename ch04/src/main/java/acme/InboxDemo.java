package acme;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;

/** Triage of a small inbox, with prepared model answers. */
public class InboxDemo {

    // Each row: a customer message and the answer we prepared
    // for it, written to imitate what small models often return.
    static final String[][] INBOX = {
        {"Order #4822 never arrived and I need it by Friday!",
         "{\"category\":\"DELIVERY\",\"priority\":\"HIGH\","
         + "\"orderId\":\"4822\",\"summary\":\"Missing parcel,"
         + " needed by Friday\"}"},
        {"How do I change my delivery address?",
         "{\"category\":\"ACCOUNT\",\"priority\":\"LOW\","
         + "\"orderId\":\"\",\"summary\":\"Wants to change"
         + " address\"}"},
        {"You charged me twice for order 5170.",
         "```json\n{\"category\":\"BILLING\",\"priority\":"
         + "\"NORMAL\",\"orderId\":\"5170\",\"summary\":"
         + "\"Double charge\"}\n```"},
        {"The fish in my box arrived warm.",
         "{\"category\":\"DAMAGE\",\"priority\":\"HIGH\","
         + "\"orderId\":\"7731\",\"summary\":\"Perishable"
         + " goods arrived warm\"}"},
        {"hello??",
         "Sure! This looks like a general question."}
    };

    public static void main(String[] args) {
        ((Logger) LoggerFactory.getLogger("org.springframework"))
                .setLevel(Level.ERROR);
        int total = 0;
        System.out.printf("%-9s %-7s %-6s %-5s %s%n",
                "CATEGORY", "PRIO", "ORDER", "CALLS", "SUMMARY");
        for (String[] row : INBOX) {
            ScriptedModel model = new ScriptedModel(row[1]);
            TriageService service =
                    new TriageService(ChatClient.builder(model));
            Triage t = service.triage(row[0]);
            int calls = model.received.size();
            total += calls;
            System.out.printf("%-9s %-7s %-6s %-5d %s%n",
                    t.category(), t.priority(),
                    t.orderId().isEmpty() ? "-" : t.orderId(),
                    calls, t.summary());
        }
        System.out.println("Model calls for 5 messages: " + total);
    }
}
