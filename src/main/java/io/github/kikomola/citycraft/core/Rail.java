package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

import javax.annotation.Nullable;

/**
 * El tren: sus estaciones y sus lineas. Las vias son carreteras de la clase {@link RoadType#RAIL}, siempre dobles. Inmutable.
 *
 * @param stations por la celda de via en la que se para
 * @param lines    las lineas de dentro de la ciudad, que van y vienen por sus estaciones
 */
public record Rail(Map<Integer, Station> stations, List<Metro.Line> lines) {
    public static final Rail NONE = new Rail(Map.of(), List.of());
    /** Desde cuando se puede construir. */
    public static final Milestone FROM = Milestone.CITY;
    public static final int MOST_STATIONS = 24;
    public static final int MOST_LINES = 8;
    /** Lo que cuesta al dia cada tren y cada estacion. */
    public static final int TRAIN_UPKEEP = 90;
    /** Camiones al dia que descarga cada terminal de mercancias. */
    public static final int CARGO = 240;
    /** Viajeros al dia que lleva cada tren. */
    static final int ROOM = 360;
    /** Lo deprisa que va, comparado con un coche por una calle. */
    static final double SPEED = 3.6;
    /** Las celdas que ocupa un anden a cada lado del centro. */
    static final int REACH = 2;
    /** Lo que sigue la via fuera del mapa, en celdas. */
    private static final int BEYOND = 112;
    /** Lo que penaliza dar la vuelta en una estacion, en celdas. */
    private static final int REVERSE = 24;

    public enum Kind {
        /** Para las lineas de la ciudad. */
        HALT(BuildingKind.RAIL_HALT, true, 15),
        /** A la que llegan tambien los trenes de fuera. */
        TERMINAL(BuildingKind.RAIL_TERMINAL, true, 45),
        /** Donde los trenes de fuera traen y llevan mercancias. No para ningun otro. */
        CARGO(BuildingKind.RAIL_CARGO, false, 90);

        public final BuildingKind building;
        /** Si tiene viajeros, y por eso un anden al otro lado. */
        public final boolean people;
        public final int upkeep;
        public final int cost;

        Kind(BuildingKind building, boolean people, int upkeep) {
            this.building = building;
            this.people = people;
            this.upkeep = upkeep;
            cost = building.cost + (people ? BuildingKind.RAIL_HALT.cost : 0);
        }
    }

    /**
     * Una estacion.
     *
     * @param side a que lado de la via esta el edificio: 1, al sur o al este; -1, al norte o al oeste
     */
    public record Station(Kind kind, int side) {
    }

    /** Por que no se puede poner una estacion, si no es por el sitio que ocupa. */
    public enum Problem {
        /** Falta un trozo de via recto y llano. */
        TRACK, FULL, MONEY
    }

    /**
     * Una estacion a punto de colocarse.
     *
     * @param buildings el edificio y el anden de enfrente
     * @param blocked   lo que lo impide en el solar, o {@code null}
     */
    public record Draft(int node, Station station, List<Building> buildings, long cost, @Nullable Problem problem, @Nullable BuildingDraft.Problem blocked) {
        public boolean isValid() {
            return problem == null && blocked == null;
        }
    }

    public Rail {
        stations = Map.copyOf(stations);
        lines = List.copyOf(lines);
    }

    Rail withStations(Map<Integer, Station> now) {
        return new Rail(now, lines);
    }

    Rail withLines(List<Metro.Line> now) {
        return new Rail(stations, now);
    }

    public long upkeep() {
        return lines.stream().mapToLong(line -> (long) line.trains() * TRAIN_UPKEEP).sum() + stations.values().stream().mapToLong(station -> station.kind.upkeep).sum();
    }

    // --- Estaciones ---

    /** Hacia donde va la via recta que pasa por una celda con sitio para un anden, o -1 si no la hay. Vale con que sea casi llana: al poner la estacion se iguala. */
    public static int straight(RoadNetwork network, int node) {
        return track(network, node, 1);
    }

    /** Lo mismo, si ya esta llana del todo: 0, de oeste a este; 2, de norte a sur. */
    static int track(RoadNetwork network, int node) {
        return track(network, node, 0);
    }

