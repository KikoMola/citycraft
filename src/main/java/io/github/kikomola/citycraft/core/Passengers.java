package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Quien va en transporte publico. A cada uno se le busca el camino mas corto desde su casa, a pie y con todas las lineas que
 * hagan falta, y segun lo que tarde, lo comodo que sea y lo que cueste, lo coge mas o menos gente. Los tiempos van en la
 * misma medida que en {@link Traffic}: un bloque por una calle son cien.
 */
final class Passengers {
    /** Las celdas que ya no compensa ir en nada. */
    private static final int NEAR = 8;
    /** Lo que cuesta un bloque a pie, y hasta cuantas celdas se anda para cambiar de linea. */
    private static final int WALK = 400;
    private static final double CHANGE = 5.5;
    /** Las lineas que se cogen como mucho en un viaje. */
    private static final int MOST_BOARDINGS = 3;
    /** Los que se pierden de cada cien en cada transbordo, y el precio con el que ya no sube nadie. */
    private static final int CHANGING = 9;
    private static final double DEAR = 260;
    /** Lo que se tarda en aparcar, y lo que se aguanta de mas antes de coger el coche. */
    private static final int PARKING = 3_000;
    private static final double FIT = 1.35;
    private static final double SLOWER = 0.1;
    /** Cuantas paradas cercanas a casa se prueban. */
    private static final int TRIES = 4;
    private static final int NEVER = Integer.MAX_VALUE / 4;

    /**
     * Una linea en marcha.
     *
     * @param legs  lo que se tarda de cada parada a la siguiente; en una que da vueltas, tambien de la ultima a la primera
     * @param loop  si da vueltas, o si va y vuelve por el mismo camino
     * @param share de cada cien a los que les va bien, los que la cogen
     * @param room  viajeros al dia que caben
     * @param waiting lo que se espera de media en la parada
     * @param abroad si su primera parada es fuera de la ciudad
     */
    record Ride(Transit.Mode mode, List<Integer> stops, int[] legs, boolean loop, double share, int room, int waiting, boolean abroad) {
        Ride(Transit.Mode mode, List<Integer> stops, int[] legs, boolean loop, double share, int room, int waiting) {
            this(mode, stops, legs, loop, share, room, waiting, false);
        }

        /** La misma, con el gran intercambiador: la coge mas gente y caben mas. */
        Ride better() {
            return new Ride(mode, stops, legs, loop, share * 1.2, room * 3 / 2, waiting * 2 / 3, abroad);
        }

        int size() {
            return stops.size();
        }

        /** Lo que se tarda entre dos paradas. */
        int time(int from, int to) {
            int sum = 0;
            if (loop) {
                for (int at = from; at != to; at = (at + 1) % legs.length) {
                    sum += legs[at];
                }
                return sum;
            }
            for (int at = Math.min(from, to); at < Math.max(from, to); at++) {
                sum += legs[at];
            }
            return sum;
        }
    }

    /** Lo que va de unas paradas a otras a las que se puede ir andando. */
    private record Change(int stop, int cost) {
    }

    private final List<Ride> rides;
    private final Transit transit;
    /** Todas las paradas de todas las lineas, seguidas, y donde empiezan las de cada una. */
    private final int[] first;
    private final int[] rideOf;
    private final int[] nodes;
    private final List<List<Change>> changes = new ArrayList<>();
    /** Viajeros de cada linea, en centesimas, y los transbordos que hacen. */
    final long[] riders;
    long changed;

    Passengers(List<Ride> rides, Transit transit) {
        this.rides = rides;
        this.transit = transit;
        this.first = new int[rides.size() + 1];
        for (int i = 0; i < rides.size(); i++) {
            first[i + 1] = first[i] + rides.get(i).size();
        }
        int count = first[rides.size()];
        this.rideOf = new int[count];
        this.nodes = new int[count];
        for (int i = 0; i < rides.size(); i++) {
            for (int j = 0; j < rides.get(i).size(); j++) {
                rideOf[first[i] + j] = i;
                nodes[first[i] + j] = rides.get(i).stops().get(j);
            }
        }
        for (int one = 0; one < count; one++) {
            List<Change> near = new ArrayList<>();
            for (int other = 0; other < count; other++) {
                double away = Math.hypot(Road.nodeX(nodes[one]) - Road.nodeX(nodes[other]), Road.nodeZ(nodes[one]) - Road.nodeZ(nodes[other]));
                if (rideOf[one] != rideOf[other] && away <= CHANGE) {
                    near.add(new Change(other, (int) (away * Grid.CELL * WALK)));
                }
            }
            changes.add(near);
        }
        this.riders = new long[rides.size()];
    }

    /**
     * Como llegar a un sitio desde cada parada.
     *
     * @param cost  por vueltas: lo que se tarda subiendose en una parada con ese numero de lineas como mucho
     * @param leave en que parada hay que bajarse
     * @param next  y en cual hay que volver a subirse, o -1 si desde ella ya se va andando
     */
    record Way(int[][] cost, int[][] leave, int[][] next) {
    }

    /** Lo que se anda desde un edificio hasta una parada, o {@link #NEVER} si queda lejos. */
    private int walk(int stop, Building building) {
        if (!BusLine.reaches(nodes[stop], building)) {
            return NEVER;
        }
        return (int) (Math.hypot(Road.nodeX(nodes[stop]) + 0.5 - building.centerX() / Grid.CELL, Road.nodeZ(nodes[stop]) + 0.5 - building.centerZ() / Grid.CELL) * Grid.CELL * WALK);
    }

