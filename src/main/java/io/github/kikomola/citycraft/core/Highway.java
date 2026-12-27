package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

/** La autopista que ya esta hecha al fundar la ciudad: viene de fuera en linea recta y acaba cerca de donde se empieza. */
final class Highway {
    /** Hasta donde sigue fuera del mapa, en celdas. */
    private static final int BEYOND = 112;
    /** A cuantas celdas del punto de partida acaba, y cuanto puede desviarse a un lado. */
    private static final int SHORT = 7;
    private static final int ASIDE = 14;

    private Highway() {
    }

    /** Lo que sigue la autopista tras el enlace, lo que miden las calles que salen de el y las rampas, en celdas. */
    private static final int AFTER = 6;
    private static final int[] ARMS = {8, 6};
    private static final int RAMP = 4;

    /** La autopista con su primer enlace: una calle que le pasa por encima y cuatro rampas. */
    static RoadNetwork lay(Terrain terrain) {
        int start = terrain.start();
        Map<List<Integer>, Double> costs = new HashMap<>();
        for (int side = 0; side < 4; side++) {
            for (int aside = -ASIDE; aside <= ASIDE; aside += 2) {
                List<Integer> path = path(Grid.cellX(start), Grid.cellZ(start), side, aside);
                costs.put(path, cost(terrain, path) + Math.abs(aside));
            }
        }
        List<List<Integer>> paths = costs.keySet().stream()
                .sorted(Comparator.<List<Integer>>comparingDouble(costs::get).thenComparingInt(List::getLast).thenComparingInt(List::getFirst)).toList();
        // Vale mas dar un pequeno rodeo que empezar sin enlace.
        for (int arm : ARMS) {
            for (List<Integer> path : paths) {
                RoadNetwork joined = interchange(terrain, straight(terrain, path), path, arm);
                if (joined != null) {
                    return joined;
                }
            }
        }
        return straight(terrain, paths.getFirst());
    }

    private static RoadNetwork straight(Terrain terrain, List<Integer> path) {
        Map<Integer, Integer> levels = RoadDraft.levels(terrain, RoadNetwork.EMPTY, path, RoadType.HIGHWAY.maxRise, Map.of(), Map.of());
        List<Road> roads = new ArrayList<>();
        for (int i = 0; i + 1 < path.size(); i++) {
            roads.add(Road.between(path.get(i), path.get(i + 1), RoadType.HIGHWAY));
        }
        return RoadNetwork.EMPTY.with(roads, levels);
    }

    /** Pone el enlace cerca del final, o {@code null} si el terreno no deja. */
    @Nullable
    private static RoadNetwork interchange(Terrain terrain, RoadNetwork highway, List<Integer> path, int arm) {
        int middle = path.get(path.size() - 1 - AFTER);
        int x = Road.nodeX(middle);
        int z = Road.nodeZ(middle);
        int alongX = Road.nodeX(path.getLast()) - x == 0 ? 0 : 1;
        int alongZ = 1 - alongX;
        for (int i = -arm; i <= arm; i++) {
            if (!terrain.isBuildable(x + alongZ * i, z + alongX * i)) {
                return null;
            }
        }
        City city = new City(0, Long.MAX_VALUE / 2, 0, highway, Utilities.EMPTY);
        List<RoadOrder> orders = new ArrayList<>();
        orders.add(new RoadOrder(RoadType.STREET, x - alongZ * arm, z - alongX * arm, x + alongZ * arm, z + alongX * arm, false, true));
        for (int ahead = -RAMP; ahead <= RAMP; ahead += 2 * RAMP) {
            for (int side = -RAMP; side <= RAMP; side += 2 * RAMP) {
                orders.add(new RoadOrder(RoadType.RAMP, x + alongX * ahead, z + alongZ * ahead, x + alongZ * side, z + alongX * side, false));
            }
        }
        for (RoadOrder order : orders) {
            City next = city.build(terrain, order);
            if (next == city) {
                return null;
            }
            city = next;
        }
        return city.roads();
    }

    /** De fuera hacia dentro. @param side de que lado viene: norte, este, sur u oeste */
    private static List<Integer> path(int startX, int startZ, int side, int aside) {
        int towardX = side == 1 ? -1 : side == 3 ? 1 : 0;
        int towardZ = side == 0 ? 1 : side == 2 ? -1 : 0;
        int along = towardX != 0 ? startX : startZ;
        int inside = towardX + towardZ > 0 ? along - SHORT : Grid.HOME - 1 - along - SHORT;
        List<Integer> path = new ArrayList<>();
        for (int i = -BEYOND; i <= inside; i++) {
            int at = towardX + towardZ > 0 ? i : Grid.HOME - 1 - i;
            path.add(towardX != 0 ? Road.node(at, startZ + aside) : Road.node(startX + aside, at));
        }
        return path;
    }

    /** Agua y desniveles, que dentro del mapa cuentan mas. */
    private static double cost(Terrain terrain, List<Integer> path) {
        double cost = 0;
        int before = 0;
        for (int i = 0; i < path.size(); i++) {
            int cellX = Road.nodeX(path.get(i));
            int cellZ = Road.nodeZ(path.get(i));
            int x = (int) Grid.center(cellX);
            int z = (int) Grid.center(cellZ);
            int y = terrain.groundY(x, z);
            double weight = Parcels.HOME.contains(cellX, cellZ) ? 3 : 1;
            cost += terrain.isWater(x, z) ? 3 * weight : 0;
            cost += i == 0 ? 0 : Math.max(0, Math.abs(y - before) - 1) * weight;
            before = y;
        }
        // Tiene que acabar en tierra, y con sitio para seguir.
        int end = path.getLast();
        return terrain.isBuildable(Road.nodeX(end), Road.nodeZ(end)) ? cost : cost + 1000;
    }
}
