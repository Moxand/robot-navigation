package com.robotnav.algorithm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.robotnav.algorithm.structure.BinaryHeap;
import java.util.Random;
import org.junit.jupiter.api.Test;

class BinaryHeapTest {

    @Test
    void popsInKeyOrder() {
        BinaryHeap h = new BinaryHeap(100);
        Random rnd = new Random(1);
        double[] keys = new double[100];
        for (int i = 0; i < 100; i++) {
            keys[i] = rnd.nextInt(50);
            h.push(i, keys[i], 0);
        }
        double prev = -1;
        int count = 0;
        while (!h.isEmpty()) {
            int id = h.pop();
            assertTrue(keys[id] >= prev);
            prev = keys[id];
            count++;
        }
        assertEquals(100, count);
    }

    @Test
    void secondaryKeyBreaksTies() {
        BinaryHeap h = new BinaryHeap(3);
        h.push(0, 5, 3);
        h.push(1, 5, 1);
        h.push(2, 5, 2);
        assertEquals(1, h.pop());
        assertEquals(2, h.pop());
        assertEquals(0, h.pop());
    }

    @Test
    void updateAndRemoveWork() {
        BinaryHeap h = new BinaryHeap(10);
        for (int i = 0; i < 10; i++) {
            h.push(i, 10 + i, 0);
        }
        h.push(9, 1, 0); // decrease-key
        assertEquals(9, h.peek());
        h.push(9, 100, 0); // increase-key
        assertEquals(0, h.peek());
        h.remove(0);
        assertFalse(h.contains(0));
        assertEquals(1, h.pop());
        h.clear();
        assertTrue(h.isEmpty());
        assertFalse(h.contains(5));
    }

    @Test
    void randomOperationsMatchReference() {
        Random rnd = new Random(7);
        int n = 200;
        BinaryHeap h = new BinaryHeap(n);
        double[] ref = new double[n];
        boolean[] in = new boolean[n];
        for (int step = 0; step < 5000; step++) {
            int id = rnd.nextInt(n);
            int op = rnd.nextInt(3);
            if (op == 0) {
                ref[id] = rnd.nextInt(1000);
                in[id] = true;
                h.push(id, ref[id], 0);
            } else if (op == 1) {
                in[id] = false;
                h.remove(id);
            } else if (!h.isEmpty()) {
                int top = h.pop();
                double min = Double.MAX_VALUE;
                for (int i = 0; i < n; i++) {
                    if (in[i]) {
                        min = Math.min(min, ref[i]);
                    }
                }
                assertEquals(min, ref[top]);
                in[top] = false;
            }
        }
    }
}
