package com.robotnav.algorithm.basic;

import com.robotnav.algorithm.PathFinder;
import com.robotnav.algorithm.PathResult;
import com.robotnav.algorithm.PathUtil;
import com.robotnav.algorithm.SearchStatus;
import com.robotnav.algorithm.TimeBudget;
import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.algorithm.structure.IntList;
import com.robotnav.algorithm.structure.SearchArrays;
import com.robotnav.model.Grid;
import com.robotnav.model.Movement;
import com.robotnav.model.Position;
import java.util.List;

/**
 * Parcours en largeur : minimise le <em>nombre de déplacements</em>. Optimal en 4 directions ;
 * en 8 directions il ignore que les diagonales coûtent √2 et n'est donc plus strictement optimal.
 */
public final class BreadthFirstSearch implements PathFinder {

    private final SearchArrays arrays = new SearchArrays();
    private int[] queue = new int[0];

    @Override
    public String name() {
        return "BFS (largeur)";
    }

    @Override
    public String description() {
        return "Parcours en largeur : minimise le nombre de pas. Simple, idéal pour le niveau 1.";
    }

    @Override
    public boolean guaranteesOptimal() {
        return false;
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
        if (queue.length != n) {
            queue = new int[n];
        }
        int s = grid.index(start);
        int t = grid.index(goal);
        int head = 0;
        int tail = 0;
        queue[tail++] = s;
        arrays.setG(s, 0);
        arrays.setState(s, SearchArrays.OPEN);

        IntList explored = new IntList(256);
        int[] nb = new int[8];
        double[] nc = new double[8];
        int expanded = 0;
        boolean found = s == t;
        boolean timeout = false;
        int best = s;
        double bestH = heuristic.estimate(start.x(), start.y(), goal.x(), goal.y());

        while (head < tail && !found) {
            if ((expanded & 31) == 0 && budget.expired()) {
                timeout = true;
                break;
            }
            int u = queue[head++];
            expanded++;
            explored.add(u);
            double hu = heuristic.estimate(grid.x(u), grid.y(u), goal.x(), goal.y());
            if (hu < bestH) {
                bestH = hu;
                best = u;
            }
            int count = grid.neighbors(u, movement, nb, nc);
            for (int i = 0; i < count; i++) {
                int v = nb[i];
                if (arrays.state(v) != SearchArrays.UNSEEN) {
                    continue;
                }
                arrays.setState(v, SearchArrays.OPEN);
                arrays.setParent(v, u);
                queue[tail++] = v;
                if (v == t) {
                    found = true;
                    break;
                }
            }
        }

        long nanos = System.nanoTime() - t0;
        int[] exp = explored.toArray();
        if (found) {
            return PathResult.of(SearchStatus.TROUVE, PathUtil.backtrack(grid, arrays, t),
                    expanded, nanos, exp, "");
        }
        if (timeout) {
            List<Position> partial = best == s ? List.of() : PathUtil.backtrack(grid, arrays, best);
            return PathResult.of(SearchStatus.TEMPS_ECOULE, partial, expanded, nanos, exp,
                    "Chemin partiel (budget de temps épuisé)");
        }
        return PathResult.of(SearchStatus.AUCUN_CHEMIN, List.of(), expanded, nanos, exp, "");
    }
}
