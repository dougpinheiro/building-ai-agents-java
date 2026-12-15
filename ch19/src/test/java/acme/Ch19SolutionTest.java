package acme;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;

class Ch19SolutionTest {

    @Test
    void warmUpCallsTheModelOnceAndSurvivesAFailure() {
        var model = new ScriptedModel(ScriptedModel.say("ready"));
        new Warmup(model).run(null);
        assertThat(model.received).hasSize(1);

        ChatModel broken = new ChatModel() {
            @Override
            public ChatResponse call(Prompt prompt) {
                throw new IllegalStateException("connection refused");
            }
        };
        assertThatNoException()
                .isThrownBy(() -> new Warmup(broken).run(null));
    }
}
