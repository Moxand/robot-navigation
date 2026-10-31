package com.robotnav.algorithm.incremental;

import com.robotnav.algorithm.IncrementalPathFinder;
import com.robotnav.algorithm.PathResult;
import com.robotnav.algorithm.PathUtil;
import com.robotnav.algorithm.SearchStatus;
import com.robotnav.algorithm.TimeBudget;
import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.algorithm.structure.BinaryHeap;
import com.robotnav.algorithm.structure.IntList;
import com.robotnav.model.Grid;
import com.robotnav.model.Movement;
import com.robotnav.model.Position;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * D* Lite (Koenig &amp; Likhachev) : recherche inversée (de la destination vers le robot) qui
 * conserve ses valeurs g/rhs. Quand un obstacle apparaît ou disparaît, seules les cases
 * affectées sont mises à jour : la replanification est bien plus rapide qu'un recalcul complet.
 */
public final class DStarLite implements IncrementalPathFinder {

    private static final double INF = Double.POSITIVE_INFINITY;
    /** Tolérance pour comparer des clés flottantes mathématiquement égales (sommes de 1 et de √2). */
    private static final double EPS = 1e-9;

    private Grid grid;
    private Movement movement;
    private Heuristic heuristic;
    private int n = -1;
    private int start;
    private int lastStart;
    private int goal;
    private double km;
    private double[] g = new double[0];
    private double[] rhs = new double[0];
    private BinaryHeap queue;

    private final IntList log = new IntList(256);
    private final int[] nbA = new int[8];
    private final double[] ncA = new double[8];
    private final int[] nbB = new int[8];
    private final double[] ncB = new double[8];
    private boolean firstCompute;

    @Override
    public String name() {
        return "D* Lite";
    }

    @Override
    public String description() {
        return "Replanification incrémentale : ne recalcule que ce que les changements d'obstacles affectent.";
    }

    @Override
    public boolean guaranteesOptimal() {
        return true;
    }

    // ------------------------------------------------------------------ API stateless

    @Override
    public PathResult findPath(Grid gr, Position startPos, Position goalPos, Movement mv,
                               Heuristic h, TimeBudget budget) {
        long t0 = System.nanoTime();
        if (!PathUtil.endpointsValid(gr, startPos, goalPos)) {
            return PathResult.empty(SearchStatus.AUCUN_CHEMIN, System.nanoTime() - t0,
                    "Départ ou arrivée invalide");
        }
        initialize(gr, startPos, goalPos, mv, h);
        PathResult r = compute(budget);
        return new PathResult(r.status(), r.path(), r.length(), r.expanded(),
                System.nanoTime() - t0, r.explored(), r.info());
    }

    // ------------------------------------------------------------------ API incrémentale

    @Override
    public void initialize(Grid gr, Position startPos, Position goalPos, Movement mv, Heuristic h) {
        this.grid = gr;
        this.movement = mv;
        this.heuristic = h;
        int size = gr.size();
        if (size != n) {
            n = size;
            g = new double[n];
            rhs = new double[n];
            queue = new BinaryHeap(n);
        } else {
            queue.clear();
        }
        Arrays.fill(g, INF);
        Arrays.fill(rhs, INF);
        km = 0;
        start = gr.index(startPos);
        lastStart = start;
        goal = gr.index(goalPos);
        rhs[goal] = 0;
        queue.push(goal, key1(goal), key2(goal));
        firstCompute = true;
    }

    @Override
    public void notifyStart(Position newStart) {
        int idx = grid.index(newStart);
        if (idx == start) {
            return;
        }
        km += h(lastStart, idx);
        lastStart = idx;
        start = idx;
    }

    @Override
    public void notifyCellChanged(int index) {
        updateVertex(index);
        int count = grid.neighbors(index, movement, nbA, ncA);
        for (int i = 0; i < count; i++) {
            updateVertex(nbA[i]);
        }
    }