    Way way(Building place) {
        int[] foot = new int[nodes.length];
        for (int stop = 0; stop < foot.length; stop++) {
            foot[stop] = walk(stop, place);
        }
        return way(foot, false);
    }

    /** Como salir de la ciudad: con llegar a donde acaba una linea que va fuera, ya esta. */
    Way abroad() {
        int[] foot = new int[nodes.length];
        for (int stop = 0; stop < foot.length; stop++) {
            foot[stop] = rides.get(rideOf[stop]).abroad && stop == first[rideOf[stop]] ? 0 : NEVER;
        }
        return way(foot, true);
    }

    /** @param abroad si cuentan los trenes que van fuera */
    private Way way(int[] foot, boolean abroad) {
        int count = nodes.length;
        int[][] cost = new int[MOST_BOARDINGS][];
        int[][] leave = new int[MOST_BOARDINGS][];
        int[][] next = new int[MOST_BOARDINGS][];
        for (int round = 0; round < MOST_BOARDINGS; round++) {
            // Lo que queda al bajarse: andar, o coger otra.
            int[] rest = foot.clone();
            int[] onward = new int[count];
            Arrays.fill(onward, -1);
            for (int stop = 0; round > 0 && stop < count; stop++) {
                for (Change change : changes.get(stop)) {
                    int total = change.cost + cost[round - 1][change.stop];
                    if (total < rest[stop]) {
                        rest[stop] = total;
                        onward[stop] = change.stop;
                    }
                }
            }
            cost[round] = new int[count];
            leave[round] = new int[count];
            next[round] = onward;
            Arrays.fill(cost[round], NEVER);
            for (int ride = 0; ride < rides.size(); ride++) {
                Ride line = rides.get(ride);
                if (line.share <= 0 || line.abroad && !abroad) {
                    continue;
                }
                for (int from = 0; from < line.size(); from++) {
                    for (int to = 0; to < line.size(); to++) {
                        if (from != to && rest[first[ride] + to] < NEVER) {
                            int total = line.waiting + line.time(from, to) + rest[first[ride] + to];
                            if (total < cost[round][first[ride] + from]) {
                                cost[round][first[ride] + from] = total;
                                leave[round][first[ride] + from] = first[ride] + to;
                            }
                        }
                    }
                }
            }
        }
        return new Way(cost, leave, next);
    }

    /**
     * Sube a parte de los que van de un sitio a otro.
     *
     * @param driving lo que se tarda en coche
     * @return cuantos, en centesimas
     */
    long board(Building home, Building place, Way way, int driving, long going) {
        if (Math.hypot(home.centerX() - place.centerX(), home.centerZ() - place.centerZ()) < NEAR * Grid.CELL) {
            return 0;
        }
        return board(home, way, driving, going);
    }

    /** Lo mismo, a donde lleve ese camino. */
    long board(Building home, Way way, int driving, long going) {
        if (nodes.length == 0 || going == 0) {
            return 0;
        }
        int[] last = way.cost[MOST_BOARDINGS - 1];
        List<Integer> near = new ArrayList<>();
        int[] total = new int[nodes.length];
        for (int stop = 0; stop < nodes.length; stop++) {
            int foot = last[stop] >= NEVER ? NEVER : walk(stop, home);
            total[stop] = foot >= NEVER ? NEVER : foot + last[stop];
            if (total[stop] < NEVER) {
                near.add(stop);
            }
        }
        near.sort(Comparator.<Integer>comparingInt(stop -> total[stop]).thenComparingInt(stop -> stop));
        for (int i = 0; i < Math.min(TRIES, near.size()); i++) {
            long aboard = board(way, near.get(i), total[near.get(i)], driving, going);
            if (aboard > 0) {
                return aboard;
            }
        }
        return 0;
    }

    private long board(Way way, int start, int total, int driving, long going) {
        List<Integer> used = new ArrayList<>();
        double comfort = 0;
        double riding = 0;
        int fare = 0;
        long room = Long.MAX_VALUE;
        int stop = start;
        for (int round = MOST_BOARDINGS - 1; round >= 0 && stop >= 0; round--) {
            int ride = rideOf[stop];
            Ride line = rides.get(ride);
            int off = way.leave[round][stop];
            double time = line.time(stop - first[ride], off - first[ride]);
            comfort += line.share * time;
            riding += time;
            fare += transit.fare(line.mode);
            room = Math.min(room, line.room * 100L - riders[ride]);
            used.add(ride);
            stop = way.next[round][off];
        }
        double share = comfort / Math.max(1, riding) - CHANGING * (used.size() - 1);
        double slow = Math.clamp(FIT - SLOWER * total / (driving + PARKING), 0.1, 1.25);
        long aboard = Math.min(Math.max(0, room), (long) (going * Math.max(0, share) * slow * Math.max(0, 1 - fare / DEAR) / 100));
        used.forEach(ride -> riders[ride] += aboard);
        changed += aboard * (used.size() - 1);
        return aboard;
    }

    /** Sube a los que vienen de fuera por una linea, hasta que se llena. @return cuantos, en centesimas */
    long arrive(int ride, long wanted) {
        long aboard = Math.clamp(rides.get(ride).room * 100L - riders[ride], 0, wanted);
        riders[ride] += aboard;
        return aboard;
    }

    /** Lo que se saca al dia de los billetes, que se pagan a la ida y a la vuelta. */
    int income() {
        long sum = 0;
        for (int i = 0; i < rides.size(); i++) {
            sum += riders[i] * 2 * transit.fare(rides.get(i).mode);
        }
        return (int) (sum / 10_000);
    }
}
