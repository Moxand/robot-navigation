package com.robotnav.algorithm.astar;

import com.robotnav.algorithm.BestFirstSearch;

/**
 * A* : f = g + h. Avec une heuristique admissible et cohérente, il renvoie un chemin optimal
 * en explorant beaucoup moins de cases que Dijkstra.
 */
public final class AStarSearch extends BestFirstSearch {

    @Override
    public String name() {
        return "A*";
    }

    @Override
    public String description() {
        return "f = g + h. Optimal avec une heuristique admissible, bien plus efficace que Dijkstra.";
    }

    @Override
    public boolean guaranteesOptimal() {
        return true;
    }

    @Override
    protected double priority(double g, double h) {
        return g + h;
    }
}
