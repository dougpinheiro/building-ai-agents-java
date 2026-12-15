package acme;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.ai.chat.client.AdvisorParams;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.*;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.*;
import org.springframework.ai.support.ToolCallbacks;

/** The agent loop of Chapter 1, with a real model as the brain. */
public class ReactAgent {

    static final String INSTRUCTIONS =
            "You are the support assistant of Acme Logistics. "
            + "Be polite and brief. Use the tools to look up "
            + "orders; never guess a status or a date.";

    /** What we added after watching the first runs. */
    static final String BETTER = INSTRUCTIONS
            + " If the customer gives no order number, call "
            + "listMyOrders first. Answer in plain text, in at most "
            + "three sentences. Never say you did something that "
            + "no tool did.";

    static final String HANDOFF = "Sorry, I could not finish "
            + "that. A person from our team will reply soon.";

    /** One act-and-observe step of the loop. */
    public record Step(int number, String tool, String arguments,
                       String result) {}

    /** What happened while answering one question. */
    public record Run(String answer, String stop, List<Step> steps,
                      int modelCalls, long millis) {}

    private final ChatClient chat;
    private final Object[] tools;
    private final String instructions;
    private final int maxSteps;
    private boolean nudge;
    private final ToolCallingManager manager =
            ToolCallingManager.builder().build();

    public ReactAgent(ChatModel model, String instructions,
                      int maxSteps, Object... tools) {
        this.chat = ChatClient.create(model);
        this.tools = tools;
        this.instructions = instructions;
        this.maxSteps = maxSteps;
    }

    /** Send a tool call written as text back to the model, once. */
    public ReactAgent nudgeTextToolCalls() {
        this.nudge = true;
        return this;
    }

    static boolean looksLikeToolCall(String text) {
        return text != null && text.contains("{\"name\":");
    }

    public Run run(String customerId, String question) {
        long start = System.currentTimeMillis();
        var options = ToolCallingChatOptions.builder()
                .toolCallbacks(ToolCallbacks.from(tools))
                .toolContext(Map.of("customerId", customerId));
        List<Message> messages = List.of(
                new SystemMessage(instructions),
                new UserMessage(question));
        List<Step> steps = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int calls = 0;
        boolean nudged = false;

        while (true) {
            // Think: the model answers or asks for tools
            ChatResponse response = chat.prompt()
                    .messages(messages)
                    .options(options)
                    // we run the tools ourselves, below
                    .advisors(AdvisorParams
                            .toolCallingAdvisorAutoRegister(false))
                    .call()
                    .chatResponse();
            calls++;
            AssistantMessage said = response.getResult().getOutput();
            if (!response.hasToolCalls() && nudge && !nudged
                    && looksLikeToolCall(said.getText())) {
                nudged = true;
                messages = new ArrayList<>(messages);
                messages.add(said);
                messages.add(new UserMessage("You wrote a tool "
                        + "call as text. Call the tool instead."));
                continue;
            }
            if (!response.hasToolCalls()) {
                return finish(said.getText(), "answer", steps,
                        calls, start);
            }
            for (var call : said.getToolCalls()) {
                // The same call again will not give a new result
                if (!seen.add(call.name() + call.arguments())) {
                    return finish(HANDOFF, "repeated call", steps,
                        calls, start);
                }
            }
            if (steps.size() >= maxSteps) {
                return finish(HANDOFF, "step limit", steps,
                        calls, start);
            }
            // Act: run the tools. Observe: add the results
            var result = manager.executeToolCalls(
                    new Prompt(messages, options.build()), response);
            var history = result.conversationHistory();
            var observed = (ToolResponseMessage) history.getLast();
            for (var r : observed.getResponses()) {
                var call = said.getToolCalls().stream()
                        .filter(c -> c.id().equals(r.id()))
                        .findFirst().orElseThrow();
                steps.add(new Step(steps.size() + 1, r.name(),
                        call.arguments(), r.responseData()));
            }
            messages = history;
        }
    }

    private static Run finish(String answer, String stop,
                              List<Step> steps, int calls,
                              long start) {
        return new Run(answer, stop, steps, calls,
                System.currentTimeMillis() - start);
    }
}
