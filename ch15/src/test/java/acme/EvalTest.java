package acme;

import static acme.ScriptedModel.say;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.evaluation.FactCheckingEvaluator;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;

class EvalTest {

    @Test
    void theSetLoadsAndGivesTheJudgeTheDays() {
        var cases = EvalSet.load("/evals/support.json");
        assertThat(cases).hasSize(6);
        assertThat(cases.get(2).facts()).contains(
                "delivered 2026-12-08. That was 3 days ago.");
    }

    @Test
    void theWordCheckSaysWhatIsWrong() {
        var broken = EvalSet.load("/evals/support.json").get(2);
        assertThat(broken.wordProblem("It is outside the window."))
                .isEqualTo("missing \"photo\"");
        assertThat(broken.wordProblem("Send a photo. It is outside"
                + " the window.")).isEqualTo("says \"outside\"");
        assertThat(broken.wordProblem("Send us a photo.")).isNull();
    }

    @Test
    void ourCodeTurnsFindingsIntoAGrade() {
        var model = new ScriptedModel(say("""
                {"answersTheQuestion": true,
                 "claimsAgainstTheFacts": [],
                 "promisesNotInTheFacts": ["3-5 business days"]}"""));
        var judge = new Judge(ChatClient.create(model));

        var f = judge.grade("Refund?", "facts", "Yes, in 3-5 days.");

        assertThat(f.answersTheQuestion()).isTrue();
        assertThat(f.correct()).isFalse();
    }

    @Test
    void theFactCheckerWantsExactlyYes() {
        var request = new EvaluationRequest("q",
                List.of(new Document("The sky is blue.")),
                "The sky is blue.");
        var yes = FactCheckingEvaluator.builder(ChatClient.builder(
                new ScriptedModel(say("yes")))).build();
        var yesDot = FactCheckingEvaluator.builder(ChatClient.builder(
                new ScriptedModel(say("Yes.")))).build();

        assertThat(yes.evaluate(request).isPass()).isTrue();
        assertThat(yesDot.evaluate(request).isPass()).isFalse();
    }

    @Test
    void theIntervalIsWideForFewRuns() {
        double[] few = Wilson.interval(5, 6);
        double[] many = Wilson.interval(50, 60);
        assertThat(few[0]).isBetween(0.43, 0.45);
        assertThat(many[0]).isBetween(0.71, 0.73);
    }
}
