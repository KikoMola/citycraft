package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

import javax.annotation.Nullable;

/**
 * Por donde se mueve la gente. No sigue a nadie: reparte los viajes entre las viviendas, los empleos y el resto del mundo
 * por el camino mas corto. No se guarda: sale de lo construido y de los vecinos.
 */
public final class Traffic {
    public static final Traffic NONE = new Traffic(Map.of(), 0, 0);
    /** Viajes al dia, de ida, por cada cien vecinos. */
    private static final int TRIPS = 60;
    /** De ellos, los que van fuera de la ciudad. */
    private static final int ABROAD = 15;
    /** Camiones al dia por cada cien empleos de una fabrica. */
    private static final int FREIGHT = 40;
    /** Entre cuantos sitios de trabajo se reparten todos los viajes, y a cuantos va cada vivienda. */
    private static final int PLACES = 10;
    private static final int CHOICES = 3;

    /** Viajes al dia de cada sentido de cada tramo. */
    private final Map<Integer, Integer> loads;
    private final int trips;
    private final int jam;

    private Traffic(Map<Integer, Integer> loads, int trips, int jam) {
        this.loads = loads;
        this.trips = trips;
        this.jam = jam;
    }

    /** Viajes al dia en toda la ciudad. */
    public int trips() {
        return trips;
    }

    /** Cuanta de la gente que se mueve lo hace en un atasco, de 0 a 100. */
    public int jam() {
        return jam;
    }

    private static int way(Road road, boolean forward) {
        return road.key() << 1 | (forward ? 0 : 1);
    }

    /** Viajes al dia por un tramo. @param forward desde su celda hasta la vecina, o al reves */
    public int load(Road road, boolean forward) {
        return loads.getOrDefault(way(road, forward), 0);
    }

    /** Lo lleno que va un sentido: 1 es todo lo que cabe. */
    public double fullness(Road road, boolean forward) {
        int capacity = road.type().capacity(forward != road.reversed());
        return capacity == 0 ? 0 : (double) load(road, forward) / capacity;
    }

    public double fullness(Road road) {
        return Math.max(fullness(road, true), fullness(road, false));
    }

    /** Si por un tramo se puede circular en un sentido. */
    public static boolean allows(Road road, boolean forward) {
        return !road.type().isOneWay() || forward != road.reversed();
    }

    // --- Giros ---

    /** Si quien llega por un tramo puede seguir por otro que sale del mismo nodo. */
    public static boolean turns(RoadNetwork network, Road from, boolean fromForward, Road to, boolean toForward) {
        int node = fromForward ? from.end() : from.start();
        if (from.key() == to.key()) {
            return network.at(node).size() == 1; // solo se da la vuelta donde se acaba la calle
        }
        if (!network.isHighway(node)) {
            return true;
        }
        // En una autopista no se cruza la mediana: por una rampa se sale y se entra en el sentido de la marcha.
        int dx = (from.endX() - from.x()) * (to.endX() - to.x()) + (from.endZ() - from.z()) * (to.endZ() - to.z());
        return (fromForward == toForward ? dx : -dx) > 0;
    }

    // --- Reparto ---

    public static Traffic of(City city) {
        List<Building> homes = new ArrayList<>();
        List<Building> jobs = new ArrayList<>();
        int housing = 0;
        for (Building building : city.utilities().buildings()) {
            Zone zone = building.kind().zone;
            if (zone != null && !building.abandoned()) {
                (zone.group == Zone.Group.HOMES ? homes : jobs).add(building);
                housing += zone.group == Zone.Group.HOMES ? building.kind().room : 0;
            }
        }
        if (homes.isEmpty() && jobs.isEmpty()) {
            return NONE;
        }
        homes.sort(Comparator.comparingInt(Building::key));
        jobs.sort(Comparator.comparingInt(Building::key));
        Graph graph = new Graph(city.roads());
        long[] load = new long[graph.size];
        // Con unos pocos destinos, siempre los mismos mientras sigan en pie, basta para ver por donde se llena todo.
        List<Building> places = jobs.stream().filter(job -> graph.access(job) != null)
                .sorted(Comparator.comparingLong(job -> Noise.hash(job.key(), 5, 9))).limit(PLACES).toList();
        List<Tree> trees = new ArrayList<>();
        for (Building place : places) {
            trees.add(graph.tree(graph.access(place)));
        }
        Road border = graph.border();
        Tree outside = border == null ? null : graph.tree(border);
        long total = 0;
        for (Building home : homes) {
            Road door = graph.access(home);
            if (door == null) {
                continue;
            }
            // En centesimas de viaje, para no perder los de las casas pequenas.
            long people = (long) city.population() * home.kind().room * TRIPS / housing;
            long abroad = outside == null ? 0 : trees.isEmpty() ? people : people * ABROAD / 100;
            total += abroad == 0 ? 0 : graph.travel(outside, door, abroad, load);
            for (int i = 0; i < CHOICES && !trees.isEmpty(); i++) {
                Tree tree = trees.get((int) Math.floorMod(Noise.hash(home.key(), i, 21), (long) trees.size()));
                total += graph.travel(tree, door, (people - abroad) / CHOICES, load);
            }
        }
        for (Building job : jobs) {
            Road door = graph.access(job);
            if (job.kind().zone == Zone.INDUSTRY && door != null && outside != null) {
                total += graph.travel(outside, door, (long) job.kind().room * FREIGHT, load);
            }
        }
        Map<Integer, Integer> loads = new HashMap<>();
        for (int way = 0; way < graph.size; way++) {
            if (load[way] > 0) {
                loads.put(way(graph.road(way), graph.forward[way]), (int) Math.ceilDiv(load[way], 100L));
            }
        }
        Traffic traffic = new Traffic(loads, (int) (total / 100), 0);
        return new Traffic(loads, traffic.trips, traffic.countJam(graph));
    }

