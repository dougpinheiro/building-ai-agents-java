package acme;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;

class RefresherTest {

    // region:tests
    @Test
    void recordsCompareByValue() {
        var a = Orders.find("4822").orElseThrow();
        var b = new Orders.Order("4822", "C-17",
                Orders.Status.SHIPPED, LocalDate.of(2026, 12, 18), 4.90);
        assertThat(a).isEqualTo(b);
        assertThatThrownBy(() -> new Orders.Order("1", "C-1",
                Orders.Status.LOST, LocalDate.now(), -1))
                .hasMessage("fee < 0");
    }

    @Test
    void streamsAndOptional() {
        assertThat(Orders.idsOf("C-17"))
                .containsExactly("4822", "5100");
        assertThat(Orders.find("9999")).isEmpty();
    }

    @Test
    void switchAndPatterns() {
        assertThat(Orders.describe(Orders.find("4907")
                .orElseThrow()))
                .isEqualTo("Order 4907\nlost; we are looking for it");
        assertThat(Replies.show(new Replies.Refused(
                "the order is not late"))).isEqualTo(
                "Sorry, the order is not late.");
    }

    @Test
    void virtualThreadsRunTheCallsTogether() throws Exception {
        long start = System.nanoTime();
        var all = Replies.lookUpAll(List.of("4822", "5100",
                "4907", "9999"));
        long ms = (System.nanoTime() - start) / 1_000_000;
        assertThat(all).hasSize(4).last().isEqualTo("No order 9999");
        assertThat(ms).isLessThan(600);  // not 4 x 200 ms
    }

    private final ApplicationContextRunner spring =
            new ApplicationContextRunner()
                    .withConfiguration(AutoConfigurations.of(
                            ValidationAutoConfiguration.class))
                    .withUserConfiguration(Config.class);

    @EnableConfigurationProperties(ShopProperties.class)
    static class Config {
        @org.springframework.context.annotation.Bean
        LateCheck lateCheck(ShopProperties p) {
            return new LateCheck(p);
        }
    }

    @Test
    void springBindsAndChecksTheProperties() {
        spring.withPropertyValues("acme.shop.name=Acme",
                        "acme.shop.late-after-days=3")
                .run(ctx -> assertThat(ctx.getBean(LateCheck.class)
                        .late(LocalDate.of(2026, 12, 5),
                                LocalDate.of(2026, 12, 11)))
                        .isTrue());
        spring.withPropertyValues("acme.shop.name=",
                        "acme.shop.late-after-days=3")
                .run(ctx -> assertThat(ctx).hasFailed());
    }
    // endregion:tests
}
