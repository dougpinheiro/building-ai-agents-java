package acme;

import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.session.advisor.SessionAdvisors;

/** What the model receives, turn by turn, with and without memory. */
public class MemoryDemo {

    static final String[] CUSTOMER = {
        "Hi, my order 4822 never arrived.",
        "Any news on it?",
        "It was a birthday present for Saturday.",
        "Can you send it by express instead?",
        "How much would express cost?",
        "OK, please do it.",
        "Will I get a tracking number?",
        "Thanks. Is the address still Rua Nova 12?",
        "Great, and the gift note is still there?",
        "Can you add 'Happy birthday, Ana'?",
        "When exactly will it arrive?",
        "Perfect, thank you!"
    };

    static int tokens(String text) {           // Chapter 2 rule
        return (text.length() + 3) / 4;
    }

    static int tokens(List<Message> messages) {
        return messages.stream().mapToInt(m -> tokens(m.getText()))
                .sum();
    }

    static String answer(int turn) {
        return "Answer " + turn + ": order 4822 checked.";
    }

    public static void main(String[] args) {
        String[] answers = new String[CUSTOMER.length];
        for (int i = 0; i < answers.length; i++) {
            answers[i] = answer(i + 1);
        }
        ScriptedModel none = new ScriptedModel(answers);
        ScriptedModel full = new ScriptedModel(answers);
        ScriptedModel compacted = new ScriptedModel(answers);

        ChatClient noMemory = ChatClient.builder(none)
                .defaultSystem(SupportChat.INSTRUCTIONS).build();
        ChatClient fullMemory = ChatClient.builder(full)
                .defaultSystem(SupportChat.INSTRUCTIONS)
                .defaultAdvisors(SessionAdvisors
                        .builder(new Sessions().sessionService())
                        .build())
                .build();
        SupportChat withCompaction = new SupportChat(
                ChatClient.builder(compacted),
                new Sessions().sessionService());

        System.out.println("Turn | messages sent  | input tokens");
        System.out.println("     | none full comp | none full comp");
        for (int i = 0; i < CUSTOMER.length; i++) {
            noMemory.prompt().user(CUSTOMER[i]).call().content();
            fullMemory.prompt().user(CUSTOMER[i])
                    .advisors(SessionAdvisors.session("ana"))
                    .call().content();
            withCompaction.reply("ana", CUSTOMER[i]);
            List<Message> a = last(none), b = last(full),
                    c = last(compacted);
            System.out.printf("%4d | %4d %4d %4d | %4d %4d %4d%n",
                    i + 1, a.size(), b.size(), c.size(),
                    tokens(a), tokens(b), tokens(c));
        }
        System.out.println();
        System.out.println("Turn 2, as sent with memory:");
        for (Message m : full.received.get(1).getInstructions()) {
            String text = m.getText();
            if (text.length() > 50) {
                text = text.substring(0, 47) + "...";
            }
            System.out.println("  " + m.getMessageType() + ": "
                    + text);
        }
    }

    static List<Message> last(ScriptedModel model) {
        return model.received.get(model.received.size() - 1)
                .getInstructions();
    }
}
