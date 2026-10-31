package com.robotnav.util;

import com.robotnav.model.Grid;
import java.util.Random;

/** Génération de labyrinthes (« recursive backtracker » itératif) et de structures de test. */
public final class MazeGenerator {

    private MazeGenerator() {
    }

    /**
     * Labyrinthe parfait (un seul chemin entre deux cases) dont on ouvre ensuite une fraction
     * {@code braid} des murs pour créer plusieurs itinéraires possibles.
     */
    public static Grid maze(int width, int height, long seed, double braid) {
        Grid grid = new Grid(width, height);
        Random rnd = new Random(seed);
        for (int i = 0; i < grid.size(); i++) {
            grid.setBlocked(i, true);
        }
        int cols = (width - 1) / 2;
        int rows = (height - 1) / 2;
        boolean[][] visited = new boolean[cols][rows];
        int[] stack = new int[cols * rows];
        int sp = 0;
        stack[sp++] = 0;
        visited[0][0] = true;
        grid.setBlocked(1, 1, false);
        int[] dx = {0, 1, 0, -1};
        int[] dy = {-1, 0, 1, 0};
        while (sp > 0) {
            int cur = stack[sp - 1];
            int cx = cur % cols;
            int cy = cur / cols;
            int[] options = new int[4];
            int oc = 0;
            for (int d = 0; d < 4; d++) {
                int nx = cx + dx[d];
                int ny = cy + dy[d];
                if (nx >= 0 && ny >= 0 && nx < cols && ny < rows && !visited[nx][ny]) {
                    options[oc++] = d;
                }
            }
            if (oc == 0) {
                sp--;
                continue;
            }
            int d = options[rnd.nextInt(oc)];
            int nx = cx + dx[d];
            int ny = cy + dy[d];
            visited[nx][ny] = true;
            grid.setBlocked(2 * nx + 1, 2 * ny + 1, false);
            grid.setBlocked(2 * cx + 1 + dx[d], 2 * cy + 1 + dy[d], false);
            stack[sp++] = ny * cols + nx;
        }
        // Ouvre des murs entre deux couloirs pour créer des boucles.
        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                boolean wall = grid.isBlocked(x, y);
                boolean horizontal = grid.isFree(x - 1, y) && grid.isFree(x + 1, y);
                boolean vertical = grid.isFree(x, y - 1) && grid.isFree(x, y + 1);
                if (wall && (horizontal || vertical) && rnd.nextDouble() < braid) {
                    grid.setBlocked(x, y, false);
                }
            }
        }
        return grid;
    }

    /** Plusieurs pièces séparées par des murs percés d'une ou deux portes. */
    public static Grid rooms(int width, int height, long seed) {
        Grid grid = new Grid(width, height);
        Random rnd = new Random(seed);
        int stepX = Math.max(6, width / 4);
        int stepY = Math.max(6, height / 3);
        for (int x = stepX; x < width - 2; x += stepX) {
            for (int y = 0; y < height; y++) {
                grid.setBlocked(x, y, true);
            }
            for (int door = 0; door < 2; door++) {
                grid.setBlocked(x, rnd.nextInt(height), false);
            }
        }
        for (int y = stepY; y < height - 2; y += stepY) {
            for (int x = 0; x < width; x++) {
                grid.setBlocked(x, y, true);
            }
            for (int door = 0; door < 2; door++) {
                grid.setBlocked(rnd.nextInt(width), y, false);
            }
        }
        return grid;
    }
}
