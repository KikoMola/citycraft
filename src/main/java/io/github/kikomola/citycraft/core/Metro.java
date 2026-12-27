package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

import javax.annotation.Nullable;

/**
 * El metro: va por sus propios tuneles, mas abajo que los de las carreteras, y no estorba a nada. Inmutable.
 *
 * @param tracks   los tramos de tunel, de una celda a otra vecina
 * @param stations las celdas de calle en las que hay una boca
 * @param lines    las lineas, que van y vienen por sus estaciones
 */
public record Metro(Set<Span> tracks, Set<Integer> stations, List<Line> lines) {
    public static final Metro NONE = new Metro(Set.of(), Set.of(), List.of());
    /** Desde cuando se puede construir. */
    public static final Milestone FROM = Milestone.BIG_CITY;
    public static final int MOST_STATIONS = 48;
    public static final int MOST_LINES = 8;
    public static final int MOST_STOPS = 16;
    public static final int MOST_TRAINS = 10;
    /** Lo que cuesta cada tramo y cada estacion, y al dia cada tren y cada estacion. */
    public static final int TRACK_COST = 220;
    public static final int STATION_COST = 5_000;
    public static final int TRAIN_UPKEEP = 100;
    private static final int STATION_UPKEEP = 25;
    /** Viajeros al dia que lleva cada tren. */
    static final int ROOM = 420;
    /** Lo deprisa que va, comparado con un coche por una calle. */
    static final double SPEED = 3.2;
    /** La altura de las vias. */
    public static final int LEVEL = Terrain.WATER_Y - 14;

    /**
     * Una linea.
     *
     * @param stops  sus estaciones, en orden, de una punta a la otra
     * @param color  cual de sus colores lleva, o -1 si el que le toque
     * @param trains cuantos trenes tiene
     */
    public record Line(List<Integer> stops, String name, int color, int trains) {
        public Line {
            stops = List.copyOf(stops);
        }

        /** Una nueva, con un tren por cada dos estaciones. */
        public Line(List<Integer> stops) {
            this(stops, "", -1, Math.max(1, (stops.size() + 1) / 2));
        }

        boolean isFine() {
            return name.length() <= BusLine.NAME_LENGTH && name.equals(name.strip()) && color >= -1 && color < BusLine.COLORS && trains >= 1 && trains <= MOST_TRAINS;
        }

        public int upkeep() {
            return trains * TRAIN_UPKEEP;
        }
    }

    public Metro {
        tracks = Set.copyOf(tracks);
        stations = Set.copyOf(stations);
        lines = List.copyOf(lines);
    }

    /** Si en una celda cabe una estacion: en una calle, a ras del suelo. */
    public static boolean canStop(RoadNetwork network, int node) {
        return Road.isGround(node) && Grid.contains(Road.nodeX(node), Road.nodeZ(node)) && network.at(node).stream().anyMatch(road -> road.type().street && road.type().ring == 0);
    }

    public long upkeep() {
        return lines.stream().mapToLong(Line::upkeep).sum() + (long) stations.size() * STATION_UPKEEP;
    }

    // --- Tuneles ---

    /**
     * Un tunel sin hacer todavia: en diagonal hasta ponerse a la altura del final, y luego recto.
     *
     * @param path   las celdas por las que pasa
     * @param tracks los tramos nuevos
     */
    public record Draft(List<Integer> path, List<Span> tracks, long cost, @Nullable RoadDraft.Problem problem) {
    }

    public Draft draft(Parcels parcels, int from, int to, long money) {
        int x = Road.nodeX(from);
        int z = Road.nodeZ(from);
        int toX = Road.nodeX(to);
        int toZ = Road.nodeZ(to);
        if (!parcels.contains(x, z) || !parcels.contains(toX, toZ)) {
            return new Draft(List.of(), List.of(), 0, RoadDraft.Problem.OUTSIDE);
        }
        List<Integer> path = new ArrayList<>(List.of(Road.node(x, z)));
        List<Span> added = new ArrayList<>();
        while (x != toX || z != toZ) {
            int before = Road.node(x, z);
            x += Integer.signum(toX - x);
            z += Integer.signum(toZ - z);
            path.add(Road.node(x, z));
            Span track = Span.between(before, Road.node(x, z));
            if (!tracks.contains(track)) {
                added.add(track);
            }
        }
        long cost = (long) added.size() * TRACK_COST;
        return new Draft(path, added, cost, path.stream().anyMatch(cell -> !parcels.contains(Road.nodeX(cell), Road.nodeZ(cell))) ? RoadDraft.Problem.OUTSIDE : cost > money ? RoadDraft.Problem.MONEY : null);
    }

    Metro withTracks(Collection<Span> more) {
        Set<Span> all = new HashSet<>(tracks);
        all.addAll(more);
        return new Metro(all, stations, lines);
    }

