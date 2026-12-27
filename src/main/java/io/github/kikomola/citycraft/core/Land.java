package io.github.kikomola.citycraft.core;

import java.util.Arrays;

/**
 * Como de buen sitio es cada celda: cuanta contaminacion llega y cuanto vale el suelo, las dos cosas de 0 a 100. No se
 * guarda: sale de lo construido.
 */
public final class Land {
    /** Lo que vale el campo sin nada alrededor. */
    private static final double BARE = 30;
    /** Lo que queda de la contaminacion con el arbol milenario. */
    private static final double BREATH = 0.5;
    /** Lo mas que suma tener vecinos, tiendas y fabricas cerca. */
    private static final double MOST_BUILT = 22;
    /** Lo que se nota cada punto de contaminacion. */
    private static final double DIRT = 0.55;
    /** El tanto por ciento de los impuestos que se paga donde el suelo no vale nada, y lo que suma donde vale todo. */
    private static final int LEAST_TAX = 70;
    private static final int MORE_TAX = 80;
    private static final int HIGHWAY_NOISE = 7;
    private static final int RAIL_NOISE = 3;
    private static final int CARGO_NOISE = 12;
    private static final int JET_NOISE = 12;
    private static final int PROPELLER_NOISE = 7;
    /** Hasta donde se oye un local de ocio y lo que baja el suelo, y lo que lo sube tener cultura cerca. Varios juntos no se suman. */
    private static final int PARTY_REACH = 4;
    private static final int PARTY_NOISE = 9;
    private static final int CULTURE_REACH = 7;
    private static final int CULTURE = 9;

    /** Lo que sube el suelo junto a una calle peatonal o un carril bici, y hasta donde. */
    private static final int WALK_REACH = 4;
    private static final int WALK = 11;
    private static final int BIKE = 4;

    private final double[] pollution = new double[Grid.SIZE * Grid.SIZE];
    private final double[] value = new double[Grid.SIZE * Grid.SIZE];
    private final City city;
    private final Coverage coverage;

    private Land(City city, Coverage coverage) {
        this.city = city;
        this.coverage = coverage;
    }

    public static Land of(City city) {
        return of(city, Coverage.NONE);
    }

