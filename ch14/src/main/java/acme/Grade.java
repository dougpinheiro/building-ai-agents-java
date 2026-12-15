package acme;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Grades saved replies again with the checks in Tasks. */
public class Grade {

    public static void main(String[] args) throws Exception {
        Map<String, double[]> sums = new LinkedHashMap<>();
        for (var line : Files.readAllLines(Path.of(args[0]))) {
            var f = line.split("\\|", 7);
            var task = Tasks.ALL.get(Integer.parseInt(f[0]) - 1);
            var s = sums.computeIfAbsent(f[1], k -> new double[4]);
            s[0] += task.passes(f[6]) ? 1 : 0;
            s[1] += 1;
            s[2] += Integer.parseInt(f[4]);
            s[3] += Double.parseDouble(f[5]);
        }
        System.out.println("crew             right  calls  seconds");
        sums.forEach((crew, s) -> System.out.printf(
                "%-16s %2.0f/%.0f %6.1f %8.1f%n", crew, s[0], s[1],
                s[2] / s[1], s[3] / s[1]));
    }
}