    private static int track(RoadNetwork network, int node, int uneven) {
        if (!Road.isGround(node) || !network.hasNode(node)) {
            return -1;
        }
        for (int direction = 0; direction <= 2; direction += 2) {
            int dx = direction == 0 ? 1 : 0;
            int dz = 1 - dx;
            boolean good = true;
            for (int i = -REACH; i < REACH && good; i++) {
                int from = Road.node(Road.nodeX(node) + dx * i, Road.nodeZ(node) + dz * i);
                int to = Road.node(Road.nodeX(node) + dx * (i + 1), Road.nodeZ(node) + dz * (i + 1));
                Road road = network.road(Road.between(from, to, RoadType.RAIL).key());
                good = road != null && road.type() == RoadType.RAIL && network.owns(road)
                        && Math.abs(network.level(from) - network.level(node)) <= uneven && Math.abs(network.level(to) - network.level(node)) <= uneven && (i == -REACH || network.at(from).size() == 2);
            }
            if (good) {
                return direction;
            }
        }
        return -1;
    }

    /** Deja llana la via de un anden. Hacia fuera, la cuesta se hace un poco mas fuerte. */
    static RoadNetwork level(RoadNetwork network, int node) {
        int direction = straight(network, node);
        List<Integer> cells = new ArrayList<>();
        for (int i = -REACH; i <= REACH; i++) {
            cells.add(Road.node(Road.nodeX(node) + (direction == 0 ? i : 0), Road.nodeZ(node) + (direction == 0 ? 0 : i)));
        }
        return network.level(cells, network.level(node));
    }

    /** Lo que ocupa una estacion: el edificio a un lado y, si es de viajeros, un anden al otro. */
    static List<Building> buildings(int node, int direction, int level, Station station) {
        Building main = building(station.kind.building, node, direction, level, station.side);
        return station.kind.people ? List.of(main, building(BuildingKind.RAIL_HALT, node, direction, level, -station.side)) : List.of(main);
    }

    private static Building building(BuildingKind kind, int node, int direction, int level, int side) {
        int x = Road.nodeX(node);
        int z = Road.nodeZ(node);
        int away = side > 0 ? 1 : -kind.depth;
        return direction == 0 ? new Building(kind, x - REACH, z + away, level, side > 0 ? 2 : 0, false) : new Building(kind, x + away, z - REACH, level, side > 0 ? 1 : 3, false);
    }

    public static Draft draft(Terrain terrain, City city, int node, Station station) {
        long cost = station.kind.cost;
        int direction = straight(city.roads(), node);
        if (direction < 0) {
            return new Draft(node, station, List.of(), cost, Problem.TRACK, null);
        }
        List<Building> buildings = buildings(node, direction, city.roads().level(node), station);
        BuildingDraft.Problem blocked = null;
        for (Building building : buildings) {
            BuildingDraft draft = BuildingDraft.of(terrain, city, building.kind(), building.x(), building.z(), building.facing());
            BuildingDraft.Problem here = draft.problem() == BuildingDraft.Problem.MONEY ? null : draft.problem();
            blocked = blocked != null ? blocked : here == null && Math.abs(draft.building().level() - building.level()) > UNEVEN ? BuildingDraft.Problem.UNEVEN : here;
        }
        return new Draft(node, station, buildings, cost, city.rail().stations.size() >= MOST_STATIONS ? Problem.FULL : cost > city.money() ? Problem.MONEY : null, blocked);
    }

    /** Lo que puede quedar el terreno por encima o por debajo de la via. */
    private static final int UNEVEN = 5;

    /** La estacion a la que pertenece un edificio, o -1. */
    public int stationOf(RoadNetwork network, Building building) {
        return stations.entrySet().stream().filter(entry -> {
            int direction = track(network, entry.getKey());
            return direction >= 0 && buildings(entry.getKey(), direction, 0, entry.getValue()).stream().anyMatch(one -> one.key() == building.key());
        }).mapToInt(Map.Entry::getKey).findFirst().orElse(-1);
    }

    /** El edificio de una estacion, o {@code null} si no esta. */
    @Nullable
    Building buildingOf(City city, int node) {
        int direction = track(city.roads(), node);
        return direction < 0 ? null : city.utilities().building(buildings(node, direction, 0, stations.get(node)).getFirst().key());
    }

