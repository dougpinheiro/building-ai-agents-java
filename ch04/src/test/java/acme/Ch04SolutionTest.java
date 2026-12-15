package acme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;

/** Exercise solution: the mood of a customer message. */
class Ch04SolutionTest {

    enum Mood { POSITIVE, NEUTRAL, NEGATIVE }

    record Sentiment(Mood mood, int score) {}

    static Sentiment sentiment(ChatClient chat, String message) {
        return chat.prompt()
                .system("Rate the customer's mood. score: 1 (very"
                        + " unhappy) to 5 (very happy).")
                .user(message)
                .call()
                .entity(Sentiment.class);
    }

    @Test
    void formatListsEveryMood() {
        var converter = new BeanOutputConverter<>(Sentiment.class);
        String format = converter.getFormat();
        for (Mood m : Mood.values()) {
            assertTrue(format.contains(m.name()), m.name());
        }
    }

    @Test
    void parsesTheModelAnswer() {
        ScriptedModel model = new ScriptedModel(
                "{\"mood\":\"NEGATIVE\",\"score\":1}");
        Sentiment s = sentiment(ChatClient.create(model),
                "Third time I write. Nobody answers!");
        assertEquals(new Sentiment(Mood.NEGATIVE, 1), s);
        System.out.println("PASS " + s);
    }
}
