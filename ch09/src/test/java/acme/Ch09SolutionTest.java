package acme;

import static acme.ScriptedModel.say;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.*;
import reactor.core.publisher.Flux;

class Ch09SolutionTest {

    /** The output guard, also for streamed answers. */
    static class StreamingOutputGuard extends OutputGuard
            implements StreamAdvisor {

        StreamingOutputGuard(Orders orders) {
            super(orders);
        }

        @Override
        public Flux<ChatClientResponse> adviseStream(
                ChatClientRequest request, StreamAdvisorChain chain) {
            return chain.nextStream(request).collectList()
                    .flatMapMany(parts -> {
                        String answer = text(parts);
                        String problem = check(answer,
                                request.prompt().getUserMessage()
                                        .getText(),
                                request.context().get(CUSTOMER));
                        return problem == null
                                ? Flux.fromIterable(parts)
                                : Flux.just(Refusal.of(request,
                                        SAFE));
                    });
        }

        static String text(List<ChatClientResponse> parts) {
            var all = new StringBuilder();
            for (var p : parts) {
                var chat = p.chatResponse();
                if (chat != null && chat.getResult() != null) {
                    String t = chat.getResult().getOutput()
                            .getText();
                    all.append(t == null ? "" : t);
                }
            }
            return all.toString();
        }
    }

    String stream(OutputGuard guard, String answer) {
        var chat = ChatClient.builder(new ScriptedModel(say(answer)))
                .defaultAdvisors(guard).build();
        return String.join("", chat.prompt()
                .user("Order 4822 is late. I want my money back.")
                .advisors(a -> a.param(OutputGuard.CUSTOMER, "ana"))
                .stream().content().collectList().block());
    }

    @Test
    void checksStreamedAnswers() {
        var orders = new Orders();
        String bad = "I have refunded 25 EUR to your card.";
        String good = "A person will look at your refund today.";
        String before = stream(new OutputGuard(orders), bad);
        String after = stream(new StreamingOutputGuard(orders), bad);
        String fine = stream(new StreamingOutputGuard(orders), good);
        System.out.println("OutputGuard:          " + before);
        System.out.println("StreamingOutputGuard: " + after);
        System.out.println("Allowed answer:       " + fine);
        assertThat(before).isEqualTo(bad);
        assertThat(after).isEqualTo(OutputGuard.SAFE);
        assertThat(fine).isEqualTo(good);
    }
}
