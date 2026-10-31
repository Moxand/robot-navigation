package com.robotnav.util;

import java.util.Locale;

/** Chronomètre minimal et formatage des durées. */
public final class Stopwatch {

    private final long start = System.nanoTime();

    public static Stopwatch start() {
        return new Stopwatch();
    }

    public long elapsedNanos() {
        return System.nanoTime() - start;
    }

    public double elapsedMillis() {
        return elapsedNanos() / 1_000_000.0;
    }

    /** Formate une durée en nanosecondes : « 850 µs », « 3,42 ms » ou « 1,25 s ». */
    public static String format(long nanos) {
        if (nanos < 1_000_000L) {
            return String.format(Locale.FRANCE, "%.0f µs", nanos / 1_000.0);
        }
        if (nanos < 1_000_000_000L) {
            return String.format(Locale.FRANCE, "%.2f ms", nanos / 1_000_000.0);
        }
        return String.format(Locale.FRANCE, "%.2f s", nanos / 1_000_000_000.0);
    }
}
