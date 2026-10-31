package com.robotnav.model;

/**
 * Modèle de déplacement du robot : 4 directions (haut, droite, bas, gauche)
 * ou 8 directions (avec diagonales). Les diagonales coûtent √2 et sont interdites
 * lorsqu'elles « coupent le coin » d'un obstacle.
 */
public enum Movement {
    FOUR("4 directions", 4),
    EIGHT("8 directions", 8);

    public static final double DIAGONAL_COST = Math.sqrt(2.0);

    // Ordre : N, E, S, O, puis NE, SE, SO, NO (les 4 premières sont orthogonales).
    private static final int[] DX = {0, 1, 0, -1, 1, 1, -1, -1};
    private static final int[] DY = {-1, 0, 1, 0, -1, 1, 1, -1};

    private final String label;
    private final int count;

    Movement(String label, int count) {
        this.label = label;
        this.count = count;
    }

    /** Nombre de directions autorisées. */
    public int count() {
        return count;
    }

    public int dx(int d) {
        return DX[d];
    }

    public int dy(int d) {
        return DY[d];
    }

    public boolean isDiagonal(int d) {
        return d >= 4;
    }

    public double cost(int d) {
        return d >= 4 ? DIAGONAL_COST : 1.0;
    }

    @Override
    public String toString() {
        return label;
    }
}
