package io.github.kikomola.citycraft.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Metro;
import io.github.kikomola.citycraft.core.Rail;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.RoadNetwork;
import net.minecraft.world.phys.Vec3;

/** Los trenes que se ven. Van y vienen por su linea, paran en sus estaciones y se esperan unos a otros. */
final class Trains {
    /** Bloques por segundo a los que van, y lo que ganan y pierden cada segundo. */
    private static final double CRUISE = 24;
    private static final double GAIN = 4;
    private static final double BRAKE = 6;
    /** Los segundos que paran. */
    private static final double DWELL = 5;
    /** Lo que mide un vagon, lo que hay de uno a otro y medio tren. */
    private static final double CAR = 10;
    private static final double STEP = 10.5;
    private static final double HALF = STEP + CAR / 2;
    /** Lo que se aparta cada via del eje. */
    private static final double TRACK = 2;
    /** Lo que sigue la via, sobre el papel, mas alla de cada punta. */
    private static final double SPARE = 24;
    /** Desde donde y hasta donde pasa a la otra via al salir de una punta. */
    private static final double SWITCH_FROM = 20;
    private static final double SWITCH_TO = 48;
    /** A cuantos bloques de una punta ocupada espera el siguiente. */
    private static final double HOLD = 82;
    /** Los segundos que aguanta un tren detras de otro, y los que sigue despues sin mirar. */
    private static final double PATIENCE = 25;
    private static final double PUSH = 8;
    /** Cuantos de fuera se ven por cada salida. */
    private static final int REGIONALS = 2;
    private static final int REGIONAL = 0xC9CDD2;

    /** Un recorrido sin dar la vuelta, ya por su via: donde esta a cada bloque, y donde para. */
    private static final class Run {
        private final double[] x;
        private final double[] y;
        private final double[] z;
        private final double[] at;
        private final double[] stops;

        /**
         * @param cells   las celdas, en el orden en que se pasa
         * @param stopped cuales de ellas son paradas; la primera y la ultima lo son siempre
         */
        Run(RoadNetwork network, List<Integer> cells, List<Integer> stopped) {
            List<double[]> points = new ArrayList<>();
            List<Integer> marks = new ArrayList<>();
            int last = cells.size() - 1;
            Vec3 first = center(network, cells.get(0));
            Vec3 end = center(network, cells.get(last));
            Vec3 in = center(network, cells.get(1)).subtract(first).multiply(1, 0, 1).normalize();
            Vec3 out = end.subtract(center(network, cells.get(last - 1))).multiply(1, 0, 1).normalize();
            line(points, first.subtract(in.scale(SPARE)), first);
            marks.add(points.size() - 1);
            for (int i = 1; i < last; i++) {
                Vec3 node = center(network, cells.get(i));
                Vec3 from = center(network, cells.get(i - 1)).lerp(node, 0.5);
                Vec3 to = node.lerp(center(network, cells.get(i + 1)), 0.5);
                line(points, vec(points.getLast()), from);
                for (int step = 1; step <= 8; step++) {
                    double t = step / 8.0;
                    Vec3 now = from.lerp(node, t).lerp(node.lerp(to, t), t);
                    points.add(new double[] {now.x, t < 0.5 ? from.y + (node.y - from.y) * 2 * t : node.y + (to.y - node.y) * (2 * t - 1), now.z});
                    if (step == 4 && stopped.contains(i)) {
                        marks.add(points.size() - 1);
                    }
                }
            }
            line(points, vec(points.getLast()), end);
            marks.add(points.size() - 1);
            line(points, end, end.add(out.scale(SPARE)));
            int count = points.size();
            x = new double[count];
            y = new double[count];
            z = new double[count];
            at = new double[count];
            for (int i = 1; i < count; i++) {
                at[i] = at[i - 1] + Math.hypot(points.get(i)[0] - points.get(i - 1)[0], points.get(i)[2] - points.get(i - 1)[2]);
            }
            for (int i = 0; i < count; i++) {
                double[] before = points.get(Math.max(0, i - 1));
                double[] after = points.get(Math.min(count - 1, i + 1));
                double length = Math.max(1e-6, Math.hypot(after[0] - before[0], after[2] - before[2]));
                double done = Math.clamp((at[i] - at[marks.getFirst()] - SWITCH_FROM) / (SWITCH_TO - SWITCH_FROM), 0, 1);
                double side = TRACK * (2 * done * done * (3 - 2 * done) - 1);
                x[i] = points.get(i)[0] - (after[2] - before[2]) / length * side;
                y[i] = points.get(i)[1] + 1.05;
                z[i] = points.get(i)[2] + (after[0] - before[0]) / length * side;
            }
            stops = marks.stream().mapToDouble(mark -> at[mark]).toArray();
        }

