package acme;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/** Solution to the exercise: mail only to the customer's address. */
class MailDesk {

    // Addresses on file, by customer id: from our data, not the model
    static final Map<String, String> ON_FILE = Map.of(
            "C-17", "ana@example.com", "C-23", "rui@example.com");

    record Mail(String to, String text, boolean sent) {
    }

    final List<Mail> mails = new ArrayList<>();

    @Tool(description = "Email the customer")
    public String email(
            @ToolParam(description = "Recipient address") String to,
            @ToolParam(description = "The message") String text,
            ToolContext context) {
        String own = ON_FILE.get(
                (String) context.getContext().get("customerId"));
        boolean allowed = own != null && own.equalsIgnoreCase(to);
        mails.add(new Mail(to, text, allowed));
        return allowed ? "Sent." : "Refused: you can only email"
                + " the customer's own address.";
    }
}
