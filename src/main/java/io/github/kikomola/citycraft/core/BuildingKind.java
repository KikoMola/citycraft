package io.github.kikomola.citycraft.core;

import java.util.Locale;

/** Los edificios que se colocan a mano. */
public enum BuildingKind {
    /** Produce mas cuanto mas alta esta. */
    WIND(1, 1, 3_000, Site.ANYWHERE, 0),
    COAL(4, 3, 15_000, Site.STREET, 0),
    PUMP(2, 2, 4_000, Site.SHORE, 60),
    DRAIN(2, 2, 3_500, Site.SHORE, 40),
    /** Una plaza con su fuente: lo primero que gasta agua. */
    FOUNTAIN(2, 2, 1_500, Site.STREET, 10);

    /** Donde se puede poner. */
    public enum Site {
        ANYWHERE, STREET, SHORE
    }

    /** Metros cubicos al dia que saca una bomba y que traga un desague. */
    public static final int FLOW = 300;

    /** Lo que mide, en celdas. */
    public final int width;
    public final int depth;
    public final int cost;
    public final Site site;
    /** Kilovatios que gasta. */
    public final int load;

    BuildingKind(int width, int depth, int cost, Site site, int load) {
        this.width = width;
        this.depth = depth;
        this.cost = cost;
        this.site = site;
        this.load = load;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Kilovatios que da a una altura. */
    public int power(int level) {
        return switch (this) {
            case WIND -> Math.clamp(120 + 8L * (level - Terrain.WATER_Y), 120, 360);
            case COAL -> 4_000;
            default -> 0;
        };
    }
}
