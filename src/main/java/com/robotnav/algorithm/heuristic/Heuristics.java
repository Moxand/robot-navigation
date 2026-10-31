package com.robotnav.algorithm.heuristic;

import com.robotnav.model.Movement;
import java.util.List;

/** Catalogue des heuristiques disponibles. */
public final class Heuristics {

    public static final Heuristic MANHATTAN = new Manhattan();
    public static final Heuristic OCTILE = new Octile();
    public static final Heuristic EUCLIDEAN = new Euclidean();
    public static final Heuristic CHEBYSHEV = new Chebyshev();

    public static final List<Heuristic> ALL = List.of(OCTILE, MANHATTAN, EUCLIDEAN, CHEBYSHEV);

    private Heuristics() {
    }

    /** Meilleure heuristique admissible pour un modèle de déplacement. */
    public static Heuristic defaultFor(Movement movement) {
        return movement == Movement.FOUR ? MANHATTAN : OCTILE;
    }
}
