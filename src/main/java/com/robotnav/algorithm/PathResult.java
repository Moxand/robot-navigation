package com.robotnav.algorithm;

import com.robotnav.model.Position;
import java.util.Collections;
import java.util.List;

/**
 * Résultat d'une recherche : chemin (case de départ incluse), longueur réelle,
 * nombre de cases développées, temps de calcul et cases explorées (pour l'affichage).
 */
public record PathResult(SearchStatus status, List<Position> path, double length, int expanded,
                         long nanos, int[] explored, String info) {

    public static PathResult of(SearchStatus status, List<Position> path, int expanded, long nanos,
                                int[] explored, String info) {
        List<Position> safe = Collections.unmodifiableList(path);
        return new PathResult(status, safe, lengthOf(safe), expanded, nanos, explored, info);
    }

    public static PathResult empty(SearchStatus status, long nanos, String info) {
        return new PathResult(status, List.of(), 0, 0, nanos, new int[0], info);
    }

    public boolean found() {
        return status == SearchStatus.TROUVE;
    }

    public boolean hasPath() {
        return !path.isEmpty();
    }

    public double millis() {
        return nanos / 1_000_000.0;
    }

    /** Somme des distances euclidiennes entre cases consécutives (1 ou √2 par pas). */
    public static double lengthOf(List<Position> path) {
        double sum = 0;
        for (int i = 1; i < path.size(); i++) {
            sum += Math.hypot(path.get(i).x() - path.get(i - 1).x(),
                    path.get(i).y() - path.get(i - 1).y());
        }
        return sum;
    }
}
