package com.robotnav.gui;

import com.robotnav.model.Environment;
import com.robotnav.navigation.Navigator;
import com.robotnav.navigation.ObstacleGenerator;
import com.robotnav.util.Config;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.Timer;

/**
 * Pilote la simulation : un minuteur Swing déclenche un déplacement par « tick ».
 * Tout s'exécute sur le thread graphique ; le temps de calcul de chaque recherche est borné
 * par le budget de temps, ce qui garantit une interface toujours réactive.
 * Gère aussi l'aperçu automatique du chemin quand la simulation est à l'arrêt.
 */
public final class SimulationController implements Environment.Listener {

    private final Environment env;
    private final Navigator nav;
    private final GridPanel panel;
    private final ObstacleGenerator generator = new ObstacleGenerator(Config.RANDOM_SEED);
    private final Random rnd = new Random(Config.RANDOM_SEED + 1);
    private final Timer timer;
    private final List<Runnable> listeners = new ArrayList<>();

    private boolean dynamic;
    private double dynamism = Config.DEFAULT_DYNAMISM;
    private boolean autoPreview = true;

    public SimulationController(Environment env, Navigator nav, GridPanel panel) {
        this.env = env;
        this.nav = nav;
        this.panel = panel;
        this.timer = new Timer(1000 / Config.DEFAULT_SPEED, e -> tick());
        timer.setCoalesce(true);
        setSpeed(Config.DEFAULT_SPEED);
        env.addListener(this);
    }

    public void addChangeListener(Runnable r) {
        listeners.add(r);
    }

    public void fireChanged() {
        for (Runnable r : listeners) {
            r.run();
        }
    }

    // ------------------------------------------------------------------ commandes

    public boolean isRunning() {
        return timer.isRunning();
    }

    public void start() {
        if (nav.state() == Navigator.State.ARRIVED) {
            env.resetRobot();
        }
        timer.start();
        fireChanged();
    }

    public void pause() {
        timer.stop();
        fireChanged();
    }

    public void toggle() {
        if (isRunning()) {
            pause();
        } else {
            start();
        }
    }

    /** Un seul déplacement. */
    public void stepOnce() {
        if (isRunning()) {
            timer.stop();
        }
        if (nav.state() == Navigator.State.ARRIVED) {
            env.resetRobot();
        }
        nav.step();
        fireChanged();
    }

    public void reset() {
        timer.stop();
        env.resetRobot(); // déclenche onLayoutChanged : navigation réinitialisée et aperçu recalculé
        fireChanged();
    }

    /** Calcule et affiche le chemin sans bouger le robot. */
    public void preview() {
        if (!isRunning() && !nav.isActive()) {
            nav.preview();
        }
        fireChanged();
    }

    /** Pose un obstacle sur le chemin restant pour forcer une replanification. */
    public void blockPathAhead() {
        generator.blockAhead(env, nav.remainingPath(), 2);
        fireChanged();
    }

    // ------------------------------------------------------------------ réglages

    /** Vitesse en déplacements par seconde. */
    public void setSpeed(int stepsPerSecond) {
        int delay = Math.max(1, 1000 / Math.max(1, stepsPerSecond));
        timer.setDelay(delay);
        panel.setStepDurationMillis(delay);
    }

    public void setDynamic(boolean dynamic) {
        this.dynamic = dynamic;
    }

    /** Probabilité (0 à 1) qu'un changement d'obstacle survienne à chaque déplacement. */
    public void setDynamism(double p) {
        this.dynamism = p;
    }

    public void setAutoPreview(boolean on) {
        this.autoPreview = on;
        if (on) {
            preview();
        }
    }

    // ------------------------------------------------------------------ boucle

    private void tick() {
        if (dynamic && rnd.nextDouble() < dynamism) {
            generator.randomChange(env, 0.6);
        }
        nav.step();
        if (nav.state() == Navigator.State.ARRIVED) {
            timer.stop();
        }
        fireChanged();
    }

    // ------------------------------------------------------------------ observateur

    @Override
    public void onCellChanged(int x, int y, boolean blocked) {
        refreshPreview();
    }

    @Override
    public void onLayoutChanged() {
        refreshPreview();
    }

    private void refreshPreview() {
        if (autoPreview && !isRunning() && !nav.isActive()) {
            nav.preview();
        }
        fireChanged();
    }
}
