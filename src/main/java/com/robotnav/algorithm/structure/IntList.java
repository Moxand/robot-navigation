package com.robotnav.algorithm.structure;

import java.util.Arrays;

/** Liste d'entiers primitifs extensible (évite le boxing de {@code List<Integer>}). */
public final class IntList {

    private int[] data;
    private int size;

    public IntList() {
        this(64);
    }

    public IntList(int capacity) {
        data = new int[Math.max(4, capacity)];
    }

    public void add(int value) {
        if (size == data.length) {
            data = Arrays.copyOf(data, size * 2);
        }
        data[size++] = value;
    }

    public int get(int i) {
        return data[i];
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        size = 0;
    }

    public int[] toArray() {
        return Arrays.copyOf(data, size);
    }
}
