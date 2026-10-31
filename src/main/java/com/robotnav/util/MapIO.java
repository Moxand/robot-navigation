package com.robotnav.util;

import com.robotnav.model.Grid;
import com.robotnav.model.Position;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Sauvegarde et chargement de cartes au format texte lisible :
 * <pre>
 * # RobotNav map v1
 * size 20 10
 * start 1 5
 * goal 18 5
 * ....#.........
 * </pre>
 * Dans la grille, {@code #} est un obstacle et tout autre caractère une case libre.
 */
public final class MapIO {

    /** Contenu d'une carte chargée. */
    public record MapData(Grid grid, Position start, Position goal) {
    }

    private MapIO() {
    }

    public static void save(Path file, Grid grid, Position start, Position goal) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("# RobotNav map v1\n");
        sb.append("size ").append(grid.width()).append(' ').append(grid.height()).append('\n');
        sb.append("start ").append(start.x()).append(' ').append(start.y()).append('\n');
        sb.append("goal ").append(goal.x()).append(' ').append(goal.y()).append('\n');
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                sb.append(grid.isBlocked(x, y) ? '#' : '.');
            }
            sb.append('\n');
        }
        Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
    }

    public static MapData load(Path file) throws IOException {
        try (BufferedReader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return parse(r);
        }
    }

    /** Charge une carte intégrée au JAR (dossier resources/maps). */
    public static MapData loadResource(String name) throws IOException {
        try (InputStream in = MapIO.class.getResourceAsStream("/maps/" + name)) {
            if (in == null) {
                throw new IOException("Carte introuvable : " + name);
            }
            return parse(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)));
        }
    }

    private static MapData parse(Reader reader) throws IOException {
        BufferedReader r = reader instanceof BufferedReader br ? br : new BufferedReader(reader);
        int w = -1;
        int h = -1;
        Position start = null;
        Position goal = null;
        List<String> rows = new ArrayList<>();
        String line;
        while ((line = r.readLine()) != null) {
            String t = line.trim();
            if (t.isEmpty() || t.startsWith("#") && !t.matches("[#.]+")) {
                continue;
            }
            if (t.startsWith("size ")) {
                String[] p = t.split("\\s+");
                w = Integer.parseInt(p[1]);
                h = Integer.parseInt(p[2]);
            } else if (t.startsWith("start ")) {
                String[] p = t.split("\\s+");
                start = new Position(Integer.parseInt(p[1]), Integer.parseInt(p[2]));
            } else if (t.startsWith("goal ")) {
                String[] p = t.split("\\s+");
                goal = new Position(Integer.parseInt(p[1]), Integer.parseInt(p[2]));
            } else {
                rows.add(t);
            }
        }
        if (w < 2 || h < 2 || start == null || goal == null || rows.size() != h) {
            throw new IOException("Fichier de carte invalide ou incomplet");
        }
        Grid grid = new Grid(w, h);
        for (int y = 0; y < h; y++) {
            String row = rows.get(y);
            if (row.length() != w) {
                throw new IOException("Ligne " + (y + 1) + " : longueur " + row.length() + " au lieu de " + w);
            }
            for (int x = 0; x < w; x++) {
                grid.setBlocked(x, y, row.charAt(x) == '#');
            }
        }
        if (!grid.inBounds(start) || !grid.inBounds(goal)) {
            throw new IOException("Départ ou arrivée hors de la grille");
        }
        grid.setBlocked(start.x(), start.y(), false);
        grid.setBlocked(goal.x(), goal.y(), false);
        return new MapData(grid, start, goal);
    }
}
