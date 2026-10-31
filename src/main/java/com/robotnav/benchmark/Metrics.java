package com.robotnav.benchmark;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/** Mise en forme des lignes de résultats en matrices (séries x catégories) pour les graphiques. */
public final class Metrics {

    private Metrics() {
    }

    public static List<String> scenarios(List<BenchmarkRow> rows) {
        Set<String> set = new LinkedHashSet<>();
        for (BenchmarkRow r : rows) {
            set.add(r.scenario());
        }
        return new ArrayList<>(set);
    }

    public static List<String> algorithms(List<BenchmarkRow> rows) {
        Set<String> set = new LinkedHashSet<>();
        for (BenchmarkRow r : rows) {
            set.add(r.algorithm());
        }
        return new ArrayList<>(set);
    }

    /** Matrice [algorithme][scénario] d'une métrique ; NaN si absente. */
    public static double[][] matrix(List<BenchmarkRow> rows, ToDoubleFunction<BenchmarkRow> metric) {
        List<String> algos = algorithms(rows);
        List<String> scens = scenarios(rows);
        double[][] m = new double[algos.size()][scens.size()];
        for (double[] row : m) {
            java.util.Arrays.fill(row, Double.NaN);
        }
        for (BenchmarkRow r : rows) {
            m[algos.indexOf(r.algorithm())][scens.indexOf(r.scenario())] = metric.applyAsDouble(r);
        }
        return m;
    }
}
