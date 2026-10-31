package com.robotnav.navigation;

import com.robotnav.algorithm.PathFinder;
import com.robotnav.algorithm.PathResult;
import com.robotnav.algorithm.TimeBudget;
import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.model.Environment;
import com.robotnav.model.Position;

/** Replanification complète : relance l'algorithme choisi depuis la position courante du robot. */
public final class FullReplanStrategy implements ReplanStrategy {

    private final PathFinder finder;

    public FullReplanStrategy(PathFinder finder) {
        this.finder = finder;
    }

    @Override
    public String name() {
        return "Recalcul complet (" + finder.name() + ")";
    }

    @Override
    public boolean isIncremental() {
        return false;
    }

    @Override
    public void begin(Environment env, Heuristic heuristic) {
        // Aucun état à initialiser
    }

    @Override
    public PathResult plan(Environment env, Position from, Heuristic heuristic, TimeBudget budget) {
        return finder.findPath(env.grid(), from, env.goal(), env.movement(), heuristic, budget);
    }

    @Override
    public void robotMoved(Position newPosition) {
        // Rien à faire
    }

    @Override
    public void cellChanged(Environment env, ObstacleEvent event) {
        // Rien à faire : le prochain plan repart de zéro
    }
}
