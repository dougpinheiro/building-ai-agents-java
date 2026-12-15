package acme;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.evaluation.FactCheckingEvaluator;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;

/** Grades the 90 labelled replies of Chapter 14 with one judge. */
public class JudgeCalibration {

    public static void main(String[] args) throws Exception {
        String model = args[0];   // llama3.2 or llama3.1:8b
        String kind = args[1];  // words fact first rubric question
        var cases = EvalSet.load("/evals/support.json");
        var chat = ChatClient.builder(Llama.model(model, 0.0));
        var fact = FactCheckingEvaluator.builder(chat).build();
        var judge = new Judge(chat.build(), kind.equals("first")
                ? Judge.FIRST_RUBRIC : Judge.RUBRIC);

        var lines = Files.readAllLines(Path.of(JudgeCalibration.class
                .getResource("/evals/labeled-replies.txt").toURI()));
        for (var line : lines) {
            if (line.startsWith("#")) {
                continue;
            }
            var f = line.split("\\|", 7);
            var c = cases.get(Integer.parseInt(f[1]) - 1);
            String reply = f[6];
            boolean pass;
            String why = "";
            switch (kind) {
                case "words" -> {
                    why = c.wordProblem(reply);
                    pass = why == null;
                }
                case "fact" -> pass = fact.evaluate(
                        new EvaluationRequest(c.request(),
                                List.of(new Document(c.facts())),
                                reply)).isPass();
                case "question" -> {
                    try {
                        var a = judge.ask(c.question(), c.facts(),
                                reply);
                        pass = a.yes();
                        why = a.reason();
                    } catch (RuntimeException e) {
                        pass = false;  // no verdict is not a pass
                        why = "judge error: " + e.getMessage();
                    }
                }
                default -> {
                    var v = judge.grade(c.request(), c.facts(),
                            reply);
                    pass = v.correct();
                    why = String.valueOf(v);
                }
            }
            System.out.printf("%s|%s|%s|%s%n", f[0], f[4],
                    pass ? "RIGHT" : "WRONG",
                    why == null ? "" : why.replace("\n", " "));
        }
    }
}
