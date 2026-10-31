package com.robotnav.model;

/** Nature d'une case, utilisée pour l'affichage et les outils de dessin. */
public enum CellType {
    LIBRE("Libre"),
    OBSTACLE("Obstacle"),
    DEPART("Départ"),
    ARRIVEE("Arrivée");

    private final String label;

    CellType(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
