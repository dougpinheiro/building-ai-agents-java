package acme;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import acme.Plan.Action;
import acme.Plan.Step;
import acme.RunState.Decision;
import acme.RunState.Status;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.chat.client.ChatClient;

class ApprovalTest {

    @TempDir
    Path dir;

    static final Clock NINE = Clock.fixed(
            Instant.parse("2026-12-11T09:00:00Z"), ZoneOffset.UTC);

    Orders orders;
    RunStore store;

    @BeforeEach
    void setUp() {
        orders = new Orders();
        store = new RunStore(dir);
    }

    PlanRunner runner(String reply) {
        var writer = ChatClient.create(
                new ScriptedModel(ScriptedModel.say(reply)));
        return new PlanRunner(orders, null, writer, store, NINE);
    }

    RunState started(String id, Step... steps) {
        var state = RunState.start(id, "ana", "Help",
                new Plan(List.of(steps)));
        store.save(state);
        return state;
    }

    @Test
    void aStepThatNeedsApprovalPausesTheRun() {
        var state = runner("unused").resume(started("r1",
                new Step(Action.CHECK_STATUS, "4822", ""),
                new Step(Action.CHANGE_ADDRESS, "4822",
                        "Rua Nova 1, Lisboa")));

        assertThat(state.status()).isEqualTo(Status.WAITING);
        assertThat(state.outcomes()).hasSize(1);
        assertThat(state.pending().orElseThrow().summary())
                .isEqualTo("Change the address of order 4822 from "
                        + "'Rua das Flores 12, Porto' to "
                        + "'Rua Nova 1, Lisboa'");
        assertThat(orders.find("4822").orElseThrow().address())
                .isEqualTo("Rua das Flores 12, Porto");
        assertThat(store.load("r1").orElseThrow().status())
                .isEqualTo(Status.WAITING);
    }

    @Test
    void anApprovedCorrectionIsWhatRuns() {
        runner("unused").resume(started("r2",
                new Step(Action.CHANGE_ADDRESS, "4822", "Rua Nova"),
                new Step(Action.REFUND_SHIPPING, "4822", "")));

        var end = runner("Done: refund R-501.").decide("r2",
                new Decision(true, "carla", "ok",
                        "Rua Nova 1, 1000-001 Lisboa", "t"));

        assertThat(end.status()).isEqualTo(Status.DONE);
        assertThat(orders.find("4822").orElseThrow().address())
                .isEqualTo("Rua Nova 1, 1000-001 Lisboa");
        assertThat(orders.refunds).extracting(Orders.Refund::amount)
                .containsExactly(new BigDecimal("7.90"));
        assertThat(end.approvals()).hasSize(1);   // 7.90 needs none
        assertThat(end.reply()).isEqualTo("Done: refund R-501.");
    }

    @Test
    void aRejectionEndsTheRunWithoutANewPlan() {
        runner("unused").resume(started("r3",
                new Step(Action.REFUND_SHIPPING, "4907", "")));

        // The planner is null: a new plan would fail the test
        var end = runner("Your refund was not approved.").decide(
                "r3", new Decision(false, "carla", "not late",
                        null, "t"));

        assertThat(end.status()).isEqualTo(Status.DONE);
        assertThat(end.outcomes().getLast().result())
                .isEqualTo("not approved: not late");
        assertThat(orders.refunds).isEmpty();
    }

    @Test
    void onlyAWaitingRunTakesADecision() {
        runner("Done.").resume(started("r4",
                new Step(Action.CHECK_STATUS, "4822", "")));
        assertThatThrownBy(() -> runner("x").decide("r4",
                new Decision(true, "carla", "", null, "t")))
                .hasMessage("r4 is DONE, not waiting");
    }

    @Test
    void aReplyWithAnInventedNumberIsReplaced() {
        assertThat(PlanRunner.unknownNumbers(
                "Ticket #1234 for order 4907.", "order 4907"))
                .containsExactly("1234");
        var end = runner("Your ticket is T-9999.").resume(
                started("r5", new Step(Action.CHECK_STATUS,
                        "4822", "")));
        assertThat(end.reply()).isEqualTo("Here is what we did:\n"
                + "done: order 4822 is HELD_AT_HUB");
    }
}
