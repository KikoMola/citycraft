package io.github.kikomola.citycraft.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import javax.annotation.Nullable;

/**
 * A donde llega el agua. No se guarda: se calcula con lo construido y con la electricidad. Las calles llevan tuberia
 * debajo, y un edificio se engancha a las calles a las que da y a las tuberias que lo tocan. Una tuberia tambien se
 * engancha a la calle por la que pasa al lado: quien la traza hasta la acera no ve que le falte nada.
 *
 * @param served  celdas de calle y edificios, por su clave, con agua
 * @param dry     cuantos de los sitios que la piden no la tienen, sin contar las calles que no tienen nada cerca
 * @param places  cuantas calles y edificios la piden
 * @param supply  lo que sacan las bombas que funcionan
 * @param drained lo que tragan los desagues que funcionan
 * @param demand  lo que se pide, llegue o no
 * @param stopped bombas y desagues sin electricidad
 * @param apart   bombas y desagues que funcionan, pero que no estan unidos a nadie que saque o que trague
 * @param spare   lo que sobra en la red de cada sitio que la pide, o menos de cero si no llega para todos
 */
public record WaterStatus(Set<Integer> served, int dry, int places, int supply, int drained, int demand, int stopped, int apart, Map<Integer, Integer> spare) {
    /** Metros cubicos al dia que gasta una celda de calle. */
    public static final int STREET = 2;

    static WaterStatus of(RoadNetwork network, Utilities utilities, PowerStatus power) {
        Map<Integer, Integer> needs = new HashMap<>();
        Map<Integer, List<Integer>> links = new HashMap<>();
        for (Road road : network.roads()) {
            if (road.type().street) {
                // Un paso elevado no lleva farolas ni gasta agua, aunque la deja pasar.
                for (int node : new int[] {road.start(), road.end()}) {
                    if (Road.isGround(node)) {
                        needs.put(node, STREET);
                    }
                }
                link(links, road.start(), road.end());
            }
        }
        for (Span pipe : utilities.pipes()) {
            link(links, pipe.from(), pipe.to());
            touch(links, network, utilities, pipe.from());
            touch(links, network, utilities, pipe.to());
        }
        int stopped = 0;
        List<Building> pumps = new ArrayList<>();
        List<Building> drains = new ArrayList<>();
        for (Building building : utilities.buildings().stream().filter(building -> !building.kind().isPlant())
                .sorted((one, other) -> Integer.compare(one.key(), other.key())).toList()) {
            attach(links, network, building);
            boolean works = power.served().contains(building.key());
            switch (building.kind()) {
                case PUMP, TOWER -> {
                    if (works) {
                        pumps.add(building);
                    }
                }
                case DRAIN -> {
                    if (works) {
                        drains.add(building);
                    }
                }
                default -> {
                    if (building.kind().water > 0 && !building.abandoned()) {
                        needs.put(building.key(), building.water());
                    }
                }
            }
            stopped += building.kind().flow > 0 && !works ? 1 : 0;
        }
        Set<Integer> served = new HashSet<>();
        Map<Integer, Integer> spare = new HashMap<>();
        Set<Integer> seen = new HashSet<>();
        Set<Integer> joined = new HashSet<>();
        for (Building pump : pumps) {
            if (seen.contains(pump.key())) {
                continue;
            }
            Set<Integer> grid = walk(List.of(pump.key()), links).keySet();
            seen.addAll(grid);
            List<Integer> sources = pumps.stream().map(Building::key).filter(grid::contains).toList();
            // Sin desague que se la lleve, el agua no corre.
            int left = Math.min(flow(pumps, grid), flow(drains, grid));
            if (left > 0) {
                joined.addAll(grid);
            }
            int over = left - grid.stream().mapToInt(node -> needs.getOrDefault(node, 0)).sum();
            grid.stream().filter(needs::containsKey).forEach(node -> spare.put(node, over));
            for (int node : walk(sources, links).keySet()) {
                int need = needs.getOrDefault(node, 0);
                if (need > 0 && need <= left) {
                    left -= need;
                    served.add(node);
                }
            }
        }
        return new WaterStatus(served, PowerStatus.missing(needs.keySet(), served, spare.keySet(), utilities), needs.size(), flow(pumps, null), flow(drains, null),
                needs.values().stream().mapToInt(Integer::intValue).sum(), stopped,
                (int) Stream.concat(pumps.stream(), drains.stream()).filter(building -> !joined.contains(building.key())).count(), spare);
    }

    /** Lo que sobra donde esta un sitio que ya la pide. */
    public int spare(int place) {
        return spare.getOrDefault(place, 0);
    }

    /** Lo que mueven los que estan en una red, o todos. */
    private static int flow(List<Building> buildings, @Nullable Set<Integer> grid) {
        return buildings.stream().filter(building -> grid == null || grid.contains(building.key())).mapToInt(building -> building.kind().flow).sum();
    }

    /** Une una punta de tuberia con las calles y los edificios que tiene al lado. */
    private static void touch(Map<Integer, List<Integer>> links, RoadNetwork network, Utilities utilities, int end) {
        for (int side = 0; side < 4; side++) {
            int next = Road.node(Road.nodeX(end) + (side - 1) % 2, Road.nodeZ(end) + (side - 2) % 2);
            Building building = utilities.at(next);
            if (network.at(next).stream().anyMatch(road -> road.type().street) || building != null && !building.kind().isPlant()) {
                link(links, end, next);
            }
        }
    }

    private static void attach(Map<Integer, List<Integer>> links, RoadNetwork network, Building building) {
        for (int x = 0; x < building.width(); x++) {
            for (int z = 0; z < building.depth(); z++) {
                int cell = Road.node(building.x() + x, building.z() + z);
                if (cell != building.key()) {
                    link(links, building.key(), cell);
                }
            }
        }
        // Solo hace falta mirar las carreteras cuyo eje pasa a una o dos celdas del solar.
        Set<Road> near = new HashSet<>();
        for (int x = -2; x < building.width() + 2; x++) {
            for (int z = -2; z < building.depth() + 2; z++) {
                near.addAll(network.at(Road.node(building.x() + x, building.z() + z)));
            }
        }
        for (Road road : near) {
            if (road.type().street && BuildingDraft.faces(building, road)) {
                link(links, building.key(), road.start());
                link(links, building.key(), road.end());
            }
        }
    }

    private static void link(Map<Integer, List<Integer>> links, int one, int other) {
        links.computeIfAbsent(one, node -> new ArrayList<>()).add(other);
        links.computeIfAbsent(other, node -> new ArrayList<>()).add(one);
    }

    /** Lo que se alcanza, de lo mas cercano a lo mas lejano y siempre en el mismo orden. */
    private static Map<Integer, Integer> walk(List<Integer> from, Map<Integer, List<Integer>> links) {
        Map<Integer, Integer> hops = new LinkedHashMap<>();
        Deque<Integer> queue = new ArrayDeque<>(from);
        from.forEach(node -> hops.put(node, 0));
        while (!queue.isEmpty()) {
            int node = queue.poll();
            for (int next : links.getOrDefault(node, List.of()).stream().sorted().toList()) {
                if (hops.putIfAbsent(next, hops.get(node) + 1) == null) {
                    queue.add(next);
                }
            }
        }
        return hops;
    }
}