    /** Lo que ocupan de pie las estaciones, para quitarlo con ellas. */
    static List<Integer> lots(int node, Station station, Utilities utilities) {
        List<Integer> keys = new ArrayList<>();
        // No hace falta que la via siga ahi: se prueba con las dos direcciones.
        for (int direction = 0; direction <= 2; direction += 2) {
            for (Building building : buildings(node, direction, 0, station)) {
                Building there = utilities.building(building.key());
                if (there != null && there.kind() == building.kind() && there.facing() == building.facing()) {
                    keys.add(building.key());
                }
            }
        }
        return keys;
    }

    // --- Lo de fuera ---

    /** Si desde el borde del terreno de la ciudad se sale del mapa en linea recta sin volver a entrar en ella. */
    private static boolean leadsOut(RoadNetwork network, int node, int way) {
        if (way % 2 != 0 || !network.owns(node)) {
            return false;
        }
        int x = Road.nodeX(node) + DX[way];
        int z = Road.nodeZ(node) + DZ[way];
        for (; Grid.contains(x, z); x += DX[way], z += DZ[way]) {
            if (network.parcels().contains(x, z)) {
                return false;
            }
        }
        return true;
    }

    private static final int[] DX = {1, 1, 0, -1, -1, -1, 0, 1};
    private static final int[] DZ = {0, 1, 1, 1, 0, -1, -1, -1};

    /** Alarga hasta fuera las vias que llegan al borde, y quita lo de fuera de las que ya no llegan. */
    static RoadNetwork extend(Terrain terrain, RoadNetwork network) {
        RoadNetwork now = trim(network);
        for (Road road : now.roads().stream().filter(road -> road.type() == RoadType.RAIL && network.owns(road)).sorted(Comparator.comparingInt(Road::key)).toList()) {
            for (int node : new int[] {road.start(), road.end()}) {
                if (!Road.isGround(node)) {
                    continue;
                }
                int arrival = (Lanes.arm(road, node) + 4) % 8;
                for (int way = 0; way < 8; way += 2) {
                    int turn = Math.floorMod(way - arrival + 3, 8) - 3;
                    if (Math.abs(turn) > 1 || !leadsOut(now, node, way) || now.at(node).stream().anyMatch(outside(now))) {
                        continue;
                    }
                    List<Integer> path = new ArrayList<>();
                    for (int i = 0; i <= BEYOND; i++) {
                        path.add(Road.node(Road.nodeX(node) + DX[way] * i, Road.nodeZ(node) + DZ[way] * i));
                    }
                    // Por fuera pasa la autopista, y no hay quien le haga un puente.
                    if (path.stream().skip(1).anyMatch(now::hasNode)) {
                        continue;
                    }
                    Map<Integer, Integer> levels = RoadDraft.levels(terrain, now, path, RoadType.RAIL.maxRise, Map.of(), Map.of());
                    if (levels != null) {
                        List<Road> outer = new ArrayList<>();
                        for (int i = 0; i + 1 < path.size(); i++) {
                            outer.add(Road.between(path.get(i), path.get(i + 1), RoadType.RAIL));
                        }
                        now = now.with(outer, levels);
                    }
                }
            }
        }
        return now;
    }

    /** Quita las vias de fuera a las que ya no llega ninguna de dentro. */
    static RoadNetwork trim(RoadNetwork network) {
        Set<Integer> loose = new HashSet<>();
        List<Integer> queue = new ArrayList<>();
        for (Road road : network.roads()) {
            if (road.type() == RoadType.RAIL && !network.owns(road)) {
                loose.add(road.key());
            }
        }
        if (loose.isEmpty()) {
            return network;
        }
        queue.addAll(edges(network));
        for (int i = 0; i < queue.size(); i++) {
            int node = queue.get(i);
            for (Road road : network.at(node)) {
                if (loose.remove(road.key())) {
                    queue.add(road.start() == node ? road.end() : road.start());
                }
            }
        }
        return loose.isEmpty() ? network : network.without(loose);
    }

    private static Predicate<Road> outside(RoadNetwork network) {
        return road -> !network.owns(road);
    }