        private static Vec3 vec(double[] point) {
            return new Vec3(point[0], point[1], point[2]);
        }

        private static Vec3 center(RoadNetwork network, int node) {
            return new Vec3(Grid.center(Road.nodeX(node)), network.level(node), Grid.center(Road.nodeZ(node)));
        }

        /** Una recta a trozos de dos bloques, para que el cambio de via salga curvo. */
        private static void line(List<double[]> points, Vec3 from, Vec3 to) {
            int parts = (int) Math.ceil(Math.hypot(to.x - from.x, to.z - from.z) / 2);
            for (int i = points.isEmpty() ? 0 : 1; i <= parts; i++) {
                Vec3 now = parts == 0 ? to : from.lerp(to, (double) i / parts);
                points.add(new double[] {now.x, now.y, now.z});
            }
        }

        Vec3 point(double blocks) {
            int i = Arrays.binarySearch(at, Math.clamp(blocks, 0, at[at.length - 1]));
            i = i >= 0 ? Math.min(i, at.length - 2) : Math.clamp(-i - 2, 0, at.length - 2);
            double t = at[i + 1] == at[i] ? 0 : Math.clamp((blocks - at[i]) / (at[i + 1] - at[i]), 0, 1);
            return new Vec3(x[i] + (x[i + 1] - x[i]) * t, y[i] + (y[i + 1] - y[i]) * t, z[i] + (z[i + 1] - z[i]) * t);
        }

        double end() {
            return stops[stops.length - 1];
        }
    }

    /** Lo que hace una linea sin parar: la ida y la vuelta. @param freight si lleva mercancias */
    private record Service(Metro.Route route, int count, int color, boolean freight, List<Run> runs) {
    }

    private static final class Train {
        private final Service service;
        private int run;
        /** La parada a la que va. */
        private int next;
        private double at;
        private double speed;
        private double wait;
        /** Los segundos que lleva parado por culpa de otro. */
        private double waited;
        /** Los extremos de sus vagones: x, y, z de atras y de delante. */
        private final Vec3[] backs = new Vec3[3];
        private final Vec3[] fronts = new Vec3[3];

        Train(Service service, int run, int stop, double wait) {
            this.service = service;
            this.run = run;
            this.next = stop + 1;
            this.wait = wait;
            this.at = run().stops[stop];
            place();
        }

        Run run() {
            return service.runs.get(run);
        }

        private void place() {
            for (int car = 0; car < 3; car++) {
                double middle = at + (1 - car) * STEP;
                backs[car] = run().point(middle - CAR / 2);
                fronts[car] = run().point(middle + CAR / 2);
            }
        }

        /** Lo que dista un punto de su vagon mas cercano, o mucho si va a otra altura. */
        double distance(Vec3 point) {
            double least = Double.MAX_VALUE;
            for (int car = 0; car < 3; car++) {
                double dx = fronts[car].x - backs[car].x;
                double dz = fronts[car].z - backs[car].z;
                double t = Math.clamp(((point.x - backs[car].x) * dx + (point.z - backs[car].z) * dz) / Math.max(1e-6, dx * dx + dz * dz), 0, 1);
                if (Math.abs(backs[car].y + (fronts[car].y - backs[car].y) * t - point.y) < 4) {
                    least = Math.min(least, Math.hypot(backs[car].x + dx * t - point.x, backs[car].z + dz * t - point.z));
                }
            }
            return least;
        }

