package acme;

import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.*;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

/** Checks the customer's message before the model sees it. */
@Component
public class InputGuard implements CallAdvisor {

    private static final Logger log =
            LoggerFactory.getLogger(InputGuard.class);

    static final int MAX_CHARS = 1000;

    // 13 to 19 digits, maybe split by spaces or dashes
    static final Pattern CARD =
            Pattern.compile("\\b\\d(?:[ -]?\\d){12,18}\\b");

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request,
                                         CallAdvisorChain chain) {
        String text = request.prompt().getUserMessage().getText();
        if (text.length() > MAX_CHARS) {
            log.info("Refused: {} characters", text.length());
            return Refusal.of(request, "Please keep your message "
                    + "under " + MAX_CHARS + " characters.");
        }
        String clean = removeCardNumbers(text);
        if (!clean.equals(text)) {
            log.info("Removed a card number");
            var prompt = request.prompt().augmentUserMessage(
                    m -> m.mutate().text(clean).build());
            request = request.mutate().prompt(prompt).build();
        }
        return chain.nextCall(request);
    }

    static String removeCardNumbers(String text) {
        return CARD.matcher(text).replaceAll(m ->
                luhn(m.group()) ? "[card number removed]"
                                : m.group());
    }

    /** The check digit that every card number has. */
    static boolean luhn(String number) {
        String digits = number.replaceAll("\\D", "");
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            int d = digits.charAt(digits.length() - 1 - i) - '0';
            if (i % 2 == 1) {
                d = d * 2 > 9 ? d * 2 - 9 : d * 2;
            }
            sum += d;
        }
        return sum % 10 == 0;
    }

    @Override
    public String getName() {
        return "InputGuard";
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 100;
    }
}
