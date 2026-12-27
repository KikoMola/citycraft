package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeSet;

import javax.annotation.Nullable;

/**
 * A quien atiende cada edificio publico. No se guarda: sale de lo construido. Cada uno llega hasta cierta distancia yendo
 * por las calles y tiene un maximo de vecinos y empleos; si no hay para todos, se atiende primero a los mas cercanos.
 */
public final class Coverage {
    /** El tanto por ciento de mas que atiende un edificio al que ayuda otro, como la carcel a las comisarias. */
    private static final int HELP = 50;
    /** Lo cerca que parece quedar lo de una maravilla. */
    private static final double FROM_AFAR = 0.5;
    public static final Coverage NONE = new Coverage(Set.of());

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
    /** Los que pueden atender los que funcionan, si no es lo de siempre. */
    private final Map<Integer, Integer> most = new HashMap<>();
    private final Set<Service> needed;
    /** Las maravillas que funcionan, que atienden a toda la ciudad. */
    private final Map<BuildingKind, Building> wonders = new EnumMap<>(BuildingKind.class);
    /** Los edificios parados por falta de luz o de agua. */
    private final Set<Integer> stopped = new HashSet<>();

    private Coverage(Set<Service> needed) {
        this.needed = needed;
        for (Service service : Service.values()) {
            reaches.put(service, new Reach());
        }
    }

    /** @param needed los que ya se echan en falta en una ciudad de ese tamano */
    static Coverage of(RoadNetwork network, Utilities utilities, PowerStatus power, WaterStatus water, Set<Integer> full, Set<Service> needed) {
        Coverage coverage = new Coverage(needed);
        for (Building building : utilities.buildings()) {
            if (building.load() > 0 && !power.served().contains(building.key()) || building.water() > 0 && !water.served().contains(building.key())) {
                coverage.stopped.add(building.key());
            } else if (building.kind().isWonder()) {
                coverage.wonders.put(building.kind(), building);
            }
        }
        Map<Building, Set<Integer>> doors = new HashMap<>();
        for (Service service : Service.values()) {
            Reach reach = coverage.reaches.get(service);
            List<Building> asking = utilities.buildings().stream().filter(service::isFor).toList();
            reach.places = asking.size();
            reach.asked = asking.stream().mapToInt(building -> building.room()).sum();
            List<Offer> offers = new ArrayList<>();
            List<Building> working = utilities.buildings().stream().filter(from -> from.kind().service == service && !full.contains(from.key())
                    && (from.load() == 0 || power.served().contains(from.key())) && (from.water() == 0 || water.served().contains(from.key()))).toList();
            // Los que no atienden a nadie ayudan a los demas a los que llegan.
            Set<Integer> helped = new HashSet<>();
            working.stream().filter(from -> from.kind().serves == 0)
                    .forEach(from -> helped.addAll(walk(network, doors.computeIfAbsent(from, key -> streets(network, key)), from.kind().reach).keySet()));
            for (Building from : working) {
                BuildingKind kind = from.kind();
                if (kind.serves == 0) {
                    continue;
                }
                if (service == Service.BURIAL && coverage.has(BuildingKind.LIFE_INSTITUTE)) {
                    coverage.most.put(from.key(), kind.serves * 2); // se muere la mitad de gente
                }
                if (doors.computeIfAbsent(from, key -> streets(network, key)).stream().anyMatch(helped::contains)) {
                    coverage.most.put(from.key(), kind.serves * (100 + HELP) / 100);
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
                int need = offer.to.room();
                if (!reach.served.containsKey(offer.to.key()) && busy + need <= coverage.most(offer.from)) {
                    reach.served.put(offer.to.key(), offer.from.key());
                    coverage.used.put(offer.from.key(), busy + need);
                    reach.given += need;
                }
            }
            // Donde no llega nadie llega la maravilla, aunque quede lejos.
            Building wonder = wonder(service) == null ? null : coverage.wonders.get(wonder(service));
            if (wonder != null) {
                network.roads().stream().filter(road -> road.type().street).forEach(road -> reach.near.merge(road.start(), FROM_AFAR, Math::max));
                for (Building to : asking) {
                    if (reach.served.putIfAbsent(to.key(), wonder.key()) == null) {
                        coverage.used.merge(wonder.key(), to.room(), Integer::sum);
                        reach.given += to.room();
                    }
                }
            }
        }
        return coverage;
    }

    /** La maravilla que da un servicio a toda la ciudad, o {@code null}. */
    @Nullable
    private static BuildingKind wonder(Service service) {
        return switch (service) {
            case HEALTH -> BuildingKind.LIFE_INSTITUTE;
            case LEISURE -> BuildingKind.OLYMPIC_STADIUM;
            case NURSERY, PRIMARY, SECONDARY, UNIVERSITY -> BuildingKind.GREAT_LIBRARY;
            case FIRE -> BuildingKind.WATCHTOWER;
            case POLICE -> BuildingKind.PALACE_OF_JUSTICE;
            case GARBAGE, BURIAL -> null;
        };
    }

    /** Si una maravilla esta hecha y funciona. */
    public boolean has(BuildingKind wonder) {
        return wonders.containsKey(wonder);
    }

    /** Si un edificio tiene la luz y el agua que necesita. */
    public boolean works(Building building) {
        return !stopped.contains(building.key());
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

    /** Los vecinos y empleos a los que puede atender un edificio publico. */
    public int most(Building building) {
        return most.getOrDefault(building.key(), building.kind().serves);
    }

    /** Los edificios que se quedan sin un servicio que ya echan en falta. */
    public int wanting(Service service) {
        return needed.contains(service) ? missing(service) : 0;
    }

    /** Si un edificio echa en falta un servicio. */
    public boolean lacks(Service service, Building building) {
        return needed.contains(service) && service.isFor(building) && !serves(service, building.key());
    }

    /** La parte de los que necesitan un servicio que lo tiene, de 0 a 1. */
    private double share(Service service) {
        Reach reach = reaches.get(service);
        return reach.asked == 0 ? 1 : (double) reach.given / reach.asked;
    }

    /** La parte de los estudios que puede hacer la gente cerca de casa, de 0 a 1. */
    double schooling() {
        return Arrays.stream(Service.values()).filter(service -> service.group == Service.Group.EDUCATION)
                .mapToDouble(service -> reaches.get(service).asked == 0 ? 0 : share(service)).average().orElse(0);
    }

    /** Si un servicio cuenta ya: porque se echa en falta o porque alguien lo da. */
    public boolean matters(Service service) {
        return needed.contains(service) || given(service) > 0;
    }

    /** Lo que falta de todos los servicios, de 0 a 1. En un pueblo, nada. */
    double lack() {
        int all = needed.stream().mapToInt(service -> service.lack).sum();
        return all == 0 ? 0 : 1 - needed.stream().mapToDouble(service -> service.lack * share(service)).sum() / all;
    }
}