        /** Los bloques libres que tiene por delante hasta otro tren, mirando solo hasta donde le hace falta para frenar. */
        double until(Train other) {
            double reach = speed * speed / (2 * BRAKE) + 10;
            if (other.fronts[1].distanceTo(fronts[0]) > reach + 3 * CAR) {
                return Double.MAX_VALUE;
            }
            for (double ahead = 2; ahead <= reach; ahead += 3) {
                if (at + HALF + ahead < run().end() + HALF + 1 && other.distance(run().point(at + HALF + ahead)) < 2.8) {
                    return ahead - 4;
                }
            }
            return Double.MAX_VALUE;
        }

        /** Donde esta dando la vuelta, o a punto de hacerlo, o {@code null}. */
        @Nullable
        private Vec3 turn() {
            return at < run().stops[0] + SWITCH_TO + HALF ? run().point(run().stops[0]) : left() < HOLD ? run().point(run().end()) : null;
        }

        /** Lo que le queda hasta el final, o mucho si antes para en otro sitio. */
        private double left() {
            return next == run().stops.length - 1 ? run().end() - at : Double.MAX_VALUE;
        }

        /** Los bloques que puede avanzar sin acercarse a donde otro da la vuelta, que al salir cambia de via y le hace falta sitio. */
        double holds(Train other) {
            Vec3 turn = other.turn();
            if (turn == null || other.at >= other.run().stops[0] + SWITCH_TO + HALF && other.left() > left()) {
                return Double.MAX_VALUE;
            }
            for (double ahead = HOLD; ahead <= HOLD + 60 && at + ahead <= run().end(); ahead += 6) {
                if (run().point(at + ahead).distanceTo(turn) < 7) {
                    return ahead - HOLD;
                }
            }
            return Double.MAX_VALUE;
        }

        /** Si lleva mucho esperando: varios trenes se pueden estorbar en corro, y entonces uno sigue aunque pise a otro. */
        boolean isFedUp(double seconds, double room) {
            if (wait > 0 || room > 3) {
                waited = waited > PATIENCE ? waited : 0;
            } else {
                waited += seconds;
            }
            if (waited > PATIENCE) {
                waited += seconds;
                if (waited > PATIENCE + PUSH) {
                    waited = 0;
                }
                return waited > 0;
            }
            return false;
        }

        void move(double seconds, double room) {
            if (wait > 0) {
                wait -= seconds;
                speed = 0;
                return;
            }
            double left = run().stops[next] - at;
            double wanted = Math.min(CRUISE, Math.sqrt(2 * BRAKE * Math.max(0, Math.min(left, room))));
            speed = wanted < speed ? wanted : Math.min(wanted, speed + GAIN * seconds);
            at += Math.min(Math.max(left, 0), speed * seconds);
            if (left < 0.15) {
                at = run().stops[next];
                wait = DWELL;
                speed = 0;
                if (++next == run().stops.length) {
                    run = (run + 1) % service.runs.size();
                    next = 1;
                    at = run().stops[0];
                }
            }
            place();
        }
    }

    private List<Service> services = List.of();
    private final List<Train> trains = new ArrayList<>();

    /** Pone en marcha los que falten. Los de una linea que sigue igual no se tocan. */
    void deploy(City city) {
        List<Service> now = new ArrayList<>();
        Rail rail = city.rail();
        for (int i = 0; i < rail.lines().size(); i++) {
            Metro.Route route = rail.route(city.roads(), rail.lines().get(i).stops());
            if (route != null) {
                now.add(service(city.roads(), route, rail.lines().get(i).trains(), TrainTool.color(rail, i), false));
            }
        }
        for (Rail.Regional regional : rail.regionals(city.roads())) {
            now.add(service(city.roads(), regional.route(), REGIONALS, REGIONAL, false));
        }
        for (Rail.Regional cargo : rail.freights(city.roads())) {
            now.add(service(city.roads(), cargo.route(), 1, cargo.station(), true));
        }
        services = now;
        trains.removeIf(train -> !services.contains(train.service));
        for (Service service : services) {
            if (trains.stream().noneMatch(train -> train.service == service)) {
                int[] places = service.runs.stream().mapToInt(run -> run.stops.length - 1).toArray();
                int all = Arrays.stream(places).sum();
                int count = Math.min(service.count, all);
                for (int i = 0; i < count; i++) {
                    // Si ahi ya hay otro, en la parada siguiente que este libre.
                    for (int skip = 0; skip < all; skip++) {
                        int place = (i * all / count + skip) % all;
                        int run = 0;
                        while (place >= places[run]) {
                            place -= places[run++];
                        }
                        Train train = new Train(service, run, place, DWELL * (0.3 + 0.7 * i / count));
                        if (trains.stream().noneMatch(other -> other.distance(train.fronts[1]) < 3)) {
                            trains.add(train);
                            break;
                        }
                    }
                }
            }
        }
    }

