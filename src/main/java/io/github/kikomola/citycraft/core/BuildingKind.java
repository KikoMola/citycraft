package io.github.kikomola.citycraft.core;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

/** Los edificios: unos se colocan a mano y otros crecen solos en las zonas. */
public enum BuildingKind {
    /** Produce segun el viento que haga donde esta. */
    WIND(1, 1, 3_000, 30, Site.ANYWHERE, 0, 0, 0),
    COAL(4, 3, 15_000, 400, Site.STREET, 0, 0, 0),
    PUMP(2, 2, 4_000, 60, Site.SHORE, 60, 600, 0),
    /** Saca menos que una bomba, pero vale en cualquier sitio: para empezar. */
    TOWER(1, 1, 1_500, 25, Site.ANYWHERE, 15, 80, 0),
    DRAIN(2, 2, 3_500, 60, Site.SHORE, 40, 600, 0),
    /** Una plaza con su fuente. */
    FOUNTAIN(2, 2, 1_500, 15, Site.STREET, 10, 0, 20),
    HOUSE(1, 2, Zone.RES_LOW, 10, 3, 5),
    APARTMENTS(2, 2, Zone.RES_HIGH, 60, 20, 40),
    SHOP(1, 2, Zone.COM_LOW, 15, 3, 6),
    STORE(2, 2, Zone.COM_HIGH, 80, 18, 30),
    FACTORY(3, 2, Zone.INDUSTRY, 60, 20, 20),
    /** Se va llenando, y cuando no le cabe mas deja de recoger. */
    LANDFILL(4, 4, 4_000, 75, 10, 0, Service.GARBAGE, 1_200, 90, Milestone.HAMLET),
    RECYCLER(3, 3, 14_000, 225, 80, 10, Service.GARBAGE, 900, 68, Milestone.TOWN),
    /** Quema basura y da luz: poca, pero desde el primer dia. */
    INCINERATOR(3, 3, 9_000, 175, 0, 0, Service.GARBAGE, 600, 68, Milestone.HAMLET),
    STATION(2, 2, 3_500, 90, 25, 8, Service.POLICE, 500, 33, Milestone.VILLAGE),
    HEADQUARTERS(3, 3, 16_000, 325, 90, 25, Service.POLICE, 2_600, 68, Milestone.CITY),
    /** No vigila a nadie, pero descarga a las comisarias. */
    PRISON(5, 4, 28_000, 450, 120, 60, Service.POLICE, 0, 300, Milestone.BIG_CITY),
    CLINIC(2, 2, 4_000, 100, 25, 12, Service.HEALTH, 400, 30, Milestone.VILLAGE),
    HEALTH_CENTRE(3, 2, 12_000, 250, 60, 30, Service.HEALTH, 1_200, 48, Milestone.TOWN),
    HOSPITAL(4, 3, 40_000, 750, 250, 120, Service.HEALTH, 5_000, 120, Milestone.BIG_CITY),
    /** Se llena, como el vertedero. */
    CEMETERY(4, 3, 3_500, 40, 0, 0, Service.BURIAL, 1_500, 90, Milestone.HAMLET),
    CREMATORIUM(2, 2, 8_000, 130, 60, 4, Service.BURIAL, 2_500, 90, Milestone.TOWN),
    NURSERY(2, 2, 3_000, 75, 20, 8, Service.NURSERY, 500, 24, Milestone.VILLAGE),
    PRIMARY_SCHOOL(3, 2, 7_000, 160, 40, 16, Service.PRIMARY, 900, 36, Milestone.VILLAGE),
    SECONDARY_SCHOOL(3, 3, 18_000, 350, 80, 30, Service.SECONDARY, 2_200, 57, Milestone.TOWN),
    UNIVERSITY(5, 4, 60_000, 1_100, 250, 80, Service.UNIVERSITY, 8_000, 150, Milestone.BIG_CITY),
    FIRE_STATION(2, 2, 3_800, 100, 20, 12, Service.FIRE, 700, 36, Milestone.VILLAGE),
    FIRE_HEADQUARTERS(3, 3, 17_000, 350, 80, 40, Service.FIRE, 3_200, 72, Milestone.CITY),
    PLAYGROUND(2, 2, 1_800, 20, 0, 0, Service.LEISURE, 300, 21, Milestone.VILLAGE),
    PARK(4, 4, 6_000, 60, 0, 6, Service.LEISURE, 1_500, 42, Milestone.VILLAGE),
    SPORTS(4, 3, 9_000, 100, 40, 6, Service.LEISURE, 2_500, 60, Milestone.TOWN),
    VENUE(1, 2, Zone.LEISURE_LOW, 20, 5, 6),
    LEISURE_CENTRE(2, 2, Zone.LEISURE_HIGH, 110, 26, 30),
    GALLERY(1, 2, Zone.CULTURE_LOW, 12, 3, 5),
    CULTURE_CENTRE(2, 2, Zone.CULTURE_HIGH, 70, 14, 26),
    // Los parques
    SQUARE(3, 3, 4_500, 45, 10, 2, Service.LEISURE, 900, 33, Milestone.VILLAGE),
    ROSE_GARDEN(2, 2, 2_600, 30, 0, 4, Service.LEISURE, 400, 24, Milestone.TOWN),
    DOG_PARK(2, 2, 1_600, 18, 0, 2, Service.LEISURE, 350, 24, Milestone.TOWN),
    POND(4, 3, 7_000, 60, 0, 10, Service.LEISURE, 1_600, 45, Milestone.CITY),
    ZEN_GARDEN(3, 2, 8_000, 70, 5, 6, Service.LEISURE, 900, 39, Milestone.BIG_CITY),
    BOTANIC(4, 3, 16_000, 160, 40, 20, Service.LEISURE, 2_600, 63, Milestone.BIG_CITY),
    // El deporte
    BASKETBALL(2, 2, 1_500, 15, 5, 0, Service.LEISURE, 350, 21, Milestone.VILLAGE),
    TENNIS(3, 2, 3_200, 35, 10, 2, Service.LEISURE, 600, 30, Milestone.TOWN),
    SKATE_PARK(2, 2, 2_400, 22, 5, 0, Service.LEISURE, 500, 30, Milestone.TOWN),
    CLIMBING(2, 2, 3_800, 35, 10, 0, Service.LEISURE, 600, 33, Milestone.CITY),
    SWIMMING_POOL(3, 3, 11_000, 140, 60, 40, Service.LEISURE, 1_800, 51, Milestone.CITY),
    GYMNASIUM(3, 3, 15_000, 180, 90, 15, Service.LEISURE, 2_600, 60, Milestone.BIG_CITY),
    STADIUM(6, 5, 75_000, 700, 400, 60, Service.LEISURE, 9_000, 165, Milestone.CAPITAL),
    // Los monumentos: atienden a pocos, pero suben mucho el suelo
    STATUE(1, 1, 1_200, 6, 2, 0, Service.LEISURE, 100, 12, Milestone.VILLAGE),
    OBELISK(2, 2, 5_000, 20, 5, 0, Service.LEISURE, 250, 21, Milestone.CITY),
    CLOCK_TOWER(2, 2, 6_500, 35, 10, 0, Service.LEISURE, 350, 24, Milestone.CITY),
    OLD_MILL(2, 2, 5_500, 30, 0, 0, Service.LEISURE, 300, 24, Milestone.CITY),
    LIGHTHOUSE(2, 2, 9_000, 45, 20, 0, Service.LEISURE, 400, 30, Milestone.BIG_CITY),
    ARCH(3, 2, 14_000, 50, 15, 0, Service.LEISURE, 500, 33, Milestone.BIG_CITY),
    CASTLE(4, 3, 26_000, 110, 20, 4, Service.LEISURE, 1_200, 51, Milestone.CAPITAL),
    COLOSSUS(3, 3, 60_000, 180, 60, 0, Service.LEISURE, 2_500, 90, Milestone.METROPOLIS),
    OFFICE(2, 2, Zone.OFFICES, 40, 5, 14),
    // La industria especializada: lo que saca del terreno y lo que transforma. Crecen en las zonas industriales de su barrio
    LOGGING_CAMP(Branch.LOGGING, true, 25, 6), SAWMILL(Branch.LOGGING, false, 45, 10),
    FARM(Branch.FARMING, true, 15, 45), GRAIN_MILL(Branch.FARMING, false, 40, 20),
    FISHERY(Branch.FISHING, true, 25, 15), FISH_PLANT(Branch.FISHING, false, 55, 30),
    MINE(Branch.MINING, true, 90, 25), ORE_PLANT(Branch.MINING, false, 95, 35),
    QUARRY(Branch.QUARRYING, true, 70, 25), CEMENT_WORKS(Branch.QUARRYING, false, 90, 40),
    OIL_FIELD(Branch.OIL, true, 80, 15), REFINERY(Branch.OIL, false, 120, 45),
    STEELWORKS(Branch.METAL, false, 150, 40), CHEMICAL_PLANT(Branch.CHEMICAL, false, 120, 50), MACHINE_WORKS(Branch.MACHINERY, false, 110, 25),
    FOOD_FACTORY(Branch.FOOD, false, 65, 40), PAPER_MILL(Branch.PAPER, false, 75, 50),
    // Los almacenes de todo, y uno para cada mercancia
    WAREHOUSE_SMALL(2, 2, 2_500, 20, 5, 0, 400, null, Milestone.VILLAGE), WAREHOUSE(3, 3, 6_500, 48, 12, 0, 1_200, null, Milestone.TOWN),
    WAREHOUSE_LARGE(4, 4, 14_000, 100, 25, 0, 3_000, null, Milestone.CITY),
    DEPOT_LOGS(2, 2, 2200, 18, 5, 0, 1_000, Good.LOGS, Milestone.VILLAGE),
    DEPOT_CROPS(2, 2, 2600, 20, 5, 0, 1_000, Good.CROPS, Milestone.VILLAGE),
    DEPOT_FISH(2, 2, 3200, 34, 30, 0, 1_000, Good.FISH, Milestone.VILLAGE),
    DEPOT_ORE(2, 2, 2400, 18, 5, 0, 1_000, Good.ORE, Milestone.TOWN),
    DEPOT_STONE(2, 2, 2000, 16, 5, 0, 1_000, Good.STONE, Milestone.TOWN),
    DEPOT_CRUDE(2, 2, 4200, 36, 15, 0, 1_000, Good.CRUDE, Milestone.CITY),
    DEPOT_PLANKS(2, 2, 2800, 22, 5, 0, 1_000, Good.PLANKS, Milestone.VILLAGE),
    DEPOT_FIREWOOD(2, 2, 2200, 18, 5, 0, 1_000, Good.FIREWOOD, Milestone.VILLAGE),
    DEPOT_FLOUR(2, 2, 3000, 24, 8, 0, 1_000, Good.FLOUR, Milestone.VILLAGE),
    DEPOT_CLOTH(2, 2, 3000, 24, 8, 0, 1_000, Good.CLOTH, Milestone.VILLAGE),
    DEPOT_FROZEN(2, 2, 4200, 44, 45, 0, 1_000, Good.FROZEN, Milestone.VILLAGE),
    DEPOT_FISHMEAL(2, 2, 2800, 22, 5, 0, 1_000, Good.FISHMEAL, Milestone.VILLAGE),
    DEPOT_COAL(2, 2, 2400, 18, 5, 0, 1_000, Good.COAL, Milestone.TOWN),
    DEPOT_COPPER(2, 2, 3200, 24, 5, 0, 1_000, Good.COPPER, Milestone.TOWN),
    DEPOT_CONCRETE(2, 2, 2600, 20, 8, 0, 1_000, Good.CONCRETE, Milestone.TOWN),
    DEPOT_GLASS(2, 2, 3000, 24, 8, 0, 1_000, Good.GLASS, Milestone.TOWN),
    DEPOT_PETROL(2, 2, 4600, 40, 15, 0, 1_000, Good.PETROL, Milestone.CITY),
    DEPOT_DIESEL(2, 2, 4600, 40, 15, 0, 1_000, Good.DIESEL, Milestone.CITY),
    DEPOT_STEEL(2, 2, 3600, 28, 8, 0, 1_000, Good.STEEL, Milestone.CITY),
    DEPOT_CANS(2, 2, 3400, 26, 8, 0, 1_000, Good.CANS, Milestone.CITY),
    DEPOT_PLASTIC(2, 2, 3400, 26, 8, 0, 1_000, Good.PLASTIC, Milestone.BIG_CITY),
    DEPOT_FERTILIZER(2, 2, 3400, 26, 8, 0, 1_000, Good.FERTILIZER, Milestone.BIG_CITY),
    DEPOT_MACHINES(2, 2, 5200, 40, 12, 0, 1_000, Good.MACHINES, Milestone.BIG_CITY),
    DEPOT_VEHICLES(2, 2, 5200, 40, 12, 0, 1_000, Good.VEHICLES, Milestone.BIG_CITY),
    DEPOT_BREAD(2, 2, 3200, 28, 10, 0, 1_000, Good.BREAD, Milestone.TOWN),
    DEPOT_CANNED(2, 2, 3400, 26, 8, 0, 1_000, Good.CANNED, Milestone.TOWN),
    DEPOT_MEALS(2, 2, 4200, 42, 40, 0, 1_000, Good.MEALS, Milestone.TOWN),
    DEPOT_PAPER(2, 2, 3000, 24, 8, 0, 1_000, Good.PAPER, Milestone.TOWN),
    DEPOT_FURNITURE(2, 2, 3600, 28, 8, 0, 1_000, Good.FURNITURE, Milestone.TOWN),
    // Las tiendas que venden lo que se fabrica
    GROCERY(3, 2, 7_000, 60, 45, 10, 1_500, Milestone.VILLAGE, Good.BREAD, Good.FROZEN, Good.CANNED, Good.MEALS, Good.CROPS),
    BUILDERS_YARD(3, 2, 6_000, 50, 20, 4, 1_500, Milestone.VILLAGE, Good.PLANKS, Good.FIREWOOD, Good.CONCRETE, Good.GLASS),
    HOME_STORE(3, 2, 8_000, 65, 35, 4, 1_500, Milestone.TOWN, Good.FURNITURE, Good.CLOTH, Good.PAPER),
    GAS_STATION(2, 2, 5_500, 45, 25, 4, 1_500, Milestone.CITY, Good.PETROL, Good.DIESEL),
    GARDEN_CENTRE(3, 2, 6_000, 50, 20, 15, 1_500, Milestone.BIG_CITY, Good.FERTILIZER, Good.CROPS, Good.FIREWOOD),
    DEALERSHIP(3, 3, 14_000, 110, 60, 6, 2_500, Milestone.BIG_CITY, Good.VEHICLES, Good.MACHINES),
    /** El anden de un apeadero, y el de enfrente de una central. Se colocan con la estacion, a los dos lados de la via. */
    RAIL_HALT(5, 1, 1_500, Milestone.CITY),
    /** El edificio de una central, con su anden. */
    RAIL_TERMINAL(5, 3, 9_000, Milestone.CITY),
    /** Donde descargan los trenes de mercancias. */
    RAIL_CARGO(5, 4, 16_000, Milestone.CITY),
    /** El muelle de un ferry. */
    FERRY_PIER(3, 2, 4_000, 25, Milestone.CITY),
    /** Un puerto de mercancias. */
    CARGO_PORT(6, 4, 32_000, 160, Milestone.BIG_CITY),
    /** Un aerodromo, y un aeropuerto grande: la terminal da a la calle y la pista queda al fondo. */
    AIRFIELD(20, 8, 60_000, 300, Site.STREET, Milestone.BIG_CITY),
    AIRPORT(32, 12, 180_000, 800, Site.STREET, Milestone.CAPITAL),
    /** Las maravillas: cada una se abre con un logro y vale para toda la ciudad. */
    LIFE_INSTITUTE(6, 5, 260_000, 1_300, Site.STREET, 400, 0, 160),
    OLYMPIC_STADIUM(9, 7, 320_000, 1_400, Site.STREET, 700, 0, 120),
    GREAT_LIBRARY(6, 5, 220_000, 1_200, Site.STREET, 220, 0, 30),
    WATCHTOWER(4, 4, 160_000, 700, Site.STREET, 150, 0, 60),
    PALACE_OF_JUSTICE(7, 5, 240_000, 1_100, Site.STREET, 260, 0, 40),
    TRANSIT_HUB(8, 6, 280_000, 1_200, Site.STREET, 500, 0, 60),
    EXPO_PALACE(8, 5, 240_000, 900, Site.STREET, 350, 0, 50),
    ANCIENT_TREE(5, 5, 200_000, 250, Site.STREET, 0, 0, 80),
    SOLAR_CROWN(7, 7, 350_000, 600, Site.STREET, 0, 0, 80),
    GREAT_WHEEL(6, 3, 180_000, 600, Site.STREET, 200, 0, 20);

