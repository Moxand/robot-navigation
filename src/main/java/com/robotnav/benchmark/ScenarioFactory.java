package com.robotnav.benchmark;

import com.robotnav.algorithm.TimeBudget;
import com.robotnav.algorithm.basic.BreadthFirstSearch;
import com.robotnav.algorithm.heuristic.Heuristics;
import com.robotnav.model.Grid;
import com.robotnav.model.Movement;
import com.robotnav.model.Position;
import com.robotnav.util.MazeGenerator;
import java.util.Random;

/** Génère des scénarios de test reproductibles (graine fixe). */
public final class ScenarioFactory {

    /** Famille de scénarios. */
    public enum Type {
        ALEATOIRE("Obstacles aléatoires"),
        LABYRINTHE("Labyrinthe"),
        PIECES("Pièces et portes");

        private final String label;

        Type(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private ScenarioFactory() {
    }

    /**
     * Crée un scénario. Pour les obstacles aléatoires, on retente (jusqu'à 25 fois) afin d'obtenir
     * une carte dont la destination est atteignable.
     */
    public static Scenario create(Type type, int width, int height, double density, long seed) {
        switch (type) {
            case LABYRINTHE: {
                Grid g = MazeGenerator.maze(width, height, seed, 0.08);
                Position s = new Position(1, 1);
                Position t = new Position(lastOdd(width), lastOdd(height));
                return new Scenario(width + "x" + height + " labyrinthe", g, s, t);
            }
            case PIECES: {
                Grid g = MazeGenerator.rooms(width, height, seed);
                Position s = new Position(0, 0);
                Position t = new Position(width - 1, height - 1);
                g.setBlocked(s.x(), s.y(), false);
                g.setBlocked(t.x(), t.y(), false);
                return new Scenario(width + "x" + height + " pièces", g, s, t);
            }
            default:
                break;
        }
        Scenario last = null;
        for (int attempt = 0; attempt < 25; attempt++) {
            Random rnd = new Random(seed * 31 + attempt);
            Grid g = new Grid(width, height);
            g.fillRandom(density, rnd);
            Position s = new Position(rnd.nextInt(Math.max(1, width / 5)), rnd.nextInt(height));
            Position t = new Position(width - 1 - rnd.nextInt(Math.max(1, width / 5)), rnd.nextInt(height));
            g.setBlocked(s.x(), s.y(), false);
            g.setBlocked(t.x(), t.y(), false);
            String label = width + "x" + height + " @" + Math.round(density * 100) + "%";
            last = new Scenario(label, g, s, t);
            boolean reachable = new BreadthFirstSearch()
                    .findPath(g, s, t, Movement.EIGHT, Heuristics.OCTILE, TimeBudget.unlimited()).found();
            if (reachable) {
                return last;
            }
        }
        return last;
    }

    private static int lastOdd(int n) {
        int v = n - 2;
        return v % 2 == 1 ? v : v - 1;
    }
}
