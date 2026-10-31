package com.robotnav.benchmark;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** Export des résultats au format CSV (séparateur « ; » et virgule décimale, prêt pour Excel FR). */
public final class ResultExporter {

    private ResultExporter() {
    }

    public static void writeCsv(Path file, List<BenchmarkRow> rows) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF'); // BOM : Excel reconnaît l'UTF-8
        sb.append("Algorithme;Scénario;Cartes;Chemins trouvés;Temps moyen (ms);Longueur moyenne;")
                .append("Cases explorées (moy.);Écart à l'optimal (%)\n");
        for (BenchmarkRow r : rows) {
            sb.append(r.algorithm()).append(';')
                    .append(r.scenario()).append(';')
                    .append(r.maps()).append(';')
                    .append(r.found()).append(';')
                    .append(num(r.avgMillis(), 3)).append(';')
                    .append(num(r.avgLength(), 2)).append(';')
                    .append(num(r.avgExpanded(), 1)).append(';')
                    .append(num(r.gapPercent(), 2)).append('\n');
        }
        Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
    }

    private static String num(double v, int decimals) {
        if (Double.isNaN(v)) {
            return "";
        }
        return String.format(Locale.ROOT, "%." + decimals + "f", v).replace('.', ',');
    }
}
