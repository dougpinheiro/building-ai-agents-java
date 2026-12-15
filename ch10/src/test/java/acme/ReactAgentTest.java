package acme;

import static acme.ScriptedModel.say;
import static acme.ScriptedModel.use;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ReactAgentTest {

    final Orders orders = new Orders();

    ReactAgent agent(ScriptedModel model, int maxSteps) {
        return new ReactAgent(model, ReactAgent.INSTRUCTIONS,
                maxSteps, new OrderTools(orders),
                new OrderList(orders));
    }

    @Test
    void recordsEachStepAndTheAnswer() {
        var model = new ScriptedModel(
                use("listMyOrders", "{}"),
                use("getOrderStatus", "{\"orderId\":\"4822\"}"),
                say("Order 4822 is late."));
        var run = agent(model, 5).run("ana", "Anything late?");
        assertThat(run.stop()).isEqualTo("answer");
        assertThat(run.steps()).extracting(ReactAgent.Step::tool)
                .containsExactly("listMyOrders", "getOrderStatus");
        assertThat(run.steps().getFirst().result())
                .isEqualTo("[\"4822\",\"4907\"]");
        assertThat(run.modelCalls()).isEqualTo(3);
    }

    @Test
    void stopsAtTheStepLimit() {
        var model = new ScriptedModel(
                use("getOrderStatus", "{\"orderId\":\"4822\"}"),
                use("getOrderStatus", "{\"orderId\":\"4907\"}"),
                use("listMyOrders", "{}"));
        var run = agent(model, 2).run("ana", "Anything late?");
        assertThat(run.stop()).isEqualTo("step limit");
        assertThat(run.answer()).isEqualTo(ReactAgent.HANDOFF);
        assertThat(run.steps()).hasSize(2);
    }

    @Test
    void stopsWhenTheModelRepeatsACall() {
        var model = new ScriptedModel(
                use("getOrderStatus", "{\"orderId\":\"4822\"}"));
        var run = agent(model, 5).run("ana", "Where is 4822?");
        assertThat(run.stop()).isEqualTo("repeated call");
        assertThat(run.steps()).hasSize(1);
        assertThat(run.modelCalls()).isEqualTo(2);
    }
}
