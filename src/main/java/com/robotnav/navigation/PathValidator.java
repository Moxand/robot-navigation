package com.robotnav.navigation;

import com.robotnav.model.Grid;
import com.robotnav.model.Movement;
import com.robotnav.model.Position;
import java.util.List;

/** Vérifie qu'un chemin planifié est toujours praticable après un changement d'environnement. */
public final class PathValidator {

    private PathValidator() {
    }

    /** @return l'indice du premier déplacement devenu impossible à partir de {@code fromIndex}, ou -1. */
    public static int firstInvalidIndex(Grid grid, List<Position> path, int fromIndex, Movement movement) {
        for (int i = Math.max(fromIndex, 0); i + 1 < path.size(); i++) {
            if (!grid.canMove(path.get(i), path.get(i + 1), movement)) {
                return i + 1;
            }
        }
        return -1;
    }

    public static boolean isValid(Grid grid, List<Position> path, int fromIndex, Movement movement) {
        return !path.isEmpty() && firstInvalidIndex(grid, path, fromIndex, movement) < 0;
    }
}
