package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.IntStream;

import javax.annotation.Nullable;

/**
 * Los barcos: las lineas de ferry y por donde llegan los de mercancias a cada puerto. Los muelles y los puertos son edificios.
 * El agua no cambia nunca, asi que los caminos se buscan una vez y se guardan. Inmutable.
 *
 * @param ports por donde se llega de fuera, por el edificio de cada puerto y de cada muelle de ferry que tenga salida
 */
public record Boats(List<Line> lines, Map<Integer, Passage> ports) {
    public static final Boats NONE = new Boats(List.of(), Map.of());
    /** Desde cuando se puede construir. */
    public static final Milestone FROM = Milestone.CITY;
    public static final int MOST_LINES = 8;
    /** Lo que cuesta al dia cada ferry. */
    public static final int FERRY_UPKEEP = 65;
    /** Camiones al dia que descarga un puerto al que solo llegan barcazas, y uno al que llegan barcos grandes. */
    public static final int BARGE = 240;
    public static final int SHIP = 480;
    /** A cuantos muelles llegan ferris de fuera. */
    private static final int MOST_CALLS = 2;
    /** Viajeros al dia que lleva cada ferry. */
    static final int ROOM = 240;
    /** Lo deprisa que va, comparado con un coche por una calle. */
    static final double SPEED = 2;
    /** Lo mas alto que puede quedar la orilla sobre un muelle. */
    private static final int BLUFF = 8;

    /**
     * Una linea de ferry.
     *
     * @param plan  sus paradas son los edificios de los muelles
     * @param route las celdas de agua por las que va, y en cuales para
     */
    public record Line(Metro.Line plan, Metro.Route route) {
    }

    /**
     * Como llega a un puerto un barco de fuera.
     *
     * @param in  desde el borde del mapa hasta el puerto
     * @param out por donde sigue hasta otro borde, o el mismo camino al reves si no puede seguir
     * @param big si hay sitio para uno grande
     */
    public record Passage(List<Integer> in, List<Integer> out, boolean big) {
        public Passage {
            in = List.copyOf(in);
            out = List.copyOf(out);
        }
    }

    public Boats {
        lines = List.copyOf(lines);
        ports = Map.copyOf(ports);
    }

    Boats withLines(List<Line> now) {
        return new Boats(now, ports);
    }

    /** Con el camino hasta un puerto o un muelle, y sin los de lo que ya no esta. */
    Boats withPort(Utilities utilities, int port, Passage passage) {
        Map<Integer, Passage> now = new HashMap<>(ports);
        now.keySet().removeIf(key -> utilities.building(key) == null || utilities.building(key).kind().site != BuildingKind.Site.QUAY);
        now.put(port, passage);
        return new Boats(lines, now);
    }

    public long upkeep() {
        return lines.stream().mapToLong(line -> (long) line.plan.trains() * FERRY_UPKEEP).sum();
    }

    private static boolean isA(BuildingKind kind, @Nullable Building building) {
        return building != null && building.kind() == kind;
    }

    // --- La orilla ---

    /** Hacia donde le queda el agua a un edificio de la orilla: detras, con la fachada a la calle. Como en {@link Lanes#arm}. */
    public static int seaward(Building building) {
        return switch (building.facing()) {
            case 0 -> 2;
            case 1 -> 4;
            case 2 -> 6;
            default -> 0;
        };
    }

    /** La celda de agua en la que atraca un barco pequeno: la que hay detras del edificio. */
    public static int berth(Building building) {
        int x = building.x() + building.width() / 2;
        int z = building.z() + building.depth() / 2;
        return switch (building.facing()) {
            case 0 -> Road.node(x, building.z() + building.depth());
            case 1 -> Road.node(building.x() - 1, z);
            case 2 -> Road.node(x, building.z() - 1);
            default -> Road.node(building.x() + building.width(), z);
        };
    }

    /** Lo mismo, mirando el agua que hay: a un muelle de ferry se le puede poner una pasarela hasta la celda siguiente. Es -1 si no se llega. */
    public static int berth(Terrain terrain, Building building) {
        int near = berth(building);
        int far = beyond(building, near);
        return isOpen(terrain, near) ? near : building.kind() == BuildingKind.FERRY_PIER && isOpen(terrain, far) ? far : -1;
    }

    private static int beyond(Building building, int cell) {
        int way = seaward(building);
        return Road.node(Road.nodeX(cell) + Waterway.DX[way], Road.nodeZ(cell) + Waterway.DZ[way]);
    }

    private static boolean isOpen(Terrain terrain, int cell) {
        return Grid.contains(Road.nodeX(cell), Road.nodeZ(cell)) && terrain.waterway().isOpen(Road.nodeX(cell), Road.nodeZ(cell));
    }

    /** Si un muelle es el de una parada: el de esa celda, o el que llega a ella con una pasarela. */
    private static boolean serves(Building pier, int cell) {
        int near = berth(pier);
        return cell == near || cell == beyond(pier, near);
    }

    /** Por donde se sube desde la calle. */
    public static int door(Building building) {
        int x = building.x() + building.width() / 2;
        int z = building.z() + building.depth() / 2;
        return switch (building.facing()) {
            case 0 -> Road.node(x, building.z());
            case 1 -> Road.node(building.x() + building.width() - 1, z);
            case 2 -> Road.node(x, building.z() + building.depth() - 1);
            default -> Road.node(building.x(), z);
        };
    }

