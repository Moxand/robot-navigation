package com.robotnav.algorithm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.robotnav.algorithm.basic.DijkstraSearch;
import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.algorithm.heuristic.Heuristics;
import com.robotnav.model.Grid;
import com.robotnav.model.Movement;
import com.robotnav.model.Position;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Contrat commun appliqué à TOUS les algorithmes : chemins valides, détection des impasses. */
class PathFinderContractTest {

    static boolean validPath(Grid g, List<Position> p, Position s, Position t, Movement m) {
        if (p.isEmpty() || !p.get(0).equals(s) || !p.get(p.size() - 1).equals(t)) {
            return false;
        }
        for (int i = 1; i < p.size(); i++) {
            if (!g.canMove(p.get(i - 1), p.get(i), m)) {
                return false;
            }
        }
        return true;
    }

    @Test
    void everyAlgorithmReturnsValidPathsOrReportsNoPath() {
        Random rnd = new Random(2026);
        DijkstraSearch reference = new DijkstraSearch();
        for (Movement m : Movement.values()) {
            Heuristic h = Heuristics.defaultFor(m);
            for (int it = 0; it < 400; it++) {
                int w = 6 + rnd.nextInt(35);
                int hh = 6 + rnd.nextInt(35);
                Grid g = new Grid(w, hh);
                g.fillRandom(rnd.nextDouble() * 0.45, rnd);
                Position s = new Position(rnd.nextInt(w), rnd.nextInt(hh));
                Position t = new Position(rnd.nextInt(w), rnd.nextInt(hh));
                g.setBlocked(s.x(), s.y(), false);
                g.setBlocked(t.x(), t.y(), false);
                boolean reachable = reference.findPath(g, s, t, m, h, TimeBudget.unlimited()).found();
                for (PathFinder f : PathFinderFactory.createAll()) {
                    PathResult r = f.findPath(g, s, t, m, h, TimeBudget.unlimited());
                    assertEquals(reachable, r.found(), f.name() + " : accessibilité différente de Dijkstra");
                    if (r.found()) {
                        assertTrue(validPath(g, r.path(), s, t, m), f.name() + " : chemin invalide");
                        assertEquals(PathResult.lengthOf(r.path()), r.length(), 1e-9);
                        assertTrue(r.expanded() > 0 || s.equals(t), f.name() + " : aucune case développée");
                    }
                }
            }
        }
    }

    @Test
    void startEqualsGoalGivesTrivialPath() {
        Grid g = new Grid(8, 8);
        Position p = new Position(3, 3);
        for (PathFinder f : PathFinderFactory.createAll()) {
            PathResult r = f.findPath(g, p, p, Movement.EIGHT, Heuristics.OCTILE, TimeBudget.unlimited());
            assertTrue(r.found(), f.name());
            assertEquals(1, r.path().size(), f.name());
            assertEquals(0.0, r.length(), 1e-12);
        }
    }

    @Test
    void blockedEndpointsAreRejected() {
        Grid g = new Grid(8, 8);
        g.setBlocked(5, 5, true);
        for (PathFinder f : PathFinderFactory.createAll()) {
            PathResult r = f.findPath(g, new Position(0, 0), new Position(5, 5), Movement.EIGHT,
                    Heuristics.OCTILE, TimeBudget.unlimited());
            assertEquals(SearchStatus.AUCUN_CHEMIN, r.status(), f.name());
        }
    }

    @Test
    void goalSurroundedByWallsIsUnreachable() {
        Grid g = new Grid(15, 15);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) {
                    g.setBlocked(7 + dx, 7 + dy, true);
                }
            }
        }
        for (Movement m : Movement.values()) {
            for (PathFinder f : PathFinderFactory.createAll()) {
                PathResult r = f.findPath(g, new Position(0, 0), new Position(7, 7), m,
                        Heuristics.defaultFor(m), TimeBudget.unlimited());
                assertEquals(SearchStatus.AUCUN_CHEMIN, r.status(), f.name() + " " + m);
                assertTrue(r.path().isEmpty());
            }
        }
    }

    @Test
    void instancesCanBeReusedAcrossGridSizes() {
        Random rnd = new Random(9);
        for (PathFinder f : PathFinderFactory.createAll()) {
            for (int it = 0; it < 30; it++) {
                int w = 8 + rnd.nextInt(30);
                int hh = 8 + rnd.nextInt(30);
                Grid g = new Grid(w, hh);
                g.fillRandom(0.2, rnd);
                Position s = new Position(0, 0);
                Position t = new Position(w - 1, hh - 1);
                g.setBlocked(0, 0, false);
                g.setBlocked(w - 1, hh - 1, false);
                PathResult a = f.findPath(g, s, t, Movement.EIGHT, Heuristics.OCTILE, TimeBudget.unlimited());
                PathResult b = f.findPath(g, s, t, Movement.EIGHT, Heuristics.OCTILE, TimeBudget.unlimited());
                assertEquals(a.status(), b.status(), f.name());
                assertEquals(a.length(), b.length(), 1e-9, f.name() + " : résultats non reproductibles");
            }
        }
    }
}
