package com.robotnav.navigation;

import com.robotnav.algorithm.PathResult;
import com.robotnav.algorithm.TimeBudget;
import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.model.Environment;
import com.robotnav.model.Position;

/**
 * Stratégie de planification / replanification (patron Stratégie) :
 * complète (on relance l'algorithme) ou incrémentale (D* Lite).
 */
public interface ReplanStrategy {

    String name();

    /** Vrai si la stratégie réutilise ses calculs précédents. */
    boolean isIncremental();

    /** Démarre une session de navigation. */
    void begin(Environment env, Heuristic heuristic);

    /** Planification depuis {@code from} vers la destination (appelée aussi après un échec). */
    PathResult plan(Environment env, Position from, Heuristic heuristic, TimeBudget budget);

    /** Le robot vient d'avancer. */
    void robotMoved(Position newPosition);

    /** Une case a changé : la stratégie incrémentale en profite pour mettre à jour sa structure. */
    void cellChanged(Environment env, ObstacleEvent event);
}
