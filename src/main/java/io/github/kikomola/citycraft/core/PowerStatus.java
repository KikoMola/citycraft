package io.github.kikomola.citycraft.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * A donde llega la corriente. No se guarda: se calcula con lo construido.
 * <p>
 * No hace falta atinar: un poste al que llega la corriente la lleva mas alla aunque no cuelgue de el ningun cable, y un
 * edificio se la pasa a lo que tiene al lado. Asi una calle se enciende casa a casa, y el tendido queda para los huecos.
 *
 * @param covered celdas a las que alcanza alguna red con central
 * @param served  celdas de calle y edificios, por su clave, con corriente
 * @param places  cuantas calles y edificios la piden
 * @param supply  kilovatios que dan las centrales
 * @param demand  kilovatios que se piden, lleguen o no
 * @param idle    los postes que no estan unidos a ninguna central
 * @param spare   lo que sobra en la red de cada sitio que la pide, o menos de cero si no llega para todos
 */
public record PowerStatus(Set<Integer> covered, Set<Integer> served, int places, int supply, int demand, Set<Integer> idle, Map<Integer, Integer> spare) {
    /** Hasta donde da luz un poste, y una central desde su borde, en celdas. */
    public static final int REACH = 4;
    /** Hasta donde se la pasa un edificio a lo de al lado: lo justo para cruzar la calle y saltarse un solar. */
    public static final int RELAY = 3;
    /** Kilovatios de las farolas de una celda de calle. */
    public static final int STREET = 5;

    private record Consumer(int cell, int hops, double distance) {
    }

    /** Cuantos sitios que piden corriente no la tienen. */
    public int dark() {
        return places - served.size();
    }

    /** Lo que sobra donde esta un sitio que ya la pide. */
    public int spare(int place) {
        return spare.getOrDefault(place, 0);
    }

    /** Si se puede construir en un solar: hay luz en su calle y un poste lo alcanza. */
    boolean reaches(Building building, int street) {
        if (!served.contains(street)) {
            return false;
        }
        for (int x = 0; x < building.width(); x++) {
            for (int z = 0; z < building.depth(); z++) {
                if (covered.contains(Road.node(building.x() + x, building.z() + z))) {
                    return true;
                }
            }
        }
        return false;
    }

    static PowerStatus of(Terrain terrain, RoadNetwork network, Utilities utilities) {
        Map<Integer, Integer> needs = new HashMap<>();
        for (Road road : network.roads()) {
            if (road.type().street) {
                // Un paso elevado no lleva farolas ni gasta agua, aunque la deja pasar.
                for (int node : new int[] {road.start(), road.end()}) {
                    if (!Road.isUp(node)) {
                        needs.put(node, STREET);
                    }
                }
            }
        }
        for (Building building : utilities.buildings()) {
            if (building.kind().load > 0 && !building.abandoned()) {
                needs.put(building.key(), building.load());
            }
        }
        Set<Integer> covered = new HashSet<>();
        Set<Integer> served = new HashSet<>();
        Map<Integer, Integer> spare = new HashMap<>();
        Set<Integer> idle = new HashSet<>(utilities.pylons());
        int supply = 0;
        for (Map<Integer, Integer> grid : grids(utilities)) {
            int left = grid.keySet().stream().map(utilities::building).filter(Objects::nonNull).mapToInt(building -> building.power(terrain)).sum();
            supply += left;
            idle.removeAll(grid.keySet());
            Map<Integer, Consumer> reached = new HashMap<>();
            grid.forEach((node, hops) -> {
                for (int cell : around(utilities, node)) {
                    covered.add(cell);
                    // A un edificio le basta con que llegue a una de sus celdas.
                    Building building = utilities.at(cell);
                    int place = building == null ? cell : building.key();
                    if (needs.containsKey(place)) {
                        reached.merge(place, new Consumer(place, hops, Span.length(cell, node)), (one, other) -> ORDER.compare(one, other) <= 0 ? one : other);
                    }
                }
            });
            int over = left - reached.keySet().stream().mapToInt(needs::get).sum();
            reached.keySet().forEach(place -> spare.merge(place, over, Math::max));
            // Si no hay para todos, se quedan sin luz los que estan mas lejos de la central.
            for (Consumer consumer : reached.values().stream().sorted(ORDER).toList()) {
                int need = needs.get(consumer.cell);
                if (left >= need && served.add(consumer.cell)) {
                    left -= need;
                }
            }
        }
        return new PowerStatus(covered, served, needs.size(), supply, needs.values().stream().mapToInt(Integer::intValue).sum(), idle, spare);
    }

