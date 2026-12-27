package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

/** Todas las carreteras y la altura a la que pasan por cada celda. Inmutable: cada obra da una red nueva. */
public final class RoadNetwork {
    public static final RoadNetwork EMPTY = new RoadNetwork(Map.of(), new HashMap<>(), Map.of(), Parcels.HOME);

    private final Map<Integer, Road> roads;
    /** El bloque de calzada mas alto en el centro de cada celda con carretera. */
    private final Map<Integer, Integer> levels;
    /** Lo que se ha decidido en cada cruce, por su nodo. */
    private final Map<Integer, Crossing> crossings;
    /** El terreno que es de la ciudad: lo de fuera ni se construye ni se quita. */
    private final Parcels parcels;
    /** Los carriles de los cruces por los que ya se ha preguntado. */
    private final Map<Integer, Set<Integer>> links = new ConcurrentHashMap<>();
    /** Lo que ya se ha andado por estas calles: no cambia mientras no cambien ellas, y es lo que mas tarda. */
    private final Map<Lot, Set<Integer>> doors = new ConcurrentHashMap<>();
    private final Map<Walk, Map<Integer, Double>> walks = new ConcurrentHashMap<>();
    private final Map<Integer, List<Road>> byNode = new HashMap<>();
    private final List<Roundabout> roundabouts = new ArrayList<>();

    private RoadNetwork(Map<Integer, Road> roads, Map<Integer, Integer> levels, Map<Integer, Crossing> crossings, Parcels parcels) {
        this.roads = roads;
        this.parcels = parcels;
        this.crossings = crossings;
        this.levels = levels;
        for (Road road : roads.values()) {
            byNode.computeIfAbsent(road.start(), node -> new ArrayList<>(4)).add(road);
            byNode.computeIfAbsent(road.end(), node -> new ArrayList<>(4)).add(road);
        }
        levels.keySet().retainAll(byNode.keySet());
        if (!levels.keySet().equals(byNode.keySet())) {
            throw new IllegalArgumentException("Hay carreteras sin altura");
        }
        for (Road road : roads.values()) {
            // El anillo se reconoce por sus dos tramos de mas al norte, que van hacia el oeste.
            if (road.type().ring > 0 && road.direction() == 0 && road.reversed()) {
                Road after = roads.get(Road.between(road.endX(), road.endZ(), road.endX() + 1, road.endZ(), road.type()).key());
                if (after != null && after.type() == road.type()) {
                    roundabouts.add(new Roundabout(road.endX(), road.endZ() + road.type().ring, road.type()));
                }
            }
        }
    }

    /**
     * Lo que cambia de una red a otra: tramos que se quitan, por su clave, y tramos y alturas que se ponen.
     *
     * @param crossed si cambia algo de los cruces, que entonces van todos
     * @param parcels   el terreno, como en {@link Parcels}
     */
    public record Patch(List<Integer> removed, List<Integer> roads, List<Integer> levels, boolean crossed, List<Integer> crossings, int parcels) {
    }

    private record Lot(int x, int z, int width, int depth) {
    }

    private record Walk(Lot from, double limit) {
    }

    /** Las esquinas de las calles a las que da un edificio, como en {@link Coverage#streets}. */
    Set<Integer> doors(Building building) {
        return doors.computeIfAbsent(new Lot(building.x(), building.z(), building.width(), building.depth()), lot -> Coverage.streets(this, building));
    }

    /** Lo que hay por la calle desde un edificio hasta cada esquina, sin pasar de un limite. */
    Map<Integer, Double> walk(Building building, double limit) {
        return walks.computeIfAbsent(new Walk(new Lot(building.x(), building.z(), building.width(), building.depth()), limit), key -> Coverage.walk(this, doors(building), limit));
    }

    public Parcels parcels() {
        return parcels;
    }

    /** La misma red, con mas terreno. */
    RoadNetwork with(Parcels wider) {
        return new RoadNetwork(roads, new HashMap<>(levels), crossings, wider);
    }

    /** Si un nodo cae en terreno de la ciudad. */
    public boolean owns(int node) {
        return parcels.contains(Road.nodeX(node), Road.nodeZ(node));
    }

    /** Si un tramo cae entero en terreno de la ciudad. */
    public boolean owns(Road road) {
        return parcels.contains(road.x(), road.z()) && parcels.contains(road.endX(), road.endZ());
    }