    /** Donde se puede poner. */
    public enum Site {
        ANYWHERE, STREET, SHORE, ZONE,
        /** Con la entrada en tierra y el agua navegable detras. */
        QUAY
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
    /** Las unidades que guarda, y de que, o {@code null} si es de todo. */
    public final int holds;
    @Nullable
    public final Good only;
    /** Lo que vende. */
    public final List<Good> sells;
    @Nullable
    private final Branch branch;
    private final boolean extracts;

    BuildingKind(int width, int depth, int cost, int upkeep, Site site, int load, int flow, int water) {
        this(width, depth, cost, upkeep, site, load, flow, water, null, 0, null, 0, 0, Milestone.HAMLET, 0, null, List.of(), null, false);
    }

    BuildingKind(int width, int depth, Zone zone, int load, int water, int room) {
        this(width, depth, 0, 0, Site.ZONE, load, 0, water, zone, room, null, 0, 0, Milestone.HAMLET, 0, null, List.of(), null, false);
    }

    BuildingKind(int width, int depth, int cost, int upkeep, int load, int water, Service service, int serves, int reach, Milestone from) {
        this(width, depth, cost, upkeep, Site.STREET, load, 0, water, null, 0, service, serves, reach, from, 0, null, List.of(), null, false);
    }

    /** Lo que se coloca con una estacion. */
    BuildingKind(int width, int depth, int cost, Milestone from) {
        this(width, depth, cost, 0, Site.ANYWHERE, 0, 0, 0, null, 0, null, 0, 0, from, 0, null, List.of(), null, false);
    }

