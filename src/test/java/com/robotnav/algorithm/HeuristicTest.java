package com.robotnav.algorithm;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.robotnav.algorithm.basic.DijkstraSearch;
import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.algorithm.heuristic.Heuristics;
import com.robotnav.model.Grid;
import com.robotnav.model.Movement;
import com.robotnav.model.Position;
import java.util.Random;
import org.junit.jupiter.api.Test;

class HeuristicTest {

    @Test
    void admissibleHeuristicsNeverOverestimate() {
        Random rnd = new Random(3);
        DijkstraSearch ref = new DijkstraSearch();
        for (Movement m : Movement.values()) {
            for (Heuristic h : Heuristics.ALL) {
                if (!h.admissibleFor(m)) {
                    continue;
                }
                for (int it = 0; it < 60; it++) {
                    Grid g = new Grid(20, 20);
                    g.fillRandom(0.2, rnd);
                    Position s = new Position(rnd.nextInt(20), rnd.nextInt(20));
                    Position t = new Position(rnd.nextInt(20), rnd.nextInt(20));
                    g.setBlocked(s.x(), s.y(), false);
                    g.setBlocked(t.x(), t.y(), false);
                    PathResult r = ref.findPath(g, s, t, m, Heuristics.OCTILE, TimeBudget.unlimited());
                    if (r.found()) {
                        double est = h.estimate(s.x(), s.y(), t.x(), t.y());
                        assertTrue(est <= r.length() + 1e-9,
                                h.name() + " surestime en " + m + " : " + est + " > " + r.length());
                    }
                }
            }
        }
    }

    @Test
    void manhattanOverestimatesWithDiagonals() {
        Heuristic h = Heuristics.MANHATTAN;
        assertTrue(!h.admissibleFor(Movement.EIGHT));
        // 5 diagonales coûtent 5√2 ≈ 7,07 mais Manhattan annonce 10
        assertTrue(h.estimate(0, 0, 5, 5) > 5 * Math.sqrt(2));
    }

    @Test
    void octileIsExactOnEmptyGrid() {
        Grid g = new Grid(30, 30);
        Position s = new Position(2, 3);
        Position t = new Position(20, 11);
        PathResult r = new DijkstraSearch().findPath(g, s, t, Movement.EIGHT, Heuristics.OCTILE,
                TimeBudget.unlimited());
        assertTrue(Math.abs(r.length() - Heuristics.OCTILE.estimate(2, 3, 20, 11)) < 1e-9);
    }

    @Test
    void heuristicsAreConsistent() {
        Random rnd = new Random(11);
        for (Heuristic h : Heuristics.ALL) {
            for (int it = 0; it < 500; it++) {
                int x = rnd.nextInt(30);
                int y = rnd.nextInt(30);
                int gx = rnd.nextInt(30);
                int gy = rnd.nextInt(30);
                int dx = rnd.nextInt(3) - 1;
                int dy = rnd.nextInt(3) - 1;
                double step = Math.hypot(dx, dy);
                // h(n) <= c(n,n') + h(n') pour les heuristiques admissibles dans le modèle 8 directions
                if (h.admissibleFor(Movement.EIGHT)) {
                    assertTrue(h.estimate(x, y, gx, gy) <= step + h.estimate(x + dx, y + dy, gx, gy) + 1e-9);
                }
            }
        }
    }
}
