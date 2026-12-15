package acme;

import java.util.Map;

/**
 * Prices per million tokens. These are example numbers for the
 * book, not any provider's: put your provider's prices here.
 */
final class Prices {

    record Price(double inputPerMillion, double outputPerMillion) {

        double cost(long input, long output) {
            return (input * inputPerMillion
                    + output * outputPerMillion) / 1_000_000;
        }
    }

    static final Map<String, Price> USD = Map.of(
            "llama3.2", new Price(0.10, 0.40),
            "llama3.1:8b", new Price(0.20, 0.80));

    private Prices() {
    }
}