    /** Lo que se pone en la orilla para los barcos. */
    BuildingKind(int width, int depth, int cost, int upkeep, Milestone from) {
        this(width, depth, cost, upkeep, Site.QUAY, from);
    }

    BuildingKind(int width, int depth, int cost, int upkeep, Site site, Milestone from) {
        this(width, depth, cost, upkeep, site, 0, 0, 0, null, 0, null, 0, 0, from, 0, null, List.of(), null, false);
    }

    /** Una industria especializada: ocupa y emplea lo mismo que una fabrica. */
    BuildingKind(Branch branch, boolean extracts, int load, int water) {
        this(3, 2, 0, 0, Site.ZONE, load, 0, water, Zone.INDUSTRY, 20, null, 0, 0, Milestone.HAMLET, 0, null, List.of(), branch, extracts);
    }

    /** Un almacen. */
    BuildingKind(int width, int depth, int cost, int upkeep, int load, int water, int holds, @Nullable Good only, Milestone from) {
        this(width, depth, cost, upkeep, Site.STREET, load, 0, water, null, 0, null, 0, 0, from, holds, only, List.of(), null, false);
    }

    /** Una tienda de mercancias. */
    BuildingKind(int width, int depth, int cost, int upkeep, int load, int water, int serves, Milestone from, Good... sells) {
        this(width, depth, cost, upkeep, Site.STREET, load, 0, water, null, 0, null, serves, 0, from, 0, null, List.of(sells), null, false);
    }

