package com.robotnav.model;

import com.robotnav.util.MapIO;
import com.robotnav.util.MazeGenerator;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * L'environnement : grille, robot, départ et destination. Toute modification passe par
 * cette classe, qui prévient ses observateurs (interface graphique, navigateur) — patron Observer.
 * L'accès se fait depuis le thread graphique : aucune synchronisation n'est nécessaire.
 */
public final class Environment {

    /** Observateur des changements de l'environnement. */
    public interface Listener {
        /** Une case a changé d'état (obstacle apparu ou disparu). */
        default void onCellChanged(int x, int y, boolean blocked) {
        }

        /** Le robot a avancé. */
        default void onRobotMoved(Position from, Position to) {
        }

        /** Structure modifiée : redimensionnement, chargement, départ/arrivée déplacés, reset... */
        default void onLayoutChanged() {
        }
    }

    private Grid grid;
    private Position start;
    private Position goal;
    private final Robot robot;
    private Movement movement = Movement.EIGHT;
    private final List<Listener> listeners = new ArrayList<>();

    public Environment(int width, int height) {
        this.grid = new Grid(width, height);
        this.start = new Position(1, height / 2);
        this.goal = new Position(width - 2, height / 2);
        this.robot = new Robot(start);
    }

    // ------------------------------------------------------------------ observateurs

    public void addListener(Listener l) {
        listeners.add(l);
    }

    public void removeListener(Listener l) {
        listeners.remove(l);
    }

    private void fireLayout() {
        for (Listener l : new ArrayList<>(listeners)) {
            l.onLayoutChanged();
        }
    }

    // ------------------------------------------------------------------ accès

    public Grid grid() {
        return grid;
    }

    public Position start() {
        return start;
    }

    public Position goal() {
        return goal;
    }

    public Robot robot() {
        return robot;
    }

    public Position robotPosition() {
        return robot.position();
    }

    public Movement movement() {
        return movement;
    }

    public void setMovement(Movement m) {
        if (m != movement) {
            movement = m;
            fireLayout();
        }
    }

    public CellType typeAt(int x, int y) {
        if (x == goal.x() && y == goal.y()) {
            return CellType.ARRIVEE;
        }
        if (x == start.x() && y == start.y()) {
            return CellType.DEPART;
        }
        return grid.isBlocked(x, y) ? CellType.OBSTACLE : CellType.LIBRE;
    }

    /** Une case protégée ne peut pas recevoir d'obstacle (robot, départ, arrivée). */
    public boolean isProtected(int x, int y) {
        return (x == robot.position().x() && y == robot.position().y())
                || (x == start.x() && y == start.y())
                || (x == goal.x() && y == goal.y());
    }

    // ------------------------------------------------------------------ obstacles

    /** @return true si la case a réellement changé. */
    public boolean setObstacle(int x, int y, boolean blocked) {
        if (!grid.inBounds(x, y) || (blocked && isProtected(x, y))) {
            return false;
        }
        if (!grid.setBlocked(x, y, blocked)) {
            return false;
        }
        for (Listener l : new ArrayList<>(listeners)) {
            l.onCellChanged(x, y, blocked);
        }
        return true;
    }

    public boolean toggleObstacle(int x, int y) {
        return setObstacle(x, y, !grid.isBlocked(x, y));
    }

    public void clearObstacles() {
        grid.clear();
        fireLayout();
    }

    public void randomize(double density, long seed) {
        grid.fillRandom(density, new Random(seed));
        ensureEndpointsFree();
        fireLayout();
    }

    public void generateMaze(long seed, double braid) {
        int w = grid.width();
        int h = grid.height();
        grid = MazeGenerator.maze(w, h, seed, braid);
        start = new Position(1, 1);
        goal = new Position(lastOdd(w), lastOdd(h));
        ensureEndpointsFree();
        robot.reset(start);
        fireLayout();
    }

    /** Pièces séparées par des murs percés de portes ; départ et arrivée aux coins opposés. */
    public void generateRooms(long seed) {
        grid = MazeGenerator.rooms(grid.width(), grid.height(), seed);
        start = new Position(0, 0);
        goal = new Position(grid.width() - 1, grid.height() - 1);
        ensureEndpointsFree();
        robot.reset(start);
        fireLayout();
    }

    private static int lastOdd(int n) {
        int v = n - 2;
        return v % 2 == 1 ? v : v - 1;
    }

    private void ensureEndpointsFree() {
        grid.setBlocked(start.x(), start.y(), false);
        grid.setBlocked(goal.x(), goal.y(), false);
        if (grid.inBounds(robot.position())) {
            grid.setBlocked(robot.position().x(), robot.position().y(), false);
        }
    }

    // ------------------------------------------------------------------ robot, départ, arrivée

    public void moveRobot(Position to) {
        Position from = robot.position();
        robot.moveTo(to);
        for (Listener l : new ArrayList<>(listeners)) {
            l.onRobotMoved(from, to);
        }
    }

    public void resetRobot() {
        robot.reset(start);
        fireLayout();
    }

    /** Déplace le point de départ (le robot y est replacé). */
    public boolean setStart(int x, int y) {
        if (!grid.inBounds(x, y) || (x == goal.x() && y == goal.y())) {
            return false;
        }
        grid.setBlocked(x, y, false);
        start = new Position(x, y);
        robot.reset(start);
        fireLayout();
        return true;
    }

    public boolean setGoal(int x, int y) {
        if (!grid.inBounds(x, y) || (x == robot.position().x() && y == robot.position().y())
                || (x == start.x() && y == start.y())) {
            return false;
        }
        grid.setBlocked(x, y, false);
        goal = new Position(x, y);
        fireLayout();
        return true;
    }

    // ------------------------------------------------------------------ taille, cartes

    public void resize(int width, int height) {
        Grid g = new Grid(width, height);
        for (int y = 0; y < Math.min(height, grid.height()); y++) {
            for (int x = 0; x < Math.min(width, grid.width()); x++) {
                g.setBlocked(x, y, grid.isBlocked(x, y));
            }
        }
        grid = g;
        start = new Position(Math.min(start.x(), width - 1), Math.min(start.y(), height - 1));
        goal = new Position(Math.min(goal.x(), width - 1), Math.min(goal.y(), height - 1));
        if (goal.equals(start)) {
            goal = new Position(width - 1, height - 1);
        }
        robot.reset(start);
        ensureEndpointsFree();
        fireLayout();
    }

    public void load(MapIO.MapData data) {
        grid = data.grid();
        start = data.start();
        goal = data.goal();
        robot.reset(start);
        fireLayout();
    }
}
