package com.robotnav.algorithm.basic;

import com.robotnav.algorithm.BestFirstSearch;

/** Greedy Best-First : ne regarde que l'heuristique. Très rapide, mais non optimal. */
public final class GreedyBestFirst extends BestFirstSearch {

    @Override
    public String name() {
        return "Greedy Best-First";
    }

    @Override
    public String description() {
        return "Fonce vers la destination selon l'heuristique seule. Très rapide, chemin non optimal.";
    }

    @Override
    public boolean guaranteesOptimal() {
        return false;
    }

    @Override
    protected double priority(double g, double h) {
        return h;
    }

    @Override
    protected double tieBreak(double g, double h) {
        return g;
    }

    @Override
    protected boolean reopenClosed() {
        return false;
    }
}
