package com.robotnav.algorithm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.robotnav.algorithm.astar.AStarSearch;
import com.robotnav.algorithm.astar.AnytimeAStar;
import com.robotnav.algorithm.astar.WeightedAStar;
import com.robotnav.algorithm.basic.BreadthFirstSearch;
import com.robotnav.algorithm.basic.DijkstraSearch;
import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.algorithm.heuristic.Heuristics;
import com.robotnav.algorithm.incremental.DStarLite;
import com.robotnav.algorithm.jps.JumpPointSearch;
import com.robotnav.model.Grid;
import com.robotnav.model.Movement;
import com.robotnav.model.Position;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Les algorithmes « optimaux » doivent renvoyer exactement la longueur de Dijkstra. */
class OptimalityTest {

    private static final int CASES = 600;

    @Test
    void optimalAlgorithmsMatchDijkstra() {
        Random rnd = new Random(77);
        DijkstraSearch ref = new DijkstraSearch();
        for (Movement m : Movement.values()) {
            Heuristic h = Heuristics.defaultFor(m);
            for (int it = 0; it < CASES; it++) {
                int w = 8 + rnd.nextInt(45);
                int hh = 8 + rnd.nextInt(45);
                Grid g = new Grid(w, hh);
                g.fillRandom(rnd.nextDouble() * 0.4, rnd);
                Position s = new Position(rnd.nextInt(w), rnd.nextInt(hh));
                Position t = new Position(rnd.nextInt(w), rnd.nextInt(hh));
                g.setBlocked(s.x(), s.y(), false);
                g.setBlocked(t.x(), t.y(), false);
                PathResult opt = ref.findPath(g, s, t, m, h, TimeBudget.unlimited());
                if (!opt.found()) {
                    continue;
                }
                List<PathFinder> optimal = List.of(new AStarSearch(), new JumpPointSearch(),
                        new DStarLite(), new AnytimeAStar());
                for (PathFinder f : optimal) {
                    PathResult r = f.findPath(g, s, t, m, h, TimeBudget.unlimited());
                    assertEquals(opt.length(), r.length(), 1e-6, f.name() + " non optimal en " + m);
                }
                if (m == Movement.FOUR) { // BFS minimise le nombre de pas : optimal sans diagonales
                    PathResult b = new BreadthFirstSearch().findPath(g, s, t, m, h, TimeBudget.unlimited());
                    assertEquals(opt.length(), b.length(), 1e-6);
                }
            }
        }
    }

    @Test
    void weightedAStarStaysWithinItsBound() {
        Random rnd = new Random(123);
        DijkstraSearch ref = new DijkstraSearch();
        for (double w : new double[]{1.0, 1.5, 2.0, 4.0}) {
            WeightedAStar f = new WeightedAStar();
            f.setParameter(w);
            for (int it = 0; it < 200; it++) {
                Grid g = new Grid(35, 35);
                g.fillRandom(0.25, rnd);
                Position s = new Position(0, 0);
                Position t = new Position(34, 34);
                g.setBlocked(0, 0, false);
                g.setBlocked(34, 34, false);
                PathResult opt = ref.findPath(g, s, t, Movement.EIGHT, Heuristics.OCTILE, TimeBudget.unlimited());
                PathResult r = f.findPath(g, s, t, Movement.EIGHT, Heuristics.OCTILE, TimeBudget.unlimited());
                if (opt.found()) {
                    assertTrue(r.length() <= w * opt.length() + 1e-6, "A* pondéré dépasse la borne w x optimal");
                    assertTrue(r.length() >= opt.length() - 1e-6);
                }
            }
        }
    }

    @Test
    void jumpPointSearchExploresFarFewerCells() {
        Grid g = new Grid(120, 80);
        Random rnd = new Random(4);
        g.fillRandom(0.08, rnd);
        Position s = new Position(0, 0);
        Position t = new Position(119, 79);
        g.setBlocked(0, 0, false);
        g.setBlocked(119, 79, false);
        PathResult astar = new AStarSearch().findPath(g, s, t, Movement.EIGHT, Heuristics.OCTILE, TimeBudget.unlimited());
        PathResult jps = new JumpPointSearch().findPath(g, s, t, Movement.EIGHT, Heuristics.OCTILE, TimeBudget.unlimited());
        PathResult dij = new DijkstraSearch().findPath(g, s, t, Movement.EIGHT, Heuristics.OCTILE, TimeBudget.unlimited());
        assertEquals(astar.length(), jps.length(), 1e-6);
        assertTrue(jps.expanded() < astar.expanded(), "JPS doit développer moins de cases qu'A*");
        assertTrue(astar.expanded() < dij.expanded(), "A* doit développer moins de cases que Dijkstra");
    }
}
