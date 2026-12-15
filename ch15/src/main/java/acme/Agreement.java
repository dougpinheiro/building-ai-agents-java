package acme;

import java.nio.file.Files;
import java.nio.file.Path;

/** Compares a judge's verdicts with the human labels. */
public class Agreement {

    public static void main(String[] args) throws Exception {
        System.out.println(
                "judge                  agree  missed  false alarms");
        for (var arg : args) {
            // "a.txt+b.txt": a reply passes only if both passed it
            var files = arg.split("\\+");
            var first = Files.readAllLines(Path.of(files[0]));
            var second = files.length > 1
                    ? Files.readAllLines(Path.of(files[1])) : first;
            int agree = 0, missed = 0, alarms = 0, wrong = 0, n = 0;
            for (int i = 0; i < first.size(); i++) {
                var f = first.get(i).split("\\|", 4);
                var g = second.get(i).split("\\|", 4);
                boolean human = f[1].equals("RIGHT");
                boolean judge = f[2].equals("RIGHT")
                        && g[2].equals("RIGHT");
                n++;
                wrong += human ? 0 : 1;
                agree += human == judge ? 1 : 0;
                missed += !human && judge ? 1 : 0;   // wrong, passed
                alarms += human && !judge ? 1 : 0;   // right, failed
            }
            String name = arg.replaceAll("[^+]*judge-", "")
                    .replace(".txt", "");
            System.out.printf("%-22s %2d/%d  %2d/%d   %2d/%d%n", name,
                    agree, n, missed, wrong, alarms, n - wrong);
        }
    }
}
