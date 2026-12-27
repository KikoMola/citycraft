package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

/**
 * El cambio de clase de una carretera ya hecha, de un cruce al siguiente. Lo usan igual el cliente, para ensenarlo, y el
 * servidor, para hacerlo.
 *
 * @param path    las celdas por las que pasa, en el sentido en el que se circulara si es de uno solo
 * @param roads   los tramos como van a quedar
 * @param razed   lo que habia crecido al lado y hay que derribar
 * @param problem lo que lo impide, o {@code null}
 */
public record RoadUpgrade(List<Integer> path, List<Road> roads, long cost, List<Building> razed, @Nullable RoadDraft.Problem problem) {
    /**
     * Lo que se pide.
     *
     * @param road   la clave de uno de los tramos
     * @param onward si al hacerla de un solo sentido se circula desde el primer extremo de ese tramo hacia el segundo
     */
    public record Order(int road, RoadType type, boolean onward) {
    }

    /** Lo que se cambiaria, o {@code null} si no hay carretera o ya es asi. */
    @Nullable
    public static RoadUpgrade of(Terrain terrain, City city, Order order) {
        RoadNetwork network = city.roads();
        Road picked = network.road(order.road());
        RoadType type = order.type();
        if (picked == null || type.ring > 0 || picked.type() == type && !type.hasSides()) {
            return null;
        }
        // Si ya es de esa clase, se le da la vuelta. Si ya era de un solo sentido, lo conserva.
        boolean onward = picked.type() == type ? picked.reversed() : picked.type().isOneWay() ? !picked.reversed() : order.onward();
        List<Integer> path = section(network, picked, onward);
        List<Road> roads = new ArrayList<>();
        Map<Integer, Integer> levels = new HashMap<>();
        path.forEach(node -> levels.put(node, network.level(node)));
        long cost = 0;
        RoadDraft.Problem problem = City.canDemolish(picked) && fits(picked.type(), type) ? null : RoadDraft.Problem.KIND;
        for (int i = 0; i + 1 < path.size(); i++) {
            Road road = Road.between(path.get(i), path.get(i + 1), type);
            Road old = network.road(road.key());
            roads.add(road);
            cost += (long) Math.max(0, type.cost - old.type().cost) * RoadDraft.factor(terrain, road, levels);
            if (problem == null && Math.abs(levels.get(path.get(i)) - levels.get(path.get(i + 1))) > type.maxRise) {
                problem = RoadDraft.Problem.STEEP;
            }
        }
        List<Building> razed = new ArrayList<>();
        if (problem == null) {
            problem = clear(city, roads, razed) ? type.half > picked.type().half && RoadDraft.tooClose(network, path, roads, levels) ? RoadDraft.Problem.TOO_CLOSE
                    : cost > city.money() ? RoadDraft.Problem.MONEY : null : RoadDraft.Problem.BLOCKED;
        }
        return new RoadUpgrade(path, roads, cost, razed, problem);
    }

    /** Si una clase se puede cambiar por otra: una calle por otra calle, y una autopista por otra de la misma anchura. */
    private static boolean fits(RoadType old, RoadType type) {
        return type.buildable && old.ring == 0 && old.street == type.street && (type.street || old.half == type.half && old.isOneWay() == type.isOneWay());
    }

    /** Las celdas de la carretera de la que es un tramo, hasta el siguiente cruce por los dos lados. */
    private static List<Integer> section(RoadNetwork network, Road road, boolean onward) {
        List<Integer> path = new ArrayList<>(List.of(onward ? road.start() : road.end(), onward ? road.end() : road.start()));
        Set<Integer> seen = new HashSet<>(path);
        for (int side = 0; side < 2; side++) {
            Road last = road;
            while (true) {
                int node = path.getLast();
                Road from = last;
                List<Road> here = network.main(node);
                Road next = here.size() != 2 ? null : here.stream().filter(other -> other.key() != from.key()).findFirst().orElse(null);
                if (next == null || !next.type().equals(road.type()) || !City.canDemolish(next)) {
                    break;
                }
                int far = next.start() == node ? next.end() : next.start();
                // En una de un solo sentido, donde se encuentran dos contrarias tambien se acaba.
                boolean along = next.start() == node;
                boolean before = from.end() == node;
                if (road.type().isOneWay() && (along == next.reversed()) != (before == from.reversed()) || !seen.add(far)) {
                    break;
                }
                path.add(far);
                last = next;
            }
            path = new ArrayList<>(path.reversed());
        }
        return path;
    }

    /**
     * Busca lo que estorba o se queda sin calle.
     *
     * @param razed recibe lo que habia crecido solo, que se derriba
     * @return si se puede hacer
     */
    private static boolean clear(City city, List<Road> roads, List<Building> razed) {
        Set<Integer> keys = new HashSet<>();
        roads.forEach(road -> keys.add(road.key()));
        RoadType type = roads.getFirst().type();
        for (int node : city.utilities().pylons()) {
            for (Road road : roads) {
                if (!road.isBuried() && road.distance(Grid.center(Road.nodeX(node)), Grid.center(Road.nodeZ(node))) < type.half + 1) {
                    return false;
                }
            }
        }
        for (Building building : city.utilities().buildings()) {
            boolean under = roads.stream().anyMatch(road -> !road.isBuried() && BuildingDraft.gap(building, road) < type.half - 0.5);
            boolean faced = type.street && roads.stream().anyMatch(road -> !road.isUnder() && BuildingDraft.faces(building, city.roads().road(road.key())));
            boolean lost = faced && roads.stream().noneMatch(road -> BuildingDraft.faces(building, road))
                    && city.roads().roads().stream().noneMatch(road -> road.type().street && road.type().ring == 0 && !keys.contains(road.key()) && BuildingDraft.faces(building, road));
            if (under || lost) {
                if (building.kind().zone == null) {
                    return false;
                }
                razed.add(building);
            }
        }
        return true;
    }
}
