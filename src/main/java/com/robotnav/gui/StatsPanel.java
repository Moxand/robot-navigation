package com.robotnav.gui;

import com.robotnav.algorithm.PathResult;
import com.robotnav.model.Environment;
import com.robotnav.navigation.Navigator;
import com.robotnav.util.Stopwatch;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** Bandeau d'indicateurs : état, longueur du chemin, cases explorées, temps de calcul, etc. */
public final class StatsPanel extends JPanel {

    private final Environment env;
    private final Navigator nav;

    private final JLabel state = value();
    private final JLabel algo = value();
    private final JLabel length = value();
    private final JLabel explored = value();
    private final JLabel time = value();
    private final JLabel replans = value();
    private final JLabel traveled = value();
    private final JLabel obstacles = value();
    private final JLabel info = new JLabel(" ");

    public StatsPanel(Environment env, Navigator nav) {
        this.env = env;
        this.nav = nav;
        setLayout(new BorderLayout());
        setBackground(Theme.PANEL);
        setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.PANEL_BORDER));

        JPanel cards = new JPanel(new GridLayout(1, 8, 8, 0));
        cards.setOpaque(false);
        cards.setBorder(new EmptyBorder(10, 14, 4, 14));
        cards.add(card("État", state));
        cards.add(card("Algorithme", algo));
        cards.add(card("Longueur du chemin", length));
        cards.add(card("Cases explorées", explored));
        cards.add(card("Temps de calcul", time));
        cards.add(card("Replanifications", replans));
        cards.add(card("Distance parcourue", traveled));
        cards.add(card("Obstacles", obstacles));
        add(cards, BorderLayout.CENTER);

        info.setFont(Theme.font(Font.PLAIN, 12f));
        info.setForeground(Theme.TEXT_MUTED);
        info.setBorder(new EmptyBorder(0, 16, 8, 14));
        add(info, BorderLayout.SOUTH);
        refresh();
    }

    private static JLabel value() {
        JLabel l = new JLabel("—");
        l.setFont(Theme.font(Font.BOLD, 14f));
        l.setForeground(Theme.TEXT);
        return l;
    }

    private static JPanel card(String caption, JLabel value) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.PANEL_BORDER, 1, true),
                new EmptyBorder(7, 10, 7, 10)));
        JLabel c = new JLabel(caption);
        c.setFont(Theme.font(Font.PLAIN, 10.5f));
        c.setForeground(Theme.TEXT_MUTED);
        p.add(c, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    /** Met à jour tous les indicateurs depuis l'état courant. */
    public void refresh() {
        Navigator.State st = nav.state();
        state.setText(st.toString());
        state.setForeground(switch (st) {
            case BLOCKED -> Theme.DANGER;
            case ARRIVED -> Theme.SUCCESS;
            case MOVING -> Theme.ACCENT;
            default -> Theme.TEXT;
        });
        algo.setText(nav.finder().name());
        PathResult r = nav.lastResult();
        if (r == null) {
            length.setText("—");
            explored.setText("—");
            time.setText("—");
            info.setText("Stratégie : " + nav.strategy().name());
        } else {
            length.setText(r.hasPath() ? String.format(Locale.FRANCE, "%.2f", r.length()) : "—");
            explored.setText(String.valueOf(r.expanded()));
            time.setText(Stopwatch.format(r.nanos()));
            String extra = r.info().isEmpty() ? "" : "  —  " + r.info();
            info.setText("Stratégie : " + nav.strategy().name() + "  —  Dernier calcul : "
                    + r.status() + extra + "  —  Cumul de la session : " + nav.totalExpanded()
                    + " cases explorées, " + Stopwatch.format(nav.totalNanos()) + " de calcul");
        }
        replans.setText(String.valueOf(nav.replans()));
        traveled.setText(String.format(Locale.FRANCE, "%.2f  (%d pas)",
                env.robot().traveledDistance(), env.robot().trail().size() - 1));
        obstacles.setText(String.valueOf(env.grid().blockedCount()));
    }
}
