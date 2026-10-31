package com.robotnav.algorithm.heuristic;

import com.robotnav.model.Movement;

/** Estimation du coût restant entre deux cases. */
public interface Heuristic {

    String name();

    double estimate(int x1, int y1, int x2, int y2);

    /**
     * Vrai si l'heuristique ne surestime jamais le coût réel avec ce modèle de déplacement
     * (condition pour que A* soit optimal).
     */
    boolean admissibleFor(Movement movement);
}
