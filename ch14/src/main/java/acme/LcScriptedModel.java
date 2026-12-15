package acme;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import java.util.ArrayList;
import java.util.List;

/** A fake LangChain4j model: prepared answers, and a record. */
public class LcScriptedModel implements ChatModel {

    private final List<String> answers;
    public final List<ChatRequest> received = new ArrayList<>();

    public LcScriptedModel(String... answers) {
        this.answers = List.of(answers);
    }

    @Override
    public ChatResponse doChat(ChatRequest request) {
        received.add(request);
        int i = Math.min(received.size(), answers.size()) - 1;
        return ChatResponse.builder()
                .aiMessage(AiMessage.from(answers.get(i)))
                .build();
    }
}
