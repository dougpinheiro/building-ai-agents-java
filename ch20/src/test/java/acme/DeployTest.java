package acme;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.health.contributor.Status;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.ResourceAccessException;

class DeployTest {

    private HttpServer ollama;

    // A stand-in for Ollama's /api/tags, with the models we choose
    // region:stub
    private String fakeOllama(String... models) throws Exception {
        ollama = HttpServer.create(new InetSocketAddress(0), 0);
        var names = new StringBuilder();
        for (String m : models) {
            names.append(names.isEmpty() ? "" : ",")
                    .append("{\"name\":\"").append(m).append("\"}");
        }
        byte[] body = ("{\"models\":[" + names + "]}")
                .getBytes(StandardCharsets.UTF_8);
        ollama.createContext("/api/tags", ex -> {
            ex.sendResponseHeaders(200, body.length);
            ex.getResponseBody().write(body);
            ex.close();
        });
        ollama.start();
        return "http://localhost:" + ollama.getAddress().getPort();
    }
    // endregion:stub

    @AfterEach
    void stop() {
        if (ollama != null) {
            ollama.stop(0);
        }
    }

    private static OllamaHealth health(String url, String model) {
        return new OllamaHealth(new AgentProperties(model, url,
                Duration.ofSeconds(1)));
    }

    // region:tests
    @Test
    void upWhenTheModelIsPulled() throws Exception {
        String url = fakeOllama("all-minilm:latest",
                "llama3.2:latest");
        var h = health(url, "llama3.2").health();
        assertThat(h.getStatus()).isEqualTo(Status.UP);
    }

    @Test
    void downWhenTheModelIsMissing() throws Exception {
        String url = fakeOllama("llama3.2:latest");
        var h = health(url, "llama3.1:8b").health();
        assertThat(h.getStatus()).isEqualTo(Status.DOWN);
        assertThat(h.getDetails()).containsEntry("error",
                "model not pulled");
    }

    @Test
    void downQuicklyWhenOllamaIsGone() {
        long start = System.nanoTime();
        // Nothing listens on port 9 here
        var h = health("http://localhost:9", "llama3.2").health();
        long ms = (System.nanoTime() - start) / 1_000_000;
        assertThat(h.getStatus()).isEqualTo(Status.DOWN);
        assertThat(ms).isLessThan(1500);
    }

    @Test
    void aBlankModelStopsTheStart() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        ValidationAutoConfiguration.class))
                .withUserConfiguration(Props.class)
                .withPropertyValues("acme.agent.model=",
                        "acme.agent.ollama-url=http://ollama:11434")
                .run(ctx -> assertThat(ctx).hasFailed()
                        .getFailure().rootCause()
                        .hasMessageContaining("model"));
    }

    @Test
    void anEmptyQuestionIsRejectedBeforeTheModel() throws Exception {
        var model = new ScriptedModel(ScriptedModel.say("unused"));
        var agent = new SupportAgent(ChatClient.builder(model));
        var mvc = MockMvcBuilders
                .standaloneSetup(new AskController(agent,
                        OperationsTest.rollout(0),
                        OperationsTest.metrics())).build();
        mvc.perform(post("/api/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"c1\","
                                + "\"text\":\"  \"}"))
                .andExpect(status().isBadRequest());
        assertThat(model.received).isEmpty();
        mvc.perform(post("/api/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"c1\","
                                + "\"text\":\"Can I return it?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("unused"));
    }

    @Test
    void aDeadModelServerGetsAHandOffNotAnError() throws Exception {
        ChatModel down = prompt -> {
            throw new ResourceAccessException("Connection refused");
        };
        var agent = new SupportAgent(ChatClient.builder(down));
        MockMvcBuilders.standaloneSetup(new AskController(agent,
                        OperationsTest.rollout(0),
                        OperationsTest.metrics()))
                .build()
                .perform(post("/api/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"c1\","
                                + "\"text\":\"Can I return it?\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("Retry-After", "30"))
                .andExpect(jsonPath("$.answer")
                        .value(SupportAgent.HANDOFF));
    }
    // endregion:tests

    @Configuration
    @EnableConfigurationProperties(AgentProperties.class)
    static class Props {
    }
}
