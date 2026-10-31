package com.robotnav.benchmark;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Locale;

/** Histogrammes groupés dessinés en Java2D (aucune bibliothèque externe). */
public final class ChartBuilder {

    private static final Color[] PALETTE = {
        new Color(0x6366F1), new Color(0x06B6D4), new Color(0x10B981), new Color(0xF59E0B),
        new Color(0xEF4444), new Color(0xEC4899), new Color(0x8B5CF6), new Color(0x64748B)
    };

    private ChartBuilder() {
    }

    /**
     * @param values matrice [série][catégorie]
     * @param log    échelle logarithmique (utile quand les valeurs s'étalent sur plusieurs ordres de grandeur)
     */
    public static BufferedImage barChart(String title, String yLabel, List<String> categories,
                                         List<String> series, double[][] values, boolean log,
                                         int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);

        Font base = new Font("SansSerif", Font.PLAIN, 12);
        g.setFont(base.deriveFont(Font.BOLD, 16f));
        g.setColor(new Color(0x0F172A));
        g.drawString(title, 24, 28);

        // Légende
        g.setFont(base);
        FontMetrics fm = g.getFontMetrics();
        int lx = 24;
        int ly = 48;
        for (int s = 0; s < series.size(); s++) {
            int w = fm.stringWidth(series.get(s)) + 28;
            if (lx + w > width - 16) {
                lx = 24;
                ly += 18;
            }
            g.setColor(PALETTE[s % PALETTE.length]);
            g.fillRoundRect(lx, ly - 10, 12, 12, 4, 4);
            g.setColor(new Color(0x334155));
            g.drawString(series.get(s), lx + 18, ly);
            lx += w + 8;
        }

        int left = 70;
        int right = 20;
        int top = ly + 16;
        int bottom = 56;
        int plotW = width - left - right;
        int plotH = height - top - bottom;

        double max = 0;
        double minPos = Double.MAX_VALUE;
        for (double[] row : values) {
            for (double v : row) {
                if (!Double.isNaN(v)) {
                    max = Math.max(max, v);
                    if (v > 0) {
                        minPos = Math.min(minPos, v);
                    }
                }
            }
        }
        if (max <= 0) {
            max = 1;
        }
        double lo;
        double hi;
        if (log) {
            lo = Math.pow(10, Math.floor(Math.log10(minPos == Double.MAX_VALUE ? 1 : minPos)));
            hi = Math.pow(10, Math.ceil(Math.log10(max)));
            if (hi <= lo) {
                hi = lo * 10;
            }
        } else {
            lo = 0;
            hi = niceCeil(max);
        }

        // Grille et axe Y
        g.setStroke(new BasicStroke(1f));
        int ticks = log ? (int) Math.round(Math.log10(hi / lo)) : 5;
        for (int i = 0; i <= ticks; i++) {
            double value = log ? lo * Math.pow(10, i) : lo + (hi - lo) * i / ticks;
            int y = top + plotH - (int) (plotH * (log ? (double) i / ticks : (value - lo) / (hi - lo)));
            g.setColor(new Color(0xE2E8F0));
            g.drawLine(left, y, left + plotW, y);
            g.setColor(new Color(0x64748B));
            String label = formatTick(value);
            g.drawString(label, left - 8 - fm.stringWidth(label), y + 4);
        }
        g.setColor(new Color(0x64748B));
        java.awt.geom.AffineTransform old = g.getTransform();
        g.rotate(-Math.PI / 2, 16, top + plotH / 2.0);
        g.drawString(yLabel, 16 - fm.stringWidth(yLabel) / 2, top + plotH / 2 + 4);
        g.setTransform(old);

        // Barres
        int cats = Math.max(1, categories.size());
        int ser = Math.max(1, series.size());
        double groupW = (double) plotW / cats;
        double barW = Math.min(36, groupW * 0.8 / ser);
        for (int c = 0; c < cats; c++) {
            double gx = left + c * groupW + (groupW - barW * ser) / 2;
            for (int s = 0; s < ser; s++) {
                double v = values[s][c];
                if (Double.isNaN(v) || (log && v <= 0)) {
                    continue;
                }
                double ratio = log ? Math.log10(v / lo) / Math.log10(hi / lo) : (v - lo) / (hi - lo);
                ratio = Math.max(0.004, Math.min(1, ratio));
                int bh = (int) Math.round(plotH * ratio);
                int bx = (int) Math.round(gx + s * barW);
                g.setColor(PALETTE[s % PALETTE.length]);
                g.fillRoundRect(bx + 1, top + plotH - bh, (int) barW - 2, bh, 4, 4);
            }
            g.setColor(new Color(0x334155));
            String cat = categories.get(c);
            g.drawString(cat, (int) (left + c * groupW + (groupW - fm.stringWidth(cat)) / 2),
                    top + plotH + 20);
        }
        g.setColor(new Color(0x94A3B8));
        g.drawLine(left, top + plotH, left + plotW, top + plotH);
        g.drawLine(left, top, left, top + plotH);
        g.dispose();
        return img;
    }

    private static double niceCeil(double v) {
        double exp = Math.pow(10, Math.floor(Math.log10(v)));
        double f = v / exp;
        double nice = f <= 1 ? 1 : f <= 2 ? 2 : f <= 2.5 ? 2.5 : f <= 5 ? 5 : 10;
        return nice * exp;
    }

    private static String formatTick(double v) {
        if (v >= 1000) {
            return String.format(Locale.FRANCE, "%.0f", v);
        }
        if (v >= 10) {
            return String.format(Locale.FRANCE, "%.0f", v);
        }
        if (v >= 1) {
            return String.format(Locale.FRANCE, "%.1f", v);
        }
        return String.format(Locale.FRANCE, "%.3f", v);
    }
}
