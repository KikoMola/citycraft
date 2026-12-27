package io.github.kikomola.citycraft.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeMap;

/**
 * Los tranvias. Las lineas no se trazan: hay una entre cada dos finales que se unen por la via sin pasar por otro. Tampoco
 * se guardan. Los que comparten finales forman una ronda, que recorren todos con el mismo horario y separados: el horario se
 * prueba entero de antemano, y se ponen tantos tranvias como quepan sin que se encuentren dos, que en via unica no pueden
 * cruzarse.
 */
public final class Trams {
    public static final Trams NONE = new Trams(List.of(), List.of());
    public static final int MOST_LINES = 8;
    public static final int MOST_STATIONS = 40;
    public static final int END_COST = 1_500;
    public static final int STATION_COST = 600;
    /** Lo que cuesta al dia cada tranvia y cada estacion. */
    private static final int TRAM_UPKEEP = 175;
    private static final int STATION_UPKEEP = 20;
    /** Viajeros al dia que lleva cada uno: mas que tres autobuses. */
    private static final int ROOM = 240;

    /** Lo que mide un tranvia, y a cuanto de la cabeza queda el centro de cada uno de sus tres modulos. */
    public static final double LENGTH = 19;
    private static final double[] MODULES = {3.2, 9.5, 15.8};
    /** Media distancia entre los ejes de un modulo. */
    private static final double AXLE = 2.2;
    /** Los tramos que van por la via contraria al salir de un final, hasta el cambio de aguja. */
    static final int CROSSOVER = 3;
    /** Los tramos que tiene que haber por lo menos entre dos finales. */
    public static final int LEAST_LEGS = 6;
    private static final int MOST_TRAMS = 6;
    /** Segundos que pasan por lo menos entre un tranvia y otro. */
    private static final double HEADWAY = 25;
    /** Si dos tranvias se acercan mas que esto, chocan. Por la via doble pasan a 3,4. */
    private static final double CLEAR = 2.7;

    /** Un tramo de via recorrido en un sentido. */
    public record Leg(Road road, boolean forward) {
        int from() {
            return forward ? road.start() : road.end();
        }

        int to() {
            return forward ? road.end() : road.start();
        }

        Leg back() {
            return new Leg(road, !forward);
        }

        /** Hacia donde va, con largo 1. */
        double[] way() {
            double sign = (forward ? 1 : -1) / road.length();
            return new double[] {(road.worldX(1) - road.worldX(0)) * sign, (road.worldZ(1) - road.worldZ(0)) * sign};
        }
    }

    /**
     * Una linea.
     *
     * @param stops las celdas de sus estaciones, en orden, con los dos finales
     */
    public record Line(List<Leg> legs, List<Integer> stops) {
    }

    /** Un modulo de un tranvia: donde esta, hacia donde mira y lo que sube por bloque. */
    public record Module(double x, double y, double z, double dx, double dz, double slope) {
    }

    /** Un viaje de un final a otro. */
    private record Run(int line, List<Leg> legs, TramPath path) {
        /** El final del que sale y por que tramo: dos tranvias pueden acabar en el mismo por lados distintos. */
        long start() {
            return terminal(legs.getFirst().from(), legs.getFirst().road());
        }

        long end() {
            return terminal(legs.getLast().to(), legs.getLast().road());
        }

        private static long terminal(int node, Road road) {
            return (long) node << 32 | road.key();
        }
    }

    /** Unas lineas que se recorren una detras de otra, sin fin. */
    private static final class Round {
        final List<Run> runs;
        final double[] starts;
        final double period;
        /** Cuanto va adelantado cada tranvia. */
        double[] offsets = {0};

        Round(List<Run> runs) {
            this.runs = runs;
            starts = new double[runs.size()];
            double time = 0;
            for (int i = 0; i < starts.length; i++) {
                starts[i] = time;
                time += runs.get(i).path.duration;
            }
            period = time;
        }

        List<Module> at(double seconds) {
            double time = seconds - Math.floor(seconds / period) * period;
            int run = starts.length - 1;
            while (run > 0 && starts[run] > time) {
                run--;
            }
            TramPath path = runs.get(run).path;
            double head = path.head(time - starts[run]);
            List<Module> modules = new ArrayList<>(MODULES.length);
            for (double back : MODULES) {
                TramPath.Point front = path.at(head - back + AXLE);
                TramPath.Point rear = path.at(head - back - AXLE);
                double long_ = Math.max(0.1, Math.hypot(front.x() - rear.x(), front.z() - rear.z()));
                modules.add(new Module((front.x() + rear.x()) / 2, (front.y() + rear.y()) / 2, (front.z() + rear.z()) / 2,
                        (front.x() - rear.x()) / long_, (front.z() - rear.z()) / long_, (front.y() - rear.y()) / long_));
            }
            return modules;
        }

