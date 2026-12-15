package acme;

/** The vote with the real model, on the hardest message. */
public class Ch11SolutionDemo {

    public static void main(String[] args) {
        var router = new SupportRouter(Llama.chat(0.8),
                SupportRouter.CLASSIFY);
        String message = "Why is there a fee on my card?";
        for (int i = 1; i <= 5; i++) {
            System.out.println("once: " + router.classify(message)
                    + "   vote: "
                    + Ch11SolutionTest.vote(router, message));
        }
    }
}
