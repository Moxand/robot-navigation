package com.robotnav.benchmark;

import com.robotnav.model.Grid;
import com.robotnav.model.Position;

/** Un cas de test : grille, départ et destination. */
public record Scenario(String label, Grid grid, Position start, Position goal) {
}