        /** Pone tantos tranvias como quepan sin que se encuentren. */
        void fill() {
            int steps = (int) Math.ceil(period / 0.4);
            List<List<Module>> table = new ArrayList<>(steps);
            for (int i = 0; i < steps; i++) {
                table.add(at(i * period / steps));
            }
            // Que dos tranvias separados asi no se tocan nunca.
            boolean[] fine = new boolean[steps];
            for (int apart = 1; apart <= steps / 2; apart++) {
                fine[apart] = true;
                for (int i = 0; i < steps && fine[apart]; i++) {
                    fine[apart] = !touch(table.get(i), table.get((i + apart) % steps));
                }
                fine[steps - apart] = fine[apart];
            }
            for (int count = (int) Math.min(MOST_TRAMS, period / HEADWAY); count > 1; count--) {
                int[] places = spread(fine, count, steps);
                if (places != null) {
                    offsets = new double[count];
                    for (int i = 0; i < count; i++) {
                        offsets[i] = places[i] * period / steps;
                    }
                    return;
                }
            }
        }

        /** Reparte los tranvias lo mas por igual que se puede. @return donde va cada uno, o {@code null} si no caben */
        private static int[] spread(boolean[] fine, int count, int steps) {
            int[] places = new int[count];
            for (int i = 1; i < count; i++) {
                int ideal = steps * i / count;
                int room = steps / count / 2;
                int found = -1;
                for (int aside = 0; aside <= room && found < 0; aside++) {
                    for (int place : new int[] {ideal + aside, ideal - aside}) {
                        boolean good = place > 0 && place < steps;
                        for (int j = 0; j < i && good; j++) {
                            good = fine[Math.floorMod(place - places[j], steps)];
                        }
                        if (good && found < 0) {
                            found = place;
                        }
                    }
                }
                if (found < 0) {
                    return null;
                }
                places[i] = found;
            }
            return places;
        }

        private static boolean touch(List<Module> one, List<Module> other) {
            if (Math.hypot(one.get(1).x - other.get(1).x, one.get(1).z - other.get(1).z) > LENGTH + 4) {
                return false;
            }
            for (Module a : one) {
                for (Module b : other) {
                    for (int i = -1; i <= 1; i++) {
                        for (int j = -1; j <= 1; j++) {
                            if (Math.hypot(a.x + a.dx * i * 2.5 - b.x - b.dx * j * 2.5, a.z + a.dz * i * 2.5 - b.z - b.dz * j * 2.5) < CLEAR) {
                                return true;
                            }
                        }
                    }
                }
            }
            return false;
        }
    }

    private final List<Line> lines;
    private final List<Round> rounds;

    private Trams(List<Line> lines, List<Round> rounds) {
        this.lines = lines;
        this.rounds = rounds;
    }

    // --- La via ---

    /** Si por una carretera pasa la via. */
    public static boolean hasTrack(Road road) {
        return road.type().hasTram();
    }

    /** Donde va el centro de la via, a la derecha de la marcha. @param crossed por la contraria, si hay dos */
    static double side(Leg leg, boolean crossed) {
        return switch (leg.road.type()) {
            case AVENUE_TRAM -> crossed ? -1.7 : 1.7;
            case STREET_TRAM_SIDE -> leg.forward != leg.road.reversed() ? 4.5 : -4.5;
            default -> 0;
        };
    }

    /** Si se puede pasar de un tramo a otro: no hay curvas de mas de noventa grados. */
    static boolean joins(Leg from, Leg to) {
        double[] in = from.way();
        double[] out = to.way();
        return from.road.key() != to.road.key() && in[0] * out[0] + in[1] * out[1] > -0.01;
    }

    /** Una via vista desde arriba, en puntos seguidos: x, z, x, z... */
    public record Rail(Road road, double[] points) {
    }

    /** Las vias que pasan por una esquina, de la mitad de cada tramo a la mitad del siguiente. */
    public static List<Rail> rails(RoadNetwork network, int node) {
        List<Leg> leaving = network.at(node).stream().filter(Trams::hasTrack).map(road -> new Leg(road, road.start() == node)).toList();
        List<Rail> rails = new ArrayList<>();
        if (leaving.size() == 1) {
            Leg leg = leaving.getFirst();
            double[] way = leg.way();
            for (double side : leg.road.type() == RoadType.AVENUE_TRAM ? new double[] {-1.7, 1.7} : new double[] {side(leg, false)}) {
                double x = Grid.center(Road.nodeX(node)) - way[1] * side;
                double z = Grid.center(Road.nodeZ(node)) + way[0] * side;
                double half = leg.road.length() / 2;
                rails.add(new Rail(leg.road, new double[] {x, z, x + way[0] * half, z + way[1] * half}));
            }
        }
        for (Leg out : leaving) {
            for (Leg other : leaving) {
                Leg in = other.back();
                boolean twice = out.road.type() == RoadType.AVENUE_TRAM || other.road.type() == RoadType.AVENUE_TRAM;
                if (joins(in, out) && (twice || other.road.key() < out.road.key())) {
                    rails.add(rail(network, in, false, out, false));
                }
            }
        }
        return rails;
    }