    BuildingKind(int width, int depth, int cost, int upkeep, Site site, int load, int flow, int water, @Nullable Zone zone, int room,
                 @Nullable Service service, int serves, int reach, Milestone from, int holds, @Nullable Good only, List<Good> sells, @Nullable Branch branch, boolean extracts) {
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
        this.holds = holds;
        this.only = only;
        this.sells = sells;
        this.branch = branch;
        this.extracts = extracts;
    }

    /** La especialidad a la que se dedica, o {@code null}. */
    @Nullable
    public Branch branch() {
        return branch;
    }

    /** Si saca algo del terreno. */
    public boolean extracts() {
        return extracts;
    }

    /** Si es parte de una estacion de tren. */
    public boolean isRail() {
        return this == RAIL_HALT || this == RAIL_TERMINAL || this == RAIL_CARGO;
    }

    /** Si es parte del transporte, y no un edificio cualquiera de los que se colocan. */
    public boolean isTransport() {
        return isRail() || site == Site.QUAY || isAirport();
    }

    public boolean isAirport() {
        return this == AIRFIELD || this == AIRPORT;
    }

    /** Si es una maravilla, de las que solo hay una de cada por ciudad. */
    public boolean isWonder() {
        return feat() != null;
    }

    /** El logro que la abre, si es una maravilla. */
    @Nullable
    public Feat feat() {
        return Arrays.stream(Feat.values()).filter(feat -> feat.wonder() == this).findFirst().orElse(null);
    }