    /** @param coverage la de esta ciudad */
    public static Land of(City city, Coverage coverage) {
        Land land = new Land(city, coverage);
        double[] built = new double[land.value.length];
        double[] nice = new double[land.value.length];
        double[] party = new double[land.value.length];
        double[] culture = new double[land.value.length];
        for (Building building : city.utilities().buildings()) {
            BuildingKind kind = building.kind();
            double x = building.centerX() / Grid.CELL;
            double z = building.centerZ() / Grid.CELL;
            if (building.pollution() > 0 && !building.abandoned()) {
                double dirt = building.pollution() * city.districts().in(building).dirt(kind) / 100.0;
                stamp(land.pollution, x, z, 4 + dirt / 8.0, dirt);
            }
            if (building.abandoned()) {
                stamp(nice, x, z, 4, -8);
            } else if (kind.zone != null) {
                stamp(built, x, z, 6, 1.2 + building.room() / 16.0);
                if (kind.zone.group == Zone.Group.LEISURE) {
                    raise(party, x, z, PARTY_REACH, PARTY_NOISE);
                } else if (kind.zone.group == Zone.Group.CULTURE) {
                    raise(culture, x, z, CULTURE_REACH, CULTURE);
                }
                for (Service service : Service.values()) {
                    if (coverage.lacks(service, building)) {
                        stamp(nice, x, z, 2.5, -service.lack);
                    }
                }
            } else if (kind == BuildingKind.FOUNTAIN) {
                stamp(nice, x, z, 9, 16);
            } else if (kind.service == Service.LEISURE || kind.isWonder()) {
                stamp(nice, x, z, (kind.group() == Service.Group.MONUMENTS || kind.isWonder() ? 6 : 4) + kind.width * 1.5, kind.beauty());
            } else if (kind == BuildingKind.PRISON) {
                stamp(nice, x, z, 9, -14); // nadie la quiere cerca
            }
        }
        double[] noise = new double[land.value.length];
        for (Road road : city.roads().roads()) {
            if (road.type().isHighway() && !road.isBuried() && road.type().extra != RoadType.Extra.WALLS && Grid.contains(road.x(), road.z())) {
                stamp(noise, road.x() + 0.5, road.z() + 0.5, 4, HIGHWAY_NOISE);
            } else if (road.type() == RoadType.RAIL && !road.isBuried() && Grid.contains(road.x(), road.z())) {
                raise(noise, road.x() + 0.5, road.z() + 0.5, 3, RAIL_NOISE);
            }
        }
        double[] walks = new double[land.value.length];
        for (Road road : city.roads().roads()) {
            if (road.type() == RoadType.PEDESTRIAN) {
                raise(walks, road.x() + 0.5, road.z() + 0.5, WALK_REACH, WALK);
            } else if (road.type().extra == RoadType.Extra.BIKE) {
                raise(walks, road.x() + 0.5, road.z() + 0.5, WALK_REACH, BIKE);
            }
        }
        double[] stops = new double[land.value.length];
        for (BusLine line : city.lines()) {
            for (int stop : line.stops()) {
                raise(stops, Road.nodeX(stop) + 0.5, Road.nodeZ(stop) + 0.5, 8, 9);
            }
        }
        double[] comfort = new double[land.value.length];
        for (Service service : Service.values()) {
            double[] here = reach(coverage, service);
            Arrays.setAll(comfort, i -> comfort[i] + service.comfort * here[i]);
        }
        city.stations().keySet().forEach(node -> raise(stops, Road.nodeX(node) + 0.5, Road.nodeZ(node) + 0.5, 10, 13));
        city.metro().stations().forEach(node -> raise(stops, Road.nodeX(node) + 0.5, Road.nodeZ(node) + 0.5, 11, 15));
        city.rail().stations().forEach((node, station) -> {
            if (station.kind().people) {
                raise(stops, Road.nodeX(node) + 0.5, Road.nodeZ(node) + 0.5, 11, station.kind() == Rail.Kind.TERMINAL ? 14 : 11);
            } else {
                raise(noise, Road.nodeX(node) + 0.5, Road.nodeZ(node) + 0.5, 8, CARGO_NOISE);
            }
        });
        for (Building building : city.utilities().buildings()) {
            if (building.kind() == BuildingKind.FERRY_PIER) {
                raise(stops, building.centerX() / Grid.CELL, building.centerZ() / Grid.CELL, 10, 12);
            } else if (building.kind().isAirport()) {
                // Lo que mas se oye son los despegues, mas alla de las dos puntas de la pista.
                boolean big = building.kind() == BuildingKind.AIRPORT;
                boolean alongX = building.facing() % 2 == 0;
                double half = (alongX ? building.width() : building.depth()) / 2.0;
                for (int i = -2; i <= 2; i++) {
                    double away = i * half * 0.7;
                    raise(noise, building.centerX() / Grid.CELL + (alongX ? away : 0), building.centerZ() / Grid.CELL + (alongX ? 0 : away), big ? 14 : 9, big ? JET_NOISE : PROPELLER_NOISE);
                }
            } else if (building.kind() == BuildingKind.CARGO_PORT) {
                raise(noise, building.centerX() / Grid.CELL, building.centerZ() / Grid.CELL, 9, CARGO_NOISE);
            }
        }
        boolean tree = coverage.has(BuildingKind.ANCIENT_TREE);
        for (int i = 0; i < land.value.length; i++) {
            land.pollution[i] = Math.min(100, (land.pollution[i] + Math.min(20, noise[i])) * (tree ? BREATH : 1));
            land.value[i] = Math.clamp(BARE + MOST_BUILT * (1 - Math.exp(-built[i] / 9)) + Math.clamp(nice[i], -30, 26) + stops[i] + comfort[i] + culture[i] + walks[i] - party[i] + city.districts().in(Road.node(Grid.cellX(i), Grid.cellZ(i))).value()
                    - DIRT * land.pollution[i] - city.jam() / 5.0, 0, 100);
        }
        return land;
    }

    /** Lo cerca que le queda un servicio a cada celda, de 0 a 1. */
    public static double[] reach(Coverage coverage, Service service) {
        double[] here = new double[Grid.SIZE * Grid.SIZE];
        coverage.near(service).forEach((node, near) -> {
            if (Road.isGround(node)) {
                raise(here, Road.nodeX(node) + 0.5, Road.nodeZ(node) + 0.5, 4, Math.min(1, 0.4 + near));
            }
        });
        return here;
    }

    /** Las distancias, contadas de media en media celda. */
    private static final double[][] AWAY = new double[64][64];

