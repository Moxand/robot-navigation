package com.robotnav.algorithm.basic;

import com.robotnav.algorithm.BestFirstSearch;

/** Dijkstra : explore par coût croissant, sans heuristique. Optimal, mais explore beaucoup. */
public final class DijkstraSearch extends BestFirstSearch {

    @Override
    public String name() {
        return "Dijkstra";
    }

    @Override
    public String description() {
        return "Explore par coût croissant, sans heuristique. Optimal, mais explore beaucoup de cases.";
    }

    @Override
    public boolean guaranteesOptimal() {
        return true;
    }

    @Override
    protected double priority(double g, double h) {
        return g;
    }

    @Override
    protected double tieBreak(double g, double h) {
        return 0;
    }

    @Override
    protected boolean reopenClosed() {
        return false;
    }
}
