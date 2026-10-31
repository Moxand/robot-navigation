package com.robotnav.navigation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.robotnav.algorithm.PathFinder;
import com.robotnav.algorithm.PathFinderFactory;
import com.robotnav.algorithm.PathResult;
import com.robotnav.algorithm.TimeBudget;
import com.robotnav.algorithm.basic.DijkstraSearch;
import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.algorithm.heuristic.Heuristics;
import com.robotnav.model.Environment;
import com.robotnav.model.Movement;
import com.robotnav.model.Position;
import org.junit.jupiter.api.Test;

/**
 * Simulation « sauvage » : des obstacles apparaissent et disparaissent en permanence.
 * On vérifie à chaque pas que le robot reste cohérent et qu'une replanification d'un algorithme
 * optimal (y compris D* Lite incrémental) est aussi courte que celle de Dijkstra.
 */
class ReplanningTest {

    @Test
    void robotStaysConsistentUnderContinuousChanges() {
        for (Movement movement : Movement.values()) {
            Heuristic h = Heuristics.defaultFor(movement);
            for (PathFinder finder : PathFinderFactory.createAll()) {
                for (long seed = 1; seed <= 25; seed++) {
                    run(finder, movement, h, seed);
                }
            }
        }
    }

    private void run(PathFinder finder, Movement movement, Heuristic h, long seed) {
        Environment env = new Environment(26, 16);
        env.setMovement(movement);
        env.randomize(0.18, seed);
        Navigator nav = new Navigator(env, finder, h, 0);
        ObstacleGenerator gen = new ObstacleGenerator(seed * 7);
        DijkstraSearch ref = new DijkstraSearch();
        nav.begin();
        for (int step = 0; step < 300 && nav.state() != Navigator.State.ARRIVED; step++) {
            if (step % 2 == 0) {
                gen.randomChange(env, 0.6);
            }
            Position before = env.robotPosition();
            int plansBefore = nav.plans();
            nav.step();
            Position pos = env.robotPosition();
            String ctx = finder.name() + " " + movement + " seed " + seed + " pas " + step;

            assertTrue(env.grid().isFree(pos), ctx + " : robot sur un obstacle");
            if (!pos.equals(before)) {
                assertTrue(env.grid().canMove(before, pos, movement), ctx + " : déplacement illégal");
            }
            if (nav.state() == Navigator.State.BLOCKED) {
                PathResult r = ref.findPath(env.grid(), pos, env.goal(), movement, h, TimeBudget.unlimited());
                assertFalse(r.found(), ctx + " : déclaré bloqué alors qu'un chemin existe");
            }
            if (nav.plans() > plansBefore && finder.guaranteesOptimal()
                    && nav.lastResult().found()) {
                PathResult r = ref.findPath(env.grid(), before, env.goal(), movement, h, TimeBudget.unlimited());
                assertEquals(r.length(), nav.lastResult().length(), 1e-6,
                        ctx + " : replanification non optimale");
            }
            if (nav.state() == Navigator.State.MOVING) {
                assertTrue(PathValidator.isValid(env.grid(), nav.remainingPath(), 0, movement),
                        ctx + " : chemin affiché impraticable");
            }
        }
    }

    @Test
    void blockAheadForcesReplanning() {
        Environment env = new Environment(30, 11);
        env.setStart(1, 5);
        env.setGoal(28, 5);
        Navigator nav = new Navigator(env, PathFinderFactory.createAll().get(7), Heuristics.OCTILE, 0);
        nav.begin();
        nav.step();
        ObstacleGenerator gen = new ObstacleGenerator(1);
        ObstacleEvent e = gen.blockAhead(env, nav.remainingPath(), 2);
        assertTrue(e != null && e.blocked());
        int before = nav.replans();
        nav.step();
        assertEquals(before + 1, nav.replans());
    }
}
