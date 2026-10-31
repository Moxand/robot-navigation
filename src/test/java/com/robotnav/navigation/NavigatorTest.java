package com.robotnav.navigation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.robotnav.algorithm.PathFinder;
import com.robotnav.algorithm.PathFinderFactory;
import com.robotnav.algorithm.PathResult;
import com.robotnav.algorithm.TimeBudget;
import com.robotnav.algorithm.basic.DijkstraSearch;
import com.robotnav.algorithm.heuristic.Heuristics;
import com.robotnav.model.Environment;
import com.robotnav.model.Movement;
import com.robotnav.model.Position;
import org.junit.jupiter.api.Test;

class NavigatorTest {

    @Test
    void robotReachesGoalOnStaticMapWithEveryAlgorithm() {
        for (PathFinder finder : PathFinderFactory.createAll()) {
            for (long seed = 1; seed <= 25; seed++) {
                Environment env = new Environment(30, 18);
                env.randomize(0.2, seed);
                PathResult ref = new DijkstraSearch().findPath(env.grid(), env.start(), env.goal(),
                        env.movement(), Heuristics.OCTILE, TimeBudget.unlimited());
                Navigator nav = new Navigator(env, finder, Heuristics.OCTILE, 0);
                nav.begin();
                int guard = 2000;
                while (nav.state() == Navigator.State.MOVING && guard-- > 0) {
                    nav.step();
                }
                if (ref.found()) {
                    assertEquals(Navigator.State.ARRIVED, nav.state(), finder.name() + " seed " + seed);
                    assertEquals(env.goal(), env.robotPosition());
                    assertEquals(0, nav.replans(), finder.name() + " : aucun replan attendu sur carte statique");
                    if (finder.guaranteesOptimal()) {
                        assertEquals(ref.length(), env.robot().traveledDistance(), 1e-6, finder.name());
                    }
                } else {
                    assertEquals(Navigator.State.BLOCKED, nav.state(), finder.name());
                }
            }
        }
    }

    @Test
    void robotReplansWhenAnObstacleAppearsOnItsPath() {
        for (PathFinder finder : PathFinderFactory.createAll()) {
            Environment env = new Environment(30, 11);
            env.setStart(1, 5);
            env.setGoal(28, 5);
            Navigator nav = new Navigator(env, finder, Heuristics.OCTILE, 0);
            nav.begin();
            for (int i = 0; i < 4; i++) {
                nav.step();
            }
            Position blocked = null;
            for (Position p : nav.remainingPath().subList(2, nav.remainingPath().size() - 1)) {
                if (env.setObstacle(p.x(), p.y(), true)) {
                    blocked = p;
                    break;
                }
            }
            assertNotNull(blocked, finder.name());
            int guard = 500;
            while (nav.state() == Navigator.State.MOVING && guard-- > 0) {
                nav.step();
            }
            assertEquals(Navigator.State.ARRIVED, nav.state(), finder.name());
            assertTrue(nav.replans() >= 1, finder.name() + " devait replanifier");
            assertTrue(!env.robot().trail().contains(blocked), finder.name() + " a traversé l'obstacle");
        }
    }

    @Test
    void robotReportsBlockedThenRecoversWhenWallDisappears() {
        Environment env = new Environment(20, 9);
        env.setStart(1, 4);
        env.setGoal(18, 4);
        for (int y = 0; y < 9; y++) {
            env.setObstacle(10, y, true); // mur complet
        }
        Navigator nav = new Navigator(env, PathFinderFactory.createAll().get(3), Heuristics.OCTILE, 0);
        nav.begin();
        assertEquals(Navigator.State.BLOCKED, nav.state());
        env.setObstacle(10, 4, false); // une porte s'ouvre
        nav.step();
        assertEquals(Navigator.State.MOVING, nav.state());
        int guard = 200;
        while (nav.state() == Navigator.State.MOVING && guard-- > 0) {
            nav.step();
        }
        assertEquals(Navigator.State.ARRIVED, nav.state());
    }

    @Test
    void changingMovementModelResetsThePlan() {
        Environment env = new Environment(20, 10);
        Navigator nav = new Navigator(env, PathFinderFactory.createAll().get(3), Heuristics.OCTILE, 0);
        nav.begin();
        assertTrue(nav.isActive());
        env.setMovement(Movement.FOUR);
        assertTrue(!nav.isActive());
        nav.step(); // redémarre automatiquement
        assertTrue(nav.isActive());
    }
}