    public RoadNetwork with(Collection<Road> added, Map<Integer, Integer> newLevels) {
        Map<Integer, Road> all = new HashMap<>(roads);
        added.forEach(road -> all.put(road.key(), road));
        Map<Integer, Integer> heights = new HashMap<>(levels);
        newLevels.forEach(heights::putIfAbsent); // lo ya construido no cambia de altura
        return keep(new RoadNetwork(all, heights, Map.of(), parcels));
    }

    /** Pone unas celdas a la misma altura. */
    RoadNetwork level(Collection<Integer> nodes, int level) {
        Map<Integer, Integer> heights = new HashMap<>(levels);
        nodes.forEach(node -> heights.put(node, level));
        return heights.equals(levels) ? this : new RoadNetwork(roads, heights, crossings, parcels);
    }

    public RoadNetwork without(Collection<Integer> keys) {
        Map<Integer, Road> all = new HashMap<>(roads);
        keys.forEach(all::remove);
        return keep(new RoadNetwork(all, new HashMap<>(levels), Map.of(), parcels));
    }

    /** Pasa a una red nueva lo decidido en los cruces. Donde han cambiado las calles, los carriles vuelven a lo normal. */
    private RoadNetwork keep(RoadNetwork next) {
        if (crossings.isEmpty()) {
            return next;
        }
        Map<Integer, Crossing> kept = new HashMap<>();
        crossings.forEach((node, crossing) -> {
            Crossing now = Set.copyOf(at(node)).equals(Set.copyOf(next.at(node))) ? crossing : crossing.withLinks(null);
            Map<Integer, Crossing.Sign> signs = new HashMap<>(now.signs());
            signs.keySet().removeIf(arm -> Lanes.road(next, node, arm) == null);
            now = new Crossing(now.control(), signs, now.links());
            if (Lanes.isOpen(next, node) && !now.equals(Crossing.NORMAL)) {
                kept.put(node, now);
            }
        });
        return new RoadNetwork(next.roads, next.levels, kept, parcels);
    }

    /** Lo decidido en un cruce. */
    public Crossing crossing(int node) {
        return crossings.getOrDefault(node, Crossing.NORMAL);
    }

    /** Cambia un cruce. Devuelve la misma red si no se puede o no cambia nada. */
    public RoadNetwork cross(int node, Crossing wanted) {
        if (!Lanes.isOpen(this, node)) {
            return this;
        }
        Set<Integer> links = wanted.links();
        if (links != null) {
            links = new HashSet<>(links);
            links.retainAll(Lanes.possible(this, node));
            links = links.equals(Lanes.normal(this, node)) ? null : links;
        }
        Map<Integer, Crossing.Sign> signs = new HashMap<>(wanted.signs());
        signs.keySet().removeIf(arm -> Lanes.road(this, node, arm) == null || Lanes.arriving(Lanes.road(this, node, arm), node) == 0);
        Crossing now = new Crossing(wanted.control() == Crossing.Control.LIGHTS && !takesLights(node) ? Crossing.Control.AUTO : wanted.control(), signs, links);
        if (now.equals(crossing(node))) {
            return this;
        }
        Map<Integer, Crossing> all = new HashMap<>(crossings);
        if (now.equals(Crossing.NORMAL)) {
            all.remove(node);
        } else {
            all.put(node, now);
        }
        return new RoadNetwork(roads, levels, all, parcels);
    }

    /** A donde lleva cada carril en un cruce. */
    public Set<Integer> links(int node) {
        return links.computeIfAbsent(node, key -> crossing(key).links() != null ? crossing(key).links() : Lanes.normal(this, key));
    }

    /** La senal que se encuentra quien llega a un cruce por un tramo. */
    public Crossing.Sign sign(int node, Road road) {
        Crossing crossing = crossing(node);
        return crossing.control() != Crossing.Control.SIGNS ? Crossing.Sign.PRIORITY : crossing.signs().getOrDefault(Lanes.arm(road, node), Crossing.Sign.PRIORITY);
    }

    /** Si en un cruce se puede poner un semaforo. */
    public boolean takesLights(int node) {
        List<Road> here = at(node);
        return here.size() > 2 && here.stream().allMatch(road -> road.type().street && road.type().ring == 0);
    }

    public Collection<Road> roads() {
        return roads.values();
    }

    @Nullable
    public Road road(int key) {
        return roads.get(key);
    }

    public List<Roundabout> roundabouts() {
        return roundabouts;
    }

