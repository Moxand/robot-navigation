package com.robotnav.model;

import java.util.Arrays;
import java.util.Random;

/**
 * Grille rectangulaire stockée dans un tableau à une dimension (index = y * largeur + x).
 * Ce choix évite les allocations et accélère fortement les algorithmes de recherche.
 */
public final class Grid {

    private final int width;
    private final int height;
    private final boolean[] blocked;
    private int blockedCount;
    private int version;

    public Grid(int width, int height) {
        if (width < 2 || height < 2) {
            throw new IllegalArgumentException("La grille doit faire au moins 2x2");
        }
        this.width = width;
        this.height = height;
        this.blocked = new boolean[width * height];
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public int size() {
        return blocked.length;
    }

    public int index(int x, int y) {
        return y * width + x;
    }

    public int index(Position p) {
        return p.y() * width + p.x();
    }

    public int x(int index) {
        return index % width;
    }

    public int y(int index) {
        return index / width;
    }

    public Position position(int index) {
        return new Position(index % width, index / width);
    }

    public boolean inBounds(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height;
    }

    public boolean inBounds(Position p) {
        return inBounds(p.x(), p.y());
    }

    public boolean isBlocked(int index) {
        return blocked[index];
    }

    /** Une case hors grille est considérée comme bloquée. */
    public boolean isBlocked(int x, int y) {
        return !inBounds(x, y) || blocked[y * width + x];
    }

    public boolean isFree(int x, int y) {
        return inBounds(x, y) && !blocked[y * width + x];
    }

    public boolean isFree(Position p) {
        return isFree(p.x(), p.y());
    }

    /** Compteur incrémenté à chaque modification ; permet de détecter les changements. */
    public int version() {
        return version;
    }

    public int blockedCount() {
        return blockedCount;
    }

    /** @return true si l'état de la case a réellement changé. */
    public boolean setBlocked(int index, boolean value) {
        if (blocked[index] == value) {
            return false;
        }
        blocked[index] = value;
        blockedCount += value ? 1 : -1;
        version++;
        return true;
    }

    public boolean setBlocked(int x, int y, boolean value) {
        return setBlocked(index(x, y), value);
    }

    public void clear() {
        Arrays.fill(blocked, false);
        blockedCount = 0;
        version++;
    }

    public Grid copy() {
        Grid g = new Grid(width, height);
        System.arraycopy(blocked, 0, g.blocked, 0, blocked.length);
        g.blockedCount = blockedCount;
        return g;
    }

    /** Remplit la grille d'obstacles aléatoires (densité entre 0 et 1). */
    public void fillRandom(double density, Random rnd) {
        clear();
        for (int i = 0; i < blocked.length; i++) {
            if (rnd.nextDouble() < density) {
                blocked[i] = true;
                blockedCount++;
            }
        }
        version++;
    }

    /**
     * Écrit dans {@code outIdx}/{@code outCost} les voisins accessibles depuis {@code index}.
     * Une diagonale n'est autorisée que si les deux cases orthogonales adjacentes sont libres.
     *
     * @return le nombre de voisins trouvés (au plus 8)
     */
    public int neighbors(int index, Movement movement, int[] outIdx, double[] outCost) {
        int x = index % width;
        int y = index / width;
        int n = 0;
        for (int d = 0; d < movement.count(); d++) {
            int nx = x + movement.dx(d);
            int ny = y + movement.dy(d);
            if (nx < 0 || ny < 0 || nx >= width || ny >= height) {
                continue;
            }
            int ni = ny * width + nx;
            if (blocked[ni]) {
                continue;
            }
            if (movement.isDiagonal(d) && (blocked[y * width + nx] || blocked[ny * width + x])) {
                continue;
            }
            outIdx[n] = ni;
            outCost[n] = movement.cost(d);
            n++;
        }
        return n;
    }

    /** Vérifie qu'un déplacement d'une case vers une case voisine est légal. */
    public boolean canMove(Position from, Position to, Movement movement) {
        int dx = to.x() - from.x();
        int dy = to.y() - from.y();
        if (dx < -1 || dx > 1 || dy < -1 || dy > 1 || (dx == 0 && dy == 0)) {
            return false;
        }
        if (!isFree(from) || !isFree(to)) {
            return false;
        }
        if (dx != 0 && dy != 0) {
            return movement == Movement.EIGHT
                    && isFree(from.x() + dx, from.y())
                    && isFree(from.x(), from.y() + dy);
        }
        return true;
    }
}
