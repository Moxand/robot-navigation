package com.robotnav.gui;

import com.robotnav.model.Environment;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.SwingUtilities;

/** Traduit les gestes de souris en modifications de l'environnement selon l'outil actif. */
public final class MouseController extends MouseAdapter {

    private final GridPanel panel;
    private final Environment env;
    private boolean paintValue = true;
    private int lastX = -1;
    private int lastY = -1;

    public MouseController(GridPanel panel, Environment env) {
        this.panel = panel;
        this.env = env;
        panel.addMouseListener(this);
        panel.addMouseMotionListener(this);
    }

    @Override
    public void mousePressed(MouseEvent e) {
        int[] c = panel.cellAt(e.getPoint());
        lastX = -1;
        lastY = -1;
        if (c == null) {
            return;
        }
        if (panel.tool() == GridPanel.Tool.OBSTACLE && SwingUtilities.isLeftMouseButton(e)) {
            paintValue = !env.grid().isBlocked(c[0], c[1]); // le premier clic décide : poser ou retirer
        }
        apply(e, c);
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        int[] c = panel.cellAt(e.getPoint());
        if (c == null) {
            return;
        }
        panel.setHover(c[0], c[1]);
        apply(e, c);
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        int[] c = panel.cellAt(e.getPoint());
        if (c == null) {
            panel.setHover(-1, -1);
        } else {
            panel.setHover(c[0], c[1]);
        }
    }

    @Override
    public void mouseExited(MouseEvent e) {
        panel.setHover(-1, -1);
    }

    private void apply(MouseEvent e, int[] c) {
        if (c[0] == lastX && c[1] == lastY) {
            return;
        }
        lastX = c[0];
        lastY = c[1];
        if (SwingUtilities.isRightMouseButton(e)) {
            env.setObstacle(c[0], c[1], false);
            return;
        }
        switch (panel.tool()) {
            case OBSTACLE:
                env.setObstacle(c[0], c[1], paintValue);
                break;
            case ERASER:
                env.setObstacle(c[0], c[1], false);
                break;
            case START:
                env.setStart(c[0], c[1]);
                break;
            case GOAL:
                env.setGoal(c[0], c[1]);
                break;
            default:
                break;
        }
    }
}
