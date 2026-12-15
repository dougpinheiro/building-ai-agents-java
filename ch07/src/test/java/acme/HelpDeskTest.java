package acme;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.transformers.TransformersEmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.core.task.SyncTaskExecutor;

/** Real embeddings, an in-memory store, a scripted chat model. */
class HelpDeskTest {

    static SimpleVectorStore store;

    @BeforeAll
    static void loadHelpCentre() throws Exception {
        var embeddings = new TransformersEmbeddingModel();
        embeddings.afterPropertiesSet();
        store = SimpleVectorStore.builder(embeddings).build();
        store.add(new HelpCentre().load());
    }

    final ScriptedModel model = new ScriptedModel("OK");
    final HelpDesk desk = new HelpDesk(ChatClient.builder(model),
            store, new SyncTaskExecutor());

    String sent() {
        return model.received.get(0).getUserMessage().getText();
    }

    @Test
    void findsTheRightSectionForOtherWords() {
        var answer = desk.ask("My parcel is a week late, what now?");
        assertEquals("delivery.md | Late parcels",
                answer.sources().get(0));
        assertTrue(sent().contains("ask the carrier to trace it"));
    }

    @Test
    void sendsNoContextForAnOffTopicQuestion() {
        var answer = desk.ask("What's the weather in Lisbon?");
        assertTrue(answer.sources().isEmpty());
        assertTrue(sent().contains("outside your knowledge base"));
    }

    @Test
    void returnsTheModelsText() {
        assertEquals("OK", desk.ask("Can I return a lamp?").text());
    }

    @Test
    void givesTheSameIdsOnEveryLoad() throws Exception {
        var first = new HashSet<String>();
        var second = new HashSet<String>();
        new HelpCentre().load().forEach(d -> first.add(d.getId()));
        new HelpCentre().load().forEach(d -> second.add(d.getId()));
        assertEquals(10, first.size());
        assertEquals(first, second);
    }
}
