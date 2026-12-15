package acme;

import java.util.List;
import java.util.regex.Pattern;

/** Handbook questions, each with what a right answer must say. */
record Faq(String question, Pattern mustSay) {

    static Faq of(String question, String regex) {
        return new Faq(question, Pattern.compile(regex,
                Pattern.CASE_INSENSITIVE | Pattern.DOTALL));
    }

    boolean right(String answer) {
        return answer != null && mustSay.matcher(answer).find();
    }

    static final List<Faq> ALL = List.of(
            of(LatencyProbe.QUESTIONS.get(0), "5 (to|-|and) 8"),
            of(LatencyProbe.QUESTIONS.get(1), "before"),
            of(LatencyProbe.QUESTIONS.get(2), "shipping fee"),
            of(LatencyProbe.QUESTIONS.get(3), "(cannot|can't|can not"
                    + "|not .*return)"),
            of(LatencyProbe.QUESTIONS.get(4), "7 days.*photo"
                    + "|photo.*7 days"),
            of(LatencyProbe.QUESTIONS.get(5), "\\byes\\b|we accept"),
            of(LatencyProbe.QUESTIONS.get(6), "9(:00)?.*19(:00)?"),
            of(LatencyProbe.QUESTIONS.get(7), "1 (to|-|and) 2"),
            of(LatencyProbe.QUESTIONS.get(8), "manufacturer"),
            of(LatencyProbe.QUESTIONS.get(9), "(cannot|can't|can not"
                    + "|not able|unable)"));
}
