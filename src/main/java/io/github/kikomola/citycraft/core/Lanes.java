package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Los carriles en un cruce. Cada brazo se nombra por hacia donde sale del cruce, de 0 a 7: este, sureste, sur... Y cada
 * carril de un sentido, de izquierda a derecha.
 */
public final class Lanes {
    public static final int ARMS = 8;
    private static final int[] DX = {1, 1, 0, -1, -1, -1, 0, 1};
    private static final int[] DZ = {0, 1, 1, 1, 0, -1, -1, -1};

    private Lanes() {
    }

    /** Lleva un carril de un brazo a uno de otro. */
    public static int link(int fromArm, int fromLane, int toArm, int toLane) {
        return fromArm << 7 | fromLane << 5 | toArm << 2 | toLane;
    }

    public static int fromArm(int link) {
        return link >> 7;
    }

    public static int fromLane(int link) {
        return link >> 5 & 3;
    }

    public static int toArm(int link) {
        return link >> 2 & 7;
    }

    public static int toLane(int link) {
        return link & 3;
    }

    /** Hacia donde sale de un nodo un tramo que lo toca. */
    public static int arm(Road road, int node) {
        return road.start() == node ? road.direction() : road.direction() + 4;
    }

    /** Cuantos carriles llegan a un nodo por un tramo, sin contar el del autobus ni las bicis. */
    public static int arriving(Road road, int node) {
        return Traffic.allows(road, road.end() == node) ? road.type().lanes().length : 0;
    }

    /** Y cuantos salen. */
    public static int leaving(Road road, int node) {
        return Traffic.allows(road, road.start() == node) ? road.type().lanes().length : 0;
    }

    /** Si se puede decidir algo en un nodo: hay al menos dos caminos, o cambian los carriles. */
    public static boolean isOpen(RoadNetwork network, int node) {
        List<Road> here = network.at(node);
        return here.stream().noneMatch(road -> road.type().ring > 0) && here.stream().filter(road -> road.type().hasCars()).count() > 1
                && (here.size() > 2 || network.isJunction(node)) && here.stream().allMatch(City::canDemolish);
    }

    /** Lo que se gira al ir de un brazo a otro, en octavos de vuelta: negativo a la izquierda, 0 recto, positivo a la derecha. */
    public static int turn(int fromArm, int toArm) {
        int heading = (fromArm + 4) % ARMS; // hacia donde se va al llegar
        return Math.floorMod(toArm - heading + 3, ARMS) - 3;
    }

    /** Todas las uniones que se pueden hacer: a la autopista no se le cruza la mediana, y no se da la vuelta. */
    public static Set<Integer> possible(RoadNetwork network, int node) {
        Set<Integer> all = new HashSet<>();
        for (Road from : network.at(node)) {
            for (Road to : network.at(node)) {
                if (joins(network, node, from, to)) {
                    for (int i = 0; i < arriving(from, node); i++) {
                        for (int j = 0; j < leaving(to, node); j++) {
                            all.add(link(arm(from, node), i, arm(to, node), j));
                        }
                    }
                }
            }
        }
        return all;
    }

    private static boolean joins(RoadNetwork network, int node, Road from, Road to) {
        return from != to && arriving(from, node) > 0 && leaving(to, node) > 0 && Traffic.canTurn(network, from, from.end() == node, to, to.start() == node);
    }

