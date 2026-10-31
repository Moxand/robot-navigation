package com.robotnav.algorithm;

import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.model.Grid;
import com.robotnav.model.Movement;
import com.robotnav.model.Position;

/** Contrat commun à tous les algorithmes de recherche de chemin (patron Stratégie). */
public interface PathFinder {

    /** Nom affiché dans l'interface. */
    String name();

    /** Description courte (info-bulle). */
    String description();

    /** Vrai si l'algorithme garantit le chemin le plus court (avec une heuristique admissible). */
    boolean guaranteesOptimal();

    /**
     * Cherche un chemin de {@code start} à {@code goal}.
     *
     * @param budget limite de temps ; {@link TimeBudget#unlimited()} pour ne pas en imposer
     */
    PathResult findPath(Grid grid, Position start, Position goal, Movement movement,
                        Heuristic heuristic, TimeBudget budget);
}
