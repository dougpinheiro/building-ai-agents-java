package acme;

import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.rag.advisor.*;
import org.springframework.ai.rag.generation.augmentation.*;
import org.springframework.ai.rag.retrieval.search.*;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;

/** Answers questions from Acme's help centre, and only from it. */
@Service
public class HelpDesk {

    public record Answer(String text, List<String> sources) {}

    static final String INSTRUCTIONS =
            "You are the support assistant of Acme Logistics. "
            + "Be polite and brief.";

    private final ChatClient chat;

    public HelpDesk(ChatClient.Builder builder, VectorStore store,
                    TaskExecutor executor) {
        var retriever = VectorStoreDocumentRetriever.builder()
                .vectorStore(store)
                .topK(3)
                .similarityThreshold(0.40)
                .build();
        var rag = RetrievalAugmentationAdvisor.builder()
                .documentRetriever(retriever)
                .queryAugmenter(ContextualQueryAugmenter.builder()
                        .allowEmptyContext(false).build())
                .taskExecutor(executor)  // stops with the application
                .build();
        this.chat = builder.defaultSystem(INSTRUCTIONS)
                .defaultAdvisors(rag)
                .build();
    }

    public Answer ask(String question) {
        var response = chat.prompt().user(question)
                .call().chatResponse();
        List<Document> used = response.getMetadata().getOrDefault(
                RetrievalAugmentationAdvisor.DOCUMENT_CONTEXT,
                List.of());
        var sources = used.stream()
                .map(d -> d.getMetadata().get("source") + " | "
                        + d.getMetadata().get("title"))
                .toList();
        return new Answer(response.getResult().getOutput().getText(),
                sources);
    }
}
