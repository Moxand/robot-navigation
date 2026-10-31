package com.robotnav.navigation;

import com.robotnav.algorithm.IncrementalPathFinder;
import com.robotnav.algorithm.PathFinder;
import com.robotnav.algorithm.PathResult;
import com.robotnav.algorithm.SearchStatus;
import com.robotnav.algorithm.TimeBudget;
import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.model.Environment;
import com.robotnav.model.Position;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Cerveau du robot : planifie un chemin, le suit case par case et le replanifie dès que
 * l'environnement le rend impraticable (obstacle apparu sur le trajet) ou potentiellement
 * améliorable (obstacle disparu). Un appel à {@link #step()} = un déplacement d'une case.
 */
public final class Navigator implements Environment.Listener {

    /** État de la navigation. */
    public enum State {
        IDLE("Prêt"),
        MOVING("En route"),
        BLOCKED("Bloqué"),
        ARRIVED("Arrivé");

        private final String label;

        State(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final Environment env;
    private PathFinder finder;
    private Heuristic heuristic;
    private long budgetMillis;
    private ReplanStrategy strategy;

    private State state = State.IDLE;
    private boolean active;
    private List<Position> path = List.of();
    private int pathIndex;
    private PathResult lastResult;
    private boolean lastWasTimeout;
    private final List<ObstacleEvent> pending = new ArrayList<>();

    // Statistiques cumulées de la session
    private int plans;
    private long totalExpanded;
    private long totalNanos;
    private int steps;

    public Navigator(Environment env, PathFinder finder, Heuristic heuristic, long budgetMillis) {
        this.env = env;
        env.addListener(this);
        configure(finder, heuristic, budgetMillis);
    }

    // ------------------------------------------------------------------ configuration

    /** Change d'algorithme / heuristique / budget. Si une navigation est en cours, elle continue. */
    public void configure(PathFinder newFinder, Heuristic newHeuristic, long newBudgetMillis) {
        this.finder = newFinder;
        this.heuristic = newHeuristic;
        this.budgetMillis = newBudgetMillis;
        this.strategy = newFinder instanceof IncrementalPathFinder inc
                ? new IncrementalReplanStrategy(inc) : new FullReplanStrategy(newFinder);
        if (active && state != State.ARRIVED) {
            strategy.begin(env, heuristic);
            path = List.of();
            pathIndex = 0;
            pending.clear();
            state = State.MOVING;
        }
    }

    public PathFinder finder() {
        return finder;
    }

    public ReplanStrategy strategy() {
        return strategy;
    }

    // ------------------------------------------------------------------ cycle de vie

    /** Démarre une nouvelle session depuis la position actuelle du robot. */
    public void begin() {
        active = true;
        plans = 0;
        totalExpanded = 0;
        totalNanos = 0;
        steps = 0;
        pending.clear();
        path = List.of();
        pathIndex = 0;
        lastResult = null;
        strategy.begin(env, heuristic);
        if (env.robotPosition().equals(env.goal())) {
            state = State.ARRIVED;
            return;
        }
        state = State.MOVING;
        replan();
    }

    /** Abandonne la session (le robot n'est pas déplacé). */
    public void reset() {
        active = false;
        state = State.IDLE;
        path = List.of();
        pathIndex = 0;
        lastResult = null;
        lastWasTimeout = false;
        pending.clear();
        plans = 0;
        totalExpanded = 0;
        totalNanos = 0;
        steps = 0;
    }

    /** Planifie sans bouger le robot : affiche le chemin prévu avant de lancer la simulation. */
    public void preview() {
        begin();
        active = false;
        if (state == State.MOVING) {
            state = State.IDLE;
        }
    }

    // ------------------------------------------------------------------ boucle principale

    /** Exécute un pas : réagit aux changements puis avance le robot d'une case. */
    public void step() {
        if (!active) {
            begin();
            if (state == State.ARRIVED || state == State.BLOCKED) {
                return;
            }
        }
        if (state == State.ARRIVED) {
            return;
        }
        Position pos = env.robotPosition();
        if (pos.equals(env.goal())) {
            state = State.ARRIVED;
            return;
        }

        boolean events = !pending.isEmpty();
        boolean removal = false;
        for (ObstacleEvent e : pending) {
            if (!e.blocked()) {
                removal = true;
                break;
            }
        }
        pending.clear();

        boolean exhausted = path.isEmpty() || pathIndex >= path.size() - 1;
        boolean invalid = !exhausted && PathValidator.firstInvalidIndex(
                env.grid(), path, pathIndex, env.movement()) >= 0;

        boolean needReplan;
        if (state == State.BLOCKED) {
            needReplan = events || lastWasTimeout;
        } else {
            needReplan = exhausted || invalid || removal;
        }
        if (needReplan) {
            replan();
        }
        if (state != State.MOVING || path.size() < 2 || pathIndex + 1 >= path.size()) {
            return;
        }

        Position next = path.get(pathIndex + 1);
        if (!env.grid().canMove(pos, next, env.movement())) {
            path = List.of(); // sécurité : on replanifiera au prochain pas
            return;
        }
        env.moveRobot(next);
        pathIndex++;
        steps++;
        strategy.robotMoved(next);
        if (next.equals(env.goal())) {
            state = State.ARRIVED;
        }
    }

    private void replan() {
        Position from = env.robotPosition();
        PathResult r = strategy.plan(env, from, heuristic, TimeBudget.ofMillis(budgetMillis));
        lastResult = r;
        plans++;
        totalExpanded += r.expanded();
        totalNanos += r.nanos();
        lastWasTimeout = r.status() == SearchStatus.TEMPS_ECOULE;
        if (r.hasPath() && r.path().size() >= 2) {
            path = r.path();
            pathIndex = 0;
            state = State.MOVING;
        } else {
            path = List.of();
            pathIndex = 0;
            state = State.BLOCKED;
        }
    }

    // ------------------------------------------------------------------ observateur d'environnement

    @Override
    public void onCellChanged(int x, int y, boolean blocked) {
        if (!active) {
            return;
        }
        ObstacleEvent e = new ObstacleEvent(x, y, blocked);
        pending.add(e);
        strategy.cellChanged(env, e);
    }

    @Override
    public void onLayoutChanged() {
        reset();
    }

    // ------------------------------------------------------------------ lecture de l'état

    public State state() {
        return state;
    }

    public boolean isActive() {
        return active;
    }

    /** Chemin restant à parcourir, la position actuelle du robot en tête. */
    public List<Position> remainingPath() {
        if (path.isEmpty() || pathIndex >= path.size()) {
            return List.of();
        }
        return Collections.unmodifiableList(path.subList(pathIndex, path.size()));
    }

    public PathResult lastResult() {
        return lastResult;
    }

    /** Nombre de calculs de chemin depuis le début (le premier compris). */
    public int plans() {
        return plans;
    }

    /** Nombre de replanifications (calculs après le premier). */
    public int replans() {
        return Math.max(0, plans - 1);
    }

    public long totalExpanded() {
        return totalExpanded;
    }

    public long totalNanos() {
        return totalNanos;
    }

    public int steps() {
        return steps;
    }
}
