package com.robotnav.algorithm;

/** Limite de temps de calcul d'une recherche (horloge monotone {@link System#nanoTime()}). */
public final class TimeBudget {

    private static final TimeBudget UNLIMITED = new TimeBudget(Long.MAX_VALUE, true);

    private final long deadline;
    private final boolean unlimited;

    private TimeBudget(long deadline, boolean unlimited) {
        this.deadline = deadline;
        this.unlimited = unlimited;
    }

    public static TimeBudget unlimited() {
        return UNLIMITED;
    }

    /** Budget de {@code millis} millisecondes à partir de maintenant ; 0 ou négatif = illimité. */
    public static TimeBudget ofMillis(long millis) {
        if (millis <= 0) {
            return UNLIMITED;
        }
        return new TimeBudget(System.nanoTime() + millis * 1_000_000L, false);
    }

    public boolean isUnlimited() {
        return unlimited;
    }

    public boolean expired() {
        return !unlimited && System.nanoTime() - deadline >= 0;
    }
}
