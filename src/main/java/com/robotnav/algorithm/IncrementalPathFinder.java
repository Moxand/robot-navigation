package com.robotnav.algorithm;

import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.model.Grid;
import com.robotnav.model.Movement;
import com.robotnav.model.Position;

/**
 * Algorithme capable de réutiliser ses calculs précédents quand l'environnement change
 * (D* Lite). Il travaille directement sur la grille « vivante » de l'environnement.
 */
public interface IncrementalPathFinder extends PathFinder {

    /** Démarre une session : mémorise la grille (non copiée), le départ et la destination. */
    void initialize(Grid grid, Position start, Position goal, Movement movement, Heuristic heuristic);

    /** Informe l'algorithme que le robot a avancé. */
    void notifyStart(Position newStart);

    /** Informe l'algorithme que la case {@code index} vient de changer d'état. */
    void notifyCellChanged(int index);

    /** Termine la mise à jour du plan et renvoie le chemin depuis la position courante. */
    PathResult compute(TimeBudget budget);
}
