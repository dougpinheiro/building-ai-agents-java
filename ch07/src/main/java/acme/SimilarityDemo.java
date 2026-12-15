package acme;

import org.springframework.ai.transformers.TransformersEmbeddingModel;

/** How close are two sentences? (real embedding model) */
public class SimilarityDemo {

    public static void main(String[] args) throws Exception {
        var model = new TransformersEmbeddingModel();
        model.afterPropertiesSet();     // loads the model

        String question = "My parcel never arrived";
        String[] texts = {
            "Deliveries usually arrive within 3 working days.",
            "Refunds go back to the card you paid with.",
            "We cannot send lithium batteries by air.",
            "my parcel never arrived",
        };
        float[] q = model.embed(question);
        System.out.println("Dimensions: " + q.length);
        System.out.println("Question: " + question);
        for (String t : texts) {
            double score = cosine(q, model.embed(t));
            System.out.printf("%.2f  %s%n", score, t);
        }
    }

    static double cosine(float[] a, float[] b) {
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            na += a[i] * a[i];
            nb += b[i] * b[i];
        }
        return dot / Math.sqrt(na * nb);
    }
}
