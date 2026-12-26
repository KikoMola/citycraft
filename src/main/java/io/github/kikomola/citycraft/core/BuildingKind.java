package io.github.kikomola.citycraft.core;

import java.util.Locale;

import javax.annotation.Nullable;

/** Los edificios: unos se colocan a mano y otros crecen solos en las zonas. */
public enum BuildingKind {
    /** Produce segun el viento que haga donde esta. */
    WIND(1, 1, 3_000, 30, Site.ANYWHERE, 0, 0, 0),
    COAL(4, 3, 15_000, 400, Site.STREET, 0, 0, 0),
    PUMP(2, 2, 4_000, 60, Site.SHORE, 60, 300, 0),
    /** Saca menos que una bomba, pero vale en cualquier sitio: para empezar. */
    TOWER(1, 1, 1_500, 25, Site.ANYWHERE, 15, 80, 0),
    DRAIN(2, 2, 3_500, 60, Site.SHORE, 40, 300, 0),
    /** Una plaza con su fuente. */
    FOUNTAIN(2, 2, 1_500, 15, Site.STREET, 10, 0, 20),
    HOUSE(1, 2, Zone.RES_LOW, 10, 3, 5),
    APARTMENTS(2, 2, Zone.RES_HIGH, 60, 20, 40),
    SHOP(1, 2, Zone.COM_LOW, 15, 3, 6),
    STORE(2, 2, Zone.COM_HIGH, 80, 18, 30),
    FACTORY(3, 2, Zone.INDUSTRY, 60, 20, 20),
    /** Se va llenando, y cuando no le cabe mas deja de recoger. */
    LANDFILL(4, 4, 4_000, 75, 10, 0, Service.GARBAGE, 1_200, 60, Milestone.HAMLET),
    RECYCLER(3, 3, 14_000, 225, 80, 10, Service.GARBAGE, 900, 45, Milestone.TOWN),
    /** Quema basura y da luz: poca, pero desde el primer dia. */
    INCINERATOR(3, 3, 9_000, 175, 0, 0, Service.GARBAGE, 600, 45, Milestone.HAMLET),
    STATION(2, 2, 3_500, 90, 25, 8, Service.POLICE, 500, 22, Milestone.VILLAGE),
    HEADQUARTERS(3, 3, 16_000, 325, 90, 25, Service.POLICE, 2_600, 45, Milestone.CITY),
    /** No vigila a nadie, pero descarga a las comisarias. */
    PRISON(5, 4, 28_000, 450, 120, 60, Service.POLICE, 0, 200, Milestone.BIG_CITY),
    CLINIC(2, 2, 4_000, 100, 25, 12, Service.HEALTH, 400, 20, Milestone.VILLAGE),
    HEALTH_CENTRE(3, 2, 12_000, 250, 60, 30, Service.HEALTH, 1_200, 32, Milestone.TOWN),
    HOSPITAL(4, 3, 40_000, 750, 250, 120, Service.HEALTH, 5_000, 80, Milestone.BIG_CITY),
    /** Se llena, como el vertedero. */
    CEMETERY(4, 3, 3_500, 40, 0, 0, Service.BURIAL, 1_500, 60, Milestone.HAMLET),
    CREMATORIUM(2, 2, 8_000, 130, 60, 4, Service.BURIAL, 2_500, 60, Milestone.TOWN),
    NURSERY(2, 2, 3_000, 75, 20, 8, Service.NURSERY, 500, 16, Milestone.VILLAGE),
    PRIMARY_SCHOOL(3, 2, 7_000, 160, 40, 16, Service.PRIMARY, 900, 24, Milestone.VILLAGE),
    SECONDARY_SCHOOL(3, 3, 18_000, 350, 80, 30, Service.SECONDARY, 2_200, 38, Milestone.TOWN),
    UNIVERSITY(5, 4, 60_000, 1_100, 250, 80, Service.UNIVERSITY, 8_000, 100, Milestone.BIG_CITY),
    FIRE_STATION(2, 2, 3_800, 100, 20, 12, Service.FIRE, 700, 24, Milestone.VILLAGE),
    FIRE_HEADQUARTERS(3, 3, 17_000, 350, 80, 40, Service.FIRE, 3_200, 48, Milestone.CITY),
    PLAYGROUND(2, 2, 1_800, 20, 0, 0, Service.LEISURE, 300, 14, Milestone.VILLAGE),
    PARK(4, 4, 6_000, 60, 0, 6, Service.LEISURE, 1_500, 28, Milestone.VILLAGE),
    SPORTS(4, 3, 9_000, 100, 40, 6, Service.LEISURE, 2_500, 40, Milestone.TOWN),
    VENUE(1, 2, Zone.LEISURE_LOW, 20, 5, 6),
    LEISURE_CENTRE(2, 2, Zone.LEISURE_HIGH, 110, 26, 30),
    GALLERY(1, 2, Zone.CULTURE_LOW, 12, 3, 5),
    CULTURE_CENTRE(2, 2, Zone.CULTURE_HIGH, 70, 14, 26);

