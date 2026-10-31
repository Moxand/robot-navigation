package com.robotnav.gui;

import com.robotnav.algorithm.PathFinder;
import com.robotnav.algorithm.PathFinderFactory;
import com.robotnav.benchmark.BenchmarkRow;
import com.robotnav.benchmark.BenchmarkRunner;
import com.robotnav.benchmark.ChartBuilder;
import com.robotnav.benchmark.Metrics;
import com.robotnav.benchmark.ResultExporter;
import com.robotnav.benchmark.ScenarioFactory;
import com.robotnav.model.Movement;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/** Fenêtre de comparaison des algorithmes : réglages, tableau de résultats, graphiques, export. */
public final class BenchmarkDialog extends JDialog {

    private static final String[] SIZE_LABELS = {"30 × 20", "60 × 40", "120 × 80", "200 × 150"};
    private static final int[][] SIZES = {{30, 20}, {60, 40}, {120, 80}, {200, 150}};
    private static final boolean[] SIZE_DEFAULT = {true, true, true, false};
    private static final int[] DENSITIES = {10, 20, 30, 40};
    private static final boolean[] DENSITY_DEFAULT = {true, false, true, false};

    private final List<JCheckBox> sizeChecks = new ArrayList<>();
    private final List<JCheckBox> densityChecks = new ArrayList<>();
    private final List<JCheckBox> algoChecks = new ArrayList<>();
    private final JComboBox<ScenarioFactory.Type> typeBox = new JComboBox<>(ScenarioFactory.Type.values());
    private final JComboBox<Movement> moveBox = new JComboBox<>(Movement.values());
    private final JSpinner mapsSpinner = new JSpinner(new SpinnerNumberModel(5, 1, 50, 1));
    private final JSpinner runsSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 25, 1));
    private final JSpinner budgetSpinner = new JSpinner(new SpinnerNumberModel(0L, 0L, 60000L, 10L));
    private final JCheckBox logScale = new JCheckBox("Échelle logarithmique (temps et cases explorées)", true);

    private final JButton runButton = new Theme.AccentButton("Lancer le benchmark", Theme.SUCCESS);
    private final JButton stopButton = new Theme.AccentButton("Arrêter", Theme.DANGER);
    private final JButton csvButton = new Theme.AccentButton("Exporter CSV…", Theme.NEUTRAL);
    private final JButton pngButton = new Theme.AccentButton("Exporter les graphiques…", Theme.NEUTRAL);
    private final JProgressBar progress = new JProgressBar(0, 100);
    private final JLabel status = new JLabel("Prêt.");

    private final DefaultTableModel tableModel = new DefaultTableModel(new String[]{
        "Algorithme", "Scénario", "Trouvés", "Temps moy. (ms)", "Longueur moy.",
        "Cases explorées", "Écart à l'optimal"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final ImagePanel timeChart = new ImagePanel();
    private final ImagePanel expandedChart = new ImagePanel();
    private final ImagePanel gapChart = new ImagePanel();

    private BenchmarkWorker worker;
    private List<BenchmarkRow> rows = List.of();

    public BenchmarkDialog(JFrame owner) {
        super(owner, "Comparaison des algorithmes", false);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.PANEL);
        add(buildConfigPanel(), BorderLayout.WEST);

        JTable table = new JTable(tableModel);
        table.setRowHeight(24);
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Tableau", new JScrollPane(table));
        tabs.addTab("Temps de calcul", timeChart);
        tabs.addTab("Cases explorées", expandedChart);
        tabs.addTab("Écart à l'optimal", gapChart);
        add(tabs, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(10, 0));
        south.setBackground(Theme.PANEL);
        south.setBorder(new EmptyBorder(8, 14, 10, 14));
        south.add(status, BorderLayout.WEST);
        south.add(progress, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);

        stopButton.setEnabled(false);
        csvButton.setEnabled(false);
        pngButton.setEnabled(false);
        runButton.addActionListener(e -> start());
        stopButton.addActionListener(e -> {
            if (worker != null) {
                worker.cancel(true);
            }
        });
        csvButton.addActionListener(e -> exportCsv());
        pngButton.addActionListener(e -> exportCharts());
        logScale.addActionListener(e -> buildCharts());

        setSize(1180, 720);
        setMinimumSize(new Dimension(900, 560));
        setLocationRelativeTo(owner);
    }

    private JPanel buildConfigPanel() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Theme.PANEL);
        p.setBorder(new EmptyBorder(8, 16, 12, 16));
        p.setPreferredSize(new Dimension(300, 100));

        p.add(Theme.sectionTitle("Scénarios"));
        p.add(row("Type de carte", typeBox));
        p.add(Theme.caption("Tailles de grille"));
        for (int i = 0; i < SIZE_LABELS.length; i++) {
            JCheckBox c = new JCheckBox(SIZE_LABELS[i], SIZE_DEFAULT[i]);
            c.setOpaque(false);
            sizeChecks.add(c);
            p.add(c);
        }
        p.add(Theme.caption("Densités d'obstacles (cartes aléatoires)"));
        for (int i = 0; i < DENSITIES.length; i++) {
            JCheckBox c = new JCheckBox(DENSITIES[i] + " %", DENSITY_DEFAULT[i]);
            c.setOpaque(false);
            densityChecks.add(c);
            p.add(c);
        }
        p.add(row("Cartes par cas", mapsSpinner));
        p.add(row("Mesures par carte (médiane)", runsSpinner));
        p.add(row("Mouvements", moveBox));
        p.add(row("Budget de temps (ms, 0 = illimité)", budgetSpinner));

        p.add(Theme.sectionTitle("Algorithmes"));
        for (PathFinder f : PathFinderFactory.createAll()) {
            JCheckBox c = new JCheckBox(f.name(), true);
            c.setOpaque(false);
            c.setToolTipText(f.description());
            algoChecks.add(c);
            p.add(c);
        }
        p.add(Theme.sectionTitle("Affichage"));
        logScale.setOpaque(false);
        p.add(logScale);

        JPanel buttons = new JPanel(new GridLayout(2, 2, 6, 6));
        buttons.setOpaque(false);
        buttons.setBorder(new EmptyBorder(14, 0, 0, 0));
        buttons.add(runButton);
        buttons.add(stopButton);
        buttons.add(csvButton);
        buttons.add(pngButton);
        p.add(buttons);
        return p;
    }

    private static JPanel row(String caption, javax.swing.JComponent c) {
        JPanel r = new JPanel(new BorderLayout(0, 2));
        r.setOpaque(false);
        r.setBorder(new EmptyBorder(4, 0, 4, 0));
        r.add(Theme.caption(caption), BorderLayout.NORTH);
        r.add(c, BorderLayout.CENTER);
        r.setMaximumSize(new Dimension(Integer.MAX_VALUE, r.getPreferredSize().height + 6));
        return r;
    }

    // ------------------------------------------------------------------ exécution

    private void start() {
        BenchmarkRunner.Config cfg = new BenchmarkRunner.Config();
        cfg.sizes = new ArrayList<>();
        for (int i = 0; i < sizeChecks.size(); i++) {
            if (sizeChecks.get(i).isSelected()) {
                cfg.sizes.add(SIZES[i]);
            }
        }
        cfg.densities = new ArrayList<>();
        for (int i = 0; i < densityChecks.size(); i++) {
            if (densityChecks.get(i).isSelected()) {
                cfg.densities.add(DENSITIES[i] / 100.0);
            }
        }
        Set<String> names = new HashSet<>();
        for (JCheckBox c : algoChecks) {
            if (c.isSelected()) {
                names.add(c.getText());
            }
        }
        cfg.algorithms = names;
        cfg.type = (ScenarioFactory.Type) typeBox.getSelectedItem();
        cfg.movement = (Movement) moveBox.getSelectedItem();
        cfg.mapsPerCase = ((Number) mapsSpinner.getValue()).intValue();
        cfg.timedRuns = ((Number) runsSpinner.getValue()).intValue();
        cfg.budgetMillis = ((Number) budgetSpinner.getValue()).longValue();
        if (cfg.sizes.isEmpty() || names.isEmpty()
                || (cfg.type == ScenarioFactory.Type.ALEATOIRE && cfg.densities.isEmpty())) {
            JOptionPane.showMessageDialog(this, "Sélectionnez au moins une taille, une densité et un algorithme.",
                    "Paramètres incomplets", JOptionPane.WARNING_MESSAGE);
            return;
        }
        setRunning(true);
        progress.setValue(0);
        worker = new BenchmarkWorker(cfg, new BenchmarkWorker.Callback() {
            @Override
            public void progress(int done, int total, String message) {
                progress.setValue((int) (100.0 * done / Math.max(1, total)));
                status.setText(message);
            }

            @Override
            public void finished(List<BenchmarkRow> result, boolean cancelled, Throwable error) {
                setRunning(false);
                if (error != null) {
                    status.setText("Erreur : " + error);
                    return;
                }
                if (cancelled) {
                    status.setText("Benchmark interrompu.");
                    return;
                }
                rows = result;
                progress.setValue(100);
                status.setText("Terminé : " + rows.size() + " résultats.");
                fillTable();
                buildCharts();
                csvButton.setEnabled(!rows.isEmpty());
                pngButton.setEnabled(!rows.isEmpty());
            }
        });
        worker.execute();
    }

    private void setRunning(boolean running) {
        runButton.setEnabled(!running);
        stopButton.setEnabled(running);
    }

    private void fillTable() {
        tableModel.setRowCount(0);
        for (BenchmarkRow r : rows) {
            tableModel.addRow(new Object[]{r.algorithm(), r.scenario(), r.found() + " / " + r.maps(),
                fmt(r.avgMillis(), 3), fmt(r.avgLength(), 2), fmt(r.avgExpanded(), 0),
                Double.isNaN(r.gapPercent()) ? "—" : fmt(r.gapPercent(), 2) + " %"});
        }
    }

    private static String fmt(double v, int decimals) {
        return Double.isNaN(v) ? "—" : String.format(Locale.FRANCE, "%." + decimals + "f", v);
    }

    private BufferedImage[] currentCharts() {
        if (rows.isEmpty()) {
            return new BufferedImage[0];
        }
        List<String> algos = Metrics.algorithms(rows);
        List<String> scens = Metrics.scenarios(rows);
        boolean log = logScale.isSelected();
        return new BufferedImage[]{
            ChartBuilder.barChart("Temps de calcul moyen", "millisecondes", scens, algos,
                    Metrics.matrix(rows, BenchmarkRow::avgMillis), log, 1000, 520),
            ChartBuilder.barChart("Cases explorées (moyenne)", "cases développées", scens, algos,
                    Metrics.matrix(rows, BenchmarkRow::avgExpanded), log, 1000, 520),
            ChartBuilder.barChart("Écart de longueur par rapport à l'optimal", "% au-dessus de l'optimal",
                    scens, algos, Metrics.matrix(rows, BenchmarkRow::gapPercent), false, 1000, 520)
        };
    }

    private void buildCharts() {
        BufferedImage[] charts = currentCharts();
        if (charts.length == 3) {
            timeChart.setImage(charts[0]);
            expandedChart.setImage(charts[1]);
            gapChart.setImage(charts[2]);
        }
    }

    // ------------------------------------------------------------------ export

    private void exportCsv() {
        JFileChooser fc = new JFileChooser(new File("data/results"));
        fc.setSelectedFile(new File("benchmark.csv"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                ResultExporter.writeCsv(fc.getSelectedFile().toPath(), rows);
                status.setText("CSV enregistré : " + fc.getSelectedFile().getName());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void exportCharts() {
        JFileChooser fc = new JFileChooser(new File("docs/figures"));
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File dir = fc.getSelectedFile();
        String[] names = {"benchmark_temps.png", "benchmark_cases_explorees.png", "benchmark_ecart_optimal.png"};
        BufferedImage[] charts = currentCharts();
        try {
            dir.mkdirs();
            for (int i = 0; i < charts.length; i++) {
                ImageIO.write(charts[i], "png", new File(dir, names[i]));
            }
            status.setText("Graphiques enregistrés dans " + dir.getName());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Affiche une image mise à l'échelle de la zone disponible. */
    private static final class ImagePanel extends JPanel {

        private BufferedImage image;

        ImagePanel() {
            setBackground(java.awt.Color.WHITE);
            setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        }

        void setImage(BufferedImage img) {
            this.image = img;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            if (image == null) {
                g0.setFont(Theme.font(Font.PLAIN, 14f));
                g0.setColor(Theme.TEXT_MUTED);
                g0.drawString("Lancez le benchmark pour afficher le graphique.", 24, 36);
                return;
            }
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            double s = Math.min((getWidth() - 12.0) / image.getWidth(), (getHeight() - 12.0) / image.getHeight());
            int w = (int) (image.getWidth() * s);
            int h = (int) (image.getHeight() * s);
            g.drawImage(image, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
            g.dispose();
        }
    }
}
