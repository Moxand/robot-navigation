package com.robotnav.algorithm.astar;

import com.robotnav.algorithm.PathFinder;
import com.robotnav.algorithm.PathResult;
import com.robotnav.algorithm.PathUtil;
import com.robotnav.algorithm.SearchStatus;
import com.robotnav.algorithm.TimeBudget;
import com.robotnav.algorithm.TunableFinder;
import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.algorithm.structure.BinaryHeap;
import com.robotnav.algorithm.structure.IntList;
import com.robotnav.algorithm.structure.SearchArrays;
import com.robotnav.model.Grid;
import com.robotnav.model.Movement;
import com.robotnav.model.Position;
import java.util.List;
import java.util.Locale;

/**
 * ARA* (Anytime Repairing A*, Likhachev et al.). Il trouve très vite un premier chemin
 * sous-optimal avec une heuristique gonflée par ε (f = g + ε·h), puis diminue ε pas à pas en
 * réparant la solution jusqu'à ε = 1 (chemin optimal) ou jusqu'à épuisement du budget de temps.
 * Le dernier chemin calculé est ε-optimal : sa longueur est au plus ε fois l'optimum.
 */
public final class AnytimeAStar implements PathFinder, TunableFinder {

    private static final double EPS_STEP = 0.5;

    private final SearchArrays arrays = new SearchArrays();
    private BinaryHeap heap;
    private int capacity = -1;
    private double initialEpsilon = 3.0;

    @Override
    public String name() {
        return "ARA* (anytime)";
    }

    @Override
    public String description() {
        return "Chemin rapide puis amélioré tant que le budget de temps le permet, jusqu'à l'optimal.";
    }

    @Override
    public boolean guaranteesOptimal() {
        return false;
    }

    @Override
    public String parameterLabel() {
        return "ε initial";
    }

    @Override
    public double defaultParameter() {
        return 3.0;
    }

    @Override
    public void setParameter(double value) {
        this.initialEpsilon = Math.max(1.0, value);
    }

    @Override
    public PathResult findPath(Grid grid, Position start, Position goal, Movement movement,
                               Heuristic heuristic, TimeBudget budget) {
        long t0 = System.nanoTime();
        if (!PathUtil.endpointsValid(grid, start, goal)) {
            return PathResult.empty(SearchStatus.AUCUN_CHEMIN, System.nanoTime() - t0,
                    "Départ ou arrivée invalide");
        }
        int n = grid.size();
        arrays.prepare(n);
        if (heap == null || capacity != n) {
            heap = new BinaryHeap(n);
            capacity = n;
        } else {
            heap.clear();
        }
        final SearchArrays a = arrays;
        final int s = grid.index(start);
        final int t = grid.index(goal);
        final int gx = goal.x();
        final int gy = goal.y();

        double eps = initialEpsilon;
        a.setG(s, 0);
        a.setState(s, SearchArrays.OPEN);
        double h0 = heuristic.estimate(start.x(), start.y(), gx, gy);
        heap.push(s, eps * h0, h0);

        IntList incons = new IntList();
        IntList explored = new IntList(256);
        int[] nb = new int[8];
        double[] nc = new double[8];
        int[] scratch = new int[n];
        int expanded = 0;
        boolean timeout = false;

        List<Position> bestPath = null;
        double bestEps = Double.NaN;
        int bestPartial = s;
        double bestH = h0;
        int iterations = 0;

        outer:
        while (true) {
            // ComputePath(ε) : on s'arrête quand f_ε(but) = g(but) ≤ clé minimale de OPEN.
            while (!heap.isEmpty() && a.g(t) > heap.peekKey1()) {
                if ((expanded & 31) == 0 && budget.expired()) {
                    timeout = true;
                    break outer;
                }
                int u = heap.pop();
                a.setState(u, SearchArrays.CLOSED);
                expanded++;
                explored.add(u);
                int ux = grid.x(u);
                int uy = grid.y(u);
                double hu = heuristic.estimate(ux, uy, gx, gy);
                if (hu < bestH) {
                    bestH = hu;
                    bestPartial = u;
                }
                double gu = a.g(u);
                int count = grid.neighbors(u, movement, nb, nc);
                for (int i = 0; i < count; i++) {
                    int v = nb[i];
                    double ng = gu + nc[i];
                    if (ng >= a.g(v)) {
                        continue;
                    }
                    a.setG(v, ng);
                    a.setParent(v, u);
                    if (a.state(v) != SearchArrays.CLOSED && a.state(v) != SearchArrays.INCONS) {
                        a.setState(v, SearchArrays.OPEN);
                        double hv = heuristic.estimate(grid.x(v), grid.y(v), gx, gy);
                        heap.push(v, ng + eps * hv, hv);
                    } else if (a.state(v) == SearchArrays.CLOSED) {
                        a.setState(v, SearchArrays.INCONS);
                        incons.add(v);
                    }
                }
            }
            iterations++;
            if (a.g(t) == SearchArrays.INF) {
                break; // OPEN épuisé sans atteindre le but : inaccessible
            }
            bestPath = PathUtil.backtrack(grid, a, t);
            bestEps = eps;
            if (eps <= 1.0 + 1e-9) {
                break; // solution optimale
            }

            // Diminue ε, replace INCONS dans OPEN, vide CLOSED et recalcule les priorités.
            eps = Math.max(1.0, eps - EPS_STEP);
            int open = heap.copyIds(scratch);
            for (int i = 0; i < open; i++) {
                int id = scratch[i];
                double hv = heuristic.estimate(grid.x(id), grid.y(id), gx, gy);
                heap.push(id, a.g(id) + eps * hv, hv);
            }
            for (int i = 0; i < incons.size(); i++) {
                int id = incons.get(i);
                a.setState(id, SearchArrays.OPEN);
                double hv = heuristic.estimate(grid.x(id), grid.y(id), gx, gy);
                heap.push(id, a.g(id) + eps * hv, hv);
            }
            incons.clear();
            for (int i = 0; i < explored.size(); i++) {
                int id = explored.get(i);
                if (a.state(id) == SearchArrays.CLOSED) {
                    a.setState(id, SearchArrays.UNSEEN);
                }
            }
        }

        long nanos = System.nanoTime() - t0;
        int[] exp = explored.toArray();
        if (bestPath != null) {
            String info = String.format(Locale.ROOT, "ε final = %.1f, %d amélioration(s)%s",
                    bestEps, iterations, timeout ? ", budget épuisé : chemin ε-optimal" : "");
            return PathResult.of(SearchStatus.TROUVE, bestPath, expanded, nanos, exp, info);
        }
        if (timeout) {
            List<Position> partial = bestPartial == s ? List.of()
                    : PathUtil.backtrack(grid, a, bestPartial);
            return PathResult.of(SearchStatus.TEMPS_ECOULE, partial, expanded, nanos, exp,
                    "Chemin partiel (budget de temps épuisé)");
        }
        return PathResult.of(SearchStatus.AUCUN_CHEMIN, List.of(), expanded, nanos, exp, "");
    }
}