    private int countJam(Graph graph) {
        double all = 0;
        double stuck = 0;
        for (int way = 0; way < graph.size; way++) {
            Road road = graph.road(way);
            double moving = load(road, graph.forward[way]) * road.length();
            all += moving;
            stuck += moving * Math.clamp((fullness(road, graph.forward[way]) - 0.9) / 0.6, 0, 1);
        }
        return all == 0 ? 0 : (int) Math.round(100 * stuck / all);
    }

    /** Lo que se tarda desde cada sentido de cada tramo hasta un sitio, y desde el sitio hasta cada uno, con el siguiente paso. */
    private record Tree(int[] costTo, int[] next, int[] costFrom, int[] previous) {
    }

    /** La red con un arco por cada sentido de cada tramo. Los caminos van de arco en arco, que asi se saben los giros. */
    private static final class Graph {
        private final RoadNetwork network;
        private final Road[] roads;
        private final boolean[] forward;
        private final int size;
        private final Map<Integer, List<Integer>> leaving = new HashMap<>();
        private final Map<Integer, List<Integer>> arriving = new HashMap<>();
        private final Map<Integer, Integer> index = new HashMap<>();

        Graph(RoadNetwork network) {
            this.network = network;
            List<Road> sorted = network.roads().stream().sorted(Comparator.comparingInt(Road::key)).toList();
            roads = new Road[sorted.size() * 2];
            forward = new boolean[roads.length];
            int count = 0;
            for (Road road : sorted) {
                for (boolean ahead : new boolean[] {true, false}) {
                    if (allows(road, ahead)) {
                        roads[count] = road;
                        forward[count] = ahead;
                        index.put(way(road, ahead), count);
                        leaving.computeIfAbsent(ahead ? road.start() : road.end(), node -> new ArrayList<>()).add(count);
                        arriving.computeIfAbsent(ahead ? road.end() : road.start(), node -> new ArrayList<>()).add(count);
                        count++;
                    }
                }
            }
            size = count;
        }

        Road road(int way) {
            return roads[way];
        }

        private int cost(int way) {
            return (int) (roads[way].length() * 100 / roads[way].type().speed());
        }

        /** La calle a la que da un edificio. */
        @Nullable
        Road access(Building building) {
            Road best = null;
            for (int x = -2; x < building.width() + 2; x++) {
                for (int z = -2; z < building.depth() + 2; z++) {
                    for (Road road : network.at(Road.node(building.x() + x, building.z() + z))) {
                        if (road.type().street && !road.isOver() && (best == null || road.key() < best.key()) && BuildingDraft.faces(building, road)) {
                            best = road;
                        }
                    }
                }
            }
            return best;
        }

        /** Por donde se sale del mapa: el tramo mas alejado de los de fuera. */
        @Nullable
        Road border() {
            Road best = null;
            int far = 0;
            for (int way = 0; way < size; way++) {
                Road road = roads[way];
                int away = Math.max(Math.max(-road.x(), road.x() - Grid.SIZE), Math.max(-road.z(), road.z() - Grid.SIZE));
                if (away > far) {
                    far = away;
                    best = road;
                }
            }
            return best;
        }

        Tree tree(Road place) {
            int[][] to = search(place, true);
            int[][] from = search(place, false);
            return new Tree(to[0], to[1], from[0], from[1]);
        }

        /** @param back si se busca hacia atras: como llegar al sitio, y no como salir de el */
        private int[][] search(Road place, boolean back) {
            int[] costs = new int[size];
            int[] steps = new int[size];
            Arrays.fill(costs, Integer.MAX_VALUE);
            Arrays.fill(steps, -1);
            PriorityQueue<Long> queue = new PriorityQueue<>();
            for (boolean ahead : new boolean[] {true, false}) {
                Integer way = index.get(way(place, ahead));
                if (way != null) {
                    costs[way] = 0;
                    queue.add((long) way);
                }
            }
            while (!queue.isEmpty()) {
                long top = queue.poll();
                int way = (int) top;
                if (top >>> 32 != costs[way]) {
                    continue;
                }
                int node = back == forward[way] ? roads[way].start() : roads[way].end();
                for (int other : (back ? arriving : leaving).getOrDefault(node, List.of())) {
                    int before = back ? other : way;
                    int after = back ? way : other;
                    int cost = costs[way] + cost(other);
                    if (cost < costs[other] && turns(network, roads[before], forward[before], roads[after], forward[after])) {
                        costs[other] = cost;
                        steps[other] = way;
                        queue.add((long) cost << 32 | other);
                    }
                }
            }
            return new int[][] {costs, steps};
        }

        /** Lleva unos viajes de una puerta a un sitio y los trae de vuelta. @return los que han podido ir */
        long travel(Tree tree, Road door, long trips, long[] load) {
            boolean went = follow(tree.costTo, tree.next, door, trips, load);
            follow(tree.costFrom, tree.previous, door, trips, load);
            return went ? trips : 0;
        }

        private boolean follow(int[] costs, int[] steps, Road door, long trips, long[] load) {
            int best = -1;
            for (boolean ahead : new boolean[] {true, false}) {
                Integer way = index.get(way(door, ahead));
                if (way != null && costs[way] != Integer.MAX_VALUE && (best < 0 || costs[way] < costs[best])) {
                    best = way;
                }
            }
            for (int way = best; way >= 0; way = steps[way]) {
                load[way] += trips;
            }
            return best >= 0;
        }
    }
}
