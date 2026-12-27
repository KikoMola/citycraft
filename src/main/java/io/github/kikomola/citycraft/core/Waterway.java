package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.IntPredicate;

import javax.annotation.Nullable;

/** Por donde se puede navegar en un terreno. El agua no cambia nunca, asi que solo sale de el. Las celdas van como en {@link Road#node}. */
public final class Waterway {
    /** Hasta cuantas celdas fuera del mapa se sigue el agua. */
    public static final int BEYOND = 60;
    private static final int SPAN = Grid.SIZE + 2 * BEYOND;
    static final int[] DX = {1, 1, 0, -1, -1, -1, 0, 1};
    static final int[] DZ = {0, 1, 1, 1, 0, -1, -1, -1};

    private final Terrain terrain;
    /** Lo ya mirado: 1 es tierra y 2, agua. Que dos hilos miren lo mismo no hace dano. */
    private final byte[] known = new byte[SPAN * SPAN];

    Waterway(Terrain terrain) {
        this.terrain = terrain;
    }

    /** Si por una celda pasa un barco pequeno: hay agua en el centro y a los lados. */
    public boolean isOpen(int x, int z) {
        int index = (z - Grid.MIN + BEYOND) * SPAN + x - Grid.MIN + BEYOND;
        if (x < Grid.MIN - BEYOND || z < Grid.MIN - BEYOND || x >= Grid.MAX + BEYOND || z >= Grid.MAX + BEYOND) {
            return false;
        }
        if (known[index] == 0) {
            int cx = (int) Grid.center(x);
            int cz = (int) Grid.center(z);
            known[index] = (byte) (terrain.isWater(cx, cz) && terrain.isWater(cx - 3, cz) && terrain.isWater(cx + 3, cz) && terrain.isWater(cx, cz - 3) && terrain.isWater(cx, cz + 3) ? 2 : 1);
        }
        return known[index] == 2;
    }

    /** Si pasa uno grande: hay agua tambien en todas las de alrededor. */
    public boolean isWide(int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!isOpen(x + dx, z + dz)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Cuanto mas cuesta pasar por una celda: por el medio del cauce se va mejor que pegado a la orilla. */
    private double closeness(int x, int z) {
        int land = 0;
        for (int way = 0; way < 8; way++) {
            land += isOpen(x + DX[way], z + DZ[way]) ? 0 : 1;
        }
        return 1 + land / 8.0;
    }

    /** Por donde se sale del mapa desde una celda: hacia donde, o -1. */
    int outwards(int x, int z) {
        for (int way = 0; way < 8; way += 2) {
            if (Grid.contains(x, z) && !Grid.contains(x + DX[way], z + DZ[way]) && isOpen(x + DX[way], z + DZ[way])) {
                return way;
            }
        }
        return -1;
    }

    /**
     * El camino mas corto por el agua, sin salir del mapa y sin girar de golpe.
     *
     * @param heading hacia donde mira el barco al salir, o -1 si da igual
     * @param big     si es para un barco grande
     * @param barred  por donde no puede pasar
     * @return las celdas, o {@code null} si no se puede
     */
    @Nullable
    List<Integer> path(int from, int heading, boolean big, IntPredicate barred, IntPredicate goal) {
        record Leg(int cell, int heading, double cost) {
        }
        int size = Grid.SIZE * Grid.SIZE * 8;
        double[] costs = new double[size];
        int[] before = new int[size];
        java.util.Arrays.fill(costs, Double.MAX_VALUE);
        PriorityQueue<Leg> queue = new PriorityQueue<>(Comparator.comparingDouble(Leg::cost).thenComparingInt(Leg::cell).thenComparingInt(Leg::heading));
        for (int way = 0; way < 8; way++) {
            if (heading < 0 || way == heading) {
                int state = Grid.index(Road.nodeX(from), Road.nodeZ(from)) * 8 + way;
                costs[state] = 0;
                before[state] = -1;
                queue.add(new Leg(from, way, 0));
            }
        }
        while (!queue.isEmpty()) {
            Leg leg = queue.poll();
            int x = Road.nodeX(leg.cell);
            int z = Road.nodeZ(leg.cell);
            int state = Grid.index(x, z) * 8 + leg.heading;
            if (leg.cost > costs[state]) {
                continue;
            }
            if (goal.test(leg.cell)) {
                List<Integer> cells = new ArrayList<>();
                for (int at = state; at >= 0; at = before[at]) {
                    cells.add(Road.node(Grid.cellX(at / 8), Grid.cellZ(at / 8)));
                }
                return cells.reversed();
            }
            for (int turn = -1; turn <= 1; turn++) {
                int way = Math.floorMod(leg.heading + turn, 8);
                int toX = x + DX[way];
                int toZ = z + DZ[way];
                if (!Grid.contains(toX, toZ) || !(big ? isWide(toX, toZ) : isOpen(toX, toZ)) || barred.test(Road.node(toX, toZ))) {
                    continue;
                }
                double cost = leg.cost + (way % 2 == 0 ? 1 : Math.sqrt(2)) * closeness(toX, toZ) + (turn == 0 ? 0 : 0.05);
                int next = Grid.index(toX, toZ) * 8 + way;
                if (cost < costs[next] - 1e-9) {
                    costs[next] = cost;
                    before[next] = state;
                    queue.add(new Leg(Road.node(toX, toZ), way, cost));
                }
            }
        }
        return null;
    }

    /** Lo que se sigue fuera del mapa, desde la celda por la que se sale, sin contarla. Son celdas con x y z sueltas, que quedan fuera de la cuadricula. */
    public List<int[]> beyond(int exit, boolean big) {
        int x = Road.nodeX(exit);
        int z = Road.nodeZ(exit);
        int way = outwards(x, z);
        if (way < 0) {
            return List.of();
        }
        record Point(int x, int z) {
        }
        record Step(Point at, double cost, double left) {
        }
        Map<Point, Double> costs = new HashMap<>();
        Map<Point, Point> before = new HashMap<>();
        PriorityQueue<Step> queue = new PriorityQueue<>(Comparator.comparingDouble((Step step) -> step.cost + step.left).thenComparingDouble(Step::left).thenComparingInt(step -> step.at.x).thenComparingInt(step -> step.at.z));
        Point start = new Point(x, z);
        costs.put(start, 0.0);
        queue.add(new Step(start, 0, BEYOND));
        Point farthest = start;
        double least = BEYOND;
        while (!queue.isEmpty()) {
            Step step = queue.poll();
            if (step.cost > costs.get(step.at)) {
                continue;
            }
            if (step.left < least) {
                least = step.left;
                farthest = step.at;
            }
            if (step.left <= 1) {
                break;
            }
            for (int turn = 0; turn < 8; turn++) {
                Point next = new Point(step.at.x + DX[turn], step.at.z + DZ[turn]);
                double left = BEYOND - (DX[way] * (next.x - x) + DZ[way] * (next.z - z));
                if (left >= BEYOND || !(big ? isWide(next.x, next.z) : isOpen(next.x, next.z))) {
                    continue;
                }
                double cost = step.cost + (turn % 2 == 0 ? 1 : Math.sqrt(2)) * closeness(next.x, next.z);
                if (cost < costs.getOrDefault(next, Double.MAX_VALUE)) {
                    costs.put(next, cost);
                    before.put(next, step.at);
                    queue.add(new Step(next, cost, left));
                }
            }
        }
        List<int[]> cells = new ArrayList<>();
        for (Point at = farthest; !at.equals(start); at = before.get(at)) {
            cells.add(new int[] {at.x, at.z});
        }
        return cells.reversed();
    }
}
