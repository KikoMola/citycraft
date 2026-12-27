package io.github.kikomola.citycraft.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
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
 * <p>
 * Cada central, cada poste y cada edificio tiene alrededor su zona, y las zonas que se tocan son una sola red: no hace falta
 * llevar el cable hasta nada. El tendido solo sirve para saltar de una zona a otra. Todo lo que cae dentro de una red con
 * alguna central tiene corriente, mientras haya para todos.
 *
 * @param covered celdas de las redes con central
 * @param loose   celdas de las zonas que no estan unidas a ninguna
 * @param served  celdas de calle y edificios, por su clave, con corriente
 * @param dark    cuantos de los sitios que la piden no la tienen, sin contar las calles que no tienen nada cerca
 * @param places  cuantas calles y edificios la piden
 * @param supply  kilovatios que dan las centrales
 * @param demand  kilovatios que se piden, lleguen o no
 * @param idle    los postes que no estan unidos a ninguna central
 * @param spare   lo que sobra en la red de cada sitio que la pide, o menos de cero si no llega para todos
 */
public record PowerStatus(Set<Integer> covered, Set<Integer> loose, Set<Integer> served, int dark, int places, int supply, int demand, Set<Integer> idle, Map<Integer, Integer> spare) {
    /** Lo que mide la zona de un poste, y la de una central desde su borde, en celdas. */
    public static final int REACH = 4;
    /** La de cualquier otro edificio. */
    public static final int RELAY = 3;
    /** Kilovatios de las farolas de una celda de calle. */
    public static final int STREET = 5;

    /**
     * Cuantos sitios que piden algo no lo tienen. Una calle por la que aun no hay nada no le falta a nadie: si contara, el
     * enlace de la autopista saldria siempre.
     *
     * @param joined los que estan en una red, aunque no llegue para ellos
     */
    static int missing(Set<Integer> needs, Set<Integer> served, Set<Integer> joined, Utilities utilities) {
        Set<Integer> near = new HashSet<>();
        utilities.buildings().forEach(building -> near.addAll(around(building.x(), building.z(), building.width(), building.depth())));
        return (int) needs.stream().filter(place -> !served.contains(place) && (near.isEmpty() || near.contains(place) || joined.contains(place))).count();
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
                    if (Road.isGround(node)) {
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
        Set<Integer> loose = new HashSet<>();
        utilities.pylons().forEach(pylon -> loose.addAll(around(utilities, pylon)));
        List<Building> plants = new ArrayList<>();
        for (Building building : utilities.buildings()) {
            if (!building.abandoned()) {
                loose.addAll(around(utilities, building.key()));
                if (building.kind().isPlant()) {
                    plants.add(building);
                }
            }
        }
        Map<Integer, List<Integer>> wires = new HashMap<>();
        for (Span span : utilities.spans()) {
            wires.computeIfAbsent(span.from(), node -> new ArrayList<>()).add(span.to());
            wires.computeIfAbsent(span.to(), node -> new ArrayList<>()).add(span.from());
        }
        plants.sort(Comparator.comparingInt(Building::key));
        Set<Integer> covered = new HashSet<>();
        Set<Integer> served = new HashSet<>();
        Map<Integer, Integer> spare = new HashMap<>();
        Set<Integer> idle = new HashSet<>(utilities.pylons());
        int supply = 0;
        for (Building plant : plants) {
            if (covered.contains(plant.key())) {
                continue;
            }
            Set<Integer> area = walk(List.of(plant.key()), loose, wires).keySet();
            List<Building> sources = plants.stream().filter(other -> area.contains(other.key())).toList();
            int left = sources.stream().mapToInt(building -> building.power(terrain)).sum();
            supply += left;
            // Lo lejos que queda cada sitio de su central mas cercana. A un edificio le basta con una de sus celdas.
            Map<Integer, Integer> away = new HashMap<>();
            walk(sources.stream().map(Building::key).toList(), loose, wires).forEach((cell, steps) -> {
                Building building = utilities.at(cell);
                int place = building == null ? cell : building.key();
                if (needs.containsKey(place)) {
                    away.merge(place, steps, Math::min);
                }
            });
            int over = left - away.keySet().stream().mapToInt(needs::get).sum();
            away.keySet().forEach(place -> spare.put(place, over));
            // Si no hay para todos, se quedan sin luz los que estan mas lejos.
            for (int place : away.keySet().stream().sorted(Comparator.<Integer>comparingInt(away::get).thenComparingInt(place -> place)).toList()) {
                int need = needs.get(place);
                if (left >= need) {
                    served.add(place);
                    left -= need;
                }
            }
            covered.addAll(area);
            idle.removeAll(area);
            loose.removeAll(area);
        }
        return new PowerStatus(covered, loose, served, missing(needs.keySet(), served, spare.keySet(), utilities), needs.size(), supply, needs.values().stream().mapToInt(Integer::intValue).sum(), idle, spare);
    }

    /** Las celdas de unas zonas a las que se llega, de una en una o por un cable, con los pasos que hay que dar. */
    private static Map<Integer, Integer> walk(Collection<Integer> from, Set<Integer> zones, Map<Integer, List<Integer>> wires) {
        Map<Integer, Integer> steps = new HashMap<>();
        Deque<Integer> queue = new ArrayDeque<>(from);
        from.forEach(cell -> steps.put(cell, 0));
        while (!queue.isEmpty()) {
            int cell = queue.poll();
            for (int next : beside(cell)) {
                if (zones.contains(next) && steps.putIfAbsent(next, steps.get(cell) + 1) == null) {
                    queue.add(next);
                }
            }
            for (int next : wires.getOrDefault(cell, List.of())) {
                if (zones.contains(next) && steps.putIfAbsent(next, steps.get(cell) + 1) == null) {
                    queue.add(next);
                }
            }
        }
        return steps;
    }

    private static int[] beside(int cell) {
        int x = Road.nodeX(cell);
        int z = Road.nodeZ(cell);
        return new int[] {Road.node(x - 1, z), Road.node(x + 1, z), Road.node(x, z - 1), Road.node(x, z + 1)};
    }

    /** Si unas celdas quedarian unidas a una red con corriente: basta con que la toquen. */
    public boolean touches(Collection<Integer> cells) {
        return cells.stream().anyMatch(cell -> covered.contains(cell) || Arrays.stream(beside(cell)).anyMatch(covered::contains));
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
