package com.robotnav.gui;

import com.robotnav.algorithm.PathResult;
import com.robotnav.model.Environment;
import com.robotnav.model.Grid;
import com.robotnav.model.Position;
import com.robotnav.model.Robot;
import com.robotnav.navigation.Navigator;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Zone de dessin : grille, obstacles, cases explorées, chemin calculé, robot animé et destination.
 * Le robot glisse d'une case à l'autre grâce à une interpolation pilotée par un minuteur à ~60 Hz.
 */
public final class GridPanel extends JPanel implements Environment.Listener {

    /** Outil actif pour la souris. */
    public enum Tool {
        OBSTACLE("Obstacle"),
        ERASER("Gomme"),
        START("Départ"),
        GOAL("Arrivée");

        private final String label;

        Tool(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final int PAD = 18;

    private final Environment env;
    private final Navigator nav;

    private Tool tool = Tool.OBSTACLE;
    private boolean showExplored = true;
    private boolean showTrail = true;
    private boolean showPath = true;
    private int hoverX = -1;
    private int hoverY = -1;

    private float cell;
    private float ox;
    private float oy;

    private Position animFrom;
    private long animStart;
    private long animDuration = 80_000_000L;
    private boolean animating;

    public GridPanel(Environment env, Navigator nav) {
        this.env = env;
        this.nav = nav;
        setOpaque(true);
        setPreferredSize(new Dimension(760, 560));
        setMinimumSize(new Dimension(320, 240));
        setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        env.addListener(this);
        new Timer(15, e -> {
            if (animating) {
                repaint();
            }
        }).start();
    }

    // ------------------------------------------------------------------ configuration

    public Tool tool() {
        return tool;
    }

    public void setTool(Tool tool) {
        this.tool = tool;
    }

    public void setShowExplored(boolean v) {
        showExplored = v;
        repaint();
    }

    public void setShowTrail(boolean v) {
        showTrail = v;
        repaint();
    }

    public void setShowPath(boolean v) {
        showPath = v;
        repaint();
    }

    /** Durée de l'animation d'un déplacement, en millisecondes. */
    public void setStepDurationMillis(long millis) {
        animDuration = Math.max(1, millis) * 1_000_000L;
    }

    public void setHover(int x, int y) {
        if (x != hoverX || y != hoverY) {
            hoverX = x;
            hoverY = y;
            repaint();
        }
    }

    /** @return {x, y} de la case sous le point, ou null si hors de la grille. */
    public int[] cellAt(java.awt.Point p) {
        layoutBoard();
        int x = (int) Math.floor((p.x - ox) / cell);
        int y = (int) Math.floor((p.y - oy) / cell);
        Grid g = env.grid();
        return g.inBounds(x, y) ? new int[]{x, y} : null;
    }

    // ------------------------------------------------------------------ observateur

    @Override
    public void onCellChanged(int x, int y, boolean blocked) {
        repaint();
    }

    @Override
    public void onRobotMoved(Position from, Position to) {
        animFrom = from;
        animStart = System.nanoTime();
        animating = true;
        repaint();
    }

    @Override
    public void onLayoutChanged() {
        animating = false;
        repaint();
    }

    // ------------------------------------------------------------------ dessin

    private void layoutBoard() {
        Grid g = env.grid();
        cell = Math.min((getWidth() - 2f * PAD) / g.width(), (getHeight() - 2f * PAD) / g.height());
        cell = Math.max(cell, 1f);
        ox = (getWidth() - cell * g.width()) / 2f;
        oy = (getHeight() - cell * g.height()) / 2f;
    }

    private double cx(double gx) {
        return ox + (gx + 0.5) * cell;
    }

    private double cy(double gy) {
        return oy + (gy + 0.5) * cell;
    }

    /** Position (fractionnaire) du robot, interpolée pendant un déplacement. */
    private double[] robotDrawPosition() {
        Position cur = env.robotPosition();
        if (!animating || animFrom == null) {
            return new double[]{cur.x(), cur.y()};
        }
        double f = (System.nanoTime() - animStart) / (double) animDuration;
        if (f >= 1.0) {
            animating = false;
            return new double[]{cur.x(), cur.y()};
        }
        return new double[]{animFrom.x() + (cur.x() - animFrom.x()) * f,
            animFrom.y() + (cur.y() - animFrom.y()) * f};
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g.setPaint(new GradientPaint(0, 0, Theme.BG_TOP, 0, getHeight(), Theme.BG_BOTTOM));
        g.fillRect(0, 0, getWidth(), getHeight());

        Grid grid = env.grid();
        int cols = grid.width();
        int rows = grid.height();
        layoutBoard();
        float bw = cell * cols;
        float bh = cell * rows;

        // Plateau
        g.setColor(new Color(0, 0, 0, 80));
        g.fill(new RoundRectangle2D.Float(ox + 3, oy + 6, bw, bh, 18, 18));
        RoundRectangle2D board = new RoundRectangle2D.Float(ox, oy, bw, bh, 16, 16);
        g.setColor(Theme.BOARD);
        g.fill(board);

        Shape oldClip = g.getClip();
        g.clip(board);

        // Cases explorées par le dernier calcul
        PathResult res = nav.lastResult();
        if (showExplored && res != null) {
            g.setColor(Theme.EXPLORED);
            Rectangle2D.Float r = new Rectangle2D.Float();
            for (int idx : res.explored()) {
                if (idx < grid.size()) {
                    r.setRect(ox + (idx % cols) * cell, oy + (idx / cols) * cell, cell, cell);
                    g.fill(r);
                }
            }
        }

        // Lignes de grille
        if (cell >= 7f) {
            g.setColor(Theme.GRID_LINE);
            g.setStroke(new BasicStroke(1f));
            for (int x = 1; x < cols; x++) {
                g.draw(new java.awt.geom.Line2D.Float(ox + x * cell, oy, ox + x * cell, oy + bh));
            }
            for (int y = 1; y < rows; y++) {
                g.draw(new java.awt.geom.Line2D.Float(ox, oy + y * cell, ox + bw, oy + y * cell));
            }
        }

        paintObstacles(g, grid, cols);
        if (showTrail) {
            paintTrail(g);
        }
        double[] rp = robotDrawPosition();
        if (showPath) {
            paintPath(g, rp);
        }
        g.setClip(oldClip);

        paintMarkers(g);
        paintRobot(g, rp);

        // Case survolée
        if (hoverX >= 0 && grid.inBounds(hoverX, hoverY)) {
            g.setColor(new Color(255, 255, 255, 140));
            g.setStroke(new BasicStroke(1.6f));
            g.draw(new RoundRectangle2D.Float(ox + hoverX * cell + 1, oy + hoverY * cell + 1,
                    cell - 2, cell - 2, 6, 6));
        }
        paintBanner(g, bw);
        g.dispose();
    }

    private void paintObstacles(Graphics2D g, Grid grid, int cols) {
        boolean detailed = cell >= 9f;
        float inset = detailed ? cell * 0.07f : 0f;
        float arc = detailed ? cell * 0.28f : 0f;
        RoundRectangle2D.Float rr = new RoundRectangle2D.Float();
        for (int i = 0; i < grid.size(); i++) {
            if (!grid.isBlocked(i)) {
                continue;
            }
            float x = ox + (i % cols) * cell + inset;
            float y = oy + (i / cols) * cell + inset;
            float s = cell - 2 * inset;
            rr.setRoundRect(x, y, s, s, arc, arc);
            if (detailed) {
                g.setPaint(new GradientPaint(x, y, Theme.OBSTACLE_LIGHT, x, y + s, Theme.OBSTACLE_DARK));
            } else {
                g.setColor(Theme.OBSTACLE);
            }
            g.fill(rr);
        }
    }

    private void paintTrail(Graphics2D g) {
        List<Position> trail = env.robot().trail();
        if (trail.size() < 2) {
            return;
        }
        Path2D.Double p = new Path2D.Double();
        p.moveTo(cx(trail.get(0).x()), cy(trail.get(0).y()));
        for (int i = 1; i < trail.size(); i++) {
            p.lineTo(cx(trail.get(i).x()), cy(trail.get(i).y()));
        }
        g.setColor(Theme.TRAIL);
        g.setStroke(new BasicStroke(Math.max(1.5f, cell * 0.13f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(p);
    }

    private void paintPath(Graphics2D g, double[] robotPos) {
        List<Position> rem = nav.remainingPath();
        if (rem.size() < 2) {
            return;
        }
        Path2D.Double p = new Path2D.Double();
        p.moveTo(cx(robotPos[0]), cy(robotPos[1]));
        for (int i = 1; i < rem.size(); i++) {
            p.lineTo(cx(rem.get(i).x()), cy(rem.get(i).y()));
        }
        g.setColor(Theme.PATH_GLOW);
        g.setStroke(new BasicStroke(Math.max(4f, cell * 0.55f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(p);
        g.setColor(Theme.PATH);
        g.setStroke(new BasicStroke(Math.max(2f, cell * 0.2f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(p);
    }

    private void paintMarkers(Graphics2D g) {
        Position s = env.start();
        double sx = cx(s.x());
        double sy = cy(s.y());
        float stroke = Math.max(1.5f, cell * 0.09f);
        g.setStroke(new BasicStroke(stroke));
        g.setColor(Theme.START);
        double r = cell * 0.40;
        g.draw(new Ellipse2D.Double(sx - r, sy - r, 2 * r, 2 * r));
        r = cell * 0.18;
        g.fill(new Ellipse2D.Double(sx - r, sy - r, 2 * r, 2 * r));

        Position t = env.goal();
        double tx = cx(t.x());
        double ty = cy(t.y());
        g.setColor(new Color(251, 113, 133, 60));
        r = cell * 0.62;
        g.fill(new Ellipse2D.Double(tx - r, ty - r, 2 * r, 2 * r));
        g.setColor(Theme.GOAL);
        g.setStroke(new BasicStroke(stroke));
        r = cell * 0.42;
        g.draw(new Ellipse2D.Double(tx - r, ty - r, 2 * r, 2 * r));
        r = cell * 0.26;
        g.draw(new Ellipse2D.Double(tx - r, ty - r, 2 * r, 2 * r));
        r = cell * 0.11;
        g.fill(new Ellipse2D.Double(tx - r, ty - r, 2 * r, 2 * r));
    }

    private void paintRobot(Graphics2D g, double[] rp) {
        double x = cx(rp[0]);
        double y = cy(rp[1]);
        double r = cell * 0.34;
        g.setColor(new Color(0, 0, 0, 90));
        g.fill(new Ellipse2D.Double(x - r + 1.5, y - r + 3, 2 * r, 2 * r));
        g.setPaint(new GradientPaint((float) (x - r), (float) (y - r), Theme.ROBOT,
                (float) (x + r), (float) (y + r), Theme.ROBOT_DARK));
        g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(Math.max(1.2f, cell * 0.06f)));
        g.draw(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        // « Œil » orienté dans la direction du déplacement
        Robot robot = env.robot();
        double hx = robot.headingX();
        double hy = robot.headingY();
        double len = Math.hypot(hx, hy);
        if (len > 0) {
            hx /= len;
            hy /= len;
        }
        double er = r * 0.28;
        double ex = x + hx * r * 0.45;
        double ey = y + hy * r * 0.45;
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(ex - er, ey - er, 2 * er, 2 * er));
    }

    private void paintBanner(Graphics2D g, float boardWidth) {
        String text = null;
        Color color = null;
        switch (nav.state()) {
            case BLOCKED:
                text = "Aucun chemin disponible";
                color = Theme.DANGER;
                break;
            case ARRIVED:
                text = "Destination atteinte";
                color = Theme.SUCCESS;
                break;
            default:
                break;
        }
        if (text == null) {
            return;
        }
        g.setFont(Theme.font(java.awt.Font.BOLD, 14f));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(text) + 36;
        int h = fm.getHeight() + 12;
        int x = (int) (ox + (boardWidth - w) / 2f);
        int y = (int) oy + 12;
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 225));
        g.fillRoundRect(x, y, w, h, h, h);
        g.setColor(Color.WHITE);
        g.drawString(text, x + 18, y + 6 + fm.getAscent());
    }
}
