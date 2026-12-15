package acme;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

// region:props
/** acme.shop.* from application.properties, checked at start. */
@Validated
@ConfigurationProperties(prefix = "acme.shop")
public record ShopProperties(@NotBlank String name,
                             @Positive int lateAfterDays) {
}
// endregion:props
