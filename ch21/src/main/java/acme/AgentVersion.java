package acme;

/** Everything that changes what the agent says, in one label. */
// region:version
public record AgentVersion(PromptCatalog.VersionedPrompt prompt,
        String model, String modelDigest, double temperature) {

    /** For example support-v1@3f2a9c1e+llama3.2@a80c4f17/t0.2 */
    public String label() {
        return prompt.id() + "+" + model + "@" + modelDigest
                + "/t" + temperature;
    }
}
// endregion:version
