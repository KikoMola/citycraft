package io.github.kikomola.citycraft.core;

/** Un cable entre dos celdas, cada una con un poste o con una central. Siempre va de la menor a la mayor. */
public record Span(int from, int to) {
    /** Lo mas largo que puede ser, en celdas. */
    public static final int LONGEST = 5;

    public static Span between(int one, int other) {
        return new Span(Math.min(one, other), Math.max(one, other));
    }

    public boolean touches(int node) {
        return from == node || to == node;
    }

    public int other(int node) {
        return node == from ? to : from;
    }

    static double length(int one, int other) {
        return Math.hypot(Road.nodeX(one) - Road.nodeX(other), Road.nodeZ(one) - Road.nodeZ(other));
    }
}
