package com.robotnav.gui;

import com.robotnav.algorithm.PathFinder;
import com.robotnav.algorithm.PathFinderFactory;
import com.robotnav.algorithm.heuristic.Heuristics;
import com.robotnav.model.Environment;
import com.robotnav.navigation.Navigator;
import com.robotnav.util.Config;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.EmptyBorder;

/** Fenêtre principale : grille au centre, réglages à gauche, indicateurs en bas. */
public final class MainFrame extends JFrame {

    private final Environment env;
    private final Navigator navigator;
    private final GridPanel gridPanel;
    private final SimulationController simulation;
    private final StatsPanel statsPanel;
    private final ControlPanel controlPanel;

    public MainFrame() {
        super(Config.APP_TITLE);
        List<PathFinder> finders = PathFinderFactory.createAll();
        env = new Environment(Config.DEFAULT_COLS, Config.DEFAULT_ROWS);
        env.randomize(Config.DEFAULT_DENSITY, Config.RANDOM_SEED);
        PathFinder initial = finders.get(3); // A*
        navigator = new Navigator(env, initial, Heuristics.defaultFor(env.movement()), Config.DEFAULT_BUDGET_MS);
        gridPanel = new GridPanel(env, navigator);
        new MouseController(gridPanel, env);
        simulation = new SimulationController(env, navigator, gridPanel);
        statsPanel = new StatsPanel(env, navigator);
        simulation.addChangeListener(statsPanel::refresh);
        controlPanel = new ControlPanel(env, navigator, simulation, gridPanel, this, finders);

        JScrollPane scroll = new JScrollPane(controlPanel,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(new EmptyBorder(0, 0, 0, 0));
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setPreferredSize(new Dimension(400, 100));
        scroll.getViewport().setBackground(Theme.PANEL);

        JPanel root = new JPanel(new BorderLayout());
        root.add(scroll, BorderLayout.WEST);
        root.add(gridPanel, BorderLayout.CENTER);
        root.add(statsPanel, BorderLayout.SOUTH);
        setContentPane(root);

        setIconImage(createIcon());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 720));
        setSize(1420, 880);
        setLocationRelativeTo(null);
        simulation.preview();
    }

    private static BufferedImage createIcon() {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x0F172A));
        g.fillRoundRect(0, 0, 64, 64, 16, 16);
        g.setColor(Theme.PATH);
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawPolyline(new int[]{14, 26, 38, 50}, new int[]{48, 34, 38, 16}, 4);
        g.setColor(Theme.GOAL);
        g.fillOval(44, 10, 12, 12);
        g.setColor(Theme.ROBOT);
        g.fillOval(8, 42, 14, 14);
        g.dispose();
        return img;
    }
}
