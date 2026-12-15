package acme;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

/** The regression gate: real model, so only with -Deval. */
@Tag("eval")
class SupportEvalTest {

    @Test
    void theCrewPassesTheEvaluationSet() {
        var cases = EvalSet.load("/evals/support.json");
        var team = new Specialists(
                ChatClient.create(Llama.model(0.2)));
        var runner = new EvalRunner(
                r -> SpringCrews.sequence(team, r), null);

        var results = runner.run(cases, 3);
        results.stream().filter(r -> r.problem() != null)
                .forEach(r -> System.out.println(
                        r.c().id() + ": " + r.problem()));
        double[] ci = EvalRunner.passRate(results);
        long passes = results.stream()
                .filter(r -> r.problem() == null).count();
        System.out.printf("passed %d of %d, interval %.0f%%-%.0f%%%n",
                passes, results.size(), 100 * ci[0], 100 * ci[1]);

        // Fail on a clear drop, not on noise
        assertThat(ci[1]).as("upper bound of the pass rate")
                .isGreaterThanOrEqualTo(0.80);
    }
}