    /** La rotonda de la que es un tramo, o {@code null}. */
    @Nullable
    public Roundabout roundabout(Road road) {
        return road.type().ring == 0 ? null : roundabouts.stream().filter(ring -> ring.type() == road.type() && ring.distance(road.worldX(0.5), road.worldZ(0.5)) < ring.outer()).findFirst().orElse(null);
    }

    /** La rotonda que ocupa un punto, o {@code null}. @param margin lo que se aparta de ella, en bloques */
    @Nullable
    public Roundabout roundaboutAt(double worldX, double worldZ, double margin) {
        for (Roundabout ring : roundabouts) {
            if (ring.distance(worldX, worldZ) < ring.edge() + margin) {
                return ring;
            }
        }
        return null;
    }

    /** Si en un cruce hay semaforos: si no se ha dicho otra cosa, donde a una avenida se le une otra calle. */
    public boolean hasLights(int node) {
        Crossing.Control control = crossing(node).control();
        List<Road> here = at(node);
        return control != Crossing.Control.SIGNS && takesLights(node) && (control == Crossing.Control.LIGHTS || here.stream().anyMatch(road -> road.type().isAvenue()));
    }

    /** Los tramos que salen de una celda. */
    public List<Road> at(int node) {
        return byNode.getOrDefault(node, List.of());
    }

    /** Los tramos que pasan por una celda, a ras o por encima. */
    public List<Road> around(int cell) {
        List<Road> below = at(cell);
        List<Road> above = at(cell | Road.UP);
        if (above.isEmpty()) {
            return below;
        }
        List<Road> all = new ArrayList<>(below);
        all.addAll(above);
        return all;
    }

    /** Los tramos de un tunel que pasan por debajo de una celda. */
    public List<Road> below(int cell) {
        return at(cell | Road.DOWN);
    }

    /** Todo el tunel del que es un tramo, hasta sus bocas. */
    public List<Road> tunnel(Road road) {
        List<Road> all = new ArrayList<>(List.of(road));
        for (int i = 0; i < all.size(); i++) {
            for (int node : new int[] {all.get(i).start(), all.get(i).end()}) {
                if (Road.isDown(node)) {
                    at(node).stream().filter(other -> !all.contains(other)).forEach(all::add);
                }
            }
        }
        return all;
    }

    /** El tramo de un tunel que pasa por debajo de un punto, o {@code null}. */
    @Nullable
    public Road tunnelAt(double worldX, double worldZ) {
        return roads.values().stream().filter(Road::isUnder).filter(road -> road.distance(worldX, worldZ) <= road.type().half)
                .min(java.util.Comparator.<Road>comparingDouble(road -> road.distance(worldX, worldZ)).thenComparingInt(Road::key)).orElse(null);
    }

    /** Lo mismo que {@link #at}, sin las rampas que salen de una autopista: para ella no son un cruce. */
    public List<Road> main(int node) {
        List<Road> here = at(node);
        if (here.size() < 3 || here.stream().anyMatch(road -> road.type() != RoadType.RAMP && !road.type().isHighway())) {
            return here;
        }
        List<Road> highway = here.stream().filter(road -> road.type().isHighway()).toList();
        return highway.size() == 2 ? highway : here;
    }

    /** Si una autopista pasa de largo por un nodo. */
    public boolean isHighway(int node) {
        return at(node).stream().filter(road -> road.type().isHighway()).count() > 1;
    }

    public boolean hasNode(int node) {
        return byNode.containsKey(node);
    }

    public int level(int node) {
        return levels.get(node);
    }

    /** Altura de la calzada en un punto de un tramo, sin redondear. */
    public double height(Road road, double t) {
        return Noise.lerp(t, level(road.start()), level(road.end()));
    }

    /** Si en una celda se cruzan carreteras, o cambia la clase: ahi se interrumpen medianas y lineas. */
    public boolean isJunction(int node) {
        List<Road> here = main(node);
        return here.size() > 2 || here.size() == 2 && !here.get(0).type().continues(here.get(1).type());
    }

    /** Si por una celda la carretera sigue recta y sin cambiar de clase. */
    boolean isThrough(int node) {
        List<Road> here = main(node);
        return here.size() == 2 && here.get(0).type().continues(here.get(1).type()) && here.get(0).direction() == here.get(1).direction();
    }

