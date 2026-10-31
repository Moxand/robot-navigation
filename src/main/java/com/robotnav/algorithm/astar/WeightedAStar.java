package com.robotnav.algorithm.astar;

import com.robotnav.algorithm.BestFirstSearch;
import com.robotnav.algorithm.TunableFinder;

/**
 * A* pondéré : f = g + w·h avec w ≥ 1. Plus w est grand, plus la recherche est rapide,
 * au prix d'un chemin au plus w fois plus long que l'optimal.
 */
public final class WeightedAStar extends BestFirstSearch implements TunableFinder {

    private double weight = 2.0;

    @Override
    public String name() {
        return "A* pondéré";
    }

    @Override
    public String description() {
        return "f = g + w·h : compromis vitesse / qualité. Longueur ≤ w × optimal.";
    }

    @Override
    public boolean guaranteesOptimal() {
        return false;
    }

    @Override
    protected double priority(double g, double h) {
        return g + weight * h;
    }

    @Override
    public String parameterLabel() {
        return "Poids w";
    }

    @Override
    public double defaultParameter() {
        return 2.0;
    }

    @Override
    public void setParameter(double value) {
        this.weight = Math.max(1.0, value);
    }
}
