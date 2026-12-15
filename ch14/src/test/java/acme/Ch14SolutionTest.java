package acme;

import static acme.ScriptedModel.use;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;

class Ch14SolutionTest {

    static class BudgetExceeded extends RuntimeException {
        BudgetExceeded(int limit) {
            super("the crew used its " + limit + " model calls");
        }
    }

    /** One budget for the whole crew: every agent shares it. */
    static class CallBudget implements ChatModel {

        private final ChatModel model;
        private final int limit;
        private int used;

        CallBudget(ChatModel model, int limit) {
            this.model = model;
            this.limit = limit;
        }

        @Override
        public synchronized ChatResponse call(Prompt prompt) {
            if (used == limit) {
                throw new BudgetExceeded(limit);
            }
            used++;
            return model.call(prompt);
        }

        @Override
        public ChatOptions getOptions() {
            return model.getOptions();
        }
    }

    @Test
    void aCrewStopsWhenItsBudgetIsSpent() {
        // A model that never stops asking for the tool
        var model = new ScriptedModel(
                use("getOrder", "{\"id\":\"4822\"}"));
        var chat = ChatClient.create(new CallBudget(model, 5));
        var team = new Specialists(chat);

        assertThatThrownBy(() -> team.orders("Where is 4822?"))
                .isInstanceOf(BudgetExceeded.class);
        assertThat(model.received).hasSize(5);
    }
}
