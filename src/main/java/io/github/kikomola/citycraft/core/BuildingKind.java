package io.github.kikomola.citycraft.core;

import java.util.Locale;

/** Los edificios que se colocan a mano. */
public enum BuildingKind {
    /** Produce segun el viento que haga donde esta. */
    WIND(1, 1, 3_000, Site.ANYWHERE, 0, 0),
    COAL(4, 3, 15_000, Site.STREET, 0, 0),
    PUMP(2, 2, 4_000, Site.SHORE, 60, 300),
    /** Saca menos que una bomba, pero vale en cualquier sitio: para empezar. */
    TOWER(1, 1, 1_500, Site.ANYWHERE, 15, 80),
    DRAIN(2, 2, 3_500, Site.SHORE, 40, 300),
    /** Una plaza con su fuente: lo primero que gasta agua. */
    FOUNTAIN(2, 2, 1_500, Site.STREET, 10, 0);

    /** Donde se puede poner. */
    public enum Site {
        ANYWHERE, STREET, SHORE
    }

    /** Kilovatios de un aerogenerador donde menos y donde mas sopla. */
    public static final int CALM = 60;
    public static final int GALE = 360;

    /** Lo que mide, en celdas. */
    public final int width;
    public final int depth;
    public final int cost;
    public final Site site;
    /** Kilovatios que gasta. */
    public final int load;
    /** Metros cubicos al dia que saca, o que traga un desague. */
    public final int flow;

    BuildingKind(int width, int depth, int cost, Site site, int load, int flow) {
        this.width = width;
        this.depth = depth;
        this.cost = cost;
        this.site = site;
        this.load = load;
        this.flow = flow;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Si da electricidad. */
    public boolean isPlant() {
        return this == WIND || this == COAL;
    }

    /** Si saca agua. */
    public boolean isSource() {
        return this == PUMP || this == TOWER;
    }

    /** Kilovatios que da con su esquina en una celda. */
    public int power(Terrain terrain, int x, int z) {
        return switch (this) {
            case WIND -> CALM + (int) Math.round((GALE - CALM) / 10.0 * terrain.wind(Grid.center(x), Grid.center(z))) * 10;
            case COAL -> 4_000;
            default -> 0;
        };
    }
}
