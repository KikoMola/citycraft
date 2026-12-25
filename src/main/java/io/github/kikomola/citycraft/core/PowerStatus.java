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
import java.util.Set;

/**
 * A donde llega la corriente. No se guarda: se calcula con lo construido.
 *
 * @param covered  celdas a las que alcanza alguna red con central
 * @param served   celdas de calle con corriente
 * @param live     postes unidos a una central
 * @param supply   kilovatios que dan las centrales
 * @param demand   kilovatios que piden las calles, lleguen o no
 */
public record PowerStatus(Set<Integer> covered, Set<Integer> served, Set<Integer> live, int supply, int demand) {
    /** Hasta donde da luz un poste, y una central desde su borde, en celdas. */
    public static final int REACH = 4;
    /** Kilovatios de las farolas de una celda de calle. */
    public static final int STREET = 5;

    private record Consumer(int cell, int hops, double distance) {
    }

    static PowerStatus of(RoadNetwork network, Utilities utilities) {
        Set<Integer> consumers = new HashSet<>();
        for (Road road : network.roads()) {
            if (road.type().buildable) {
                consumers.add(road.start());
                consumers.add(road.end());
            }
        }
        Set<Integer> covered = new HashSet<>();
        Set<Integer> served = new HashSet<>();
        Set<Integer> live = new HashSet<>();
        int supply = 0;
        for (Map<Integer, Integer> grid : grids(utilities)) {
            int left = 0;
            for (int node : grid.keySet()) {
                Building building = utilities.building(node);
                left += building == null ? 0 : building.power();
                if (building == null) {
                    live.add(node);
                }
            }
            supply += left;
            Map<Integer, Consumer> reached = new HashMap<>();
            grid.forEach((node, hops) -> {
                for (int cell : around(utilities, node)) {
                    covered.add(cell);
                    if (consumers.contains(cell)) {
                        reached.merge(cell, new Consumer(cell, hops, Span.length(cell, node)), (one, other) -> ORDER.compare(one, other) <= 0 ? one : other);
                    }
                }
            });
            // Si no hay para todos, se quedan sin luz los que estan mas lejos de la central.
            for (Consumer consumer : reached.values().stream().sorted(ORDER).toList()) {
                if (left >= STREET && served.add(consumer.cell)) {
                    left -= STREET;
                }
            }
        }
        return new PowerStatus(covered, served, live, supply, consumers.size() * STREET);
    }

    private static final Comparator<Consumer> ORDER = Comparator.comparingInt(Consumer::hops).thenComparingDouble(Consumer::distance)
            .thenComparingInt(Consumer::cell);

    /** Las redes con alguna central, siempre en el mismo orden: cada nodo con los cables que lo separan de la mas cercana. */
    private static List<Map<Integer, Integer>> grids(Utilities utilities) {
        Map<Integer, List<Integer>> wires = new HashMap<>();
        for (Span span : utilities.spans()) {
            wires.computeIfAbsent(span.from(), node -> new ArrayList<>()).add(span.to());
            wires.computeIfAbsent(span.to(), node -> new ArrayList<>()).add(span.from());
        }
        List<Map<Integer, Integer>> grids = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (int plant : utilities.buildings().stream().filter(building -> building.power() > 0).map(Building::key).sorted().toList()) {
            if (seen.contains(plant)) {
                continue;
            }
            Set<Integer> members = walk(List.of(plant), wires).keySet();
            seen.addAll(members);
            grids.add(walk(members.stream().filter(node -> utilities.building(node) != null && utilities.building(node).power() > 0).toList(), wires));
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

    /** Las celdas del mapa a las que llega un poste o una central. */
    private static List<Integer> around(Utilities utilities, int node) {
        Building building = utilities.building(node);
        return around(Road.nodeX(node), Road.nodeZ(node), building == null ? 1 : building.kind().width, building == null ? 1 : building.kind().depth);
    }

    /** Lo mismo para algo que aun no esta puesto. */
    public static List<Integer> around(int x, int z, int width, int depth) {
        List<Integer> cells = new ArrayList<>();
        for (int cx = x - REACH; cx < x + width + REACH; cx++) {
            for (int cz = z - REACH; cz < z + depth + REACH; cz++) {
                int dx = Math.max(0, Math.max(x - cx, cx - (x + width - 1)));
                int dz = Math.max(0, Math.max(z - cz, cz - (z + depth - 1)));
                if (Grid.contains(cx, cz) && dx * dx + dz * dz <= (REACH + 0.5) * (REACH + 0.5)) {
                    cells.add(Road.node(cx, cz));
                }
            }
        }
        return cells;
    }
}
