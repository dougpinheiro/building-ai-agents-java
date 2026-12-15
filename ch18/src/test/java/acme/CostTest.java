package acme;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.model.ChatResponse;

class CostTest {

    static Clock at(String instant) {
        return Clock.fixed(Instant.parse(instant), ZoneOffset.UTC);
    }

    @Test
    void theExactCacheAnswersTheSameQuestionOnce() {
        var cache = new ExactCache(Duration.ofHours(1),
                at("2026-12-14T10:00:00Z"));
        var calls = new int[1];
        for (var q : List.of("When is support open?",
                "when is  support open", "When is support open?")) {
            cache.answer(q, x -> "9:00 to 19:00 (call " + ++calls[0]
                    + ")");
        }
        assertThat(calls[0]).isEqualTo(1);
        assertThat(cache.hits).isEqualTo(2);
    }

    @Test
    void questionsWithNumbersAreNeverCached() {
        var cache = new ExactCache(Duration.ofHours(1),
                at("2026-12-14T10:00:00Z"));
        cache.answer("Where is order 4822?", q -> "SHIPPED");
        cache.answer("Where is order 4822?", q -> "DELIVERED");
        assertThat(cache.hits).isZero();
    }

    @Test
    void anOldAnswerExpires() {
        var clock = new TestClock("2026-12-14T10:00:00Z");
        var cache = new ExactCache(Duration.ofHours(1), clock);
        cache.answer("Do you accept MB WAY?", q -> "Yes.");
        clock.now = Instant.parse("2026-12-14T11:30:00Z");
        assertThat(cache.answer("Do you accept MB WAY?",
                q -> "Yes, and PayPal."))
                .isEqualTo("Yes, and PayPal.");
    }

    @Test
    void theRouterSendsHandbookQuestionsToTheSmallModel() {
        var calm = new Spending() {
            public boolean overSoftLimit() { return false; }
            public boolean overHardLimit() { return false; }
        };
        var router = new ModelRouter(calm);
        assertThat(router.route("When is support open?", false))
                .isEqualTo(ModelRouter.Route.SMALL);
        assertThat(router.route("Where is order 4822?", false))
                .isEqualTo(ModelRouter.Route.LARGE);
        assertThat(router.route("When is support open?", true))
                .isEqualTo(ModelRouter.Route.CACHE);
    }

    @Test
    void timingReadsOllamasMetadata() {
        var metadata = ChatResponseMetadata.builder().metadata(Map.of(
                "load-duration", Duration.ofMillis(28463),
                "prompt-eval-count", 612,
                "prompt-eval-duration", Duration.ofMillis(4585),
                "eval-count", 15,
                "eval-duration", Duration.ofMillis(1201),
                "total-duration", Duration.ofMillis(34255))).build();
        var t = Timing.of(new ChatResponse(List.of(), metadata));
        assertThat(t.toString()).isEqualTo(
                "load=28463 ms prompt=612 tok/4585 ms"
                        + " output=15 tok/1201 ms total=34255 ms");
    }
}