    static {
        for (int x = 0; x < AWAY.length; x++) {
            for (int z = 0; z < AWAY.length; z++) {
                AWAY[x][z] = Math.hypot(x / 2.0, z / 2.0);
            }
        }
    }

    private interface Mix {
        double of(double old, double fresh);
    }

    /** Suma algo alrededor de un punto, cada vez menos hasta donde deja de notarse. Todo en celdas. */
    private static void stamp(double[] map, double x, double z, double reach, double amount) {
        spread(map, x, z, reach, amount, Double::sum);
    }

    /** Lo mismo, pero varias cosas iguales juntas no se suman. */
    private static void raise(double[] map, double x, double z, double reach, double amount) {
        spread(map, x, z, reach, amount, Math::max);
    }

    private static void spread(double[] map, double x, double z, double reach, double amount, Mix mix) {
        // Casi todo esta en el centro o en la esquina de una celda, y entonces las distancias son siempre las mismas.
        boolean even = 2 * x == Math.rint(2 * x) && 2 * z == Math.rint(2 * z) && reach < AWAY.length / 2 - 1;
        for (int cx = Math.max(Grid.MIN, (int) Math.floor(x - reach)); cx <= Math.min(Grid.MAX - 1, (int) Math.floor(x + reach)); cx++) {
            for (int cz = Math.max(Grid.MIN, (int) Math.floor(z - reach)); cz <= Math.min(Grid.MAX - 1, (int) Math.floor(z + reach)); cz++) {
                double away = even ? AWAY[(int) Math.abs(2 * (cx + 0.5 - x))][(int) Math.abs(2 * (cz + 0.5 - z))] : Math.hypot(cx + 0.5 - x, cz + 0.5 - z);
                double near = 1 - away / reach;
                if (near > 0) {
                    int cell = Grid.index(cx, cz);
                    map[cell] = mix.of(map[cell], amount * Math.min(1, near * 1.5));
                }
            }
        }
    }

    /** Si sirve todavia para una ciudad, porque no ha cambiado nada de lo que cuenta. */
    public boolean fits(City now, Coverage cover) {
        return cover == coverage && now.roads() == city.roads() && now.utilities() == city.utilities() && now.lines() == city.lines() && now.stations().equals(city.stations()) && now.metro().stations().equals(city.metro().stations()) && now.jam() == city.jam()
                && now.districts() == city.districts();
    }

    Coverage coverage() {
        return coverage;
    }

    public double pollution(int cellX, int cellZ) {
        return pollution[Grid.index(cellX, cellZ)];
    }

    public double value(int cellX, int cellZ) {
        return value[Grid.index(cellX, cellZ)];
    }

    /** La media de lo que ocupa un edificio. */
    public double value(Building building) {
        return average(value, building);
    }

    public double pollution(Building building) {
        return average(pollution, building);
    }

    private static double average(double[] map, Building building) {
        double sum = 0;
        for (int x = 0; x < building.width(); x++) {
            for (int z = 0; z < building.depth(); z++) {
                sum += map[Grid.index(building.x() + x, building.z() + z)];
            }
        }
        return sum / (building.width() * building.depth());
    }

    /** Lo que se paga de impuestos en un edificio, en tanto por ciento de lo normal. */
    int taxed(Building building) {
        Zone zone = building.kind().zone;
        // La industria no mira el suelo: ella misma lo ensucia, y ya lo paga el barrio.
        return (zone == Zone.INDUSTRY ? 100 : LEAST_TAX + (int) Math.round(MORE_TAX * value(building) / 100)) * city.districts().in(building).tax(zone) * zone.group.pays / 10_000;
    }

    /** El valor medio de donde vive y trabaja la gente. */
    public int averageValue() {
        return (int) Math.round(city.utilities().buildings().stream().filter(building -> building.kind().zone != null && !building.abandoned())
                .mapToDouble(this::value).average().orElse(BARE));
    }

    /** La contaminacion media de donde vive la gente. */
    public int averagePollution() {
        return (int) Math.round(city.utilities().buildings().stream()
                .filter(building -> building.kind().zone != null && building.kind().zone.group == Zone.Group.HOMES && !building.abandoned())
                .mapToDouble(this::pollution).average().orElse(0));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Land land && Arrays.equals(value, land.value) && Arrays.equals(pollution, land.pollution);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(value);
    }
}
