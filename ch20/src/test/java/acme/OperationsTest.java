package acme;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class OperationsTest {

    static AgentVersion v1() {
        return new AgentVersion(PromptCatalog.load("support-v1"),
                "llama3.2", "a80c4f17", 0.2);
    }

    static AgentVersion v2() {
        return new AgentVersion(PromptCatalog.load("support-v2"),
                "llama3.2", "a80c4f17", 0.2);
    }

    static Rollout rollout(int percent) {
        return new Rollout(v1(), v2(), percent);
    }

    static SimpleMeterRegistry registry = new SimpleMeterRegistry();

    static VersionMetrics metrics() {
        return new VersionMetrics(registry);
    }

    // region:tests
    @Test
    void anyEditToAPromptChangesItsVersion() {
        var p = PromptCatalog.load("support-v1");
        assertThat(p.hash()).hasSize(8)
                .isEqualTo(PromptCatalog.hash(p.text()));
        assertThat(PromptCatalog.hash(p.text() + " "))
                .isNotEqualTo(p.hash());
        assertThat(v1().label()).startsWith("support-v1@")
                .endsWith("+llama3.2@a80c4f17/t0.2");
    }

    @Test
    void aCustomerKeepsTheirVersionAndTheShareIsRight() {
        var r = rollout(25);
        assertThat(r.choose("c042")).isSameAs(r.choose("c042"));
        long canary = java.util.stream.IntStream.range(0, 1000)
                .filter(i -> r.choose("c" + i) == r.canary())
                .count();
        assertThat(canary).isBetween(200L, 300L);
        r.setPercent(0);  // the kill switch
        assertThat(java.util.stream.IntStream.range(0, 1000)
                .noneMatch(i -> r.choose("c" + i) == r.canary()))
                .isTrue();
        assertThatThrownBy(() -> r.setPercent(150))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theJudgeWaitsRollsBackAndPromotes() {
        assertThat(CanaryJudge.decide(10, 60, 9, 10))
                .isEqualTo(CanaryJudge.Decision.HOLD);
        assertThat(CanaryJudge.decide(10, 60, 12, 20))
                .isEqualTo(CanaryJudge.Decision.ROLLBACK);
        assertThat(CanaryJudge.decide(7, 60, 6, 60))
                .isEqualTo(CanaryJudge.Decision.HOLD);
        assertThat(CanaryJudge.decide(14, 60, 6, 60))
                .isEqualTo(CanaryJudge.Decision.PROMOTE);
    }

    @Test
    void liveChecksNeedNoAnswerKey() {
        assertThat(ReplyCheck.suspect(
                "{\"name\": \"getOrder\", \"parameters\": {}}"))
                .isEqualTo("tool call as text");
        assertThat(ReplyCheck.suspect(
                "I can offer you a store credit."))
                .isEqualTo("offers \"store credit\"");
        assertThat(ReplyCheck.suspect(
                "Order 4822 shipped with DHL.")).isNull();
    }

    @Test
    void theReplyNamesItsVersionAndIsCounted() throws Exception {
        var model = new ScriptedModel(
                ScriptedModel.say("I can give you a voucher."));
        var agent = new SupportAgent(ChatClient.builder(model));
        var r = rollout(100);
        MockMvcBuilders.standaloneSetup(
                        new AskController(agent, r, metrics()))
                .build()
                .perform(post("/api/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"c7\","
                                + "\"text\":\"Can I return it?\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Agent-Version",
                        r.canary().label()));
        assertThat(registry.get("acme.agent.replies")
                .tag("version", r.canary().prompt().id())
                .tag("outcome", "suspect").counter().count())
                .isEqualTo(1.0);
    }

    @Test
    void theEndpointMovesTheDial() {
        var r = rollout(10);
        var endpoint = new RolloutEndpoint(r);
        assertThat(endpoint.percent(0)).containsEntry("percent", 0);
        assertThat(r.percent()).isZero();
    }
    // endregion:tests
}
