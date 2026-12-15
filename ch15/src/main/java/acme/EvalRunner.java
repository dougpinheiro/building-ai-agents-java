package acme;

import java.util.List;
import java.util.function.Function;
import org.springframework.ai.chat.client.ChatClient;

/** Runs a crew on every case of the set, a few times each. */
public class EvalRunner {

    record Result(EvalCase c, String reply, String problem) {
    }

    private final Function<String, String> crew;
    private final Judge judge;  // null: word checks only

    EvalRunner(Function<String, String> crew, Judge judge) {
        this.crew = crew;
        this.judge = judge;
    }

    List<Result> run(List<EvalCase> cases, int times) {
        var results = new java.util.ArrayList<Result>();
        for (var c : cases) {
            for (int i = 0; i < times; i++) {
                String reply = crew.apply(c.request());
                String problem = c.wordProblem(reply);
                if (problem == null && judge != null) {
                    problem = askJudge(c, reply);
                }
                results.add(new Result(c, reply, problem));
            }
        }
        return results;
    }

    /** Only replies that pass the words reach the judge. */
    private String askJudge(EvalCase c, String reply) {
        try {
            var a = judge.ask(c.question(), c.facts(), reply);
            return a.yes() ? null : "judge: " + a.reason();
        } catch (RuntimeException e) {
            return "judge gave no verdict";
        }
    }

    static double[] passRate(List<Result> results) {
        int passes = (int) results.stream()
                .filter(r -> r.problem() == null).count();
        return Wilson.interval(passes, results.size());
    }

    public static void main(String[] args) {
        int times = args.length > 0 ? Integer.parseInt(args[0]) : 3;
        var cases = EvalSet.load("/evals/support.json");
        var chat = ChatClient.create(Llama.model(0.2));
        var team = new Specialists(chat);
        var judge = new Judge(ChatClient.create(
                Llama.model("llama3.1:8b", 0.0)));
        var runner = new EvalRunner(
                r -> SpringCrews.sequence(team, r), judge);

        var results = runner.run(cases, times);
        for (var r : results) {
            System.out.printf("%-13s %s%n", r.c().id(),
                    r.problem() == null ? "PASS" : r.problem());
            if (r.problem() != null) {
                System.out.println("  reply: " + r.reply());
            }
        }
        long passes = results.stream()
                .filter(r -> r.problem() == null).count();
        double[] ci = passRate(results);
        System.out.printf("passed %d of %d, 95%% interval %.0f%%"
                + " to %.0f%%%n", passes, results.size(),
                100 * ci[0], 100 * ci[1]);
    }
}