    /** El tramo que pasa por un punto, o {@code null} si no hay ninguno. */
    @Nullable
    public Road roadAt(double worldX, double worldZ) {
        Road best = null;
        double bestDistance = Double.MAX_VALUE;
        int cx = Grid.cell(worldX);
        int cz = Grid.cell(worldZ);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (Road road : around(Road.node(cx + dx, cz + dz))) {
                    double distance = road.distance(worldX, worldZ);
                    if (distance <= road.type().half && distance < bestDistance) {
                        best = road;
                        bestDistance = distance;
                    }
                }
            }
        }
        return best;
    }

    /** La celda a la que engancha un trazado: el eje de la carretera sobre la que esta el raton, o la propia celda. */
    public int snap(double worldX, double worldZ) {
        Roundabout ring = roundaboutAt(worldX, worldZ, 0);
        if (ring != null) {
            return ring.port(worldX, worldZ);
        }
        int cell = Road.node(Grid.cell(worldX), Grid.cell(worldZ));
        Road road = hasNode(cell) ? null : roadAt(worldX, worldZ);
        return road == null ? cell : (road.nearest(worldX, worldZ) < 0.5 ? road.start() : road.end()) & ~(Road.UP | Road.DOWN);
    }

    // --- Guardar y mandar ---

    public List<Integer> packRoads() {
        return roads.values().stream().map(Road::pack).sorted().toList();
    }

    public List<Integer> packLevels() {
        return levels.entrySet().stream().map(RoadNetwork::packLevel).sorted().toList();
    }

    private static int packLevel(Map.Entry<Integer, Integer> entry) {
        return entry.getKey() << 8 | entry.getValue();
    }

    public List<Integer> packCrossings() {
        List<Integer> out = new ArrayList<>();
        crossings.keySet().stream().sorted().forEach(node -> crossings.get(node).pack(node, out));
        return out;
    }

    public static RoadNetwork unpack(List<Integer> roads, List<Integer> levels) {
        return unpack(roads, levels, List.of(), Parcels.HOME);
    }

    public static RoadNetwork unpack(List<Integer> roads, List<Integer> levels, List<Integer> crossings, Parcels parcels) {
        return EMPTY.apply(new Patch(List.of(), roads, levels, true, crossings, parcels.owned()));
    }

    public Patch patchTo(RoadNetwork next) {
        List<Integer> added = new ArrayList<>();
        next.roads.forEach((key, road) -> {
            if (!road.equals(roads.get(key))) {
                added.add(road.pack());
            }
        });
        List<Integer> heights = new ArrayList<>();
        next.levels.entrySet().forEach(entry -> {
            if (!entry.getValue().equals(levels.get(entry.getKey()))) {
                heights.add(packLevel(entry));
            }
        });
        return new Patch(roads.keySet().stream().filter(key -> !next.roads.containsKey(key)).toList(), added, heights, !crossings.equals(next.crossings), crossings.equals(next.crossings) ? List.of() : next.packCrossings(), next.parcels.owned());
    }

    public RoadNetwork apply(Patch patch) {
        Map<Integer, Road> all = new HashMap<>(roads);
        patch.removed().forEach(all::remove);
        patch.roads().stream().map(Road::unpack).forEach(road -> all.put(road.key(), road));
        Map<Integer, Integer> heights = new HashMap<>(levels);
        patch.levels().forEach(packed -> heights.put(packed >>> 8, packed & 0xFF));
        return new RoadNetwork(all, heights, patch.crossed() ? Crossing.unpack(patch.crossings()) : crossings, new Parcels(patch.parcels()));
    }

    /** Los tramos que no son iguales en las dos redes, con lo que habia y con lo que hay. */
    public Set<Road> changed(RoadNetwork next) {
        Set<Road> changed = new HashSet<>();
        roads.values().stream().filter(road -> !road.equals(next.road(road.key())) || !levels.get(road.start()).equals(next.levels.get(road.start())) || !levels.get(road.end()).equals(next.levels.get(road.end()))).forEach(changed::add);
        next.roads.values().stream().filter(road -> !road.equals(road(road.key()))).forEach(changed::add);
        return changed;
    }

    /** Los cruces en los que no se ha decidido lo mismo en las dos redes. */
    public Set<Integer> crossedAnew(RoadNetwork next) {
        Set<Integer> nodes = new HashSet<>(crossings.keySet());
        nodes.addAll(next.crossings.keySet());
        nodes.removeIf(node -> crossing(node).equals(next.crossing(node)));
        return nodes;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RoadNetwork network && roads.equals(network.roads) && levels.equals(network.levels) && crossings.equals(network.crossings) && parcels.equals(network.parcels);
    }

    @Override
    public int hashCode() {
        return 31 * roads.hashCode() + levels.hashCode();
    }
}
