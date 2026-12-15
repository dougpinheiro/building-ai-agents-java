package acme;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class RolloutConfig {

    // region:config
    @Bean
    Rollout rollout(RolloutProperties r, AgentProperties agent) {
        var stable = version(r.stablePrompt(), r.stableModel(),
                agent);
        var canary = r.canaryPrompt() == null
                || r.canaryPrompt().isBlank() ? null
                : version(r.canaryPrompt(), r.canaryModel(), agent);
        return new Rollout(stable, canary, r.percent());
    }

    static AgentVersion version(String prompt, String model,
                                AgentProperties agent) {
        String m = model == null || model.isBlank()
                ? agent.model() : model;
        return new AgentVersion(PromptCatalog.load(prompt), m,
                ModelDigests.of(agent.ollamaUrl(), m), 0.2);
    }
    // endregion:config
}