    /** Si guarda o vende mercancias. */
    public boolean isTrade() {
        return holds > 0 || !sells.isEmpty();
    }

    /** El edificio de una especialidad. */
    public static BuildingKind of(Branch branch, boolean extracts) {
        return Arrays.stream(values()).filter(kind -> kind.branch == branch && kind.extracts == extracts).findFirst().orElseThrow();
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
            case OFFICES -> OFFICE;
        };
    }

    /** Hasta que nivel llega. */
    public int grades() {
        return this == OFFICE ? Grade.HIGHEST : Grade.MOST;
    }

    /** Cuantas formas distintas tiene en cada nivel. */
    public int designs() {
        return switch (this) {
            case HOUSE, APARTMENTS, SHOP, STORE, FACTORY -> 8;
            case VENUE, LEISURE_CENTRE, GALLERY, CULTURE_CENTRE, OFFICE -> 5;
            // De lo que saca algo del terreno hay dos clases de edificio; de lo que solo transforma, una
            default -> branch == null ? 1 : branch.resource == null ? 3 : 2;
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
            case FARM -> 4;
            case LOGGING_CAMP, FISHERY -> 6;
            case GRAIN_MILL -> 8;
            case FOOD_FACTORY -> 12;
            case SAWMILL -> 14;
            case FISH_PLANT -> 16;
            case PAPER_MILL -> 26;
            case MACHINE_WORKS -> 28;
            case QUARRY, CEMENT_WORKS -> 38;
            case MINE, ORE_PLANT -> 42;
            case OIL_FIELD -> 45;
            case CHEMICAL_PLANT -> 54;
            case STEELWORKS, REFINERY -> 60;
            default -> 0;
        };
    }

