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

/**
 * A donde llega el agua. No se guarda: se calcula con lo construido y con la electricidad. Las calles llevan tuberia
 * debajo, y un edificio se engancha a las calles a las que da y a las tuberias que lo tocan.
 *
 * @param served  celdas de calle y fuentes, por su clave, con agua
 * @param places  cuantas calles y fuentes la piden
 * @param supply  lo que sacan las bombas que funcionan
 * @param drained lo que tragan los desagues que funcionan
 * @param demand  lo que se pide, llegue o no
 * @param stopped bombas y desagues sin electricidad
 */
public record WaterStatus(Set<Integer> served, int places, int supply, int drained, int demand, int stopped) {
    /** Metros cubicos al dia que gastan una celda de calle y una fuente. */
    public static final int STREET = 2;
    public static final int FOUNTAIN = 20;

    static WaterStatus of(RoadNetwork network, Utilities utilities, PowerStatus power) {
        Map<Integer, Integer> needs = new HashMap<>();
        Map<Integer, List<Integer>> links = new HashMap<>();
        for (Road road : network.roads()) {
            if (road.type().buildable) {
                needs.put(road.start(), STREET);
                needs.put(road.end(), STREET);
                link(links, road.start(), road.end());
            }
        }
        utilities.pipes().forEach(pipe -> link(links, pipe.from(), pipe.to()));
        int stopped = 0;
        List<Building> pumps = new ArrayList<>();
        Set<Integer> drains = new HashSet<>();
        for (Building building : utilities.buildings().stream().filter(building -> building.kind().power(0) == 0)
                .sorted((one, other) -> Integer.compare(one.key(), other.key())).toList()) {
            attach(links, network, building);
            boolean works = power.served().contains(building.key());
            switch (building.kind()) {
                case PUMP -> {
                    if (works) {
                        pumps.add(building);
                    }
                }
                case DRAIN -> {
                    if (works) {
                        drains.add(building.key());
                    }
                }
                default -> needs.put(building.key(), FOUNTAIN);
            }
            stopped += building.kind() != BuildingKind.FOUNTAIN && !works ? 1 : 0;
        }
        Set<Integer> served = new HashSet<>();
        Set<Integer> seen = new HashSet<>();
        for (Building pump : pumps) {
            if (seen.contains(pump.key())) {
                continue;
            }
            Set<Integer> grid = walk(List.of(pump.key()), links).keySet();
            seen.addAll(grid);
            List<Integer> sources = pumps.stream().map(Building::key).filter(grid::contains).toList();
            // Sin desague que se la lleve, el agua no corre.
            int left = Math.min(sources.size(), (int) drains.stream().filter(grid::contains).count()) * BuildingKind.FLOW;
            for (int node : walk(sources, links).keySet()) {
                int need = needs.getOrDefault(node, 0);
                if (need > 0 && need <= left) {
                    left -= need;
                    served.add(node);
                }
            }
        }
        return new WaterStatus(served, needs.size(), pumps.size() * BuildingKind.FLOW, drains.size() * BuildingKind.FLOW,
                needs.values().stream().mapToInt(Integer::intValue).sum(), stopped);
    }

    private static void attach(Map<Integer, List<Integer>> links, RoadNetwork network, Building building) {
        for (int x = 0; x < building.kind().width; x++) {
            for (int z = 0; z < building.kind().depth; z++) {
                int cell = Road.node(building.x() + x, building.z() + z);
                if (cell != building.key()) {
                    link(links, building.key(), cell);
                }
            }
        }
        for (Road road : network.roads()) {
            if (road.type().buildable && BuildingDraft.faces(building, road)) {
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

    /** Cuantos sitios que piden agua no la tienen. */
    public int dry() {
        return places - served.size();
    }
}
