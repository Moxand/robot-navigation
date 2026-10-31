package com.robotnav.benchmark;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** Benchmark en ligne de commande : affiche un tableau et écrit un CSV dans data/results/. */
public final class ConsoleBenchmark {

    private ConsoleBenchmark() {
    }

    public static void run() throws IOException {
        BenchmarkRunner.Config cfg = new BenchmarkRunner.Config();
        System.out.println("Benchmark en cours (cela peut prendre quelques dizaines de secondes)...");
        List<BenchmarkRow> rows = BenchmarkRunner.run(cfg,
                (done, total, msg) -> System.out.printf("\r[%3d%%] %-60s", 100 * done / total, msg),
                () -> false);
        System.out.println();
        System.out.printf("%-26s %-18s %8s %12s %12s %14s %10s%n", "Algorithme", "Scénario", "Trouvés",
                "Temps (ms)", "Longueur", "Explorées", "Écart %");
        for (BenchmarkRow r : rows) {
            System.out.printf(Locale.FRANCE, "%-26s %-18s %5d/%-2d %12.3f %12.2f %14.0f %10.2f%n",
                    r.algorithm(), r.scenario(), r.found(), r.maps(), r.avgMillis(),
                    r.avgLength(), r.avgExpanded(), r.gapPercent());
        }
        Path out = Path.of("data", "results", "benchmark.csv");
        Files.createDirectories(out.getParent());
        ResultExporter.writeCsv(out, rows);
        System.out.println("Résultats enregistrés dans " + out.toAbsolutePath());
    }
}
