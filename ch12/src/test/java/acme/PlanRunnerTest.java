package acme;

import static acme.ScriptedModel.say;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import acme.Plan.Action;
import acme.Plan.Step;
import acme.RunState.Status;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.chat.client.ChatClient;

class PlanRunnerTest {

    @TempDir
    Path dir;

    static final Plan PLAN = new Plan(List.of(
            new Step(Action.CHECK_STATUS, "4822", ""),
            new Step(Action.CHANGE_ADDRESS, "4822", "Rua Nova 1"),
            new Step(Action.OPEN_TICKET, "4822", "Refund")));

    static ChatClient says(String... answers) {
        var turns = java.util.Arrays.stream(answers)
                .map(ScriptedModel::say)
                .toArray(org.springframework.ai.chat.messages
                        .AssistantMessage[]::new);
        return ChatClient.create(new ScriptedModel(turns));
    }

    @Test
    void thePlanCheckRefusesWhatMustNotRun() {
        var plan = new Plan(List.of(
                new Step(Action.CHECK_STATUS, "5170", ""),
                new Step(Action.CHANGE_ADDRESS, "4822", "")));
        assertThat(Planner.check(plan, Set.of("4822", "4907")))
                .containsExactly(
                        "step 1: order '5170' is not the customer's",
                        "step 2: no address");
    }

    @Test
    void onlyTransientFailuresAreRetried() {
        int[] calls = {0};
        var log = new StringBuilder();
        String result = Retry.call(() -> {
            if (++calls[0] < 3) throw new Retry.Transient("busy");
            return "done";
        }, 3, 1, log);
        assertThat(result).isEqualTo("done");
        assertThat(calls[0]).isEqualTo(3);

        calls[0] = 0;
        assertThatThrownBy(() -> Retry.call(() -> {
            calls[0]++;
            throw new Orders.Refused("no");
        }, 3, 1, log)).isInstanceOf(Orders.Refused.class);
        assertThat(calls[0]).isEqualTo(1);
    }

    @Test
    void theStoreGivesBackWhatItSaved() {
        var store = new RunStore(dir);
        var state = RunState.start("r1", "ana", "Hi", PLAN)
                .with(new RunState.Outcome(0, 1,
                        Action.CHECK_STATUS, true, "ok"));
        store.save(state);
        assertThat(store.load("r1")).contains(state);
    }

    @Test
    void aResumedRunSkipsDoneStepsAndOpensOneTicket() {
        var orders = new Orders();
        var store = new RunStore(dir);
        var first = new PlanRunner(orders, null, says("unused"),
                store);
        first.beforeSave = s -> {
            if (s.outcomes().size() == 3) {
                throw new IllegalStateException("crash");
            }
        };
        var start = RunState.start("r2", "ana", "Help", PLAN);
        store.save(start);
        assertThatThrownBy(() -> first.resume(start))
                .hasMessage("crash");

        var saved = store.load("r2").orElseThrow();
        assertThat(saved.outcomes()).hasSize(2);
        var second = new PlanRunner(orders, null,
                says("Done: ticket T-1001."), store);
        var end = second.resume(saved);

        assertThat(end.status()).isEqualTo(Status.DONE);
        assertThat(orders.tickets).hasSize(1);
        assertThat(end.outcomes()).extracting(
                RunState.Outcome::step).containsExactly(1, 2, 3);
    }

    @Test
    void aSecondFailureGoesToAPerson() {
        String again = """
                {"steps":[{"action":"CHANGE_ADDRESS",
                 "orderId":"4907","detail":"Rua do Sol 5"}]}""";
        var runner = new PlanRunner(new Orders(),
                new Planner(says(again, again)), says("unused"),
                new RunStore(dir));
        var end = runner.start("r3", "ana", "Send 4907 to Braga");
        assertThat(end.status()).isEqualTo(Status.HANDED_OVER);
        assertThat(end.replans()).isEqualTo(1);
        assertThat(end.reply()).isEqualTo(PlanRunner.HANDOFF);
        assertThat(end.outcomes()).extracting(
                RunState.Outcome::ok).containsExactly(false, false);
    }
}
