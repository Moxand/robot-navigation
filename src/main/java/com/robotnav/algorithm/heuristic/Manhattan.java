package com.robotnav.algorithm.heuristic;

import com.robotnav.model.Movement;

/** |dx| + |dy| : exacte en 4 directions, mais surestime en 8 directions. */
public final class Manhattan implements Heuristic {

    @Override
    public String name() {
        return "Manhattan";
    }

    @Override
    public double estimate(int x1, int y1, int x2, int y2) {
        return Math.abs(x1 - x2) + Math.abs(y1 - y2);
    }

    @Override
    public boolean admissibleFor(Movement movement) {
        return movement == Movement.FOUR;
    }
}
