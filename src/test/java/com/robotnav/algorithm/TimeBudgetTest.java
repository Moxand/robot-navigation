package com.robotnav.algorithm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.robotnav.algorithm.astar.AnytimeAStar;
import com.robotnav.algorithm.basic.DijkstraSearch;
import com.robotnav.algorithm.heuristic.Heuristics;
import com.robotnav.model.Grid;
import com.robotnav.model.Movement;
import com.robotnav.model.Position;
import java.util.Random;
import org.junit.jupiter.api.Test;

class TimeBudgetTest {

    @Test
    void budgetExpiresAndUnlimitedNeverDoes() {
        assertFalse(TimeBudget.unlimited().expired());
        assertFalse(TimeBudget.ofMillis(0).expired());
        TimeBudget b = TimeBudget.ofMillis(5);
        long t0 = System.nanoTime();
        while (!b.expired() && System.nanoTime() - t0 < 2_000_000_000L) {
            Thread.onSpinWait();
        }
        assertTrue(b.expired());
    }

    @Test
    void dijkstraStopsAndReturnsPartialPathWhenBudgetIsTiny() {
        Grid g = new Grid(500, 500); // ~250 000 cases : impossible à explorer en 1 ms
        Position s = new Position(0, 0);
        Position t = new Position(499, 499);
        long t0 = System.nanoTime();
        PathResult r = new DijkstraSearch().findPath(g, s, t, Movement.EIGHT, Heuristics.OCTILE,
                TimeBudget.ofMillis(1));
        long elapsedMs = (System.nanoTime() - t0) / 1_000_000;
        assertEquals(SearchStatus.TEMPS_ECOULE, r.status());
        assertTrue(elapsedMs < 400, "la recherche doit s'arrêter rapidement : " + elapsedMs + " ms");
        if (r.hasPath()) {
            assertEquals(s, r.path().get(0));
            for (int i = 1; i < r.path().size(); i++) {
                assertTrue(g.canMove(r.path().get(i - 1), r.path().get(i), Movement.EIGHT));
            }
        }
    }

    @Test
    void anytimeSearchImprovesItsSolutionWithMoreTime() {
        Random rnd = new Random(31);
        Grid g = new Grid(160, 120);
        g.fillRandom(0.28, rnd);
        Position s = new Position(0, 0);
        Position t = new Position(159, 119);
        g.setBlocked(0, 0, false);
        g.setBlocked(159, 119, false);
        PathResult optimal = new DijkstraSearch().findPath(g, s, t, Movement.EIGHT, Heuristics.OCTILE,
                TimeBudget.unlimited());
        if (!optimal.found()) {
            return;
        }
        AnytimeAStar ara = new AnytimeAStar();
        ara.setParameter(5.0);
        PathResult full = ara.findPath(g, s, t, Movement.EIGHT, Heuristics.OCTILE, TimeBudget.unlimited());
        assertEquals(optimal.length(), full.length(), 1e-6, "sans limite, ARA* converge vers l'optimal");
        // Avec ε initial = 5, toute solution reste bornée par 5 x optimal.
        PathResult quick = ara.findPath(g, s, t, Movement.EIGHT, Heuristics.OCTILE, TimeBudget.ofMillis(2));
        if (quick.found()) {
            assertTrue(quick.length() <= 5.0 * optimal.length() + 1e-6);
            assertTrue(quick.length() >= optimal.length() - 1e-6);
        }
    }
}
