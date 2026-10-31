package com.robotnav.benchmark;

import com.robotnav.algorithm.PathFinder;
import com.robotnav.algorithm.PathFinderFactory;
import com.robotnav.algorithm.PathResult;
import com.robotnav.algorithm.TimeBudget;
import com.robotnav.algorithm.basic.DijkstraSearch;
import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.algorithm.heuristic.Heuristics;
import com.robotnav.model.Movement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Compare les algorithmes sur une série de scénarios : temps de calcul (médiane de plusieurs
 * exécutions après échauffement du JIT), longueur du chemin, cases explorées et écart à l'optimal.
 */
public final class BenchmarkRunner {

    /** Paramètres d'une campagne de mesures. */
    public static final class Config {
        public List<int[]> sizes = new ArrayList<>(List.of(new int[]{30, 20}, new int[]{60, 40}, new int[]{120, 80}));
        public List<Double> densities = new ArrayList<>(List.of(0.15, 0.30));
        public ScenarioFactory.Type type = ScenarioFactory.Type.ALEATOIRE;
        public int mapsPerCase = 5;
        public int timedRuns = 3;
        public Movement movement = Movement.EIGHT;
        public long budgetMillis = 0;
        public long seed = 2026L;
        /** Noms des algorithmes à tester ; null = tous. */
        public Set<String> algorithms;
    }

    /** Suivi de progression. */
    public interface Progress {
        void update(int done, int total, String message);
    }

    private BenchmarkRunner() {
    }

    public static List<BenchmarkRow> run(Config cfg, Progress progress, BooleanSupplier cancelled) {
        Heuristic heuristic = Heuristics.defaultFor(cfg.movement);
        List<PathFinder> finders = new ArrayList<>();
        for (PathFinder f : PathFinderFactory.createAll()) {
            if (cfg.algorithms == null || cfg.algorithms.contains(f.name())) {
                finders.add(f);
            }
        }
        List<Double> densities = cfg.type == ScenarioFactory.Type.ALEATOIRE
                ? cfg.densities : List.of(0.0);
        int total = cfg.sizes.size() * densities.size() * cfg.mapsPerCase * Math.max(1, finders.size());
        int done = 0;
        List<BenchmarkRow> rows = new ArrayList<>();
        DijkstraSearch reference = new DijkstraSearch();

        for (int[] size : cfg.sizes) {
            for (double density : densities) {
                // Accumulateurs par algorithme
                int k = finders.size();
                double[] sumMs = new double[k];
                double[] sumLen = new double[k];
                double[] sumExp = new double[k];
                double[] sumGap = new double[k];
                int[] found = new int[k];
                int[] gapCount = new int[k];
                String label = null;

                for (int m = 0; m < cfg.mapsPerCase; m++) {
                    if (cancelled.getAsBoolean()) {
                        return rows;
                    }
                    Scenario sc = ScenarioFactory.create(cfg.type, size[0], size[1], density,
                            cfg.seed + 1000L * m + size[0]);
                    label = sc.label();
                    PathResult ref = reference.findPath(sc.grid(), sc.start(), sc.goal(), cfg.movement,
                            heuristic, TimeBudget.unlimited());
                    for (int i = 0; i < k; i++) {
                        PathFinder f = finders.get(i);
                        // Échauffement (JIT) puis mesures chronométrées
                        f.findPath(sc.grid(), sc.start(), sc.goal(), cfg.movement, heuristic,
                                TimeBudget.ofMillis(cfg.budgetMillis));
                        long[] times = new long[cfg.timedRuns];
                        PathResult last = null;
                        for (int r = 0; r < cfg.timedRuns; r++) {
                            long t0 = System.nanoTime();
                            last = f.findPath(sc.grid(), sc.start(), sc.goal(), cfg.movement, heuristic,
                                    TimeBudget.ofMillis(cfg.budgetMillis));
                            times[r] = System.nanoTime() - t0;
                        }
                        Arrays.sort(times);
                        sumMs[i] += times[times.length / 2] / 1_000_000.0;
                        sumExp[i] += last.expanded();
                        if (last.found()) {
                            found[i]++;
                            sumLen[i] += last.length();
                            if (ref.found() && ref.length() > 0) {
                                sumGap[i] += (last.length() - ref.length()) / ref.length() * 100.0;
                                gapCount[i]++;
                            }
                        }
                        done++;
                        if (progress != null) {
                            progress.update(done, total, f.name() + " — " + sc.label());
                        }
                    }
                }
                int maps = cfg.mapsPerCase;
                for (int i = 0; i < k; i++) {
                    rows.add(new BenchmarkRow(finders.get(i).name(), label, maps, found[i],
                            sumMs[i] / maps,
                            found[i] == 0 ? Double.NaN : sumLen[i] / found[i],
                            sumExp[i] / maps,
                            gapCount[i] == 0 ? Double.NaN : sumGap[i] / gapCount[i]));
                }
            }
        }
        return rows;
    }
}
