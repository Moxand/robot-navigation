package com.robotnav.algorithm.heuristic;

import com.robotnav.model.Movement;

/** Distance à vol d'oiseau : toujours admissible, mais moins précise qu'Octile en 8 directions. */
public final class Euclidean implements Heuristic {

    @Override
    public String name() {
        return "Euclidienne";
    }

    @Override
    public double estimate(int x1, int y1, int x2, int y2) {
        return Math.hypot(x1 - x2, y1 - y2);
    }

    @Override
    public boolean admissibleFor(Movement movement) {
        return true;
    }
}
