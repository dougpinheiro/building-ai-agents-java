package acme;

/** Exercise: when a refund request exists, our code says so. */
// region:reply
public final class RefundReply {

    private RefundReply() {
    }

    public static SupportAgent.Answer confirm(
            SupportAgent.Answer answer) {
        for (String event : answer.trace()) {
            // "refund 5100: Request R-1 created: 4.90 EUR, ..."
            int i = event.indexOf("Request ");
            if (event.startsWith("refund ") && i > 0
                    && event.contains(" created: ")) {
                String text = "I have asked for a refund. "
                        + event.substring(i);
                return new SupportAgent.Answer(text,
                        answer.outcome(), answer.trace());
            }
        }
        return answer;
    }
}
// endregion:reply
