package io.github.kikomola.citycraft.core;

import java.util.List;

/**
 * Una linea de autobus, que da vueltas por sus paradas.
 *
 * @param stops las celdas de calle en las que para, en orden
 * @param name  como se llama, o nada si no se le ha puesto nombre
 * @param color cual de sus colores lleva, o -1 si el que le toque
 * @param buses cuantos autobuses tiene
 */
public record BusLine(List<Integer> stops, String name, int color, int buses) {
    public static final int MOST_LINES = 16;
    public static final int MOST_STOPS = 16;
    public static final int MOST_BUSES = 12;
    public static final int NAME_LENGTH = 20;
    public static final int COLORS = 16;
    /** Lo que cuesta poner una parada. */
    public static final int STOP_COST = 150;
    /** Lo que cuesta al dia cada autobus. */
    private static final int BUS_UPKEEP = 60;
    /** Viajeros al dia que lleva cada autobus. */
    private static final int BUS_ROOM = 70;
    /** A cuantas celdas de una parada se va andando. */
    private static final double REACH = 8.5;

    public BusLine {
        stops = List.copyOf(stops);
    }

    /** Una nueva, con un autobus por cada dos paradas. */
    public BusLine(List<Integer> stops) {
        this(stops, "", -1, Math.max(1, (stops.size() + 1) / 2));
    }

    /** Si vale lo que no son sus paradas. */
    boolean isFine() {
        return name.length() <= NAME_LENGTH && name.equals(name.strip()) && color >= -1 && color < COLORS && buses >= 1 && buses <= MOST_BUSES;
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

    /** Si a un edificio le queda a mano una parada. */
    public static boolean reaches(int stop, Building building) {
        return Math.hypot(Road.nodeX(stop) + 0.5 - building.centerX() / Grid.CELL, Road.nodeZ(stop) + 0.5 - building.centerZ() / Grid.CELL) <= REACH;
    }

    /** Si se puede parar en un nodo: en una calle, y no en un paso elevado. */
    public static boolean canStop(RoadNetwork network, int node) {
        return Road.isGround(node) && Grid.contains(Road.nodeX(node), Road.nodeZ(node)) && network.at(node).stream().anyMatch(road -> road.type().street && road.type().hasCars());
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
