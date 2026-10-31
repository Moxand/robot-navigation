package com.robotnav.navigation;

import com.robotnav.algorithm.IncrementalPathFinder;
import com.robotnav.algorithm.PathResult;
import com.robotnav.algorithm.TimeBudget;
import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.model.Environment;
import com.robotnav.model.Position;

/** Replanification incrémentale : D* Lite conserve ses valeurs et ne répare que le nécessaire. */
public final class IncrementalReplanStrategy implements ReplanStrategy {

    private final IncrementalPathFinder finder;
    private boolean initialized;

    public IncrementalReplanStrategy(IncrementalPathFinder finder) {
        this.finder = finder;
    }

    @Override
    public String name() {
        return "Replanification incrémentale (" + finder.name() + ")";
    }

    @Override
    public boolean isIncremental() {
        return true;
    }

    @Override
    public void begin(Environment env, Heuristic heuristic) {
        finder.initialize(env.grid(), env.robotPosition(), env.goal(), env.movement(), heuristic);
        initialized = true;
    }

    @Override
    public PathResult plan(Environment env, Position from, Heuristic heuristic, TimeBudget budget) {
        if (!initialized) {
            begin(env, heuristic);
        }
        finder.notifyStart(from);
        return finder.compute(budget);
    }

    @Override
    public void robotMoved(Position newPosition) {
        if (initialized) {
            finder.notifyStart(newPosition);
        }
    }

    @Override
    public void cellChanged(Environment env, ObstacleEvent event) {
        if (initialized) {
            finder.notifyCellChanged(env.grid().index(event.x(), event.y()));
        }
    }
}
