package com.robotnav.algorithm.heuristic;

import com.robotnav.model.Movement;

/** max(|dx|,|dy|) : admissible, mais sous-estime le coût des diagonales (√2 au lieu de 1). */
public final class Chebyshev implements Heuristic {

    @Override
    public String name() {
        return "Chebyshev";
    }

    @Override
    public double estimate(int x1, int y1, int x2, int y2) {
        return Math.max(Math.abs(x1 - x2), Math.abs(y1 - y2));
    }

    @Override
    public boolean admissibleFor(Movement movement) {
        return true;
    }
}
