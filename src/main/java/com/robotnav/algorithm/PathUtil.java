package com.robotnav.algorithm;

import com.robotnav.algorithm.structure.SearchArrays;
import com.robotnav.model.Grid;
import com.robotnav.model.Position;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Outils partagés de reconstruction de chemin. */
public final class PathUtil {

    private PathUtil() {
    }

    /** Remonte la chaîne des parents depuis {@code end} jusqu'à la racine (départ en tête). */
    public static List<Position> backtrack(Grid grid, SearchArrays arrays, int end) {
        List<Position> path = new ArrayList<>();
        int cur = end;
        int guard = grid.size() + 1;
        while (cur >= 0 && guard-- > 0) {
            path.add(grid.position(cur));
            cur = arrays.parent(cur);
        }
        Collections.reverse(path);
        return path;
    }

    /** Vérifie que départ et destination sont dans la grille et libres. */
    public static boolean endpointsValid(Grid grid, Position start, Position goal) {
        return grid.isFree(start) && grid.isFree(goal);
    }
}