    public boolean hasTrack(int cell) {
        return tracks.stream().anyMatch(track -> track.touches(cell));
    }

    /** Los tramos de un tunel que se quitan juntos: desde una celda hasta donde se bifurca o hay una estacion. */
    public Set<Span> stretch(int cell) {
        Map<Integer, List<Span>> by = byCell();
        Set<Span> all = new HashSet<>();
        List<Integer> queue = new ArrayList<>(List.of(cell));
        for (int i = 0; i < queue.size(); i++) {
            int at = queue.get(i);
            List<Span> here = by.getOrDefault(at, List.of());
            if (i > 0 && (here.size() != 2 || stations.contains(at))) {
                continue;
            }
            for (Span track : here) {
                if (all.add(track)) {
                    queue.add(track.other(at));
                }
            }
        }
        return all;
    }

    private Map<Integer, List<Span>> byCell() {
        Map<Integer, List<Span>> by = new HashMap<>();
        for (Span track : tracks) {
            by.computeIfAbsent(track.from(), key -> new ArrayList<>()).add(track);
            by.computeIfAbsent(track.to(), key -> new ArrayList<>()).add(track);
        }
        return by;
    }

    Metro without(Set<Span> gone) {
        Set<Span> left = new HashSet<>(tracks);
        left.removeAll(gone);
        return new Metro(left, stations, lines);
    }

    Metro withStations(Set<Integer> now) {
        return new Metro(tracks, now, lines);
    }

    Metro withLines(List<Line> now) {
        return new Metro(tracks, stations, now);
    }

    // --- Lineas ---

    /** Las celdas por las que se va de una estacion a otra, o {@code null} si no estan unidas. */
    @Nullable
    public List<Integer> path(int from, int to) {
        return path(byCell(), from, to);
    }

    @Nullable
    private static List<Integer> path(Map<Integer, List<Span>> by, int from, int to) {
        Map<Integer, Double> costs = new HashMap<>(Map.of(from, 0.0));
        Map<Integer, Integer> before = new HashMap<>();
        PriorityQueue<Integer> queue = new PriorityQueue<>((one, other) -> costs.get(one).equals(costs.get(other)) ? Integer.compare(one, other) : Double.compare(costs.get(one), costs.get(other)));
        Set<Integer> done = new HashSet<>();
        queue.add(from);
        while (!queue.isEmpty()) {
            int at = queue.poll();
            if (!done.add(at)) {
                continue;
            }
            if (at == to) {
                List<Integer> path = new ArrayList<>();
                for (Integer step = to; step != null; step = before.get(step)) {
                    path.add(step);
                }
                return path.reversed();
            }
            for (Span track : by.getOrDefault(at, List.of())) {
                int next = track.other(at);
                double cost = costs.get(at) + Span.length(at, next);
                if (!done.contains(next) && cost < costs.getOrDefault(next, Double.MAX_VALUE)) {
                    queue.remove(next); // su sitio en la cola depende de lo que cuesta
                    costs.put(next, cost);
                    before.put(next, at);
                    queue.add(next);
                }
            }
        }
        return null;
    }

    /**
     * El recorrido de una linea de punta a punta.
     *
     * @param cells las celdas, en orden
     * @param stops en que sitio de esas esta cada estacion
     */
    public record Route(List<Integer> cells, List<Integer> stops) {
        /** Lo que hay entre dos de sus celdas, en bloques. */
        public double length(int from, int to) {
            double sum = 0;
            for (int i = from; i < to; i++) {
                sum += Span.length(cells.get(i), cells.get(i + 1)) * Grid.CELL;
            }
            return sum;
        }
    }

    /** El recorrido por unas estaciones, sin las que ya no estan. Es {@code null} si no estan unidas o queda menos de dos. */
    @Nullable
    public Route route(List<Integer> stops) {
        List<Integer> open = stops.stream().filter(stations::contains).toList();
        if (open.size() < 2) {
            return null;
        }
        Map<Integer, List<Span>> by = byCell();
        List<Integer> cells = new ArrayList<>(List.of(open.getFirst()));
        List<Integer> at = new ArrayList<>(List.of(0));
        for (int i = 0; i + 1 < open.size(); i++) {
            List<Integer> path = path(by, open.get(i), open.get(i + 1));
            if (path == null || path.size() < 2) {
                return null;
            }
            cells.addAll(path.subList(1, path.size()));
            at.add(cells.size() - 1);
        }
        return new Route(cells, at);
    }

    boolean isValid(Line line) {
        return line.isFine() && line.stops.size() >= 2 && line.stops.size() <= MOST_STOPS && stations.containsAll(line.stops) && new HashSet<>(line.stops).size() == line.stops.size() && route(line.stops) != null;
    }
}
