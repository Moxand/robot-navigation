package com.robotnav.algorithm.jps;

import com.robotnav.algorithm.PathFinder;
import com.robotnav.algorithm.PathResult;
import com.robotnav.algorithm.PathUtil;
import com.robotnav.algorithm.SearchStatus;
import com.robotnav.algorithm.TimeBudget;
import com.robotnav.algorithm.astar.AStarSearch;
import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.algorithm.structure.BinaryHeap;
import com.robotnav.algorithm.structure.IntList;
import com.robotnav.algorithm.structure.SearchArrays;
import com.robotnav.model.Grid;
import com.robotnav.model.Movement;
import com.robotnav.model.Position;
import java.util.ArrayList;
import java.util.List;

/**
 * Jump Point Search (Harabor &amp; Grastien) pour grille 8 directions sans coupe-coin.
 *
 * <p>Au lieu de développer chaque case, JPS « saute » en ligne droite ou en diagonale jusqu'à
 * un point de saut (voisin forcé, ou destination). L'ensemble des chemins optimaux est conservé,
 * mais le nombre de cases développées chute fortement dans les grands espaces ouverts.
 * En 4 directions JPS n'est pas applicable : l'algorithme délègue alors à A*.
 */
public final class JumpPointSearch implements PathFinder {

    private final SearchArrays arrays = new SearchArrays();
    private final AStarSearch fallback = new AStarSearch();
    private BinaryHeap heap;
    private int capacity = -1;

    // Contexte de la recherche en cours
    private Grid grid;
    private int goalX;
    private int goalY;

    @Override
    public String name() {
        return "JPS (Jump Point Search)";
    }

    @Override
    public String description() {
        return "Saute en ligne droite jusqu'aux points clés : optimal et très peu de cases explorées (8 directions).";
    }

    @Override
    public boolean guaranteesOptimal() {
        return true;
    }

