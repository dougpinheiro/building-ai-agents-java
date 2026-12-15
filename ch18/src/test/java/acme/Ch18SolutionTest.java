package acme;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class Ch18SolutionTest {

    @Test
    void theBudgetDegradesThenStopsThenResetsAtMidnight() {
        // 23:30 in Lisbon (UTC+0 in December)
        var clock = new TestClock("2026-12-14T23:30:00Z");
        var budget = new DailyBudget(1.00, clock);
        var router = new ModelRouter(budget);

        budget.add(0.85);
        assertThat(router.route("Where is order 4822?", false))
                .isEqualTo(ModelRouter.Route.SMALL);
        budget.add(0.20);
        assertThat(router.route("Where is order 4822?", false))
                .isEqualTo(ModelRouter.Route.PERSON);

        clock.now = Instant.parse("2026-12-15T00:10:00Z");
        assertThat(router.route("Where is order 4822?", false))
                .isEqualTo(ModelRouter.Route.LARGE);
    }
}