    @Override
    public PathResult compute(TimeBudget budget) {
        long t0 = System.nanoTime();
        log.clear();
        int expanded = 0;
        boolean timeout = false;

        while (!queue.isEmpty()) {
            double sk1 = key1(start);
            double tk1 = queue.peekKey1();
            double tk2 = queue.peekKey2();
            boolean startConsistent = rhs[start] == g[start];
            // On traite aussi les clés « ex æquo » à EPS près : les erreurs d'arrondi sur les sommes
            // de 1 et de √2 pourraient sinon laisser une case périmée (g trop optimiste) non traitée.
            if (!(tk1 <= sk1 + EPS || !startConsistent)) {
                break;
            }
            if ((expanded & 31) == 0 && budget.expired()) {
                timeout = true;
                break;
            }
            int u = queue.peek();
            double nk1 = key1(u);
            double nk2 = key2(u);
            if (lexLess(tk1, tk2, nk1, nk2)) {
                queue.push(u, nk1, nk2); // clé périmée : on la réinsère
            } else if (g[u] > rhs[u]) {
                g[u] = rhs[u];
                queue.remove(u);
                expanded++;
                log.add(u);
                int c = grid.neighbors(u, movement, nbA, ncA);
                for (int i = 0; i < c; i++) {
                    updateVertex(nbA[i]);
                }
            } else {
                g[u] = INF;
                expanded++;
                log.add(u);
                updateVertex(u);
                int c = grid.neighbors(u, movement, nbA, ncA);
                for (int i = 0; i < c; i++) {
                    updateVertex(nbA[i]);
                }
            }
        }

        String info = firstCompute ? "Calcul initial" : "Mise à jour incrémentale";
        firstCompute = false;
        long nanos = System.nanoTime() - t0;
        int[] explored = log.toArray();

        if (g[start] == INF) {
            SearchStatus st = timeout ? SearchStatus.TEMPS_ECOULE : SearchStatus.AUCUN_CHEMIN;
            return PathResult.of(st, List.of(), expanded, nanos, explored,
                    timeout ? "Chemin partiel (budget de temps épuisé)" : info);
        }
        List<Position> path = extractPath();
        if (path == null) {
            return PathResult.of(SearchStatus.TEMPS_ECOULE, List.of(), expanded, nanos, explored,
                    "Plan non convergé (budget de temps épuisé)");
        }
        return PathResult.of(SearchStatus.TROUVE, path, expanded, nanos, explored, info);
    }

    // ------------------------------------------------------------------ interne

    private double h(int a, int b) {
        return heuristic.estimate(grid.x(a), grid.y(a), grid.x(b), grid.y(b));
    }

    private double key1(int s) {
        return Math.min(g[s], rhs[s]) + h(start, s) + km;
    }

    private double key2(int s) {
        return Math.min(g[s], rhs[s]);
    }

    private static boolean lexLess(double a1, double a2, double b1, double b2) {
        return a1 < b1 || (a1 == b1 && a2 < b2);
    }

    private void updateVertex(int u) {
        if (u != goal) {
            if (grid.isBlocked(u)) {
                rhs[u] = INF;
            } else {
                double best = INF;
                int c = grid.neighbors(u, movement, nbB, ncB);
                for (int i = 0; i < c; i++) {
                    double v = ncB[i] + g[nbB[i]];
                    if (v < best) {
                        best = v;
                    }
                }
                rhs[u] = best;
            }
        }
        if (queue.contains(u)) {
            queue.remove(u);
        }
        if (g[u] != rhs[u]) {
            queue.push(u, key1(u), key2(u));
        }
    }

    /** Descente gloutonne sur g depuis le robot jusqu'à la destination ; null si échec. */
    private List<Position> extractPath() {
        List<Position> path = new ArrayList<>();
        int cur = start;
        path.add(grid.position(cur));
        int guard = n;
        while (cur != goal && guard-- > 0) {
            int c = grid.neighbors(cur, movement, nbA, ncA);
            int bestV = -1;
            double bestCost = INF;
            for (int i = 0; i < c; i++) {
                double cost = ncA[i] + g[nbA[i]];
                if (cost < bestCost) {
                    bestCost = cost;
                    bestV = nbA[i];
                }
            }
            if (bestV < 0) {
                return null;
            }
            cur = bestV;
            path.add(grid.position(cur));
        }
        return cur == goal ? path : null;
    }
}
