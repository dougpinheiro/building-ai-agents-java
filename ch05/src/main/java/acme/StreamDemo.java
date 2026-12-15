package acme;

import java.time.Duration;
import org.springframework.ai.chat.client.ChatClient;

/** call() versus stream(): when does the customer see text? */
public class StreamDemo {

    static final String ANSWER = "Sorry for the wait! Order 4822 "
            + "is held by a carrier strike. I have asked for "
            + "express delivery, and you will get a tracking "
            + "number by email today.";

    public static void main(String[] args) {
        // About 8 words per second, a slow but realistic pace.
        Duration perWord = Duration.ofMillis(120);
        SupportChat chat = new SupportChat(
                ChatClient.builder(new ScriptedModel(perWord,
                        ANSWER, ANSWER)),
                new Sessions().sessionService());

        long start = System.nanoTime();
        String whole = chat.reply("ana", "Where is my order 4822?");
        System.out.printf("call():   nothing for %.1f s, then all"
                + " %d characters at once%n", seconds(start),
                whole.length());

        long[] first = {0};
        start = System.nanoTime();
        long t0 = start;
        chat.stream("ana", "And the tracking number?")
                .doOnNext(piece -> {
                    if (first[0] == 0) {
                        first[0] = System.nanoTime();
                    }
                })
                .blockLast();
        System.out.printf("stream(): first words after %.1f s,"
                + " last word after %.1f s%n",
                (first[0] - t0) / 1e9, seconds(start));
    }

    static double seconds(long since) {
        return (System.nanoTime() - since) / 1e9;
    }
}
