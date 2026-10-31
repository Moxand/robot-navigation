package com.robotnav.algorithm.structure;

import java.util.Arrays;

/**
 * Tas binaire minimal indexé : chaque élément est un identifiant de case {@code 0..capacité-1}
 * associé à une clé à deux composantes (ordre lexicographique). Il supporte l'insertion,
 * la mise à jour de clé (decrease/increase-key) et la suppression d'un élément arbitraire
 * en O(log n), sans aucun boxing.
 */
public final class BinaryHeap {

    private final int[] heap;
    private final int[] pos;
    private final double[] key1;
    private final double[] key2;
    private int size;

    public BinaryHeap(int capacity) {
        heap = new int[capacity];
        pos = new int[capacity];
        key1 = new double[capacity];
        key2 = new double[capacity];
        Arrays.fill(pos, -1);
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public boolean contains(int id) {
        return pos[id] >= 0;
    }

    public void clear() {
        for (int i = 0; i < size; i++) {
            pos[heap[i]] = -1;
        }
        size = 0;
    }

    /** Insère l'élément, ou met à jour sa clé s'il est déjà présent. */
    public void push(int id, double k1, double k2) {
        key1[id] = k1;
        key2[id] = k2;
        if (pos[id] < 0) {
            heap[size] = id;
            pos[id] = size;
            size++;
            siftUp(size - 1);
        } else {
            int i = pos[id];
            siftUp(i);
            siftDown(pos[id]);
        }
    }

    public int peek() {
        return heap[0];
    }

    public double peekKey1() {
        return key1[heap[0]];
    }

    public double peekKey2() {
        return key2[heap[0]];
    }

    /** Retire et renvoie l'élément de clé minimale. */
    public int pop() {
        int top = heap[0];
        removeAt(0);
        return top;
    }

    public void remove(int id) {
        int i = pos[id];
        if (i >= 0) {
            removeAt(i);
        }
    }

    /** Copie les identifiants présents dans {@code out} et renvoie leur nombre. */
    public int copyIds(int[] out) {
        System.arraycopy(heap, 0, out, 0, size);
        return size;
    }

    private void removeAt(int i) {
        int id = heap[i];
        size--;
        pos[id] = -1;
        if (i == size) {
            return;
        }
        int last = heap[size];
        heap[i] = last;
        pos[last] = i;
        siftUp(i);
        siftDown(pos[last]);
    }

    private boolean less(int a, int b) {
        double ka = key1[a];
        double kb = key1[b];
        if (ka != kb) {
            return ka < kb;
        }
        return key2[a] < key2[b];
    }

    private void siftUp(int i) {
        int id = heap[i];
        while (i > 0) {
            int parent = (i - 1) >>> 1;
            if (!less(id, heap[parent])) {
                break;
            }
            heap[i] = heap[parent];
            pos[heap[i]] = i;
            i = parent;
        }
        heap[i] = id;
        pos[id] = i;
    }

    private void siftDown(int i) {
        int id = heap[i];
        int half = size >>> 1;
        while (i < half) {
            int child = 2 * i + 1;
            int right = child + 1;
            if (right < size && less(heap[right], heap[child])) {
                child = right;
            }
            if (!less(heap[child], id)) {
                break;
            }
            heap[i] = heap[child];
            pos[heap[i]] = i;
            i = child;
        }
        heap[i] = id;
        pos[id] = i;
    }
}
