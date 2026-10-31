package com.robotnav.algorithm;

import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.algorithm.structure.BinaryHeap;
import com.robotnav.algorithm.structure.IntList;
import com.robotnav.algorithm.structure.SearchArrays;
import com.robotnav.model.Grid;
import com.robotnav.model.Movement;
import com.robotnav.model.Position;
import java.util.List;

/**
 * Moteur commun aux recherches « meilleur d'abord » : Dijkstra, Greedy, A* et A* pondéré
 * ne diffèrent que par la fonction de priorité {@link #priority(double, double)}.
 *
 * <p>Si le budget de temps est dépassé, le moteur renvoie le chemin partiel menant à la case
 * explorée la plus proche de la destination (statut {@link SearchStatus#TEMPS_ECOULE}).
 */
public abstract class BestFirstSearch implements PathFinder {

    private final SearchArrays arrays = new SearchArrays();
    private BinaryHeap heap;
    private int capacity = -1;

    /** Priorité principale d'une case, à partir du coût g et de l'estimation h. */
    protected abstract double priority(double g, double h);

    /** Critère de départage à priorité égale (par défaut : h le plus petit d'abord). */
    protected double tieBreak(double g, double h) {
        return h;
    }

    /** Autorise la réouverture d'une case fermée lorsqu'un meilleur coût est trouvé. */
    protected boolean reopenClosed() {
        return true;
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
        int s = grid.index(start);
        int t = grid.index(goal);
        int gx = goal.x();
        int gy = goal.y();

        a.setG(s, 0);
        a.setState(s, SearchArrays.OPEN);
        double h0 = heuristic.estimate(start.x(), start.y(), gx, gy);
        heap.push(s, priority(0, h0), tieBreak(0, h0));

        IntList explored = new IntList(256);
        int[] nb = new int[8];
        double[] nc = new double[8];
        int expanded = 0;
        int best = s;
        double bestH = h0;
        SearchStatus status = SearchStatus.AUCUN_CHEMIN;

        while (!heap.isEmpty()) {
            if ((expanded & 31) == 0 && budget.expired()) {
                status = SearchStatus.TEMPS_ECOULE;
                break;
            }
            int u = heap.pop();
            a.setState(u, SearchArrays.CLOSED);
            expanded++;
            explored.add(u);
            if (u == t) {
                status = SearchStatus.TROUVE;
                break;
            }
            int ux = grid.x(u);
            int uy = grid.y(u);
            double hu = heuristic.estimate(ux, uy, gx, gy);
            if (hu < bestH) {
                bestH = hu;
                best = u;
            }
            double gu = a.g(u);
            int count = grid.neighbors(u, movement, nb, nc);
            for (int i = 0; i < count; i++) {
                int v = nb[i];
                double ng = gu + nc[i];
                if (ng >= a.g(v)) {
                    continue;
                }
                if (a.state(v) == SearchArrays.CLOSED && !reopenClosed()) {
                    continue;
                }
                a.setG(v, ng);
                a.setParent(v, u);
                a.setState(v, SearchArrays.OPEN);
                double hv = heuristic.estimate(grid.x(v), grid.y(v), gx, gy);
                heap.push(v, priority(ng, hv), tieBreak(ng, hv));
            }
        }

        long nanos = System.nanoTime() - t0;
        int[] exp = explored.toArray();
        switch (status) {
            case TROUVE: {
                List<Position> path = PathUtil.backtrack(grid, a, t);
                return PathResult.of(status, path, expanded, nanos, exp, "");
            }
            case TEMPS_ECOULE: {
                List<Position> partial = best == s ? List.of() : PathUtil.backtrack(grid, a, best);
                return PathResult.of(status, partial, expanded, nanos, exp,
                        "Chemin partiel (budget de temps épuisé)");
            }
            default:
                return PathResult.of(status, List.of(), expanded, nanos, exp, "");
        }
    }

}
