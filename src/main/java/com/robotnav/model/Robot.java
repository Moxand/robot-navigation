package com.robotnav.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** État du robot : position courante, direction du dernier déplacement et trajet parcouru. */
public final class Robot {

    private Position position;
    private int headingX = 1;
    private int headingY = 0;
    private double traveled;
    private final List<Position> trail = new ArrayList<>();

    public Robot(Position start) {
        reset(start);
    }

    public void reset(Position start) {
        position = start;
        headingX = 1;
        headingY = 0;
        traveled = 0;
        trail.clear();
        trail.add(start);
    }

    public void moveTo(Position next) {
        int dx = next.x() - position.x();
        int dy = next.y() - position.y();
        if (dx != 0 || dy != 0) {
            headingX = Integer.signum(dx);
            headingY = Integer.signum(dy);
        }
        traveled += Math.hypot(dx, dy);
        position = next;
        trail.add(next);
    }

    public Position position() {
        return position;
    }

    public int headingX() {
        return headingX;
    }

    public int headingY() {
        return headingY;
    }

    /** Distance totale parcourue (diagonale = √2). */
    public double traveledDistance() {
        return traveled;
    }

    public List<Position> trail() {
        return Collections.unmodifiableList(trail);
    }
}
