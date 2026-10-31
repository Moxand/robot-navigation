package com.robotnav.benchmark;

/**
 * Résultat agrégé d'un algorithme sur un type de scénario (moyenne sur plusieurs cartes).
 *
 * @param gapPercent écart moyen de longueur par rapport à l'optimal (Dijkstra), en %
 */
public record BenchmarkRow(String algorithm, String scenario, int maps, int found,
                           double avgMillis, double avgLength, double avgExpanded, double gapPercent) {
}
