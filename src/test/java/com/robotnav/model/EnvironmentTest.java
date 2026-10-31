package com.robotnav.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.robotnav.util.MapIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class EnvironmentTest {

    @Test
    void protectedCellsCannotBeBlocked() {
        Environment env = new Environment(20, 10);
        assertFalse(env.setObstacle(env.start().x(), env.start().y(), true));
        assertFalse(env.setObstacle(env.goal().x(), env.goal().y(), true));
        assertTrue(env.setObstacle(5, 5, true));
    }

    @Test
    void listenersReceiveEvents() {
        Environment env = new Environment(20, 10);
        AtomicInteger cells = new AtomicInteger();
        AtomicInteger moves = new AtomicInteger();
        AtomicInteger layouts = new AtomicInteger();
        env.addListener(new Environment.Listener() {
            @Override
            public void onCellChanged(int x, int y, boolean blocked) {
                cells.incrementAndGet();
            }

            @Override
            public void onRobotMoved(Position from, Position to) {
                moves.incrementAndGet();
            }

            @Override
            public void onLayoutChanged() {
                layouts.incrementAndGet();
            }
        });
        env.setObstacle(3, 3, true);
        env.setObstacle(3, 3, true); // sans effet : pas d'événement
        env.moveRobot(env.robotPosition().translate(1, 0));
        env.clearObstacles();
        assertEquals(1, cells.get());
        assertEquals(1, moves.get());
        assertEquals(1, layouts.get());
    }

    @Test
    void mapRoundTrip() throws IOException {
        Environment env = new Environment(25, 12);
        env.randomize(0.25, 42);
        Path file = Files.createTempFile("robotnav", ".map");
        try {
            MapIO.save(file, env.grid(), env.start(), env.goal());
            MapIO.MapData data = MapIO.load(file);
            assertEquals(env.start(), data.start());
            assertEquals(env.goal(), data.goal());
            assertEquals(env.grid().width(), data.grid().width());
            for (int i = 0; i < env.grid().size(); i++) {
                assertEquals(env.grid().isBlocked(i), data.grid().isBlocked(i));
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    void bundledMapsLoad() throws IOException {
        for (String name : new String[]{"couloir.map", "labyrinthe.map", "pieces.map", "impasse.map", "dense.map"}) {
            MapIO.MapData d = MapIO.loadResource(name);
            assertTrue(d.grid().isFree(d.start()));
            assertTrue(d.grid().isFree(d.goal()));
        }
    }

    @Test
    void resizeKeepsEndpointsValid() {
        Environment env = new Environment(40, 24);
        env.resize(10, 8);
        assertTrue(env.grid().inBounds(env.start()));
        assertTrue(env.grid().inBounds(env.goal()));
        assertTrue(env.grid().isFree(env.start()));
        assertTrue(env.grid().isFree(env.goal()));
    }
}
