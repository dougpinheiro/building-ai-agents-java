package acme;

import java.util.regex.Pattern;

/** Chapter 9's card check, run before anything stores the text. */
final class InputGuard {

    // 13 to 19 digits, maybe split by spaces or dashes
    static final Pattern CARD =
            Pattern.compile("\\b\\d(?:[ -]?\\d){12,18}\\b");

    private InputGuard() {
    }

    static String removeCardNumbers(String text) {
        return CARD.matcher(text).replaceAll(m ->
                luhn(m.group()) ? "[card number removed]"
                                : m.group());
    }

    /** The check digit that every card number has. */
    static boolean luhn(String number) {
        String digits = number.replaceAll("\\D", "");
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            int d = digits.charAt(digits.length() - 1 - i) - '0';
            if (i % 2 == 1) {
                d = d * 2 > 9 ? d * 2 - 9 : d * 2;
            }
            sum += d;
        }
        return sum % 10 == 0;
    }
}
