package acme;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Prompts are files with a name; their hash is their version. */
// region:catalog
public final class PromptCatalog {

    public record VersionedPrompt(String name, String hash,
                                  String text) {
        public String id() {
            return name + "@" + hash;
        }
    }

    public static VersionedPrompt load(String name) {
        String path = "/prompts/" + name + ".st";
        try (var in = PromptCatalog.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalArgumentException(
                        "No prompt " + path);
            }
            String text = new String(in.readAllBytes(),
                    StandardCharsets.UTF_8);
            return new VersionedPrompt(name, hash(text), text);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // The first 8 hex digits of SHA-256: any edit changes them
    static String hash(String text) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d).substring(0, 8);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
    // endregion:catalog

    private PromptCatalog() {
    }
}