    /**
     * Lo normal: el carril de la izquierda gira a la izquierda y sigue recto, el de la derecha gira a la derecha y sigue recto,
     * y los de en medio siguen recto.
     */
    public static Set<Integer> normal(RoadNetwork network, int node) {
        Set<Integer> links = new HashSet<>();
        for (Road from : network.at(node)) {
            int count = arriving(from, node);
            int arm = arm(from, node);
            List<Road> ways = network.at(node).stream().filter(to -> joins(network, node, from, to)).sorted(Comparator.comparingInt(to -> turn(arm, arm(to, node)))).toList();
            if (ways.isEmpty()) {
                continue;
            }
            // Recto es lo que menos gira, si no gira mucho.
            Road ahead = ways.stream().min(Comparator.comparingInt(to -> Math.abs(turn(arm, arm(to, node))))).filter(to -> Math.abs(turn(arm, arm(to, node))) <= 1).orElse(null);
            int at = ahead == null ? 0 : turn(arm, arm(ahead, node));
            boolean left = ways.stream().anyMatch(to -> to != ahead && turn(arm, arm(to, node)) < at);
            boolean right = ways.stream().anyMatch(to -> to != ahead && turn(arm, arm(to, node)) > at);
            for (Road to : ways) {
                List<Integer> mine = new ArrayList<>();
                int side = to == ahead ? 0 : Integer.signum(turn(arm, arm(to, node)) - at);
                for (int lane = 0; lane < count; lane++) {
                    boolean first = lane == 0;
                    boolean last = lane == count - 1;
                    if (side == 0 || side < 0 && (first || ahead == null && (!right || !last)) || side > 0 && (last || ahead == null && (!left || !first))) {
                        mine.add(lane);
                    }
                }
                spread(links, arm, mine, arm(to, node), leaving(to, node), side, from.type() == RoadType.RAMP);
            }
        }
        return links;
    }

    /** Reparte unos carriles de entrada entre los de salida, sin que se crucen. Si sobran de salida, se abren hacia el lado del giro contrario. */
    private static void spread(Set<Integer> links, int arm, List<Integer> mine, int toArm, int count, int side, boolean ramp) {
        int size = mine.size();
        for (int i = 0; i < size; i++) {
            if (ramp) {
                links.add(link(arm, mine.get(i), toArm, count - 1)); // de una rampa se entra por la derecha
            } else if (size >= count) {
                links.add(link(arm, mine.get(i), toArm, side > 0 ? Math.max(0, count - size + i) : Math.min(i, count - 1)));
            } else if (side > 0) {
                int to = count - size + i;
                for (int lane = i == 0 ? 0 : to; lane <= to; lane++) {
                    links.add(link(arm, mine.get(i), toArm, lane));
                }
            } else {
                for (int lane = i; lane <= (i == size - 1 ? count - 1 : i); lane++) {
                    links.add(link(arm, mine.get(i), toArm, lane));
                }
            }
        }
    }

    /**
     * Un carril para cada cosa: el de fuera, si por su lado se gira, solo gira, y los demas siguen recto y se reparten entre
     * todos los de despues. Con dos carriles y giros a los dos lados, el de la izquierda hace las dos cosas.
     */
    public static Set<Integer> apart(RoadNetwork network, int node) {
        Set<Integer> links = new HashSet<>(normal(network, node));
        for (Road from : network.at(node)) {
            int arm = arm(from, node);
            int count = arriving(from, node);
            Road ahead = road(network, node, (arm + 4) % ARMS);
            boolean left = links.stream().anyMatch(link -> fromArm(link) == arm && turn(arm, toArm(link)) < 0);
            boolean right = links.stream().anyMatch(link -> fromArm(link) == arm && turn(arm, toArm(link)) > 0);
            if (count < 2 || ahead == null || !joins(network, node, from, ahead) || !left && !right) {
                continue;
            }
            int first = left && (count > 2 || !right) ? 1 : 0;
            int last = right ? count - 2 : count - 1;
            List<Integer> mine = new ArrayList<>();
            for (int lane = first; lane <= last; lane++) {
                mine.add(lane);
            }
            links.removeIf(link -> fromArm(link) == arm && toArm(link) == arm(ahead, node));
            spread(links, arm, mine, arm(ahead, node), leaving(ahead, node), 0, false);
        }
        return links;
    }

    /** El tramo de un brazo. */
    public static Road road(RoadNetwork network, int node, int arm) {
        return network.at(node).stream().filter(road -> arm(road, node) == arm).findFirst().orElse(null);
    }

    public static int dx(int arm) {
        return DX[arm];
    }

    public static int dz(int arm) {
        return DZ[arm];
    }
}