    private static Rail rail(RoadNetwork network, Leg in, boolean inCrossed, Leg out, boolean outCrossed) {
        List<TramPath.Point> curve = TramPath.curve(network, in, side(in, inCrossed), out, side(out, outCrossed));
        double[] points = new double[curve.size() * 2];
        for (int i = 0; i < curve.size(); i++) {
            points[2 * i] = curve.get(i).x();
            points[2 * i + 1] = curve.get(i).z();
        }
        return new Rail(in.road, points);
    }

    /** Los cambios de aguja con los que se pasa a la otra via cerca de los finales. */
    public List<Rail> switches(RoadNetwork network) {
        List<Rail> rails = new ArrayList<>();
        for (Round round : rounds) {
            for (Run run : round.runs) {
                Leg before = run.legs.get(CROSSOVER - 1);
                Leg after = run.legs.get(CROSSOVER);
                if (before.road.type() == RoadType.AVENUE_TRAM || after.road.type() == RoadType.AVENUE_TRAM) {
                    rails.add(rail(network, before, true, after, false));
                }
            }
        }
        return rails;
    }

    // --- Las estaciones ---

    /** Si en una celda cabe una estacion: en una recta con via, y no en un cruce ni pegada a el, que alli no cabe el anden. */
    public static boolean canStop(RoadNetwork network, int node) {
        List<Road> here = network.at(node);
        return Road.isGround(node) && Grid.contains(Road.nodeX(node), Road.nodeZ(node)) && !here.isEmpty() && here.stream().allMatch(Trams::hasTrack)
                && !network.isJunction(node) && here.stream().noneMatch(road -> network.isJunction(road.start() == node ? road.end() : road.start())) && here.stream().map(Road::direction).distinct().count() == 1;
    }

    // --- Las lineas ---

    private static volatile RoadNetwork lastRoads;
    private static volatile Map<Integer, Boolean> lastStations;
    private static volatile Trams last = NONE;

    /** Los de una ciudad. Lo ultimo calculado se guarda, que de un dia a otro casi nunca cambia. */
    public static Trams of(City city) {
        if (city.stations().isEmpty()) {
            return NONE;
        }
        synchronized (Trams.class) {
            if (lastRoads != city.roads() || !city.stations().equals(lastStations)) {
                last = of(city.roads(), city.stations());
                lastRoads = city.roads();
                lastStations = city.stations();
            }
            return last;
        }
    }

    /** @param stations por celda, si es un final */
    static Trams of(RoadNetwork network, Map<Integer, Boolean> stations) {
        Map<Integer, Boolean> open = new TreeMap<>();
        stations.forEach((node, end) -> {
            if (canStop(network, node)) {
                open.put(node, end);
            }
        });
        List<Line> lines = new ArrayList<>();
        open.forEach((node, end) -> {
            if (end) {
                lines.addAll(from(network, open, node));
            }
        });
        lines.sort((one, other) -> Integer.compare(one.legs.size(), other.legs.size()));
        List<Line> kept = List.copyOf(lines.subList(0, Math.min(MOST_LINES, lines.size())));
        List<Run> runs = new ArrayList<>();
        for (int i = 0; i < kept.size(); i++) {
            Line line = kept.get(i);
            List<Integer> middle = line.stops.subList(1, line.stops.size() - 1);
            runs.add(new Run(i, line.legs, new TramPath(network, line.legs, middle)));
            List<Leg> back = line.legs.reversed().stream().map(Leg::back).toList();
            runs.add(new Run(i, back, new TramPath(network, back, middle)));
        }
        List<Round> rounds = rounds(runs);
        rounds.forEach(Round::fill);
        return new Trams(kept, rounds);
    }

