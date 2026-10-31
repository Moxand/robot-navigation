package com.robotnav.algorithm.heuristic;

import com.robotnav.model.Movement;

/** max(dx,dy) + (√2 − 1)·min(dx,dy) : distance exacte en 8 directions sans obstacle. */
public final class Octile implements Heuristic {

    private static final double F = Movement.DIAGONAL_COST - 1.0;

    @Override
    public String name() {
        return "Octile";
    }

    @Override
    public double estimate(int x1, int y1, int x2, int y2) {
        int dx = Math.abs(x1 - x2);
        int dy = Math.abs(y1 - y2);
        return Math.max(dx, dy) + F * Math.min(dx, dy);
    }

    @Override
    public boolean admissibleFor(Movement movement) {
        return true;
    }
}
