package io.github.kikomola.citycraft.core;

import java.util.Locale;

/** Los edificios que se colocan a mano. */
public enum BuildingKind {
    /** Produce mas cuanto mas alta esta. */
    WIND(1, 1, 3_000, false),
    COAL(4, 3, 15_000, true);

    /** Lo que mide, en celdas. */
    public final int width;
    public final int depth;
    public final int cost;
    /** Si tiene que dar a una calle. */
    public final boolean needsRoad;

    BuildingKind(int width, int depth, int cost, boolean needsRoad) {
        this.width = width;
        this.depth = depth;
        this.cost = cost;
        this.needsRoad = needsRoad;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Kilovatios que da a una altura. */
    public int power(int level) {
        return switch (this) {
            case WIND -> Math.clamp(120 + 8L * (level - Terrain.WATER_Y), 120, 360);
            case COAL -> 4_000;
        };
    }
}