    /** Las celdas por las que una via sale del terreno de la ciudad. */
    private static List<Integer> edges(RoadNetwork network) {
        Set<Integer> nodes = new HashSet<>();
        for (Road road : network.roads()) {
            if (road.type() == RoadType.RAIL && !network.owns(road)) {
                for (int node : new int[] {road.start(), road.end()}) {
                    if (network.owns(node) && network.at(node).stream().anyMatch(network::owns)) {
                        nodes.add(node);
                    }
                }
            }
        }
        return nodes.stream().sorted().toList();
    }

    /** Las celdas por las que una via sale del mapa, y no solo a un trozo sin comprar. */
    public static List<Integer> exits(RoadNetwork network) {
        return edges(network).stream().filter(node -> network.at(node).stream().filter(outside(network)).anyMatch(road -> leadsOut(network, node, Lanes.arm(road, node)))).toList();
    }

    /**
     * Los trenes que vienen de fuera por una salida, paran en una estacion y se vuelven.
     *
     * @param route desde el final de la via, fuera del mapa, hasta la estacion
     */
    public record Regional(int exit, int station, Metro.Route route) {
    }

    /** Uno por cada salida unida a alguna central: llega a la que tiene mas cerca. */
    public List<Regional> regionals(RoadNetwork network) {
        List<Regional> all = new ArrayList<>();
        for (int exit : exits(network)) {
            all.add(nearest(of(Kind.TERMINAL).stream().map(station -> arrival(network, exit, station))));
        }
        all.removeIf(Objects::isNull);
        return all;
    }

    /** Los de mercancias: uno por cada terminal unida con el exterior, por la salida que tiene mas cerca. */
    public List<Regional> freights(RoadNetwork network) {
        List<Regional> all = new ArrayList<>();
        List<Integer> terminals = of(Kind.CARGO);
        List<Integer> exits = terminals.isEmpty() ? List.of() : exits(network);
        for (int station : terminals) {
            all.add(nearest(exits.stream().map(exit -> arrival(network, exit, station))));
        }
        all.removeIf(Objects::isNull);
        return all;
    }

    /** Donde estan las estaciones de una clase. */
    private List<Integer> of(Kind kind) {
        return stations.entrySet().stream().filter(entry -> entry.getValue().kind == kind).map(Map.Entry::getKey).sorted().toList();
    }

    @Nullable
    private static Regional nearest(Stream<Regional> ways) {
        return ways.filter(Objects::nonNull).min(Comparator.comparingDouble(way -> way.route.length(0, way.route.cells().size() - 1))).orElse(null);
    }

    /** Como se llega de fuera a una estacion por una salida, o {@code null} si no se puede. */
    @Nullable
    private static Regional arrival(RoadNetwork network, int exit, int station) {
        Road outer = network.at(exit).stream().filter(outside(network)).findFirst().orElseThrow();
        Step inside = path(network, exit, station, (Lanes.arm(outer, exit) + 4) % 8, false);
        if (inside == null) {
            return null;
        }
        List<Integer> cells = new ArrayList<>(beyond(network, exit, outer));
        cells.addAll(inside.nodes.subList(1, inside.nodes.size()));
        return new Regional(exit, station, new Metro.Route(cells, List.of(0, cells.size() - 1)));
    }

    /** Las celdas desde el final de la via de fuera hasta la salida. */
    private static List<Integer> beyond(RoadNetwork network, int exit, Road outer) {
        List<Integer> cells = new ArrayList<>(List.of(exit));
        Road road = outer;
        while (road != null) {
            int node = cells.getLast();
            int next = road.start() == node ? road.end() : road.start();
            cells.add(next);
            Road last = road;
            road = network.at(next).stream().filter(other -> other.key() != last.key()).findFirst().orElse(null);
        }
        return cells.reversed();
    }

    // --- Recorridos ---

    /** Un camino entre dos estaciones. @param heading hacia donde va el tren al llegar */
    private record Step(List<Integer> nodes, int heading, double cost) {
    }

