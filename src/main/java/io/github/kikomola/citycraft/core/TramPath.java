package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Por donde pasa un tranvia, punto a punto, y como lo recorre. En bloques y en segundos. */
final class TramPath {
    /** En cuantos trozos se parte cada curva: de la mitad de un tramo a la mitad del siguiente. */
    static final int PARTS = 8;
    /** Bloques por segundo, y lo que gana o pierde en cada uno. */
    private static final double SPEED = 11;
    private static final double PUSH = 2.5;
    /** Lo que para en una estacion y en un final. */
    static final double WAIT = 3;
    static final double TURN = 5;

    /** Un sitio de la via. */
    record Point(double x, double y, double z) {
    }

    private final List<Point> points = new ArrayList<>();
    private final double[] along;
    /** Donde se queda la cabeza en cada parada, y a que segundo sale de cada una. */
    private final double[] halts;
    private final double[] leaves;
    final double duration;

    /** @param stops las estaciones por las que pasa, sin contar los finales */
    TramPath(RoadNetwork network, List<Trams.Leg> legs, List<Integer> stops) {
        List<Integer> stations = new ArrayList<>();
        Trams.Leg first = legs.getFirst();
        points.add(end(network, first, Trams.side(first, true), -1));
        for (int i = 0; i + 1 < legs.size(); i++) {
            Trams.Leg leg = legs.get(i);
            Trams.Leg next = legs.get(i + 1);
            List<Point> curve = curve(network, leg, Trams.side(leg, i < Trams.CROSSOVER), next, Trams.side(next, i + 1 < Trams.CROSSOVER));
            if (stops.contains(leg.to())) {
                stations.add(points.size() + PARTS / 2);
            }
            points.addAll(i == 0 ? curve : curve.subList(1, curve.size()));
        }
        points.add(end(network, legs.getLast(), Trams.side(legs.getLast(), false), 1));
        along = new double[points.size()];
        for (int i = 1; i < along.length; i++) {
            Point a = points.get(i - 1);
            Point b = points.get(i);
            along[i] = along[i - 1] + Math.hypot(b.x - a.x, b.z - a.z);
        }
        List<Double> places = new ArrayList<>(List.of(Trams.LENGTH));
        for (int station : stations) {
            double place = along[Math.min(station, along.length - 1)] + Trams.LENGTH / 2;
            if (place > places.getLast() + 6 && place < length() - 6) {
                places.add(place);
            }
        }
        places.add(length());
        halts = places.stream().mapToDouble(Double::doubleValue).toArray();
        leaves = new double[halts.length];
        leaves[0] = TURN;
        for (int i = 1; i < halts.length; i++) {
            leaves[i] = leaves[i - 1] + ride(halts[i] - halts[i - 1]) + (i + 1 < halts.length ? WAIT : 0);
        }
        duration = leaves[halts.length - 1];
    }

    double length() {
        return along[along.length - 1];
    }

    /** Lo que dista un nodo del comienzo de un tramo, con su altura. @param way -1 el principio del tramo, 1 el final */
    private static Point end(RoadNetwork network, Trams.Leg leg, double side, int way) {
        Point middle = middle(network, leg, side);
        double[] ahead = leg.way();
        double half = leg.road().length() / 2 * way;
        return new Point(middle.x + ahead[0] * half, network.level(way < 0 ? leg.from() : leg.to()), middle.z + ahead[1] * half);
    }

    private static Point middle(RoadNetwork network, Trams.Leg leg, double side) {
        double[] way = leg.way();
        return new Point(leg.road().worldX(0.5) - way[1] * side, network.height(leg.road(), 0.5), leg.road().worldZ(0.5) + way[0] * side);
    }

    /** La curva de la mitad de un tramo a la mitad del siguiente. */
    static List<Point> curve(RoadNetwork network, Trams.Leg leg, double side, Trams.Leg next, double nextSide) {
        Point from = middle(network, leg, side);
        Point to = middle(network, next, nextSide);
        double[] in = leg.way();
        double[] out = next.way();
        double level = network.level(leg.to());
        double cross = in[0] * out[1] - in[1] * out[0];
        double reach = Math.abs(cross) < 0.1 ? -1 : ((to.x - from.x) * out[1] - (to.z - from.z) * out[0]) / cross;
        double bendX = reach > 0 && reach < 24 ? from.x + in[0] * reach : (from.x + to.x) / 2;
        double bendZ = reach > 0 && reach < 24 ? from.z + in[1] * reach : (from.z + to.z) / 2;
        List<Point> points = new ArrayList<>();
        for (int i = 0; i <= PARTS; i++) {
            double t = (double) i / PARTS;
            double s = 1 - t;
            double y = t < 0.5 ? Noise.lerp(t * 2, from.y, level) : Noise.lerp(t * 2 - 1, level, to.y);
            points.add(new Point(s * s * from.x + 2 * s * t * bendX + t * t * to.x, y, s * s * from.z + 2 * s * t * bendZ + t * t * to.z));
        }
        return points;
    }

    /** El sitio que queda a cierta distancia del principio. */
    Point at(double distance) {
        double place = Math.clamp(distance, 0, length());
        int found = Arrays.binarySearch(along, place);
        int i = found >= 0 ? Math.min(found, along.length - 2) : -found - 2;
        double step = along[i + 1] - along[i];
        double t = step == 0 ? 0 : (place - along[i]) / step;
        Point a = points.get(i);
        Point b = points.get(i + 1);
        return new Point(Noise.lerp(t, a.x, b.x), Noise.lerp(t, a.y, b.y), Noise.lerp(t, a.z, b.z));
    }

    /** Por donde va la cabeza a los tantos segundos de llegar al principio. */
    double head(double seconds) {
        for (int i = 0; i + 1 < halts.length; i++) {
            if (seconds <= leaves[i]) {
                return halts[i];
            }
            double distance = halts[i + 1] - halts[i];
            if (seconds < leaves[i] + ride(distance)) {
                return halts[i] + ridden(distance, seconds - leaves[i]);
            }
        }
        return length();
    }

    /** Lo que se tarda de una parada a otra: acelera, corre y frena. */
    private static double ride(double distance) {
        return distance < SPEED * SPEED / PUSH ? 2 * Math.sqrt(distance / PUSH) : distance / SPEED + SPEED / PUSH;
    }

    private static double ridden(double distance, double seconds) {
        double whole = ride(distance);
        double push = Math.min(SPEED / PUSH, whole / 2);
        if (seconds < push) {
            return PUSH * seconds * seconds / 2;
        }
        if (seconds > whole - push) {
            return distance - PUSH * (whole - seconds) * (whole - seconds) / 2;
        }
        return PUSH * push * push / 2 + PUSH * push * (seconds - push);
    }
}
