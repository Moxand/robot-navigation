package com.robotnav.gui;

import com.robotnav.algorithm.PathFinder;
import com.robotnav.algorithm.PathFinderFactory;
import com.robotnav.algorithm.TunableFinder;
import com.robotnav.algorithm.heuristic.Heuristic;
import com.robotnav.algorithm.heuristic.Heuristics;
import com.robotnav.model.Environment;
import com.robotnav.model.Movement;
import com.robotnav.navigation.Navigator;
import com.robotnav.util.Config;
import com.robotnav.util.MapIO;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.Scrollable;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Panneau latéral : algorithme, environnement, simulation et fichiers. */
public final class ControlPanel extends JPanel implements Scrollable {

    private static final String[] PRESETS = {"couloir.map", "labyrinthe.map", "pieces.map", "impasse.map", "dense.map"};
    private static final String[] PRESET_LABELS = {"Couloir ouvert", "Labyrinthe", "Pièces et portes",
        "Impasse (piège pour Greedy)", "Terrain dense"};

    private final Environment env;
    private final Navigator nav;
    private final SimulationController sim;
    private final GridPanel grid;
    private final JFrame owner;

    private final JComboBox<PathFinder> algoBox;
    private final JComboBox<Heuristic> heuristicBox = new JComboBox<>(Heuristics.ALL.toArray(new Heuristic[0]));
    private final JCheckBox autoHeuristic = new JCheckBox("Automatique (recommandée)", true);
    private final JComboBox<Movement> moveBox = new JComboBox<>(Movement.values());
    private final JSpinner budgetSpinner = new JSpinner(new SpinnerNumberModel(Config.DEFAULT_BUDGET_MS, 0L, 10000L, 10L));
    private final JLabel paramLabel = Theme.caption("Paramètre");
    private final JSpinner paramSpinner = new JSpinner(new SpinnerNumberModel(2.0, 1.0, 10.0, 0.5));
    private final JButton runButton = new Theme.AccentButton("Démarrer", Theme.SUCCESS);
    private boolean updating;

    public ControlPanel(Environment env, Navigator nav, SimulationController sim, GridPanel grid,
                        JFrame owner, List<PathFinder> finders) {
        this.env = env;
        this.nav = nav;
        this.sim = sim;
        this.grid = grid;
        this.owner = owner;
        this.algoBox = new JComboBox<>(finders.toArray(new PathFinder[0]));

        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Theme.PANEL);
        setBorder(new EmptyBorder(8, 16, 16, 16));

        buildAlgorithmSection();
        buildEnvironmentSection();
        buildSimulationSection();
        buildFilesSection();
        add(javax.swing.Box.createVerticalGlue());

