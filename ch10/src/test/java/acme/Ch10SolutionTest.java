package acme;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class Ch10SolutionTest {

    static final Pattern NUMBER = Pattern.compile("\\d{4,}");

    /** Numbers in the answer that nobody gave the model. */
    static Set<String> unseenOrderNumbers(String question,
                                          ReactAgent.Run run) {
        var seen = new StringBuilder(question);
        run.steps().forEach(s -> seen.append(' ').append(s.result()));
        var unseen = new TreeSet<String>();
        var m = NUMBER.matcher(run.answer());
        while (m.find()) {
            if (!seen.toString().contains(m.group())) {
                unseen.add(m.group());
            }
        }
        return unseen;
    }

    @Test
    void findsNumbersThatNoToolReturned() {
        var refused = new ReactAgent.Step(1, "getOrderStatus",
                "{\"orderId\":\"5170\"}",
                "No order 5170 for this customer.");
        var invented = new ReactAgent.Run(
                "Order #1234 shipped, #5678 is in transit.",
                "answer", List.of(refused), 2, 0);
        var grounded = new ReactAgent.Run(
                "I cannot find order 5170 for your account.",
                "answer", List.of(refused), 2, 0);
        String q = "Where is order 5170?";
        System.out.println("Invented answer: "
                + unseenOrderNumbers(q, invented));
        System.out.println("Grounded answer: "
                + unseenOrderNumbers(q, grounded));
        assertThat(unseenOrderNumbers(q, invented))
                .containsExactly("1234", "5678");
        assertThat(unseenOrderNumbers(q, grounded)).isEmpty();
    }
}
