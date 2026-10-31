package com.robotnav.algorithm.structure;

import java.util.Arrays;

/**
 * Tableaux de travail réutilisables d'une recherche à l'autre (g, parent, état).
 * Un compteur de « génération » évite de les réinitialiser : une case dont l'estampille
 * diffère de la génération courante est considérée comme jamais visitée.
 */
public final class SearchArrays {

    public static final double INF = Double.POSITIVE_INFINITY;
    public static final byte UNSEEN = 0;
    public static final byte OPEN = 1;
    public static final byte CLOSED = 2;
    public static final byte INCONS = 3;

    private double[] g = new double[0];
    private int[] parent = new int[0];
    private int[] stamp = new int[0];
    private byte[] state = new byte[0];
    private int generation;

    /** Prépare une nouvelle recherche sur une grille de {@code size} cases. */
    public void prepare(int size) {
        if (g.length != size) {
            g = new double[size];
            parent = new int[size];
            stamp = new int[size];
            state = new byte[size];
            generation = 0;
        }
        generation++;
        if (generation == Integer.MAX_VALUE) {
            Arrays.fill(stamp, 0);
            generation = 1;
        }
    }

    private void touch(int i) {
        if (stamp[i] != generation) {
            stamp[i] = generation;
            g[i] = INF;
            parent[i] = -1;
            state[i] = UNSEEN;
        }
    }

    public double g(int i) {
        return stamp[i] == generation ? g[i] : INF;
    }

    public void setG(int i, double value) {
        touch(i);
        g[i] = value;
    }

    public int parent(int i) {
        return stamp[i] == generation ? parent[i] : -1;
    }

    public void setParent(int i, int p) {
        touch(i);
        parent[i] = p;
    }

    public byte state(int i) {
        return stamp[i] == generation ? state[i] : UNSEEN;
    }

    public void setState(int i, byte s) {
        touch(i);
        state[i] = s;
    }
}