    /** Las lineas que salen de un final hacia los que estan despues que el. */
    private static List<Line> from(RoadNetwork network, Map<Integer, Boolean> stations, int start) {
        record Step(double cost, Leg leg) {
        }
        Map<Leg, Double> costs = new HashMap<>();
        Map<Leg, Leg> steps = new HashMap<>();
        PriorityQueue<Step> queue = new PriorityQueue<>((one, other) -> one.cost != other.cost ? Double.compare(one.cost, other.cost)
                : one.leg.road.key() != other.leg.road.key() ? Integer.compare(one.leg.road.key(), other.leg.road.key()) : Boolean.compare(one.leg.forward, other.leg.forward));
        for (Road road : network.at(start)) {
            Leg leg = new Leg(road, road.start() == start);
            costs.put(leg, road.length());
            queue.add(new Step(road.length(), leg));
        }
        List<Line> lines = new ArrayList<>();
        Set<Integer> found = new HashSet<>(Set.of(start));
        Set<Leg> done = new HashSet<>();
        while (!queue.isEmpty()) {
            Leg leg = queue.poll().leg;
            if (!done.add(leg)) {
                continue;
            }
            int node = leg.to();
            if (stations.getOrDefault(node, false)) {
                if (found.add(node) && node > start) {
                    List<Leg> legs = new ArrayList<>();
                    for (Leg at = leg; at != null; at = steps.get(at)) {
                        legs.add(at);
                    }
                    Collections.reverse(legs);
                    if (legs.size() >= LEAST_LEGS) {
                        List<Integer> stops = new ArrayList<>(List.of(start));
                        legs.stream().map(Leg::to).filter(stations::containsKey).forEach(stops::add);
                        lines.add(new Line(List.copyOf(legs), List.copyOf(stops)));
                    }
                }
                continue;
            }
            for (Road road : network.at(node)) {
                Leg next = new Leg(road, road.start() == node);
                double cost = costs.get(leg) + road.length();
                if (hasTrack(road) && joins(leg, next) && cost < costs.getOrDefault(next, Double.MAX_VALUE)) {
                    costs.put(next, cost);
                    steps.put(next, leg);
                    queue.add(new Step(cost, next));
                }
            }
        }
        return lines;
    }

    /** Encadena los viajes: de donde llega uno sale otro, hasta volver al principio. Siempre se puede, porque todos tienen vuelta. */
    private static List<Round> rounds(List<Run> runs) {
        Map<Long, Deque<Run>> leaving = new HashMap<>();
        for (Run run : runs) {
            leaving.computeIfAbsent(run.start(), key -> new ArrayDeque<>()).add(run);
        }
        List<Round> rounds = new ArrayList<>();
        for (Run first : runs) {
            if (leaving.get(first.start()).isEmpty()) {
                continue;
            }
            // Un camino que pasa una vez por cada viaje: se avanza mientras se pueda y se intercala lo que quede.
            Deque<Run> stack = new ArrayDeque<>();
            List<Run> order = new ArrayList<>();
            long at = first.start();
            while (true) {
                Deque<Run> next = leaving.getOrDefault(at, new ArrayDeque<>());
                if (!next.isEmpty()) {
                    Run run = next.poll();
                    stack.push(run);
                    at = run.end();
                } else if (stack.isEmpty()) {
                    break;
                } else {
                    Run run = stack.pop();
                    order.add(run);
                    at = run.start();
                }
            }
            Collections.reverse(order);
            rounds.add(new Round(List.copyOf(order)));
        }
        return rounds;
    }

    public List<Line> lines() {
        return lines;
    }

    /** Cuantos tranvias hay. */
    public int count() {
        return rounds.stream().mapToInt(round -> round.offsets.length).sum();
    }

    /** Lo que cuestan al dia. */
    public static long upkeep(City city) {
        return (long) of(city).count() * TRAM_UPKEEP + (long) city.stations().size() * STATION_UPKEEP;
    }

    /** Los tranvias que pasan por una linea, repartidos con las demas de la ronda. */
    public int count(int line) {
        return Math.max(1, room(line) / ROOM);
    }

    /** Viajeros al dia que caben en una linea: los de sus tranvias, repartidos con las demas de la ronda. */
    int room(int line) {
        for (Round round : rounds) {
            if (round.runs.stream().anyMatch(run -> run.line == line)) {
                return ROOM * round.offsets.length * 2 / round.runs.size();
            }
        }
        return 0;
    }

    /** Donde esta cada tranvia. @param seconds los que marca el reloj; da igual desde cuando */
    public List<List<Module>> at(double seconds) {
        List<List<Module>> trams = new ArrayList<>();
        for (Round round : rounds) {
            for (double offset : round.offsets) {
                trams.add(round.at(seconds + offset));
            }
        }
        return trams;
    }

    /** Lo que se tarda en dar la ronda mas larga, en segundos. */
    double period() {
        return rounds.stream().mapToDouble(round -> round.period).max().orElse(0);
    }
}
