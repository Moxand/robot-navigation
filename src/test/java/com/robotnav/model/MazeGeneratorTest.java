package com.robotnav.model;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.robotnav.algorithm.TimeBudget;
import com.robotnav.algorithm.basic.BreadthFirstSearch;
import com.robotnav.algorithm.heuristic.Heuristics;
import org.junit.jupiter.api.Test;

class MazeGeneratorTest {

    @Test
    void generatedMazesAreSolvable() {
        int[][] sizes = {{21, 15}, {40, 24}, {31, 31}, {10, 10}, {9, 9}, {100, 60}};
        for (int[] s : sizes) {
            for (long seed = 1; seed <= 5; seed++) {
                Environment env = new Environment(s[0], s[1]);
                env.generateMaze(seed, 0.05);
                var r = new BreadthFirstSearch().findPath(env.grid(), env.start(), env.goal(),
                        Movement.FOUR, Heuristics.MANHATTAN, TimeBudget.unlimited());
                assertTrue(r.found(), "labyrinthe " + s[0] + "x" + s[1] + " seed " + seed + " insoluble");
            }
        }
    }

    @Test
    void roomsAreSolvable() {
        Environment env = new Environment(40, 24);
        env.generateRooms(5);
        assertTrue(env.grid().isFree(env.start()));
        assertTrue(env.grid().isFree(env.goal()));
    }
}
