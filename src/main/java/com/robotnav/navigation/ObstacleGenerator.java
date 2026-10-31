package com.robotnav.navigation;

import com.robotnav.model.Environment;
import com.robotnav.model.Grid;
import com.robotnav.model.Position;
import java.util.List;
import java.util.Random;

/** Simule un environnement dynamique : obstacles qui apparaissent ou disparaissent. */
public final class ObstacleGenerator {

    private final Random rnd;

    public ObstacleGenerator(long seed) {
        this.rnd = new Random(seed);
    }

    /**
     * Provoque un changement aléatoire : ajout d'un obstacle (probabilité {@code addProbability})
     * ou retrait d'un obstacle existant.
     *
     * @return l'événement appliqué, ou null si rien n'a pu être modifié
     */
    public ObstacleEvent randomChange(Environment env, double addProbability) {
        Grid g = env.grid();
        boolean add = rnd.nextDouble() < addProbability || g.blockedCount() == 0;
        for (int attempt = 0; attempt < 60; attempt++) {
            int x = rnd.nextInt(g.width());
            int y = rnd.nextInt(g.height());
            if (add && !g.isBlocked(x, y) && !env.isProtected(x, y)) {
                if (env.setObstacle(x, y, true)) {
                    return new ObstacleEvent(x, y, true);
                }
            } else if (!add && g.isBlocked(x, y)) {
                if (env.setObstacle(x, y, false)) {
                    return new ObstacleEvent(x, y, false);
                }
            }
        }
        return null;
    }

    /**
     * Pose un obstacle sur une case du chemin restant, au moins {@code minAhead} cases devant le robot :
     * force une replanification (utile pour la démonstration).
     */
    public ObstacleEvent blockAhead(Environment env, List<Position> remaining, int minAhead) {
        if (remaining.size() <= minAhead + 1) {
            return null;
        }
        int lo = minAhead;
        int hi = remaining.size() - 2; // jamais la destination
        if (hi < lo) {
            return null;
        }
        for (int attempt = 0; attempt < 20; attempt++) {
            Position p = remaining.get(lo + rnd.nextInt(hi - lo + 1));
            if (env.setObstacle(p.x(), p.y(), true)) {
                return new ObstacleEvent(p.x(), p.y(), true);
            }
        }
        return null;
    }
}
