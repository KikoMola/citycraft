package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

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
    static final int BRIDGE_FACTOR = 4;
    private static final int TUNNEL_FACTOR = 6;
    /** Lo mas baja que pasa una calzada sobre el agua. */
    static final int BRIDGE_Y = Terrain.WATER_Y + 3;
    /** A partir de cuantos bloques sobre el suelo se hace un puente y no un terraplen. */
    static final int BRIDGE_HEIGHT = 5;
    /** Lo que sube como poco un paso elevado sobre la calzada de abajo. */
    static final int CLEARANCE = 6;
    /** Lo mas largo que se traza de una vez. */
    private static final int MAX_LENGTH = 2 * Grid.SIZE;

    public enum Problem {
        OUTSIDE, RAMP, BLOCKED, CROSSING, TOO_CLOSE, STEEP, MONEY, WATER,
        /** Una carretera que no se puede cambiar por esa otra. */
        KIND,
        /** Un tunel que no tiene sitio para bajar. */
        SHORT,
        /** Una via y una carretera a la misma altura. */
        LEVEL;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static RoadDraft of(Terrain terrain, City city, RoadOrder order) {
        if (!Grid.contains(order.fromX(), order.fromZ()) || !Grid.contains(order.toX(), order.toZ())) {
            return new RoadDraft(List.of(), List.of(), Map.of(), 0, 0, Problem.OUTSIDE);
        }
        if (order.under() && order.type() != RoadType.RAMP) {
            return tunnel(terrain, city, order);
        }
        return along(terrain, city, order.type(), order.path(), order.over(), true);
    }

    /**
     * Un trazado por unas celdas cualesquiera.
     *
     * @param turns si una rampa se puede hacer al reves, segun el lado de la autopista
     */
    static RoadDraft along(Terrain terrain, City city, RoadType type, List<Integer> path, boolean over, boolean turns) {
        RoadNetwork network = city.roads();
        long money = city.money();
        Problem problem = null;
        Map<Integer, Integer> pins = new HashMap<>();
        Map<Integer, Integer> floors = new HashMap<>();
        if (path.size() <= MAX_LENGTH) {
            if (type == RoadType.RAMP) {
                List<Integer> way = rampWay(network, path);
                way = way != null && !turns && !way.equals(path) ? null : way;
                problem = way == null ? Problem.RAMP : null;
                path = way == null ? path : way;
                pinRamp(network, path, pins);
            }
            if (over) {
                List<Integer> lifted = lift(network, path, type, floors);
                problem = lifted == null ? Problem.BLOCKED : problem;
                path = lifted == null ? path : lifted;
            }
        }
        if (path.size() > MAX_LENGTH || path.stream().anyMatch(node -> !Grid.contains(Road.nodeX(node), Road.nodeZ(node)))) {
            problem = Problem.OUTSIDE;
        }
        Map<Integer, Integer> levels = levels(terrain, network, path, type.maxRise, pins, floors);
        problem = problem == null && mixes(network, path, type) ? Problem.LEVEL : problem;
        if (levels == null) {
            levels = new HashMap<>();
            for (int node : path) {
                levels.put(node, network.hasNode(node) ? network.level(node) : wanted(terrain, node));
            }
            problem = problem == null ? Problem.STEEP : problem;
        }
        // A una rotonda solo se llega por sus entradas, y no se pasa por dentro.
        for (Roundabout ring : network.roundabouts()) {
            for (int i = 0; i < path.size() && problem == null; i++) {
                int node = path.get(i);
                boolean end = i == 0 || i == path.size() - 1;
                if (ring.surrounds(Road.cell(node)) || ring.nodes().contains(Road.cell(node)) && !(end && ring.ports().contains(node))) {
                    problem = Problem.TOO_CLOSE;
                }
            }
        }
        List<Road> roads = new ArrayList<>();
        long cost = 0;
        int bridges = 0;
        for (int i = 0; i + 1 < path.size(); i++) {
            int from = path.get(i);
            int to = path.get(i + 1);
            Road road = Road.between(from, to, type);
            Road old = network.road(road.key());
            if (old != null && (old.equals(road) || old.type() == road.type() && !road.type().hasSides())) {
                continue; // ya esta hecho
            }
            if (old != null && old.type() != road.type() && (old.type().isHighway() && !old.type().continues(road.type()) || old.type().half > road.type().half)) {
                continue; // pasar por encima de una carretera mas ancha no la estrecha, y una autopista no se cambia
            }
            if (road.isDiagonal() && !road.isOver() && network.road(crossing(road)) != null) {
                problem = problem == null ? Problem.CROSSING : problem;
            }
            boolean bridge = isBridge(terrain, road, levels);
            cost += (long) type.cost * factor(terrain, road, levels);
            bridges += bridge ? 1 : 0;
            roads.add(road);
        }
        if (problem == null) {
            problem = blocked(city.utilities(), roads) ? Problem.BLOCKED : tooClose(network, path, roads, levels) ? Problem.TOO_CLOSE : cost > money ? Problem.MONEY : null;
        }
        return new RoadDraft(path, roads, levels, cost, bridges, problem);
    }

    /** Cuantas veces mas cuesta un tramo de lo que cuesta a ras del suelo. */
    static int factor(Terrain terrain, Road road, Map<Integer, Integer> levels) {
        return road.isBuried() ? TUNNEL_FACTOR : !road.isUnder() && isBridge(terrain, road, levels) ? BRIDGE_FACTOR : 1;
    }

    /** Si una via se junta con una carretera, que solo se pueden cruzar a distinta altura. */
    private static boolean mixes(RoadNetwork network, List<Integer> path, RoadType type) {
        return path.stream().anyMatch(node -> network.at(node).stream().anyMatch(road -> (road.type() == RoadType.RAIL) != (type == RoadType.RAIL)));
    }

    // --- Tuneles ---

    /**
     * Un tunel: baja en zanja desde sus extremos, y donde ya le cabe un techo se mete por debajo de todo. Si el terreno sube,
     * no lo sigue: atraviesa la colina en linea recta.
     */
    private static RoadDraft tunnel(Terrain terrain, City city, RoadOrder order) {
        RoadNetwork network = city.roads();
        RoadType type = order.type();
        List<Integer> path = new ArrayList<>(order.path());
        int last = path.size() - 1;
        if (last < 1 || path.size() > MAX_LENGTH || path.stream().anyMatch(node -> !Grid.contains(Road.nodeX(node), Road.nodeZ(node)))) {
            return new RoadDraft(path.subList(0, 1), List.of(), Map.of(path.getFirst(), wanted(terrain, path.getFirst())), 0, 0, last < 1 ? null : Problem.OUTSIDE);
        }
        int from = network.hasNode(path.getFirst()) ? network.level(path.getFirst()) : wanted(terrain, path.getFirst());
        int to = network.hasNode(path.getLast()) ? network.level(path.getLast()) : wanted(terrain, path.getLast());
        int[] roof = new int[last + 1];
        int[] deep = new int[last + 1];
        for (int i = 0; i <= last; i++) {
            roof[i] = lowest(terrain, city, path.get(i), type.half) - COVER;
            deep[i] = Math.min(roof[i], (int) Math.round(Noise.lerp((double) i / last, from, to)));
        }
        spread(deep, type.maxRise, false);
        Map<Integer, Integer> levels = new HashMap<>();
        Problem problem = null;
        for (int i = 0; i <= last; i++) {
            int level = Math.max(deep[i], Math.max(from - type.maxRise * i, to - type.maxRise * (last - i)));
            if (i > 0 && i < last) {
                int node = path.get(i);
                if (level <= roof[i]) {
                    path.set(i, node | Road.DOWN);
                    for (int dx = -REACH; dx <= REACH && problem == null; dx++) {
                        for (int dz = -REACH; dz <= REACH; dz++) {
                            if (network.below(Road.node(Road.nodeX(node) + dx, Road.nodeZ(node) + dz)).stream()
                                    .anyMatch(other -> other.distance(Grid.center(Road.nodeX(node)), Grid.center(Road.nodeZ(node))) < other.type().half + type.half + 1)) {
                                problem = Problem.BLOCKED;
                            }
                        }
                    }
                } else if (network.hasNode(node) && network.level(node) != level) {
                    problem = Problem.TOO_CLOSE;
                } else if (terrain.isWater((int) Grid.center(Road.nodeX(node)), (int) Grid.center(Road.nodeZ(node)))) {
                    problem = Problem.WATER;
                }
            }
            levels.put(path.get(i), level);
        }
        List<Road> roads = new ArrayList<>();
        long cost = 0;
        for (int i = 0; i < last; i++) {
            Road road = Road.between(path.get(i), path.get(i + 1), type);
            roads.add(road);
            cost += (long) type.cost * factor(terrain, road, levels);
            if (Math.abs(levels.get(path.get(i)) - levels.get(path.get(i + 1))) > type.maxRise) {
                problem = Problem.STEEP;
            }
        }
        problem = mixes(network, path, type) ? Problem.LEVEL : problem;
        if (problem == null && roads.stream().noneMatch(Road::isBuried)) {
            problem = Problem.SHORT;
        }
        if (problem == null) {
            List<Road> open = roads.stream().filter(road -> !road.isBuried()).toList();
            problem = roads.stream().anyMatch(road -> network.road(road.key()) != null) ? Problem.TOO_CLOSE : blocked(city.utilities(), open) ? Problem.BLOCKED
                    : tooClose(network, path, open, levels) ? Problem.TOO_CLOSE : cost > city.money() ? Problem.MONEY : null;
        }
        return new RoadDraft(path, roads, levels, cost, 0, problem);
    }

    /** Lo que tiene que haber desde la calzada de un tunel hasta lo de encima: sitio para pasar y un techo. */
    static final int COVER = 6;

    /** Lo mas bajo que hay encima de donde iria un tunel: el terreno, el fondo del agua, una carretera o un edificio. */
    private static int lowest(Terrain terrain, City city, int node, int half) {
        int x = (int) Grid.center(Road.nodeX(node));
        int z = (int) Grid.center(Road.nodeZ(node));
        int least = Integer.MAX_VALUE;
        for (int dx = -half; dx <= half; dx += half / 2) {
            for (int dz = -half; dz <= half; dz += half / 2) {
                least = Math.min(least, terrain.groundY(x + dx, z + dz));
            }
        }
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                for (Road road : city.roads().around(Road.node(Road.nodeX(node) + dx, Road.nodeZ(node) + dz))) {
                    if (road.distance(x, z) < road.type().half + half + Grid.CELL) {
                        least = Math.min(least, Math.min(city.roads().level(road.start()), city.roads().level(road.end())));
                    }
                }
            }
        }
        for (Building building : city.utilities().buildings()) {
            if (building.distance(x, z) < half + Grid.CELL) {
                least = Math.min(least, building.level());
            }
        }
        return least;
    }

    /** Si hay algo que construir y se puede. */
    public boolean isValid() {
        return problem == null && !roads.isEmpty();
    }

    /** El tramo diagonal que cruzaria a otro entre dos celdas, donde no hay forma de unirlos. */
    private static int crossing(Road road) {
        return road.direction() == 1 ? Road.node(road.x() + 1, road.z()) << 2 | 3 : Road.node(road.x() - 1, road.z()) << 2 | 1;
    }

    // --- Rampas ---

    /**
     * El trazado de una rampa en el sentido en que se circula por ella, que depende del lado de la autopista del que sale: se
     * conduce por la derecha. Es {@code null} si no se une en diagonal, o si sus dos extremos no se ponen de acuerdo.
     */
    @Nullable
    private static List<Integer> rampWay(RoadNetwork network, List<Integer> path) {
        int count = path.size();
        if (count < 2) {
            return path;
        }
        int first = away(network, path.get(0), path.get(1));
        int last = away(network, path.get(count - 1), path.get(count - 2));
        if (first == WRONG || last == WRONG || first * last > 0) {
            return null;
        }
        return first < 0 || last > 0 ? path.reversed() : path;
    }

    private static final int WRONG = 9;

    /** Si por una rampa que toca una autopista se sale de ella (1) o se entra (-1). Es 0 si no la toca. */
    private static int away(RoadNetwork network, int node, int next) {
        if (!network.isHighway(node)) {
            return 0;
        }
        List<Road> highway = network.at(node).stream().filter(road -> road.type().isHighway()).toList();
        if (highway.get(0).direction() != highway.get(1).direction()) {
            return WRONG;
        }
        Road road = highway.getFirst();
        int dx = road.endX() - road.x();
        int dz = road.endZ() - road.z();
        int outX = Road.nodeX(next) - Road.nodeX(node);
        int outZ = Road.nodeZ(next) - Road.nodeZ(node);
        if (highway.stream().allMatch(part -> part.type().isOneWay())) {
            // En una de un solo sentido da igual el lado.
            int onward = Integer.signum(outX * dx + outZ * dz) * (road.reversed() ? -1 : 1);
            return onward == 0 || outX * dz == outZ * dx ? WRONG : onward;
        }
        int side = Integer.signum(outZ * dx - outX * dz);
        int along = Integer.signum(outX * dx + outZ * dz) * side;
        return along == 0 ? WRONG : along;
    }

    /** El principio de una rampa, que aun esta sobre la autopista, va a su altura. */
    private static void pinRamp(RoadNetwork network, List<Integer> path, Map<Integer, Integer> pins) {
        if (path.size() > 2 && network.isHighway(path.getFirst())) {
            pins.put(path.get(1), network.level(path.getFirst()));
        }
        if (path.size() > 2 && network.isHighway(path.getLast())) {
            pins.put(path.get(path.size() - 2), network.level(path.getLast()));
        }
    }

    // --- Pasos elevados ---

    /**
     * Sube los nodos que caen sobre otras carreteras, para no unirse a ellas. Las que salen de los extremos no cuentan: con
     * esas si se une. Es {@code null} si debajo ya hay otro paso elevado.
     *
     * @param floors recibe lo mas bajo que puede ir cada nodo que sube
     */
    @Nullable
    private static List<Integer> lift(RoadNetwork network, List<Integer> path, RoadType type, Map<Integer, Integer> floors) {
        List<Integer> lifted = new ArrayList<>(path);
        for (int i = 1; i < path.size() - 1; i++) {
            int node = path.get(i);
            double x = Grid.center(Road.nodeX(node));
            double z = Grid.center(Road.nodeZ(node));
            for (int dx = -REACH; dx <= REACH; dx++) {
                for (int dz = -REACH; dz <= REACH; dz++) {
                    for (Road below : network.around(Road.node(Road.nodeX(node) + dx, Road.nodeZ(node) + dz))) {
                        if (below.distance(x, z) >= below.type().half + type.half - 0.5 || leavesFrom(below, path.getFirst(), node) || leavesFrom(below, path.getLast(), node)) {
                            continue;
                        }
                        if (below.isOver()) {
                            return null;
                        }
                        lifted.set(i, node | Road.UP);
                        floors.merge(node | Road.UP, Math.max(network.level(below.start()), network.level(below.end())) + CLEARANCE, Math::max);
                    }
                }
            }
        }
        return lifted;
    }

    private static final int REACH = 4;

    /** Si un tramo es de la carretera a la que se une el trazado en un extremo, y no una de las que cruza. */
    private static boolean leavesFrom(Road road, int end, int node) {
        return road.distance(Grid.center(Road.nodeX(end)), Grid.center(Road.nodeZ(end))) <= 1.5 * Grid.CELL
                && Math.max(Math.abs(Road.nodeX(end) - Road.nodeX(node)), Math.abs(Road.nodeZ(end) - Road.nodeZ(node))) <= 3;
    }

    /** Si entre dos tramos que coinciden en planta queda sitio para pasar. */
    private static boolean clears(RoadNetwork network, Road road, Map<Integer, Integer> levels, Road other) {
        if (road.isBuried() || other.isBuried()) {
            int above = Math.min(levels.get(road.start()), levels.get(road.end()));
            return road.isBuried() != other.isBuried() && (road.isBuried() || above - Math.max(network.level(other.start()), network.level(other.end())) >= COVER - 1);
        }
        if (road.isOver() == other.isOver()) {
            return false;
        }
        if (road.isOver()) {
            return true; // ya se ha subido lo que hacia falta
        }
        int lowest = Math.min(network.level(other.start()), network.level(other.end()));
        return lowest - Math.max(levels.get(road.start()), levels.get(road.end())) >= CLEARANCE - 1;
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
    static boolean tooClose(RoadNetwork network, List<Integer> path, List<Road> added, Map<Integer, Integer> levels) {
        int reach = REACH;
        for (Road road : added) {
            double midX = road.worldX(0.5);
            double midZ = road.worldZ(0.5);
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    int cell = Road.node(road.x() + dx, road.z() + dz);
                    for (Road other : Stream.concat(network.around(cell).stream(), network.below(cell).stream()).toList()) {
                        if (other.key() == road.key() || clears(network, road, levels, other)) {
                            continue;
                        }
                        double room = road.type().half + other.type().half - 0.5;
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

    /** Hasta donde se rozan dos carreteras anchas que salen en diagonal del mismo sitio, en celdas. */
    private static final int JOIN = 6;

    private static boolean near(int node, Road road) {
        return Math.max(Math.abs(Road.nodeX(node) - road.x()), Math.abs(Road.nodeZ(node) - road.z())) <= JOIN;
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
        return road.isOver() || terrain.isWater(x, z) || (levels.get(road.start()) + levels.get(road.end())) / 2 - terrain.groundY(x, z) >= BRIDGE_HEIGHT;
    }

    /**
     * La altura de cada celda del trazado, tan pegada al terreno como dejan las cuestas: a medio camino entre lo minimo
     * que lo tapa y lo maximo que queda debajo. Lo ya construido no se mueve. Es {@code null} si no hay manera.
     *
     * @param pins   nodos con la altura fija
     * @param floors nodos que tienen que ir como poco a cierta altura
     */
    @Nullable
    static Map<Integer, Integer> levels(Terrain terrain, RoadNetwork network, List<Integer> path, int rise, Map<Integer, Integer> pins,
            Map<Integer, Integer> floors) {
        int count = path.size();
        int[] over = new int[count];
        int[] under = new int[count];
        int[] floor = new int[count];
        int[] low = new int[count];
        int[] high = new int[count];
        for (int i = 0; i < count; i++) {
            int node = path.get(i);
            over[i] = under[i] = Math.max(wanted(terrain, node), floors.getOrDefault(node, 0));
            boolean water = terrain.isWater((int) Grid.center(Road.nodeX(node)), (int) Grid.center(Road.nodeZ(node)));
            floor[i] = Math.max(water ? BRIDGE_Y : Terrain.WATER_Y + 1, floors.getOrDefault(node, 0));
            boolean fixed = network.hasNode(node);
            low[i] = fixed ? network.level(node) : pins.getOrDefault(node, 0);
            high[i] = fixed ? network.level(node) : pins.getOrDefault(node, 255);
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
            if (level < floor[i] && !network.hasNode(path.get(i)) && !pins.containsKey(path.get(i))) {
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
