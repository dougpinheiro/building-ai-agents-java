package acme;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Which versions run, and how much traffic the canary gets. */
@Validated
@ConfigurationProperties("acme.rollout")
public record RolloutProperties(
        @NotBlank String stablePrompt, String stableModel,
        String canaryPrompt, String canaryModel,
        @Min(0) @Max(100) int percent) {
}