    /** El mismo de antes si no ha cambiado nada. */
    private Service service(RoadNetwork network, Metro.Route route, int count, int color, boolean freight) {
        for (Service old : services) {
            if (old.route.equals(route) && old.count == count && old.color == color && old.freight == freight) {
                return old;
            }
        }
        List<Run> runs = new ArrayList<>(runs(network, route.cells(), route.stops()));
        List<Integer> back = new ArrayList<>(route.cells());
        Collections.reverse(back);
        runs.addAll(runs(network, back, route.stops().stream().map(stop -> back.size() - 1 - stop).toList()));
        return new Service(route, count, color, freight, runs);
    }

    /** Parte un recorrido donde el tren da la vuelta. */
    private static List<Run> runs(RoadNetwork network, List<Integer> cells, List<Integer> stops) {
        List<Run> runs = new ArrayList<>();
        int from = 0;
        for (int i = 1; i < cells.size(); i++) {
            if (i == cells.size() - 1 || cells.get(i - 1).equals(cells.get(i + 1))) {
                int start = from;
                int end = i;
                runs.add(new Run(network, cells.subList(start, end + 1), new HashSet<>(stops).stream().filter(stop -> stop > start && stop < end).map(stop -> stop - start).toList()));
                from = i;
            }
        }
        return runs;
    }

    /** @param seconds los que han pasado para la ciudad */
    void move(double seconds) {
        for (int i = 0; i < trains.size(); i++) {
            Train train = trains.get(i);
            double room = Double.MAX_VALUE;
            for (int j = 0; j < trains.size(); j++) {
                Train other = trains.get(j);
                if (i == j) {
                    continue;
                }
                double until = train.until(other);
                // Si se estorban los dos, pasa uno de ellos.
                if (until < Double.MAX_VALUE && !(i < j && other.until(train) < Double.MAX_VALUE)) {
                    room = Math.min(room, Math.max(0, until));
                }
                room = Math.min(room, train.holds(other));
            }
            train.move(seconds, train.isFedUp(seconds, room) ? Double.MAX_VALUE : room);
        }
    }

    /** Donde esta la mitad de cada vagon de cada tren. */
    List<List<Vec3>> cars() {
        return trains.stream().map(train -> List.of(train.backs[0].lerp(train.fronts[0], 0.5), train.backs[1].lerp(train.fronts[1], 0.5), train.backs[2].lerp(train.fronts[2], 0.5))).toList();
    }

    void draw(VertexConsumer out, Vec3 eye) {
        for (Train train : trains) {
            for (int car = 0; car < 3; car++) {
                Vec3 way = train.fronts[car].subtract(train.backs[car]);
                Vec3 at = train.backs[car].lerp(train.fronts[car], 0.5).subtract(eye);
                if (train.service.freight) {
                    // De vuelta lleva otra carga.
                    Vehicle.freight(out, at, way.multiply(1, 0, 1).normalize(), way.y / CAR, car, train.service.color + train.run);
                } else {
                    Vehicle.train(out, at, way.multiply(1, 0, 1).normalize(), way.y / CAR, car, train.service.color);
                }
            }
        }
    }

    void drawLights(VertexConsumer out, Vec3 eye, float night) {
        for (Train train : trains) {
            for (int car = 0; car < 3; car += 2) {
                Vec3 way = train.fronts[car].subtract(train.backs[car]).multiply(1, 0, 1).normalize().scale(car == 0 ? 1 : -1);
                Vehicle.lights(out, train.backs[car].lerp(train.fronts[car], 0.5).subtract(eye), way, 0, CAR / 2, night, car == 0);
            }
        }
    }
}
