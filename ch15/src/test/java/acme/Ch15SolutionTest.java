package acme;

import static acme.ScriptedModel.say;
import static acme.ScriptedModel.use;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

class Ch15SolutionTest {

    /** The real tool, plus a record of every id it was asked. */
    static class RecordingOrderTools extends SpringOrderTools {

        final List<String> asked = new ArrayList<>();

        @Override
        public String getOrder(String id) {
            asked.add(id);
            return super.getOrder(id);
        }
    }

    @Test
    void theAgentLooksUpTheRightOrderOnce() {
        var model = new ScriptedModel(
                use("getOrder", "{\"id\":\"4822\"}"),
                say("Order 4822: SHIPPED, DHL, 2026-12-14."));
        var tools = new RecordingOrderTools();
        var team = new Specialists(ChatClient.create(model), tools);

        String facts = team.orders("Where is order 4822?");

        assertThat(tools.asked).containsExactly("4822");
        assertThat(facts).contains("SHIPPED");
    }
}
