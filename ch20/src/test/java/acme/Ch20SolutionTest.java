package acme;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collections;
import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class Ch20SolutionTest {

    static List<Long> ms(long from, long to) {
        return LongStream.rangeClosed(from, to).boxed().toList();
    }

    @Test
    void aMuchSlowerCanaryIsRolledBack() {
        var stable = ms(3000, 3039);  // p95 = 3037 ms
        assertThat(LatencyGuard.p95(stable)).isEqualTo(3037);
        // Too few canary samples: wait
        assertThat(LatencyGuard.decide(stable, ms(9000, 9009)))
                .isEqualTo(CanaryJudge.Decision.HOLD);
        // 1.3 times slower: within the limit
        assertThat(LatencyGuard.decide(stable, ms(3900, 3939)))
                .isEqualTo(CanaryJudge.Decision.HOLD);
        // 2 times slower: roll back
        assertThat(LatencyGuard.decide(stable, ms(6000, 6039)))
                .isEqualTo(CanaryJudge.Decision.ROLLBACK);
        // Order does not matter
        var shuffled = new java.util.ArrayList<>(ms(6000, 6039));
        Collections.shuffle(shuffled);
        assertThat(LatencyGuard.decide(stable, shuffled))
                .isEqualTo(CanaryJudge.Decision.ROLLBACK);
    }
}
