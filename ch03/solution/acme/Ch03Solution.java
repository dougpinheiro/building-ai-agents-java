package acme;

/** Exercise solution: show enough of a key to recognize it. */
public class Ch03Solution {

    static String mask(String key) {
        if (key == null || key.isBlank()) {
            return "(not set)";
        }
        if (key.length() < 12) {
            return "****";
        }
        return key.substring(0, 3) + "..."
                + key.substring(key.length() - 4);
    }

    static void expect(String input, String expected) {
        String actual = mask(input);
        if (!actual.equals(expected)) {
            throw new AssertionError(input + " -> " + actual);
        }
        System.out.println("PASS " + expected);
    }

    public static void main(String[] args) {
        expect(null, "(not set)");
        expect("  ", "(not set)");
        expect("abc123", "****");
        expect("sk-test-0000-1111-2222-9f3a", "sk-...9f3a");
        String real = System.getenv("OPENAI_API_KEY");
        System.out.println("OPENAI_API_KEY: " + mask(real));
    }
}
