package com.robotnav.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class GridTest {

    @Test
    void indexAndCoordinatesAreConsistent() {
        Grid g = new Grid(7, 5);
        for (int y = 0; y < 5; y++) {
            for (int x = 0; x < 7; x++) {
                int i = g.index(x, y);
                assertEquals(x, g.x(i));
                assertEquals(y, g.y(i));
            }
        }
    }

    @Test
    void blockedCountAndVersionTrackChanges() {
        Grid g = new Grid(5, 5);
        int v0 = g.version();
        assertTrue(g.setBlocked(2, 2, true));
        assertFalse(g.setBlocked(2, 2, true), "pas de changement si l'état est identique");
        assertEquals(1, g.blockedCount());
        assertTrue(g.version() > v0);
        g.setBlocked(2, 2, false);
        assertEquals(0, g.blockedCount());
    }

    @Test
    void outOfBoundsCountsAsBlocked() {
        Grid g = new Grid(4, 4);
        assertTrue(g.isBlocked(-1, 0));
        assertTrue(g.isBlocked(0, 4));
        assertFalse(g.isFree(4, 0));
    }

    @Test
    void diagonalIsForbiddenWhenCuttingACorner() {
        Grid g = new Grid(5, 5);
        g.setBlocked(1, 1, true); // case au-dessus de (1,2) : la diagonale vers (2,1) couperait ce coin
        int[] idx = new int[8];
        double[] cost = new double[8];
        int n = g.neighbors(g.index(1, 2), Movement.EIGHT, idx, cost);
        boolean hasNE = false;
        for (int i = 0; i < n; i++) {
            if (idx[i] == g.index(2, 1)) {
                hasNE = true;
            }
        }
        assertFalse(hasNE, "(1,2) -> (2,1) coupe le coin de l'obstacle en (1,1)");
    }

    @Test
    void fourDirectionsNeverReturnsDiagonals() {
        Grid g = new Grid(5, 5);
        int[] idx = new int[8];
        double[] cost = new double[8];
        assertEquals(4, g.neighbors(g.index(2, 2), Movement.FOUR, idx, cost));
        assertEquals(8, g.neighbors(g.index(2, 2), Movement.EIGHT, idx, cost));
        assertEquals(2, g.neighbors(g.index(0, 0), Movement.FOUR, idx, cost));
        assertEquals(3, g.neighbors(g.index(0, 0), Movement.EIGHT, idx, cost));
    }

    @Test
    void diagonalCostIsSqrtTwo() {
        Grid g = new Grid(3, 3);
        int[] idx = new int[8];
        double[] cost = new double[8];
        int n = g.neighbors(g.index(1, 1), Movement.EIGHT, idx, cost);
        double sum = 0;
        for (int i = 0; i < n; i++) {
            sum += cost[i];
        }
        assertEquals(4 + 4 * Math.sqrt(2), sum, 1e-9);
    }

    @Test
    void canMoveMatchesNeighbors() {
        Random rnd = new Random(5);
        Grid g = new Grid(12, 12);
        g.fillRandom(0.3, rnd);
        int[] idx = new int[8];
        double[] cost = new double[8];
        for (Movement m : Movement.values()) {
            for (int i = 0; i < g.size(); i++) {
                if (g.isBlocked(i)) {
                    continue;
                }
                int n = g.neighbors(i, m, idx, cost);
                int legal = 0;
                for (int j = 0; j < g.size(); j++) {
                    if (g.canMove(g.position(i), g.position(j), m)) {
                        legal++;
                    }
                }
                assertEquals(n, legal);
            }
        }
    }

    @Test
    void copyIsIndependent() {
        Grid g = new Grid(5, 5);
        g.setBlocked(1, 1, true);
        Grid c = g.copy();
        c.setBlocked(2, 2, true);
        assertEquals(1, g.blockedCount());
        assertEquals(2, c.blockedCount());
    }
}
