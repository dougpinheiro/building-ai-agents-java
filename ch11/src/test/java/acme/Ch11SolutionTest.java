package acme;

import static acme.ScriptedModel.say;
import static org.assertj.core.api.Assertions.assertThat;

import acme.SupportRouter.Route;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

class Ch11SolutionTest {

    /** Ask three times; two equal answers win, else a person. */
    static Route vote(SupportRouter router, String message) {
        var votes = new ArrayList<Route>();
        for (int i = 0; i < 3; i++) {
            votes.add(router.classify(message));
        }
        Map<Route, Long> counts = votes.stream().collect(
                Collectors.groupingBy(Function.identity(),
                        Collectors.counting()));
        return counts.entrySet().stream()
                .filter(e -> e.getValue() >= 2)
                .map(Map.Entry::getKey)
                .findFirst().orElse(Route.OTHER);
    }

    static SupportRouter router(String... routes) {
        var turns = List.of(routes).stream()
                .map(r -> say("{\"route\":\"" + r + "\"}"))
                .toArray(org.springframework.ai.chat.messages
                        .AssistantMessage[]::new);
        return new SupportRouter(
                ChatClient.create(new ScriptedModel(turns)),
                SupportRouter.CLASSIFY);
    }

    @Test
    void twoOfThreeWin() {
        assertThat(vote(router("BILLING", "DELIVERY", "BILLING"),
                "Why is there a fee on my card?"))
                .isEqualTo(Route.BILLING);
    }

    @Test
    void noMajorityGoesToAPerson() {
        assertThat(vote(router("BILLING", "DELIVERY", "RETURNS"),
                "Why is there a fee on my card?"))
                .isEqualTo(Route.OTHER);
    }
}
