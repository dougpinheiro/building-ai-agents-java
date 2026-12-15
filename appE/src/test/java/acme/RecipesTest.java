package acme;

import static acme.ScriptedModel.say;
import static acme.ScriptedModel.use;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.InMemorySessionRepository;

class RecipesTest {

    @Test
    void askSendsSystemAndUser() {
        var model = new ScriptedModel(say("Hello."));
        var answer = Recipes.ask(ChatClient.create(model), "Hi");
        assertThat(answer).isEqualTo("Hello.");
        var text = model.received.get(0).getInstructions().toString();
        assertThat(text).contains("support assistant").contains("Hi");
    }

    @Test
    void optionsReachTheModel() {
        var model = new ScriptedModel(say("ok"));
        Recipes.askWith(ChatClient.create(model), "llama3.1:8b", "Hi");
        var options = model.received.get(0).getOptions();
        assertThat(options.getModel()).isEqualTo("llama3.1:8b");
        assertThat(options.getTemperature()).isEqualTo(0.2);
    }

    @Test
    void entityReadsJson() {
        var model = new ScriptedModel(say(
                "{\"category\":\"DELIVERY\",\"orderId\":\"4822\"}"));
        var t = Recipes.triage(ChatClient.create(model),
                "Where is 4822?");
        assertThat(t).isEqualTo(
                new Recipes.Triage("DELIVERY", "4822"));
    }

    @Test
    void toolGetsCustomerFromContext() {
        var model = new ScriptedModel(
                use("getOrder", "{\"orderId\":\"4822\"}"),
                say("It ships 18 December."));
        var answer = Recipes.withTools(ChatClient.create(model),
                new Tools(), "C-17", "Where is 4822?");
        assertThat(answer).isEqualTo("It ships 18 December.");
        assertThat(model.received.get(1).getInstructions().toString())
                .contains("SHIPPED by DHL");
    }

    @Test
    void otherCustomerSeesNoOrder() {
        var model = new ScriptedModel(
                use("getOrder", "{\"orderId\":\"4822\"}"),
                say("I can't find it."));
        Recipes.withTools(ChatClient.create(model), new Tools(),
                "C-99", "Where is 4822?");
        assertThat(model.received.get(1).getInstructions().toString())
                .contains("No order 4822 for this customer.")
                .doesNotContain("DHL");
    }

    @Test
    void memoryKeepsTheFirstTurn() {
        var model = new ScriptedModel(say("Hi Ana."), say("Ana."));
        var sessions = DefaultSessionService.builder()
                .sessionRepository(
                        InMemorySessionRepository.builder().build())
                .build();
        var chat = Recipes.withMemory(ChatClient.builder(model),
                sessions);
        Recipes.turn(chat, "C-17/1", "My name is Ana.");
        Recipes.turn(chat, "C-17/1", "What is my name?");
        assertThat(model.received.get(1).getInstructions().toString())
                .contains("My name is Ana.").contains("Hi Ana.");
        Recipes.turn(chat, "C-18/1", "What is my name?");
        assertThat(model.received.get(2).getInstructions().toString())
                .doesNotContain("Ana");
    }

    @Test
    void streamGivesText() {
        var model = new ScriptedModel(say("On its way."));
        var parts = Recipes.stream(ChatClient.create(model), "Hi")
                .collectList().block();
        assertThat(String.join("", parts)).isEqualTo("On its way.");
    }

    @Test
    void cardGuardWorksForCallAndStream() {
        var model = new ScriptedModel(say("ok"));
        var chat = ChatClient.builder(model)
                .defaultAdvisors(new CardGuard()).build();
        chat.prompt().user("Card 4111 1111 1111 1111, order 4822")
                .call().content();
        chat.prompt().user("Card 4111-1111-1111-1111")
                .stream().content().blockLast();
        for (var p : model.received) {
            assertThat(p.getInstructions().toString())
                    .doesNotContain("4111").contains("[number removed]");
        }
        assertThat(model.received.get(0).getInstructions().toString())
                .contains("order 4822");
    }
}
