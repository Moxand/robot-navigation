package com.robotnav.util;

/** Paramètres centralisés de l'application. */
public final class Config {

    public static final int DEFAULT_COLS = 40;
    public static final int DEFAULT_ROWS = 24;
    public static final int MIN_SIZE = 5;
    public static final int MAX_SIZE = 200;

    public static final double DEFAULT_DENSITY = 0.22;
    public static final long DEFAULT_BUDGET_MS = 50;
    public static final int DEFAULT_SPEED = 12;          // déplacements par seconde
    public static final double DEFAULT_DYNAMISM = 0.25;  // probabilité de changement par déplacement
    public static final long RANDOM_SEED = 2026L;

    public static final String APP_TITLE = "Navigation intelligente d'un robot";

    private Config() {
    }
}