    /**
     * El camino mas corto por las vias, sin curvas cerradas.
     *
     * @param heading  hacia donde mira el tren al salir, o -1 si da igual
     * @param reversal si puede salir hacia atras
     */
    @Nullable
    private static Step path(RoadNetwork network, int from, int to, int heading, boolean reversal) {
        // Se avanza de tramo en tramo, que asi se sabe por donde se llega.
        record Leg(int key, int node, int heading, double cost) {
        }
        Map<Integer, Double> costs = new HashMap<>();
        Map<Integer, Integer> before = new HashMap<>();
        PriorityQueue<Leg> queue = new PriorityQueue<>(Comparator.comparingDouble(Leg::cost).thenComparingInt(Leg::key));
        for (Road road : network.at(from)) {
            int way = Lanes.arm(road, from);
            int turn = heading < 0 ? 0 : Math.floorMod(way - heading + 3, 8) - 3;
            boolean back = turn == 4;
            if (road.type() != RoadType.RAIL || Math.abs(turn) > 1 && !(back && reversal)) {
                continue;
            }
            int key = road.key() << 1 | (road.start() == from ? 0 : 1);
            double cost = road.length() / Grid.CELL + (back ? REVERSE : 0);
            costs.put(key, cost);
            queue.add(new Leg(key, road.start() == from ? road.end() : road.start(), way, cost));
        }
        while (!queue.isEmpty()) {
            Leg leg = queue.poll();
            if (leg.cost > costs.get(leg.key)) {
                continue;
            }
            if (leg.node == to) {
                List<Integer> nodes = new ArrayList<>(List.of(to));
                for (Integer key = leg.key; key != null; key = before.get(key)) {
                    Road road = network.road(key >> 1);
                    nodes.add((key & 1) == 0 ? road.start() : road.end());
                }
                return new Step(nodes.reversed(), leg.heading, leg.cost);
            }
            for (Road road : network.at(leg.node)) {
                int way = Lanes.arm(road, leg.node);
                int turn = Math.floorMod(way - leg.heading + 3, 8) - 3;
                if (road.type() != RoadType.RAIL || Math.abs(turn) > 1 || !network.owns(road)) {
                    continue;
                }
                int key = road.key() << 1 | (road.start() == leg.node ? 0 : 1);
                double cost = leg.cost + road.length() / Grid.CELL;
                if (cost < costs.getOrDefault(key, Double.MAX_VALUE)) {
                    costs.put(key, cost);
                    before.put(key, leg.key);
                    queue.add(new Leg(key, road.start() == leg.node ? road.end() : road.start(), way, cost));
                }
            }
        }
        return null;
    }

    /** El recorrido por unas estaciones, sin las que ya no estan. Es {@code null} si no estan unidas o quedan menos de dos. */
    @Nullable
    public Metro.Route route(RoadNetwork network, List<Integer> stops) {
        List<Integer> open = stops.stream().filter(stations::containsKey).toList();
        if (open.size() < 2) {
            return null;
        }
        // Por donde se salga de la primera estacion cambia como se llega a las demas: se prueban los dos lados.
        Metro.Route best = null;
        double least = Double.MAX_VALUE;
        for (Road first : network.at(open.getFirst())) {
            int heading = Lanes.arm(first, open.getFirst());
            List<Integer> cells = new ArrayList<>(List.of(open.getFirst()));
            List<Integer> at = new ArrayList<>(List.of(0));
            double cost = 0;
            for (int i = 0; i + 1 < open.size() && heading >= 0; i++) {
                Step step = path(network, open.get(i), open.get(i + 1), heading, i > 0);
                heading = step == null ? -1 : step.heading;
                if (step != null) {
                    cells.addAll(step.nodes.subList(1, step.nodes.size()));
                    at.add(cells.size() - 1);
                    cost += step.cost;
                }
            }
            if (heading >= 0 && cost < least) {
                least = cost;
                best = new Metro.Route(cells, at);
            }
        }
        return best;
    }

    /** Si en una celda hay una estacion en la que puede parar una linea. */
    public boolean takesPeople(int node) {
        Station station = stations.get(node);
        return station != null && station.kind.people;
    }

    boolean isValid(RoadNetwork network, Metro.Line line) {
        return line.isFine() && line.stops().size() >= 2 && line.stops().size() <= Metro.MOST_STOPS && line.stops().stream().allMatch(this::takesPeople)
                && new HashSet<>(line.stops()).size() == line.stops().size() && route(network, line.stops()) != null;
    }
}
