package acme;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** What the planner proposes: a short list of known actions. */
public record Plan(
        // Sent to the model in the schema: the list must end
        @ArraySchema(minItems = 1, maxItems = 4) List<Step> steps) {

    public enum Action { CHECK_STATUS, CHANGE_ADDRESS, OPEN_TICKET,
                         REFUND_SHIPPING }

    @JsonPropertyOrder({"action", "orderId", "detail"})
    public record Step(
            Action action,
            @Schema(description = "One of the customer's order "
                    + "numbers", pattern = "^[0-9]{4}$")
            String orderId,
            String detail) {}
}
