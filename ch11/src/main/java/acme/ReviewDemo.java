package acme;

/** The same three checks, one after the other and at once. */
public class ReviewDemo {

    static final String FACTS = "Order 4822 is in transit. It "
            + "left the Porto hub on 11 Dec. No new date yet.";

    static final String REPLY = "Hello Ana, your order 4822 left "
            + "our Porto hub today. Don't worry, it will arrive "
            + "tomorrow and we will refund the shipping.";

    public static void main(String[] args) throws Exception {
        var review = new ReplyReview(Llama.chat(0.0));
        review.sequential(FACTS, REPLY);           // warm-up
        for (int i = 1; i <= 3; i++) {
            long t0 = System.currentTimeMillis();
            var seq = review.sequential(FACTS, REPLY);
            long t1 = System.currentTimeMillis();
            var par = review.parallel(FACTS, REPLY);
            long t2 = System.currentTimeMillis();
            System.out.printf("run %d: sequential %.1f s,"
                    + " parallel %.1f s%n", i,
                    (t1 - t0) / 1000.0, (t2 - t1) / 1000.0);
            if (i == 1) {
                for (int c = 0; c < seq.size(); c++) {
                    System.out.println("  "
                            + ReplyReview.CHECKS.get(c).name()
                            + ": " + par.get(c));
                }
            }
        }
    }
}
