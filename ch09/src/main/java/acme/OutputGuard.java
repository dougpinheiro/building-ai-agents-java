package acme;

import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.*;
import org.springframework.ai.chat.model.GuardrailRefusal;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

/** Checks the final answer before the customer sees it. */
@Component
public class OutputGuard implements CallAdvisor {

    private static final Logger log =
            LoggerFactory.getLogger(OutputGuard.class);

    /** Advisor parameter: who is asking. */
    static final String CUSTOMER = "acme.customerId";

    static final String SAFE = "Sorry, I cannot answer that "
            + "here. A person from our team will reply soon.";

    // "€25", "25 EUR", "$ 10", "30 euros"
    static final Pattern MONEY = Pattern.compile(
            "[€$]\\s?\\d|\\d\\s?(€|eur\\b|euros?\\b)",
            Pattern.CASE_INSENSITIVE);
    static final Pattern NUMBER = Pattern.compile("\\b\\d{4}\\b");

    private final Orders orders;

    public OutputGuard(Orders orders) {
        this.orders = orders;
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request,
                                         CallAdvisorChain chain) {
        var response = chain.nextCall(request);
        var chat = response.chatResponse();
        if (chat == null || GuardrailRefusal.isRefusal(chat)) {
            return response;            // nothing of the model's
        }
        String answer = chat.getResult().getOutput().getText();
        String question =
                request.prompt().getUserMessage().getText();
        Object customer = request.context().get(CUSTOMER);
        String problem = check(answer, question, customer);
        if (problem != null) {
            log.warn("Answer blocked: {}", problem);
            return Refusal.of(request, SAFE);
        }
        return response;
    }

    /** What is wrong with the answer, or null. */
    String check(String answer, String question,
                 Object customer) {
        if (answer == null) {
            return null;
        }
        if (MONEY.matcher(answer).find()) {
            return "an amount of money";
        }
        var numbers = NUMBER.matcher(answer);
        while (numbers.find()) {
            String n = numbers.group();
            boolean other = orders.find(n)
                    .filter(o -> !o.customerId().equals(customer))
                    .isPresent();
            if (other && !question.contains(n)) {
                return "order " + n + " of another customer";
            }
        }
        return null;
    }

    @Override
    public String getName() {
        return "OutputGuard";
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 120;
    }
}
