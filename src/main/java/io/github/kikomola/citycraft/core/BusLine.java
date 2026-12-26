package io.github.kikomola.citycraft.core;

import java.util.List;

/**
 * Una linea de autobus, que da vueltas por sus paradas.
 *
 * @param stops las celdas de calle en las que para, en orden
 */
public record BusLine(List<Integer> stops) {
    public static final int MOST_LINES = 8;
    public static final int MOST_STOPS = 12;
    /** Lo que cuesta poner una parada. */
    public static final int STOP_COST = 150;
    /** Lo que cuesta al mes cada autobus. */
    private static final int BUS_UPKEEP = 120;
    /** Viajeros al dia que lleva cada autobus. */
    private static final int BUS_ROOM = 70;
    /** A cuantas celdas de una parada se va andando. */
    private static final double REACH = 8.5;

    public BusLine {
        stops = List.copyOf(stops);
    }

    /** Uno por cada dos paradas. */
    public int buses() {
        return (stops.size() + 1) / 2;
    }

    public int upkeep() {
        return buses() * BUS_UPKEEP;
    }

    int room() {
        return buses() * BUS_ROOM;
    }

    public static long cost(int stops) {
        return (long) stops * STOP_COST;
    }

    /** Si alguna parada queda cerca de un edificio. */
    boolean serves(Building building) {
        return stops.stream().anyMatch(stop -> reaches(stop, building));
    }

    /** Si a un edificio le queda a mano una parada. */
    public static boolean reaches(int stop, Building building) {
        return Math.hypot(Road.nodeX(stop) + 0.5 - building.centerX() / Grid.CELL, Road.nodeZ(stop) + 0.5 - building.centerZ() / Grid.CELL) <= REACH;
    }

    /** Si se puede parar en un nodo: en una calle, y no en un paso elevado. */
    public static boolean canStop(RoadNetwork network, int node) {
        return !Road.isUp(node) && Grid.contains(Road.nodeX(node), Road.nodeZ(node)) && network.at(node).stream().anyMatch(road -> road.type().street);
    }

    boolean isValid(RoadNetwork network) {
        if (stops.size() < 2 || stops.size() > MOST_STOPS || !stops.stream().allMatch(stop -> canStop(network, stop))) {
            return false;
        }
        for (int i = 0; i < stops.size(); i++) {
            if (stops.get(i).equals(stops.get((i + 1) % stops.size()))) {
                return false;
            }
        }
        return true;
    }
}