    private static final Comparator<Consumer> ORDER = Comparator.comparingInt(Consumer::hops).thenComparingDouble(Consumer::distance)
            .thenComparingInt(Consumer::cell);

    /** Las redes con alguna central, siempre en el mismo orden: cada nodo con los pasos que lo separan de la mas cercana. */
    private static List<Map<Integer, Integer>> grids(Utilities utilities) {
        Map<Integer, List<Integer>> wires = new HashMap<>();
        for (Span span : utilities.spans()) {
            wires.computeIfAbsent(span.from(), node -> new ArrayList<>()).add(span.to());
            wires.computeIfAbsent(span.to(), node -> new ArrayList<>()).add(span.from());
        }
        // Y sin cables, lo que se tiene cerca.
        Set<Integer> pylons = utilities.pylons();
        List<Integer> nodes = new ArrayList<>(pylons);
        utilities.buildings().stream().filter(building -> !building.abandoned()).forEach(building -> nodes.add(building.key()));
        for (int node : nodes) {
            for (int cell : around(utilities, node)) {
                Building building = utilities.at(cell);
                int other = building == null ? cell : building.key();
                if (other != node && (building == null ? pylons.contains(cell) : !building.abandoned())) {
                    wires.computeIfAbsent(node, key -> new ArrayList<>()).add(other);
                    wires.computeIfAbsent(other, key -> new ArrayList<>()).add(node);
                }
            }
        }
        List<Map<Integer, Integer>> grids = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (int plant : utilities.buildings().stream().filter(building -> building.kind().isPlant()).map(Building::key).sorted().toList()) {
            if (seen.contains(plant)) {
                continue;
            }
            Set<Integer> members = walk(List.of(plant), wires).keySet();
            seen.addAll(members);
            grids.add(walk(members.stream().filter(node -> utilities.building(node) != null && utilities.building(node).kind().isPlant()).toList(), wires));
        }
        return grids;
    }

    private static Map<Integer, Integer> walk(Collection<Integer> from, Map<Integer, List<Integer>> wires) {
        Map<Integer, Integer> hops = new HashMap<>();
        Deque<Integer> queue = new ArrayDeque<>(from);
        from.forEach(node -> hops.put(node, 0));
        while (!queue.isEmpty()) {
            int node = queue.poll();
            for (int next : wires.getOrDefault(node, List.of())) {
                if (hops.putIfAbsent(next, hops.get(node) + 1) == null) {
                    queue.add(next);
                }
            }
        }
        return hops;
    }

    /** Las celdas del mapa a las que llega un poste, una central o, menos lejos, cualquier otro edificio. */
    private static List<Integer> around(Utilities utilities, int node) {
        Building building = utilities.building(node);
        return building == null ? around(Road.nodeX(node), Road.nodeZ(node), 1, 1)
                : around(building.x(), building.z(), building.width(), building.depth(), building.kind().isPlant() ? REACH : RELAY);
    }

    /** Lo mismo para una central o un poste que aun no estan puestos. */
    public static List<Integer> around(int x, int z, int width, int depth) {
        return around(x, z, width, depth, REACH);
    }

    private static List<Integer> around(int x, int z, int width, int depth, int reach) {
        List<Integer> cells = new ArrayList<>();
        for (int cx = x - reach; cx < x + width + reach; cx++) {
            for (int cz = z - reach; cz < z + depth + reach; cz++) {
                int dx = Math.max(0, Math.max(x - cx, cx - (x + width - 1)));
                int dz = Math.max(0, Math.max(z - cz, cz - (z + depth - 1)));
                if (Grid.contains(cx, cz) && dx * dx + dz * dz <= (reach + 0.5) * (reach + 0.5)) {
                    cells.add(Road.node(cx, cz));
                }
            }
        }
        return cells;
    }
}
