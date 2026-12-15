package acme;

import static org.assertj.core.api.Assertions.assertThat;

import acme.Plan.Action;
import acme.Plan.Step;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class Ch13SolutionTest {

    /** A question that has waited longer than the limit. */
    static boolean expired(RunState state, Instant now,
                           Duration limit) {
        if (state.status() != RunState.Status.WAITING) {
            return false;
        }
        Instant asked = Instant.parse(
                state.pending().orElseThrow().requestedAt());
        return Duration.between(asked, now).compareTo(limit) > 0;
    }

    static RunState waitingSince(String time) {
        var step = new Step(Action.CHANGE_ADDRESS, "4822", "x");
        return RunState.start("r", "ana", "Help",
                new Plan(List.of(step))).waitingFor(
                new RunState.Approval(0, 1, "Change", "fraud",
                        time, null));
    }

    @Test
    void aQuestionExpiresAfterTheLimit() {
        var day = Duration.ofHours(24);
        var now = Instant.parse("2026-12-12T10:00:00Z");
        assertThat(expired(waitingSince("2026-12-11T09:00:00Z"),
                now, day)).isTrue();
        assertThat(expired(waitingSince("2026-12-11T11:00:00Z"),
                now, day)).isFalse();
        assertThat(expired(waitingSince("2026-12-11T09:00:00Z")
                .finished(RunState.Status.DONE, "ok"), now, day))
                .isFalse();
    }
}
