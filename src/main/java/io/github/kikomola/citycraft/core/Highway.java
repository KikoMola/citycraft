package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** La autopista que ya esta hecha al fundar la ciudad: viene de fuera en linea recta y acaba cerca de donde se empieza. */
final class Highway {
    /** Hasta donde sigue fuera del mapa, en celdas. */
    private static final int BEYOND = 112;
    /** A cuantas celdas del punto de partida acaba, y cuanto puede desviarse a un lado. */
    private static final int SHORT = 7;
    private static final int ASIDE = 14;

    private Highway() {
    }

    static RoadNetwork lay(Terrain terrain) {
        int start = terrain.start();
        List<Integer> best = List.of();
        double bestCost = Double.MAX_VALUE;
        for (int side = 0; side < 4; side++) {
            for (int aside = -ASIDE; aside <= ASIDE; aside += 2) {
                List<Integer> path = path(Grid.cellX(start), Grid.cellZ(start), side, aside);
                double cost = cost(terrain, path) + Math.abs(aside);
                if (cost < bestCost) {
                    bestCost = cost;
                    best = path;
                }
            }
        }
        Map<Integer, Integer> levels = RoadDraft.levels(terrain, RoadNetwork.EMPTY, best, RoadType.HIGHWAY.maxRise, Map.of(), Map.of());
        List<Road> roads = new ArrayList<>();
        for (int i = 0; i + 1 < best.size(); i++) {
            int from = best.get(i);
            int to = best.get(i + 1);
            roads.add(Road.between(Road.nodeX(from), Road.nodeZ(from), Road.nodeX(to), Road.nodeZ(to), RoadType.HIGHWAY));
        }
        return RoadNetwork.EMPTY.with(roads, levels);
    }

    /** De fuera hacia dentro. @param side de que lado viene: norte, este, sur u oeste */
    private static List<Integer> path(int startX, int startZ, int side, int aside) {
        int towardX = side == 1 ? -1 : side == 3 ? 1 : 0;
        int towardZ = side == 0 ? 1 : side == 2 ? -1 : 0;
        int along = towardX != 0 ? startX : startZ;
        int inside = towardX + towardZ > 0 ? along - SHORT : Grid.SIZE - 1 - along - SHORT;
        List<Integer> path = new ArrayList<>();
        for (int i = -BEYOND; i <= inside; i++) {
            int at = towardX + towardZ > 0 ? i : Grid.SIZE - 1 - i;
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
            double weight = Grid.contains(cellX, cellZ) ? 3 : 1;
            cost += terrain.isWater(x, z) ? 3 * weight : 0;
            cost += i == 0 ? 0 : Math.max(0, Math.abs(y - before) - 1) * weight;
            before = y;
        }
        // Tiene que acabar en tierra, y con sitio para seguir.
        int end = path.getLast();
        return terrain.isBuildable(Road.nodeX(end), Road.nodeZ(end)) ? cost : cost + 1000;
    }
}
