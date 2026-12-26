package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeSet;

/**
 * A quien atiende cada edificio publico. No se guarda: sale de lo construido. Cada uno llega hasta cierta distancia yendo
 * por las calles y tiene un maximo de vecinos y empleos; si no hay para todos, se atiende primero a los mas cercanos.
 */
public final class Coverage {
    /** Los vecinos que ha tenido que tener una ciudad para que se echen en falta los servicios. */
    public static final int TOWN = 200;
    public static final Coverage NONE = new Coverage(false);

    /** Lo de un servicio: a quien llega, y lo cerca que queda cada esquina, de 0 a 1. */
    private static final class Reach {
        final Map<Integer, Integer> served = new HashMap<>();
        final Map<Integer, Double> near = new HashMap<>();
        int places;
        int asked;
        int given;
    }

    private record Offer(double distance, Building from, Building to) {
    }

    private record Step(double distance, int node) {
    }

    private final Map<Service, Reach> reaches = new EnumMap<>(Service.class);
    /** Los vecinos y empleos que atiende cada edificio publico. */
    private final Map<Integer, Integer> used = new HashMap<>();
    private final boolean town;

    private Coverage(boolean town) {
        this.town = town;
        for (Service service : Service.values()) {
            reaches.put(service, new Reach());
        }
    }

    /** @param town si la ciudad es ya tan grande como para echar en falta los servicios */
    static Coverage of(RoadNetwork network, Utilities utilities, PowerStatus power, WaterStatus water, Set<Integer> full, boolean town) {
        Coverage coverage = new Coverage(town);
        Map<Building, Set<Integer>> doors = new HashMap<>();
        for (Service service : Service.values()) {
            Reach reach = coverage.reaches.get(service);
            List<Building> asking = utilities.buildings().stream().filter(service::isFor).toList();
            reach.places = asking.size();
            reach.asked = asking.stream().mapToInt(building -> building.kind().room).sum();
            List<Offer> offers = new ArrayList<>();
            for (Building from : utilities.buildings()) {
                BuildingKind kind = from.kind();
                if (kind.service != service || full.contains(from.key()) || kind.load > 0 && !power.served().contains(from.key())
                        || kind.water > 0 && !water.served().contains(from.key())) {
                    continue;
                }
                Map<Integer, Double> away = walk(network, doors.computeIfAbsent(from, key -> streets(network, key)), kind.reach);
                away.forEach((node, distance) -> reach.near.merge(node, 1 - distance / (kind.reach + 1), Math::max));
                for (Building to : asking) {
                    doors.computeIfAbsent(to, key -> streets(network, key)).stream().filter(away::containsKey).mapToDouble(away::get).min()
                            .ifPresent(distance -> offers.add(new Offer(distance, from, to)));
                }
            }
            offers.sort(Comparator.comparingDouble(Offer::distance).thenComparingInt(offer -> offer.to.key()).thenComparingInt(offer -> offer.from.key()));
            for (Offer offer : offers) {
                int busy = coverage.used.getOrDefault(offer.from.key(), 0);
                int need = offer.to.kind().room;
                if (!reach.served.containsKey(offer.to.key()) && busy + need <= offer.from.kind().serves) {
                    reach.served.put(offer.to.key(), offer.from.key());
                    coverage.used.put(offer.from.key(), busy + need);
                    reach.given += need;
                }
            }
        }
        return coverage;
    }

    /** Las esquinas de las calles a las que da un edificio, siempre en el mismo orden. */
    static Set<Integer> streets(RoadNetwork network, Building building) {
        Set<Integer> nodes = new TreeSet<>();
        // Solo hace falta mirar las carreteras cuyo eje pasa a una o dos celdas del solar.
        for (int x = -2; x < building.width() + 2; x++) {
            for (int z = -2; z < building.depth() + 2; z++) {
                for (Road road : network.at(Road.node(building.x() + x, building.z() + z))) {
                    if (road.type().street && BuildingDraft.faces(building, road)) {
                        nodes.add(road.start());
                        nodes.add(road.end());
                    }
                }
            }
        }
        return nodes;
    }

    /** Lo que hay por carretera hasta cada esquina, en celdas, sin pasar de un limite. No mira el sentido de la marcha. */
    private static Map<Integer, Double> walk(RoadNetwork network, Collection<Integer> from, double limit) {
        Map<Integer, Double> away = new HashMap<>();
        PriorityQueue<Step> queue = new PriorityQueue<>(Comparator.comparingDouble(Step::distance).thenComparingInt(Step::node));
        from.forEach(node -> queue.add(new Step(0, node)));
        while (!queue.isEmpty()) {
            Step step = queue.poll();
            if (away.putIfAbsent(step.node, step.distance) != null) {
                continue;
            }
            for (Road road : network.at(step.node)) {
                int other = road.start() == step.node ? road.end() : road.start();
                double distance = step.distance + road.length() / Grid.CELL;
                if (distance <= limit && !away.containsKey(other)) {
                    queue.add(new Step(distance, other));
                }
            }
        }
        return away;
    }

    /** Los tramos a los que llegaria un edificio publico. */
    public static List<Road> reached(RoadNetwork network, Building building) {
        Map<Integer, Double> away = walk(network, streets(network, building), building.kind().reach);
        return network.roads().stream().filter(road -> away.containsKey(road.start()) && away.containsKey(road.end())).toList();
    }

    public boolean serves(Service service, int building) {
        return reaches.get(service).served.containsKey(building);
    }

    /** Lo cerca que quedan las esquinas a las que llega un servicio, de 0 a 1. */
    Map<Integer, Double> near(Service service) {
        return reaches.get(service).near;
    }

    /** Los vecinos y empleos que atiende un edificio publico. */
    public int used(int building) {
        return used.getOrDefault(building, 0);
    }

    /** Los vecinos y empleos que necesitan un servicio, y los que lo tienen. */
    public int asked(Service service) {
        return reaches.get(service).asked;
    }

    public int given(Service service) {
        return reaches.get(service).given;
    }

    /** Los edificios que se quedan sin el. */
    public int missing(Service service) {
        return reaches.get(service).places - reaches.get(service).served.size();
    }

    /** Si ya se echan en falta los servicios. */
    public boolean isTown() {
        return town;
    }

    /** Lo que falta de todos los servicios, de 0 a 1. En un pueblo, nada. */
    double lack() {
        return !town ? 0 : reaches.values().stream().mapToDouble(reach -> reach.asked == 0 ? 0 : 1 - (double) reach.given / reach.asked).average().orElse(0);
    }
}
