package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

/**
 * Un trazado ya calculado: por donde va, a que altura, lo que cuesta y lo que lo impide. Lo usan igual el cliente, para
 * ensenarlo, y el servidor, para construirlo.
 *
 * @param path    las celdas por las que pasa
 * @param roads   los tramos nuevos o que cambian de clase
 * @param levels  altura de la calzada en cada celda del trazado
 * @param bridges cuantos de los tramos nuevos van en puente
 * @param problem lo que lo impide, o {@code null}
 */
public record RoadDraft(List<Integer> path, List<Road> roads, Map<Integer, Integer> levels, long cost, int bridges,
        @Nullable Problem problem) {
    /** Cuantas veces mas cuesta un tramo en puente. */
    private static final int BRIDGE_FACTOR = 4;
    /** Lo mas baja que pasa una calzada sobre el agua. */
    static final int BRIDGE_Y = Terrain.WATER_Y + 3;
    /** A partir de cuantos bloques sobre el suelo se hace un puente y no un terraplen. */
    static final int BRIDGE_HEIGHT = 5;
    /** Lo mas largo que se traza de una vez. */
    private static final int MAX_LENGTH = 2 * Grid.SIZE;

    public enum Problem {
        OUTSIDE, HIGHWAY, BLOCKED, CROSSING, TOO_CLOSE, STEEP, MONEY;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static RoadDraft of(Terrain terrain, City city, RoadOrder order) {
        RoadNetwork network = city.roads();
        long money = city.money();
        if (!Grid.contains(order.fromX(), order.fromZ()) || !Grid.contains(order.toX(), order.toZ())) {
            return new RoadDraft(List.of(), List.of(), Map.of(), 0, 0, Problem.OUTSIDE);
        }
        List<Integer> path = order.path();
        Problem problem = null;
        if (path.size() > MAX_LENGTH || path.stream().anyMatch(node -> !Grid.contains(Road.nodeX(node), Road.nodeZ(node)))) {
            problem = Problem.OUTSIDE;
        }
        Map<Integer, Integer> levels = levels(terrain, network, path, order.type().maxRise);
        if (levels == null) {
            levels = new HashMap<>();
            for (int node : path) {
                levels.put(node, network.hasNode(node) ? network.level(node) : wanted(terrain, node));
            }
            problem = problem == null ? Problem.STEEP : problem;
        }
        List<Road> roads = new ArrayList<>();
        long cost = 0;
        int bridges = 0;
        for (int i = 0; i + 1 < path.size(); i++) {
            int from = path.get(i);
            int to = path.get(i + 1);
            Road road = Road.between(Road.nodeX(from), Road.nodeZ(from), Road.nodeX(to), Road.nodeZ(to), order.type());
            Road old = network.road(road.key());
            if (old != null && (old.equals(road) || old.type() == road.type() && !road.type().isOneWay())) {
                continue; // ya esta hecho
            }
            if (old != null && old.type().buildable && old.type().half > road.type().half) {
                continue; // pasar por encima de una carretera mas ancha no la estrecha
            }
            if (old != null && !old.type().buildable) {
                problem = Problem.HIGHWAY;
            } else if (road.isDiagonal() && network.road(crossing(road)) != null) {
                problem = problem == null ? Problem.CROSSING : problem;
            }
            boolean bridge = isBridge(terrain, road, levels);
            cost += (long) order.type().cost * (bridge ? BRIDGE_FACTOR : 1);
            bridges += bridge ? 1 : 0;
            roads.add(road);
        }
        if (problem == null) {
            problem = !roads.isEmpty() && meetsHighway(network, path) ? Problem.HIGHWAY
                    : blocked(city.utilities(), roads) ? Problem.BLOCKED : tooClose(network, path, roads, order.type()) ? Problem.TOO_CLOSE : cost > money ? Problem.MONEY : null;
        }
        return new RoadDraft(path, roads, levels, cost, bridges, problem);
    }

    /** Si hay algo que construir y se puede. */
    public boolean isValid() {
        return problem == null && !roads.isEmpty();
    }

    /** El tramo diagonal que cruzaria a otro entre dos celdas, donde no hay forma de unirlos. */
    private static int crossing(Road road) {
        return road.direction() == 1 ? Road.node(road.x() + 1, road.z()) << 2 | 3 : Road.node(road.x() - 1, road.z()) << 2 | 1;
    }

    /** A una autopista solo se entra por donde acaba. */
    private static boolean meetsHighway(RoadNetwork network, List<Integer> path) {
        return path.stream().anyMatch(node -> network.at(node).stream().filter(road -> !road.type().buildable).count() > 1);
    }

    /** Si pasa por encima de un edificio o de un poste. */
    private static boolean blocked(Utilities utilities, List<Road> added) {
        for (Road road : added) {
            int half = road.type().half;
            if (utilities.buildings().stream().anyMatch(building -> BuildingDraft.gap(building, road) < half - 0.5)
                    || utilities.pylons().stream().anyMatch(node -> road.distance(Grid.center(Road.nodeX(node)), Grid.center(Road.nodeZ(node))) < half + 1)) {
                return true;
            }
        }
        return false;
    }

    /** Si se mete en el sitio de otra carretera sin cruzarse con ella. */
    private static boolean tooClose(RoadNetwork network, List<Integer> path, List<Road> added, RoadType type) {
        int reach = 4;
        for (Road road : added) {
            double midX = road.worldX(0.5);
            double midZ = road.worldZ(0.5);
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    for (Road other : network.at(Road.node(road.x() + dx, road.z() + dz))) {
                        if (other.key() == road.key()) {
                            continue;
                        }
                        double room = type.half + other.type().half - 0.5;
                        if (other.direction() == road.direction()) {
                            // En paralelo: basta con que coincidan de lado.
                            double along = road.isDiagonal() ? road.length() : Grid.CELL;
                            double distance = other.distance(midX, midZ);
                            double straight = lateral(road, other);
                            if (straight > 0.1 && straight < room && distance < Math.hypot(room, along / 2)) {
                                return true;
                            }
                        } else if (other.distance(midX, midZ) < room && !joined(network, path, road, other)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    /** Lo que separa los ejes de dos tramos paralelos. */
    private static double lateral(Road one, Road other) {
        double ux = (one.worldX(1) - one.worldX(0)) / one.length();
        double uz = (one.worldZ(1) - one.worldZ(0)) / one.length();
        return Math.abs((other.worldX(0) - one.worldX(0)) * uz - (other.worldZ(0) - one.worldZ(0)) * ux);
    }

    /** Si el trazado pasa por una celda de la red cercana a los dos tramos: entonces es un cruce, no un roce. */
    private static boolean joined(RoadNetwork network, List<Integer> path, Road road, Road other) {
        return path.stream().anyMatch(node -> network.hasNode(node) && near(node, road) && near(node, other));
    }

    private static boolean near(int node, Road road) {
        return Math.max(Math.abs(Road.nodeX(node) - road.x()), Math.abs(Road.nodeZ(node) - road.z())) <= 4;
    }

    // --- Alturas ---

    private static int wanted(Terrain terrain, int node) {
        int x = (int) Grid.center(Road.nodeX(node));
        int z = (int) Grid.center(Road.nodeZ(node));
        int ground = terrain.groundY(x, z);
        return terrain.isWater(x, z) ? BRIDGE_Y : Math.max(ground, Terrain.WATER_Y + 1);
    }

    static boolean isBridge(Terrain terrain, Road road, Map<Integer, Integer> levels) {
        int x = (int) road.worldX(0.5);
        int z = (int) road.worldZ(0.5);
        return terrain.isWater(x, z) || (levels.get(road.start()) + levels.get(road.end())) / 2 - terrain.groundY(x, z) >= BRIDGE_HEIGHT;
    }

    /**
     * La altura de cada celda del trazado, tan pegada al terreno como dejan las cuestas: a medio camino entre lo minimo
     * que lo tapa y lo maximo que queda debajo. Lo ya construido no se mueve. Es {@code null} si no hay manera.
     */
    @Nullable
    static Map<Integer, Integer> levels(Terrain terrain, RoadNetwork network, List<Integer> path, int rise) {
        int count = path.size();
        int[] over = new int[count];
        int[] under = new int[count];
        int[] floor = new int[count];
        int[] low = new int[count];
        int[] high = new int[count];
        for (int i = 0; i < count; i++) {
            int node = path.get(i);
            over[i] = under[i] = wanted(terrain, node);
            boolean water = terrain.isWater((int) Grid.center(Road.nodeX(node)), (int) Grid.center(Road.nodeZ(node)));
            floor[i] = water ? BRIDGE_Y : Terrain.WATER_Y + 1;
            boolean fixed = network.hasNode(node);
            low[i] = fixed ? network.level(node) : 0;
            high[i] = fixed ? network.level(node) : 255;
        }
        spread(over, -rise, true);
        spread(under, rise, false);
        spread(floor, -rise, true);
        spread(low, -rise, true);
        spread(high, rise, false);
        Map<Integer, Integer> levels = new HashMap<>();
        for (int i = 0; i < count; i++) {
            int level = Math.max(Math.floorDiv(over[i] + under[i], 2), floor[i]);
            if (low[i] > high[i]) {
                return null;
            }
            level = Math.clamp(level, low[i], high[i]);
            if (level < floor[i] && !network.hasNode(path.get(i))) {
                return null; // no le da tiempo a subir hasta el puente
            }
            levels.put(path.get(i), level);
        }
        return levels;
    }

    /** Lleva cada valor hacia los dos lados, perdiendo o ganando lo que deja una cuesta en cada paso. */
    private static void spread(int[] values, int step, boolean highest) {
        for (int i = 1; i < values.length; i++) {
            values[i] = highest ? Math.max(values[i], values[i - 1] + step) : Math.min(values[i], values[i - 1] + step);
        }
        for (int i = values.length - 2; i >= 0; i--) {
            values[i] = highest ? Math.max(values[i], values[i + 1] + step) : Math.min(values[i], values[i + 1] + step);
        }
    }
}
