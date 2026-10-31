package com.robotnav.gui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;

/** Palette de couleurs, polices et composants stylisés de l'application. */
public final class Theme {

    // Zone de simulation (sombre)
    public static final Color BG_TOP = new Color(0x0B1220);
    public static final Color BG_BOTTOM = new Color(0x111B30);
    public static final Color BOARD = new Color(0x15233D);
    public static final Color GRID_LINE = new Color(0x1F3254);
    public static final Color OBSTACLE = new Color(0x64748B);
    public static final Color OBSTACLE_DARK = new Color(0x475569);
    public static final Color OBSTACLE_LIGHT = new Color(0x94A3B8);
    public static final Color EXPLORED = new Color(99, 102, 241, 58);
    public static final Color PATH = new Color(0xFBBF24);
    public static final Color PATH_GLOW = new Color(251, 191, 36, 55);
    public static final Color TRAIL = new Color(52, 211, 153, 150);
    public static final Color ROBOT = new Color(0x38BDF8);
    public static final Color ROBOT_DARK = new Color(0x0284C7);
    public static final Color GOAL = new Color(0xFB7185);
    public static final Color START = new Color(0x34D399);

    // Panneaux de contrôle (clairs)
    public static final Color PANEL = new Color(0xF8FAFC);
    public static final Color PANEL_BORDER = new Color(0xE2E8F0);
    public static final Color TEXT = new Color(0x0F172A);
    public static final Color TEXT_MUTED = new Color(0x64748B);
    public static final Color ACCENT = new Color(0x4F46E5);
    public static final Color SUCCESS = new Color(0x059669);
    public static final Color WARNING = new Color(0xD97706);
    public static final Color DANGER = new Color(0xDC2626);
    public static final Color NEUTRAL = new Color(0x475569);

    private Theme() {
    }

    public static Font font(int style, float size) {
        return new Font("Segoe UI", style, 1).deriveFont(style, size);
    }

    /** Titre de section des panneaux de contrôle. */
    public static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text.toUpperCase());
        l.setFont(font(Font.BOLD, 11f));
        l.setForeground(ACCENT);
        l.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, PANEL_BORDER),
                new EmptyBorder(14, 0, 6, 0)));
        return l;
    }

    public static JLabel caption(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(Font.PLAIN, 12f));
        l.setForeground(TEXT_MUTED);
        return l;
    }

    /** Bouton plein, arrondi, coloré. */
    public static final class AccentButton extends JButton {

        private final Color base;

        public AccentButton(String text, Color base) {
            super(text);
            this.base = base;
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setForeground(Color.WHITE);
            setFont(font(Font.BOLD, 13f));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(8, 8, 8, 8));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c;
            if (!isEnabled()) {
                c = new Color(0xCBD5E1);
            } else if (getModel().isPressed()) {
                c = base.darker();
            } else if (getModel().isRollover()) {
                c = base.brighter();
            } else {
                c = base;
            }
            g.setColor(c);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g.dispose();
            super.paintComponent(g0);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }

    /** Bouton à bascule pour le choix de l'outil de dessin. */
    public static final class ToolToggle extends JToggleButton {

        public ToolToggle(String text) {
            super(text);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setFont(font(Font.BOLD, 12f));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(7, 4, 7, 4));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean sel = isSelected();
            g.setColor(sel ? ACCENT : (getModel().isRollover() ? new Color(0xCBD5E1) : new Color(0xE2E8F0)));
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g.dispose();
            setForeground(sel ? Color.WHITE : TEXT);
            super.paintComponent(g0);
        }
    }
}
