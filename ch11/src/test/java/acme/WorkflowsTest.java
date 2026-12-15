package acme;

import static acme.ScriptedModel.say;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

class WorkflowsTest {

    @Test
    void theGateStopsTheChainBeforeTheSecondCall() {
        var model = new ScriptedModel(say("""
                {"hub":"Porto hub","cause":"belt broke",
                 "newDate":"1112-06-10","orders":["4822"]}"""));
        var chain = new IncidentNotice(ChatClient.create(model));
        var r = chain.run("Porto hub, 11 Dec 06:10: belt broke."
                + " Order 4822 is late.");
        assertThat(r.problems())
                .containsExactly("date 1112-06-10 not in report");
        assertThat(r.notice()).isNull();
        assertThat(model.received).hasSize(1);
    }

    @Test
    void anUnreadableRouteGoesToAPerson() {
        var model = new ScriptedModel(say("I think it is billing."));
        var router = new SupportRouter(ChatClient.create(model),
                SupportRouter.CLASSIFY);
        assertThat(router.answer("Why is there a fee?"))
                .isEqualTo(SupportRouter.HANDOFF);
        assertThat(model.received).hasSize(1);
    }

    @Test
    void thePlanCheckFindsWholeLinesInsteadOfIds() {
        var incidents = List.of("I-1 Porto: belt", "I-2 Faro: storm");
        var plan = new WeeklyReport.Plan(List.of(
                new WeeklyReport.Section("Hubs",
                        List.of("I-1 Porto: belt")),
                new WeeklyReport.Section("Weather",
                        List.of("I-2", "I-2"))));
        assertThat(WeeklyReport.check(plan, incidents))
                .containsExactly("unknown I-1 Porto: belt",
                        "twice I-2", "missing I-1");
    }

    @Test
    void theWriterStopsAfterMaxRounds() {
        var model = new ScriptedModel(say("Order 4822 left Porto."));
        var reviews = new ArrayList<String>();
        ReplyWriter.Reviewer never = (message, facts, reply) -> {
            reviews.add(reply);
            return List.of("be polite");
        };
        var writer = new ReplyWriter(ChatClient.create(model),
                never, 3);
        var r = writer.run("Where is 4822?", "In transit.");
        assertThat(r.ok()).isFalse();
        assertThat(r.rounds()).hasSize(3);
        assertThat(model.received).hasSize(3);
        assertThat(model.received.get(2).getContents())
                .contains("Fix these problems: [be polite]");
    }

    @Test
    void codeChecksRunBeforeTheModelReviewer() {
        var model = new ScriptedModel(say("We refund 20 € today."));
        var reviews = new ArrayList<String>();
        ReplyWriter.Reviewer counting = (message, facts, reply) -> {
            reviews.add(reply);
            return List.of();
        };
        var writer = new ReplyWriter(ChatClient.create(model),
                counting, 2);
        var r = writer.run("Where is 4822?", "In transit.");
        assertThat(r.rounds().getFirst().problems()).containsExactly(
                "mentions an amount of money",
                "no order number 4822");
        assertThat(reviews).isEmpty();
    }
}
