package acme;

import jakarta.validation.constraints.NotBlank;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Settings that change between laptop, test and production. */
// region:props
@Validated
@ConfigurationProperties("acme.agent")
public record AgentProperties(
        @NotBlank String model,
        @NotBlank String ollamaUrl,
        Duration healthTimeout) {

    public AgentProperties {
        if (healthTimeout == null) {
            healthTimeout = Duration.ofSeconds(2);
        }
    }
}
// endregion:props
