package com.robotnav.navigation;

/** Changement d'état d'une case : obstacle apparu ({@code blocked = true}) ou disparu. */
public record ObstacleEvent(int x, int y, boolean blocked) {
}