        sim.addChangeListener(this::syncRunButton);
        selectDefaults();
    }

    // ------------------------------------------------------------------ sections

    private void buildAlgorithmSection() {
        add(Theme.sectionTitle("Algorithme"));
        algoBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean sel, boolean focus) {
                super.getListCellRendererComponent(list, value, index, sel, focus);
                if (value instanceof PathFinder f) {
                    setText(f.name());
                    setToolTipText(f.description());
                }
                return this;
            }
        });
        heuristicBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean sel, boolean focus) {
                super.getListCellRendererComponent(list, value, index, sel, focus);
                if (value instanceof Heuristic h) {
                    boolean ok = h.admissibleFor(env.movement());
                    setText(h.name() + (ok ? "" : "  (non admissible)"));
                }
                return this;
            }
        });
        add(labeled("Méthode de recherche", algoBox));
        add(labeled("Mouvements du robot", moveBox));
        add(labeled("Heuristique", heuristicBox));
        autoHeuristic.setOpaque(false);
        autoHeuristic.setFont(Theme.font(Font.PLAIN, 12f));
        autoHeuristic.setAlignmentX(LEFT_ALIGNMENT);
        add(autoHeuristic);
        add(labeled("Budget de calcul par recherche (ms, 0 = illimité)", budgetSpinner));
        paramLabel.setAlignmentX(LEFT_ALIGNMENT);
        add(paramLabel);
        paramSpinner.setAlignmentX(LEFT_ALIGNMENT);
        paramSpinner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        add(paramSpinner);

        algoBox.addActionListener(e -> {
            if (!updating) {
                onAlgorithmChanged();
            }
        });
        moveBox.addActionListener(e -> {
            if (!updating) {
                env.setMovement((Movement) moveBox.getSelectedItem());
                heuristicBox.repaint();
                applyConfig();
            }
        });
        heuristicBox.addActionListener(e -> {
            if (!updating) {
                applyConfig();
            }
        });
        autoHeuristic.addActionListener(e -> {
            heuristicBox.setEnabled(!autoHeuristic.isSelected());
            applyConfig();
        });
        budgetSpinner.addChangeListener(e -> applyConfig());
        paramSpinner.addChangeListener(e -> {
            if (!updating) {
                applyConfig();
            }
        });
    }

    private void buildEnvironmentSection() {
        add(Theme.sectionTitle("Environnement"));
        JPanel tools = new JPanel(new GridLayout(1, 4, 5, 0));
        tools.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        for (GridPanel.Tool t : GridPanel.Tool.values()) {
            Theme.ToolToggle b = new Theme.ToolToggle(t.toString());
            b.setSelected(t == GridPanel.Tool.OBSTACLE);
            b.addActionListener(e -> grid.setTool(t));
            group.add(b);
            tools.add(b);
        }
        add(labeled("Outil de la souris (clic droit = gomme)", tools));

        JSpinner cols = new JSpinner(new SpinnerNumberModel(env.grid().width(), Config.MIN_SIZE, Config.MAX_SIZE, 1));
        JSpinner rows = new JSpinner(new SpinnerNumberModel(env.grid().height(), Config.MIN_SIZE, Config.MAX_SIZE, 1));
        JPanel size = new JPanel(new GridLayout(1, 3, 6, 0));
        size.setOpaque(false);
        size.add(cols);
        size.add(rows);
        JButton apply = new Theme.AccentButton("Appliquer", Theme.NEUTRAL);
        apply.addActionListener(e -> env.resize(((Number) cols.getValue()).intValue(),
                ((Number) rows.getValue()).intValue()));
        size.add(apply);
        add(labeled("Taille de la grille (colonnes, lignes)", size));

        JSlider density = new JSlider(0, 50, (int) Math.round(Config.DEFAULT_DENSITY * 100));
        density.setOpaque(false);
        JLabel densityLabel = Theme.caption("Densité d'obstacles : " + density.getValue() + " %");
        density.addChangeListener(e -> densityLabel.setText("Densité d'obstacles : " + density.getValue() + " %"));
        densityLabel.setAlignmentX(LEFT_ALIGNMENT);
        density.setAlignmentX(LEFT_ALIGNMENT);
        add(densityLabel);
        add(density);

        JPanel gen = new JPanel(new GridLayout(2, 2, 6, 6));
        gen.setOpaque(false);
        JButton random = new Theme.AccentButton("Aléatoire", Theme.ACCENT);
        random.addActionListener(e -> env.randomize(density.getValue() / 100.0, System.nanoTime()));
        JButton maze = new Theme.AccentButton("Labyrinthe", Theme.ACCENT);
        maze.addActionListener(e -> env.generateMaze(System.nanoTime(), 0.06));
        JButton rooms = new Theme.AccentButton("Pièces", Theme.ACCENT);
        rooms.addActionListener(e -> env.generateRooms(System.nanoTime()));
        JButton clear = new Theme.AccentButton("Tout effacer", Theme.NEUTRAL);
        clear.addActionListener(e -> env.clearObstacles());
        gen.add(random);
        gen.add(maze);
        gen.add(rooms);
        gen.add(clear);
        gen.setAlignmentX(LEFT_ALIGNMENT);
        gen.setBorder(new EmptyBorder(6, 0, 0, 0));
        add(gen);
    }

    private void buildSimulationSection() {
        add(Theme.sectionTitle("Simulation"));
        runButton.addActionListener(e -> sim.toggle());
        JButton step = new Theme.AccentButton("Pas à pas", Theme.NEUTRAL);
        step.addActionListener(e -> sim.stepOnce());
        JButton reset = new Theme.AccentButton("Réinitialiser", Theme.NEUTRAL);
        reset.addActionListener(e -> sim.reset());
        JPanel buttons = new JPanel(new GridLayout(1, 3, 6, 0));
        buttons.setOpaque(false);
        buttons.add(runButton);
        buttons.add(step);
        buttons.add(reset);
        buttons.setAlignmentX(LEFT_ALIGNMENT);
        add(buttons);

        JSlider speed = new JSlider(1, 60, Config.DEFAULT_SPEED);
        speed.setOpaque(false);
        JLabel speedLabel = Theme.caption("Vitesse : " + speed.getValue() + " cases/s");
        speed.addChangeListener(e -> {
            speedLabel.setText("Vitesse : " + speed.getValue() + " cases/s");
            sim.setSpeed(speed.getValue());
        });
        speedLabel.setAlignmentX(LEFT_ALIGNMENT);
        speed.setAlignmentX(LEFT_ALIGNMENT);
        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        spacer.setPreferredSize(new Dimension(1, 6));
        spacer.setAlignmentX(LEFT_ALIGNMENT);
        add(spacer);
        add(speedLabel);
        add(speed);

        JCheckBox dynamic = check("Obstacles dynamiques automatiques", false);
        JSlider dynamism = new JSlider(0, 100, (int) Math.round(Config.DEFAULT_DYNAMISM * 100));
        dynamism.setOpaque(false);
        JLabel dynLabel = Theme.caption("Fréquence des changements : " + dynamism.getValue() + " %");
        dynamism.setEnabled(false);
        dynamic.addActionListener(e -> {
            sim.setDynamic(dynamic.isSelected());
            dynamism.setEnabled(dynamic.isSelected());
        });
        dynamism.addChangeListener(e -> {
            dynLabel.setText("Fréquence des changements : " + dynamism.getValue() + " %");
            sim.setDynamism(dynamism.getValue() / 100.0);
        });
        dynLabel.setAlignmentX(LEFT_ALIGNMENT);
        dynamism.setAlignmentX(LEFT_ALIGNMENT);
        add(dynamic);
        add(dynLabel);
        add(dynamism);

        JButton block = new Theme.AccentButton("Bloquer le chemin devant le robot", Theme.WARNING);
        block.addActionListener(e -> sim.blockPathAhead());
        block.setAlignmentX(LEFT_ALIGNMENT);
        add(javax.swing.Box.createVerticalStrut(6));
        add(block);

        JCheckBox preview = check("Aperçu automatique du chemin", true);
        preview.addActionListener(e -> sim.setAutoPreview(preview.isSelected()));
        JCheckBox explored = check("Afficher les cases explorées", true);
        explored.addActionListener(e -> grid.setShowExplored(explored.isSelected()));
        JCheckBox path = check("Afficher le chemin prévu", true);
        path.addActionListener(e -> grid.setShowPath(path.isSelected()));
        JCheckBox trail = check("Afficher la trace du robot", true);
        trail.addActionListener(e -> grid.setShowTrail(trail.isSelected()));
        add(javax.swing.Box.createVerticalStrut(6));
        add(preview);
        add(explored);
        add(path);
        add(trail);
    }

    private void buildFilesSection() {
        add(Theme.sectionTitle("Cartes et analyse"));
        JComboBox<String> presets = new JComboBox<>(PRESET_LABELS);
        JButton load = new Theme.AccentButton("Charger", Theme.NEUTRAL);
        load.addActionListener(e -> {
            try {
                env.load(MapIO.loadResource(PRESETS[presets.getSelectedIndex()]));
            } catch (IOException ex) {
                error("Impossible de charger la carte : " + ex.getMessage());
            }
        });
        JPanel pre = new JPanel(new BorderLayout(6, 0));
        pre.setOpaque(false);
        pre.add(presets, BorderLayout.CENTER);
        pre.add(load, BorderLayout.EAST);
        add(labeled("Cartes prédéfinies", pre));

        JButton open = new Theme.AccentButton("Ouvrir…", Theme.NEUTRAL);
        open.addActionListener(e -> openMap());
        JButton save = new Theme.AccentButton("Enregistrer…", Theme.NEUTRAL);
        save.addActionListener(e -> saveMap());
        JPanel files = new JPanel(new GridLayout(1, 2, 6, 0));
        files.setOpaque(false);
        files.add(open);
        files.add(save);
        files.setAlignmentX(LEFT_ALIGNMENT);
        files.setBorder(new EmptyBorder(6, 0, 0, 0));
        add(files);

        JButton bench = new Theme.AccentButton("Comparer les algorithmes (benchmark)…", Theme.ACCENT);
        bench.addActionListener(e -> new BenchmarkDialog(owner).setVisible(true));
        bench.setAlignmentX(LEFT_ALIGNMENT);
        add(javax.swing.Box.createVerticalStrut(8));
        add(bench);
    }

    // ------------------------------------------------------------------ logique

    private void selectDefaults() {
        updating = true;
        algoBox.setSelectedIndex(3); // A*
        moveBox.setSelectedItem(env.movement());
        heuristicBox.setEnabled(false);
        updating = false;
        onAlgorithmChanged();
    }

    private void onAlgorithmChanged() {
        PathFinder f = (PathFinder) algoBox.getSelectedItem();
        updating = true;
        if (f instanceof TunableFinder t) {
            paramLabel.setText(t.parameterLabel());
            paramSpinner.setValue(t.defaultParameter());
            paramSpinner.setEnabled(true);
        } else {
            paramLabel.setText("Paramètre (sans objet pour cet algorithme)");
            paramSpinner.setEnabled(false);
        }
        updating = false;
        applyConfig();
    }

    private void applyConfig() {
        PathFinder f = (PathFinder) algoBox.getSelectedItem();
        if (f == null) {
            return;
        }
        if (f instanceof TunableFinder t) {
            t.setParameter(((Number) paramSpinner.getValue()).doubleValue());
        }
        Heuristic h = autoHeuristic.isSelected()
                ? Heuristics.defaultFor(env.movement()) : (Heuristic) heuristicBox.getSelectedItem();
        nav.configure(f, h, ((Number) budgetSpinner.getValue()).longValue());
        sim.preview();
    }

    private void syncRunButton() {
        runButton.setText(sim.isRunning() ? "Pause" : "Démarrer");
    }

    private void openMap() {
        JFileChooser fc = chooser();
        if (fc.showOpenDialog(owner) == JFileChooser.APPROVE_OPTION) {
            try {
                env.load(MapIO.load(fc.getSelectedFile().toPath()));
            } catch (IOException | RuntimeException ex) {
                error("Fichier de carte invalide : " + ex.getMessage());
            }
        }
    }

    private void saveMap() {
        JFileChooser fc = chooser();
        if (fc.showSaveDialog(owner) == JFileChooser.APPROVE_OPTION) {
            File file = fc.getSelectedFile();
            if (!file.getName().contains(".")) {
                file = new File(file.getPath() + ".map");
            }
            try {
                MapIO.save(file.toPath(), env.grid(), env.start(), env.goal());
            } catch (IOException ex) {
                error("Enregistrement impossible : " + ex.getMessage());
            }
        }
    }

    private static JFileChooser chooser() {
        JFileChooser fc = new JFileChooser(new File("."));
        fc.setFileFilter(new FileNameExtensionFilter("Cartes RobotNav (*.map, *.txt)", "map", "txt"));
        return fc;
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(owner, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    // ------------------------------------------------------------------ utilitaires de mise en page

    private static JPanel labeled(String caption, JComponent component) {
        JPanel p = new JPanel(new BorderLayout(0, 3));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(4, 0, 4, 0));
        p.add(Theme.caption(caption), BorderLayout.NORTH);
        p.add(component, BorderLayout.CENTER);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height + 4));
        return p;
    }

    private static JCheckBox check(String text, boolean selected) {
        JCheckBox c = new JCheckBox(text, selected);
        c.setOpaque(false);
        c.setFont(Theme.font(Font.PLAIN, 12.5f));
        c.setAlignmentX(LEFT_ALIGNMENT);
        return c;
    }

    // ------------------------------------------------------------------ Scrollable : largeur = largeur de la fenêtre

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
        return 16;
    }

    @Override
    public int getScrollableBlockIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
        return 96;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