    @Override
    public PathResult findPath(Grid g, Position start, Position goal, Movement movement,
                               Heuristic heuristic, TimeBudget budget) {
        if (movement != Movement.EIGHT) {
            PathResult r = fallback.findPath(g, start, goal, movement, heuristic, budget);
            return new PathResult(r.status(), r.path(), r.length(), r.expanded(), r.nanos(),
                    r.explored(), "JPS non applicable en 4 directions : A* utilisé");
        }
        long t0 = System.nanoTime();
        if (!PathUtil.endpointsValid(g, start, goal)) {
            return PathResult.empty(SearchStatus.AUCUN_CHEMIN, System.nanoTime() - t0,
                    "Départ ou arrivée invalide");
        }
        this.grid = g;
        this.goalX = goal.x();
        this.goalY = goal.y();
        int n = g.size();
        arrays.prepare(n);
        if (heap == null || capacity != n) {
            heap = new BinaryHeap(n);
            capacity = n;
        } else {
            heap.clear();
        }
        final SearchArrays a = arrays;
        int s = g.index(start);
        int t = g.index(goal);

        a.setG(s, 0);
        a.setState(s, SearchArrays.OPEN);
        double h0 = heuristic.estimate(start.x(), start.y(), goalX, goalY);
        heap.push(s, h0, h0);

        IntList explored = new IntList(64);
        int[] dirX = new int[8];
        int[] dirY = new int[8];
        int expanded = 0;
        int best = s;
        double bestH = h0;
        SearchStatus status = SearchStatus.AUCUN_CHEMIN;

        while (!heap.isEmpty()) {
            if ((expanded & 15) == 0 && budget.expired()) {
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
            int ux = g.x(u);
            int uy = g.y(u);
            double hu = heuristic.estimate(ux, uy, goalX, goalY);
            if (hu < bestH) {
                bestH = hu;
                best = u;
            }
            int dirs = successorDirections(u, a.parent(u), dirX, dirY);
            double gu = a.g(u);
            for (int i = 0; i < dirs; i++) {
                int j = jump(ux, uy, dirX[i], dirY[i]);
                if (j < 0 || a.state(j) == SearchArrays.CLOSED) {
                    continue;
                }
                double ng = gu + segmentCost(ux, uy, g.x(j), g.y(j));
                if (ng < a.g(j)) {
                    a.setG(j, ng);
                    a.setParent(j, u);
                    a.setState(j, SearchArrays.OPEN);
                    double hj = heuristic.estimate(g.x(j), g.y(j), goalX, goalY);
                    heap.push(j, ng + hj, hj);
                }
            }
        }

        long nanos = System.nanoTime() - t0;
        int[] exp = explored.toArray();
        if (status == SearchStatus.TROUVE) {
            return PathResult.of(status, expand(a, t), expanded, nanos, exp, "");
        }
        if (status == SearchStatus.TEMPS_ECOULE) {
            List<Position> partial = best == s ? List.of() : expand(a, best);
            return PathResult.of(status, partial, expanded, nanos, exp,
                    "Chemin partiel (budget de temps épuisé)");
        }
        return PathResult.of(status, List.of(), expanded, nanos, exp, "");
    }

    // ------------------------------------------------------------------ voisins élagués

    /** Directions à essayer depuis la case {@code u} selon la direction d'arrivée (parent). */
    private int successorDirections(int u, int parent, int[] dirX, int[] dirY) {
        int x = grid.x(u);
        int y = grid.y(u);
        int n = 0;
        if (parent < 0) { // départ : toutes les directions
            for (int d = 0; d < 8; d++) {
                dirX[n] = Movement.EIGHT.dx(d);
                dirY[n] = Movement.EIGHT.dy(d);
                n++;
            }
            return n;
        }
        int dx = Integer.signum(x - grid.x(parent));
        int dy = Integer.signum(y - grid.y(parent));
        if (dx != 0 && dy != 0) { // diagonale : horizontale, verticale et diagonale
            boolean h = grid.isFree(x + dx, y);
            boolean v = grid.isFree(x, y + dy);
            if (h) {
                dirX[n] = dx;
                dirY[n++] = 0;
            }
            if (v) {
                dirX[n] = 0;
                dirY[n++] = dy;
            }
            if (h && v) {
                dirX[n] = dx;
                dirY[n++] = dy;
            }
        } else if (dx != 0) { // horizontale
            boolean ahead = grid.isFree(x + dx, y);
            if (ahead) {
                dirX[n] = dx;
                dirY[n++] = 0;
            }
            for (int s = -1; s <= 1; s += 2) {
                if (grid.isFree(x, y + s) && !grid.isFree(x - dx, y + s)) { // voisin forcé
                    dirX[n] = 0;
                    dirY[n++] = s;
                    if (ahead) {
                        dirX[n] = dx;
                        dirY[n++] = s;
                    }
                }
            }
        } else { // verticale
            boolean ahead = grid.isFree(x, y + dy);
            if (ahead) {
                dirX[n] = 0;
                dirY[n++] = dy;
            }
            for (int s = -1; s <= 1; s += 2) {
                if (grid.isFree(x + s, y) && !grid.isFree(x + s, y - dy)) {
                    dirX[n] = s;
                    dirY[n++] = 0;
                    if (ahead) {
                        dirX[n] = s;
                        dirY[n++] = dy;
                    }
                }
            }
        }
        return n;
    }

    // ------------------------------------------------------------------ saut

    /**
     * Avance depuis (px,py) dans la direction (dx,dy) jusqu'à un point de saut.
     *
     * @return l'index du point de saut, ou -1 si le saut échoue (obstacle rencontré)
     */
    private int jump(int px, int py, int dx, int dy) {
        int x = px;
        int y = py;
        while (true) {
            if (dx != 0 && dy != 0 && !(grid.isFree(x + dx, y) && grid.isFree(x, y + dy))) {
                return -1; // coupe-coin interdit
            }
            x += dx;
            y += dy;
            if (!grid.isFree(x, y)) {
                return -1;
            }
            if (x == goalX && y == goalY) {
                return grid.index(x, y);
            }
            if (dx != 0 && dy != 0) {
                if (jump(x, y, dx, 0) >= 0 || jump(x, y, 0, dy) >= 0) {
                    return grid.index(x, y);
                }
            } else if (dx != 0) {
                if ((grid.isFree(x, y + 1) && !grid.isFree(x - dx, y + 1))
                        || (grid.isFree(x, y - 1) && !grid.isFree(x - dx, y - 1))) {
                    return grid.index(x, y);
                }
            } else {
                if ((grid.isFree(x + 1, y) && !grid.isFree(x + 1, y - dy))
                        || (grid.isFree(x - 1, y) && !grid.isFree(x - 1, y - dy))) {
                    return grid.index(x, y);
                }
            }
        }
    }

    /** Coût d'un segment droit ou diagonal entre deux points de saut. */
    private static double segmentCost(int x1, int y1, int x2, int y2) {
        int dx = Math.abs(x2 - x1);
        int dy = Math.abs(y2 - y1);
        if (dx != 0 && dy != 0) {
            return dx * Movement.DIAGONAL_COST;
        }
        return dx + dy;
    }

    /** Reconstruit le chemin case par case en remplissant les segments entre points de saut. */
    private List<Position> expand(SearchArrays a, int end) {
        List<Integer> chain = new ArrayList<>();
        int cur = end;
        while (cur >= 0) {
            chain.add(cur);
            cur = a.parent(cur);
        }
        List<Position> path = new ArrayList<>();
        for (int i = chain.size() - 1; i >= 0; i--) {
            int idx = chain.get(i);
            int x = grid.x(idx);
            int y = grid.y(idx);
            if (path.isEmpty()) {
                path.add(new Position(x, y));
                continue;
            }
            Position last = path.get(path.size() - 1);
            int sx = Integer.signum(x - last.x());
            int sy = Integer.signum(y - last.y());
            int cx = last.x();
            int cy = last.y();
            while (cx != x || cy != y) {
                cx += sx;
                cy += sy;
                path.add(new Position(cx, cy));
            }
        }
        return path;
    }
}