    /** Si un solar vale para atracar: la entrada en seco, el agua detras y sin tapar por donde se navega. Lo que quede mojado se rellena. */
    @Nullable
    static BuildingDraft.Problem shore(Terrain terrain, Building building) {
        if (berth(terrain, building) < 0) {
            return BuildingDraft.Problem.NO_SHORE;
        }
        int door = door(building);
        if (!terrain.isDry(Road.nodeX(door), Road.nodeZ(door))) {
            return BuildingDraft.Problem.WATER;
        }
        for (int x = building.x(); x < building.x() + building.width(); x++) {
            for (int z = building.z(); z < building.z() + building.depth(); z++) {
                if (terrain.waterway().isOpen(x, z)) {
                    return BuildingDraft.Problem.WATER;
                }
                if (terrain.groundY((int) Grid.center(x), (int) Grid.center(z)) > building.level() + BLUFF) {
                    return BuildingDraft.Problem.UNEVEN;
                }
            }
        }
        return null;
    }

    // --- Mercancias ---

    /** Como llegaria un barco de fuera a un puerto, o {@code null} si su agua no sale del mapa. */
    @Nullable
    static Passage passage(Terrain terrain, RoadNetwork network, Building port) {
        int way = seaward(port);
        int berth = berth(terrain, port);
        if (port.kind() == BuildingKind.FERRY_PIER) {
            return berth < 0 ? null : passage(terrain, network, berth, way, false);
        }
        // Los grandes atracan una celda mas afuera.
        int deep = beyond(port, berth);
        Passage big = Grid.contains(Road.nodeX(deep), Road.nodeZ(deep)) && terrain.waterway().isWide(Road.nodeX(deep), Road.nodeZ(deep)) ? passage(terrain, network, deep, way, true) : null;
        return big != null ? big : passage(terrain, network, berth, way, false);
    }

    @Nullable
    private static Passage passage(Terrain terrain, RoadNetwork network, int berth, int way, boolean big) {
        Waterway water = terrain.waterway();
        // Se sale por los dos lados del muelle: lo mejor es entrar por uno y seguir por el otro.
        List<List<Integer>> ways = new ArrayList<>();
        for (int turn = 2; turn <= 6; turn += 4) {
            List<Integer> path = water.path(berth, (way + turn) % 8, big, cell -> big && isCrossed(network, cell), cell -> water.outwards(Road.nodeX(cell), Road.nodeZ(cell)) >= 0);
            if (path != null) {
                ways.add(path);
            }
        }
        return ways.isEmpty() ? null : new Passage(ways.getFirst().reversed(), ways.getLast(), big);
    }

    /** Los muelles a los que llega un ferry de fuera. */
    public List<Integer> calls(Utilities utilities) {
        return ports.keySet().stream().filter(key -> isA(BuildingKind.FERRY_PIER, utilities.building(key))).sorted().limit(MOST_CALLS).toList();
    }

    /** Si sobre una celda, o justo al lado, pasa un puente. */
    private static boolean isCrossed(RoadNetwork network, int cell) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (network.around(Road.node(Road.nodeX(cell) + dx, Road.nodeZ(cell) + dz)).stream().anyMatch(road -> !road.isBuried())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Si a un puerto llegan barcos grandes: hay sitio y no hay ningun puente por el camino. */
    public boolean takesShips(RoadNetwork network, int port) {
        Passage passage = ports.get(port);
        return passage != null && passage.big && passage.in.stream().noneMatch(cell -> isCrossed(network, cell)) && passage.out.stream().noneMatch(cell -> isCrossed(network, cell));
    }

    // --- Ferris ---

    /** El recorrido por unos muelles, o {@code null} si no estan unidos por el agua. */
    @Nullable
    public static Metro.Route plot(Terrain terrain, Utilities utilities, List<Integer> piers) {
        List<Integer> cells = new ArrayList<>();
        List<Integer> stops = new ArrayList<>();
        for (int pier : piers) {
            Building building = utilities.building(pier);
            if (!isA(BuildingKind.FERRY_PIER, building)) {
                return null;
            }
            int berth = berth(terrain, building);
            if (cells.isEmpty()) {
                cells.add(berth);
            } else {
                List<Integer> path = terrain.waterway().path(cells.getLast(), -1, false, cell -> false, cell -> cell == berth);
                if (path == null || path.size() < 2) {
                    return null;
                }
                cells.addAll(path.subList(1, path.size()));
            }
            stops.add(cells.size() - 1);
        }
        return stops.size() < 2 ? null : new Metro.Route(cells, stops);
    }

    /** Las paradas de una linea que siguen en pie, por su sitio en la lista. */
    private static List<Integer> open(Utilities utilities, Line line) {
        return IntStream.range(0, line.plan.stops().size()).filter(i -> {
            Building pier = utilities.building(line.plan.stops().get(i));
            return isA(BuildingKind.FERRY_PIER, pier) && serves(pier, line.route.cells().get(line.route.stops().get(i)));
        }).boxed().toList();
    }

    /** El recorrido de una linea sin los muelles que ya no estan, o {@code null} si quedan menos de dos. */
    @Nullable
    public static Metro.Route route(Utilities utilities, Line line) {
        List<Integer> stops = open(utilities, line).stream().map(line.route.stops()::get).toList();
        return stops.size() < 2 ? null : new Metro.Route(line.route.cells().subList(stops.getFirst(), stops.getLast() + 1), stops.stream().map(stop -> stop - stops.getFirst()).toList());
    }

    /** Por donde se sube en cada una de esas paradas. */
    static List<Integer> doors(Utilities utilities, Line line) {
        return open(utilities, line).stream().map(line.plan.stops()::get).map(utilities::building).filter(Objects::nonNull).map(Boats::door).toList();
    }

    static boolean isValid(Metro.Line plan) {
        return plan.isFine() && plan.stops().size() >= 2 && plan.stops().size() <= Metro.MOST_STOPS && new HashSet<>(plan.stops()).size() == plan.stops().size();
    }
}