    /** Lo que sube el valor del suelo que tiene al lado un sitio de todos, o 0. */
    public int beauty() {
        return switch (this) {
            case PLAYGROUND, SPORTS -> 9;
            case BASKETBALL, TENNIS, SKATE_PARK, CLIMBING, SWIMMING_POOL, GYMNASIUM -> 8;
            case STADIUM -> 5; // los dias de partido no se puede dormir
            case DOG_PARK -> 7;
            case STATUE -> 10;
            case SQUARE -> 12;
            case ROSE_GARDEN -> 13;
            case OLD_MILL -> 14;
            case ZEN_GARDEN -> 15;
            case PARK, POND, BOTANIC, OBELISK, CLOCK_TOWER -> 16;
            case LIGHTHOUSE -> 17;
            case ARCH -> 20;
            case CASTLE -> 24;
            case COLOSSUS -> 26;
            case OLYMPIC_STADIUM, TRANSIT_HUB, SOLAR_CROWN -> 10;
            case WATCHTOWER -> 18;
            case GREAT_WHEEL -> 20;
            case LIFE_INSTITUTE, GREAT_LIBRARY, PALACE_OF_JUSTICE, EXPO_PALACE, ANCIENT_TREE -> 26;
            default -> 0;
        };
    }

    /** La pestana en la que esta, si es de algun servicio. */
    @Nullable
    public Service.Group group() {
        return switch (this) {
            case SPORTS, BASKETBALL, TENNIS, SKATE_PARK, CLIMBING, SWIMMING_POOL, GYMNASIUM, STADIUM -> Service.Group.SPORT;
            case STATUE, OBELISK, CLOCK_TOWER, OLD_MILL, LIGHTHOUSE, ARCH, CASTLE, COLOSSUS -> Service.Group.MONUMENTS;
            case LIFE_INSTITUTE, OLYMPIC_STADIUM, GREAT_LIBRARY, WATCHTOWER, PALACE_OF_JUSTICE, TRANSIT_HUB, EXPO_PALACE, ANCIENT_TREE, SOLAR_CROWN, GREAT_WHEEL -> Service.Group.WONDERS;
            default -> service == null ? null : service.group;
        };
    }

    /** Lo que le cabe antes de llenarse, en vecinos atendidos por turno, o 0 si no se llena. */
    public int store() {
        return this == LANDFILL ? 1_300_000 : this == CEMETERY ? 2_000_000 : 0;
    }

    /** Si da electricidad. */
    public boolean isPlant() {
        return this == WIND || this == COAL || this == INCINERATOR || this == SOLAR_CROWN;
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
            case SOLAR_CROWN -> 20_000;
            default -> 0;
        };
    }
}