    /** Donde se puede poner. */
    public enum Site {
        ANYWHERE, STREET, SHORE, ZONE
    }

    /** Kilovatios de un aerogenerador donde menos y donde mas sopla. */
    public static final int CALM = 60;
    public static final int GALE = 360;

    /** Lo que mide, en celdas: de ancho, a lo largo de la calle, y de fondo. */
    public final int width;
    public final int depth;
    public final int cost;
    /** Lo que se va en el cada dia. */
    public final int upkeep;
    public final Site site;
    /** Kilovatios que gasta. */
    public final int load;
    /** Metros cubicos al dia que saca, o que traga un desague. */
    public final int flow;
    /** Metros cubicos al dia que gasta. */
    public final int water;
    /** La zona en la que crece, o {@code null} si se coloca a mano. */
    @Nullable
    public final Zone zone;
    /** Vecinos o empleos que caben. */
    public final int room;
    /** Lo que da a los demas, o {@code null}. */
    @Nullable
    public final Service service;
    /** Vecinos y empleos a los que puede atender, y hasta que distancia por las calles, en celdas. */
    public final int serves;
    public final int reach;
    /** Lo que tiene que haber llegado a ser la ciudad para que se pueda construir. */
    public final Milestone from;

    BuildingKind(int width, int depth, int cost, int upkeep, Site site, int load, int flow, int water) {
        this(width, depth, cost, upkeep, site, load, flow, water, null, 0, null, 0, 0, Milestone.HAMLET);
    }

    BuildingKind(int width, int depth, Zone zone, int load, int water, int room) {
        this(width, depth, 0, 0, Site.ZONE, load, 0, water, zone, room, null, 0, 0, Milestone.HAMLET);
    }

    BuildingKind(int width, int depth, int cost, int upkeep, int load, int water, Service service, int serves, int reach, Milestone from) {
        this(width, depth, cost, upkeep, Site.STREET, load, 0, water, null, 0, service, serves, reach, from);
    }

    BuildingKind(int width, int depth, int cost, int upkeep, Site site, int load, int flow, int water, @Nullable Zone zone, int room,
                 @Nullable Service service, int serves, int reach, Milestone from) {
        this.width = width;
        this.depth = depth;
        this.cost = cost;
        this.upkeep = upkeep;
        this.site = site;
        this.load = load;
        this.flow = flow;
        this.water = water;
        this.zone = zone;
        this.room = room;
        this.service = service;
        this.serves = serves;
        this.reach = reach;
        this.from = from;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** El edificio que crece en una zona. Por ahora, uno por zona. */
    public static BuildingKind of(Zone zone) {
        return switch (zone) {
            case RES_LOW -> HOUSE;
            case RES_HIGH -> APARTMENTS;
            case COM_LOW -> SHOP;
            case COM_HIGH -> STORE;
            case INDUSTRY -> FACTORY;
            case LEISURE_LOW -> VENUE;
            case LEISURE_HIGH -> LEISURE_CENTRE;
            case CULTURE_LOW -> GALLERY;
            case CULTURE_HIGH -> CULTURE_CENTRE;
        };
    }

    /** Cuantas formas distintas tiene en cada nivel. */
    public int designs() {
        return switch (this) {
            case HOUSE, APARTMENTS, SHOP, STORE -> 8;
            case VENUE, LEISURE_CENTRE, GALLERY, CULTURE_CENTRE -> 5;
            case FACTORY -> 3;
            default -> 1;
        };
    }

    /** Lo que ensucia, de 0 a 100. */
    public int pollution() {
        return switch (this) {
            case COAL -> 70;
            case FACTORY -> 34;
            case DRAIN -> 24;
            case LANDFILL -> 45;
            case INCINERATOR -> 60;
            case CREMATORIUM -> 12;
            default -> 0;
        };
    }

    /** Lo que le cabe antes de llenarse, en vecinos atendidos por turno, o 0 si no se llena. */
    public int store() {
        return this == LANDFILL ? 1_300_000 : this == CEMETERY ? 2_000_000 : 0;
    }

    /** Si da electricidad. */
    public boolean isPlant() {
        return this == WIND || this == COAL || this == INCINERATOR;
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
            case INCINERATOR -> 600;
            default -> 0;
        };
    }
}
