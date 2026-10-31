package com.robotnav.algorithm;

/** Algorithme possédant un paramètre réglable (poids de A* pondéré, ε initial d'ARA*). */
public interface TunableFinder {

    String parameterLabel();

    double defaultParameter();

    void setParameter(double value);
}
