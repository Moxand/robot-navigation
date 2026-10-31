package com.robotnav.algorithm;

/** Issue d'une recherche de chemin. */
public enum SearchStatus {
    /** Un chemin complet a été trouvé. */
    TROUVE("Chemin trouvé"),
    /** La recherche s'est terminée sans atteindre la destination : elle est inaccessible. */
    AUCUN_CHEMIN("Aucun chemin"),
    /** Le budget de temps est épuisé (le chemin renvoyé, s'il existe, est partiel). */
    TEMPS_ECOULE("Temps écoulé");

    private final String label;

    SearchStatus(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
