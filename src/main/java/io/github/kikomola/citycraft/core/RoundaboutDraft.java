package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

/**
 * Una rotonda a punto de colocarse. Puede ir en el campo o encima de un cruce: entonces quita lo que queda dentro y se une a
 * las calles que llegan a sus entradas.
 *
 * @param removed los tramos que quita, por su clave
 * @param levels  la altura de cada celda del anillo
 * @param problem lo que lo impide, o {@code null}
 */
public record RoundaboutDraft(Roundabout roundabout, List<Integer> removed, Map<Integer, Integer> levels, long cost, @Nullable RoadDraft.Problem problem) {
    /** Lo que puede subir o bajar una calle que llega respecto a la rotonda, y lo que se puede allanar. */
    private static final int STEP = 2;
    private static final int UNEVEN = 6;

    public static RoundaboutDraft of(Terrain terrain, City city, RoadType type, int x, int z) {
        Roundabout ring = new Roundabout(x, z, type);
        List<Integer> nodes = ring.nodes();
        long cost = (long) type.cost * nodes.size();
        int margin = type.ring + 1;
        if (!Grid.contains(x - margin, z - margin) || !Grid.contains(x + margin, z + margin)) {
            return new RoundaboutDraft(ring, List.of(), Map.of(), cost, RoadDraft.Problem.OUTSIDE);
        }
        RoadNetwork network = city.roads();
        RoadDraft.Problem problem = null;
        List<Integer> removed = new ArrayList<>();
        Set<Integer> joined = new HashSet<>();
        for (Road road : network.roads()) {
            double away = road.distance(ring.centerX(), ring.centerZ());
            if (road.isBuried() || away >= ring.edge() + road.type().half - 0.5) {
                continue;
            }
            boolean startIn = !road.isOver() && (nodes.contains(road.start()) || ring.surrounds(road.start()));
            boolean endIn = !road.isOver() && (nodes.contains(road.end()) || ring.surrounds(road.end()));
            RoadDraft.Problem here = null;
            if (road.isOver() || road.isUnder() || road.type().ring > 0) {
                here = RoadDraft.Problem.BLOCKED;
            } else if (startIn && endIn) {
                here = road.type().isHighway() || road.type() == RoadType.RAMP || road.type() == RoadType.RAIL || road.type().hasTram() ? RoadDraft.Problem.BLOCKED : null;
                removed.add(road.key());
            } else if (startIn || endIn) {
                int port = startIn ? road.start() : road.end();
                here = ring.ports().contains(port) && isRadial(ring, road) ? null : RoadDraft.Problem.CROSSING;
                joined.add(port);
            } else if (!isRadial(ring, road)) {
                here = RoadDraft.Problem.TOO_CLOSE;
            }
            problem = problem == null ? here : problem;
        }
        if (problem == null && isBlocked(city.utilities(), ring)) {
            problem = RoadDraft.Problem.BLOCKED;
        }
        // La altura, la de las calles que llegan, y si no hay, la del terreno.
        long sum = 0;
        int count = 0;
        List<Integer> grounds = new ArrayList<>();
        for (int cx = x - margin; cx <= x + margin; cx++) {
            for (int cz = z - margin; cz <= z + margin; cz++) {
                if (ring.distance(Grid.center(cx), Grid.center(cz)) < ring.edge()) {
                    if (!terrain.isDry(cx, cz)) {
                        problem = problem == null ? RoadDraft.Problem.WATER : problem;
                    }
                    int ground = terrain.groundY((int) Grid.center(cx), (int) Grid.center(cz));
                    grounds.add(ground);
                    sum += joined.isEmpty() ? ground : 0;
                    count += joined.isEmpty() ? 1 : 0;
                }
            }
        }
        for (int port : joined) {
            sum += network.level(port);
            count++;
        }
        int level = Math.max(Terrain.WATER_Y + 1, (int) Math.round((double) sum / count));
        Map<Integer, Integer> levels = new HashMap<>();
        for (int node : nodes) {
            levels.put(node, joined.contains(node) ? network.level(node) : level);
        }
        if (problem == null && (levels.values().stream().anyMatch(at -> Math.abs(at - level) > STEP) || grounds.stream().anyMatch(ground -> Math.abs(ground - level) > UNEVEN))) {
            problem = RoadDraft.Problem.STEEP;
        }
        return new RoundaboutDraft(ring, removed, levels, cost, problem != null ? problem : cost > city.money() ? RoadDraft.Problem.MONEY : null);
    }

    /** Si un tramo va derecho hacia el centro. */
    private static boolean isRadial(Roundabout ring, Road road) {
        double dx = (road.worldX(1) - road.worldX(0)) / road.length();
        double dz = (road.worldZ(1) - road.worldZ(0)) / road.length();
        return Math.abs((ring.centerX() - road.worldX(0)) * dz - (ring.centerZ() - road.worldZ(0)) * dx) < 1;
    }

    private static boolean isBlocked(Utilities utilities, Roundabout ring) {
        return utilities.buildings().stream().anyMatch(building -> building.distance(ring.centerX(), ring.centerZ()) < ring.edge())
                || utilities.pylons().stream().anyMatch(node -> ring.distance(Grid.center(Road.nodeX(node)), Grid.center(Road.nodeZ(node))) < ring.edge() + 1);
    }
}
