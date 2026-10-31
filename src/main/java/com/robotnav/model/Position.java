package com.robotnav.model;

/** Coordonnées d'une case de la grille (x = colonne, y = ligne). */
public record Position(int x, int y) {

    public Position translate(int dx, int dy) {
        return new Position(x + dx, y + dy);
    }

    /** Distance euclidienne entre deux cases. */
    public double distanceTo(Position other) {
        return Math.hypot(x - other.x, y - other.y);
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ")";
    }
}
