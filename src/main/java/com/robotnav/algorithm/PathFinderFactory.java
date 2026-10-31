package com.robotnav.algorithm;

import com.robotnav.algorithm.astar.AStarSearch;
import com.robotnav.algorithm.astar.AnytimeAStar;
import com.robotnav.algorithm.astar.WeightedAStar;
import com.robotnav.algorithm.basic.BreadthFirstSearch;
import com.robotnav.algorithm.basic.DijkstraSearch;
import com.robotnav.algorithm.basic.GreedyBestFirst;
import com.robotnav.algorithm.incremental.DStarLite;
import com.robotnav.algorithm.jps.JumpPointSearch;
import java.util.ArrayList;
import java.util.List;

/** Crée des instances neuves de tous les algorithmes disponibles (une instance = un thread). */
public final class PathFinderFactory {

    private PathFinderFactory() {
    }

    public static List<PathFinder> createAll() {
        List<PathFinder> list = new ArrayList<>();
        list.add(new BreadthFirstSearch());
        list.add(new DijkstraSearch());
        list.add(new GreedyBestFirst());
        list.add(new AStarSearch());
        list.add(new WeightedAStar());
        list.add(new AnytimeAStar());
        list.add(new JumpPointSearch());
        list.add(new DStarLite());
        return list;
    }

    /** Crée une nouvelle instance du même type que {@code model}. */
    public static PathFinder createLike(PathFinder model) {
        for (PathFinder f : createAll()) {
            if (f.getClass() == model.getClass()) {
                return f;
            }
        }
        throw new IllegalArgumentException("Algorithme inconnu : " + model.name());
    }
}
