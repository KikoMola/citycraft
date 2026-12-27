package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.stream.Stream;

import javax.annotation.Nullable;

/**
 * Por donde se mueve la gente. No sigue a nadie: reparte los viajes entre las viviendas, los empleos y el resto del mundo
 * por el camino mas corto. No se guarda: sale de lo construido y de los vecinos.
 */
public final class Traffic {
    public static final Traffic NONE = new Traffic(Map.of(), Map.of(), Map.of(), 0, 0, 0, List.of(), Trams.NONE, List.of(), List.of(), List.of(), List.of(), Map.of(), Map.of(), 0, 0, 0, RoadNetwork.EMPTY);
    /** Viajes al dia, de ida, por cada cien vecinos. */
    private static final int TRIPS = 60;
    /** De ellos, los que van fuera de la ciudad. */
    private static final int ABROAD = 15;
    /** Camiones al dia por cada cien empleos de una fabrica. */
    private static final int FREIGHT = 40;
    /** A cuantos sitios, como mucho, se reparten los camiones que no salen de la ciudad. */
    private static final int HUBS = 6;
    /** A cuantos trabajos va la gente de cada vivienda, y de cuantos se busca el camino: los que quedan juntos comparten el suyo. */
    private static final int CHOICES = 4;
    private static final int PLACES = 48;

    /** Que parte de lo que cabe en la calle deja pasar un semaforo. Una rotonda no quita nada. */
    private static final double LIGHTS = 0.75;
    /** Lo que se pierde por los que cruzan, si no mandan los semaforos: sin senales, y con un ceda o un stop. */
    private static final double LOOKING = 0.2;
    private static final double YIELDING = 0.55;
    private static final double STOPPING = 0.12;
    /** Hasta cuantos tramos llega la cola de un cruce, y lo que se aligera en cada uno. */
    private static final int QUEUE = 5;
    private static final double EASING = 0.12;

    /** Viajes al dia de cada sentido de cada tramo. */
    private final Map<Integer, Integer> loads;
    /** Los que en cada cruce van de un sentido de un tramo a cada brazo, y lo llenas que estan las colas. */
    private final Map<Integer, Integer> turning;
    private final Map<Integer, Double> queues;
    private final int trips;
    private final int jam;
    private final int cyclists;
    private final List<Line> lines;
    private final Trams trams;
    private final List<Integer> tramRiders;
    private final List<Integer> metroRiders;
    private final List<Integer> trainRiders;
    private final List<Integer> ferryRiders;
    private final Map<Integer, Integer> cargo;
    private final Map<Integer, Integer> flyers;
    private final int visitors;
    private final int income;
    private final int changes;
    private final RoadNetwork network;

    /** Un sentido de un tramo. */
    public record Leg(Road road, boolean forward) {
        /** Si tiene un carril para el autobus. */
        public boolean hasBusLane() {
            return road.type().extra == RoadType.Extra.BUS;
        }
    }

    /**
     * La vuelta que da una linea.
     *
     * @param legs  los tramos, en orden; tras el ultimo se vuelve al primero
     * @param stops en que tramos se llega a una parada, por su sitio en la vuelta
     */
    public record Route(List<Leg> legs, List<Integer> stops) {
        /** Que parte va por carril bus, de 0 a 1. */
        double reserved() {
            return (double) legs.stream().filter(Leg::hasBusLane).count() / legs.size();
        }
    }

    /**
     * Como funciona una linea.
     *
     * @param route  su vuelta, o {@code null} si no hay forma de darla
     * @param riders viajeros al dia
     */
    public record Line(@Nullable Route route, int riders) {
    }

    private Traffic(Map<Integer, Integer> loads, Map<Integer, Integer> turning, Map<Integer, Double> queues, int trips, int jam, int cyclists, List<Line> lines, Trams trams, List<Integer> tramRiders, List<Integer> metroRiders, List<Integer> trainRiders, List<Integer> ferryRiders, Map<Integer, Integer> cargo, Map<Integer, Integer> flyers, int visitors, int income, int changes, RoadNetwork network) {
        this.loads = loads;
        this.turning = turning;
        this.queues = queues;
        this.trips = trips;
        this.jam = jam;
        this.cyclists = cyclists;
        this.lines = lines;
        this.trams = trams;
        this.tramRiders = tramRiders;
        this.metroRiders = metroRiders;
        this.trainRiders = trainRiders;
        this.ferryRiders = ferryRiders;
        this.cargo = cargo;
        this.flyers = flyers;
        this.visitors = visitors;
        this.income = income;
        this.changes = changes;
        this.network = network;
    }

    public Trams trams() {
        return trams;
    }

    /** Lo que se saca al dia de los billetes y de las tasas de los aeropuertos. */
    public int income() {
        return income;
    }

    /** Los que al dia cambian de una linea a otra, a la ida. */
    public int changes() {
        return changes;
    }

    /** Viajeros al dia de cada linea de metro. */
    public List<Integer> metroRiders() {
        return metroRiders;
    }

    /** Viajeros al dia de cada linea de tren, y detras, de los que vienen de fuera por cada salida. */
    public List<Integer> trainRiders() {
        return trainRiders;
    }

    /** Viajeros al dia de cada linea de ferry, y detras, de los que vienen de fuera a cada muelle. */
    public List<Integer> ferryRiders() {
        return ferryRiders;
    }

    /** Los que vienen de fuera a pasar el dia. */
    public int visitors() {
        return visitors;
    }

    /** Los viajeros al dia que coge un avion en cada aeropuerto abierto, por su edificio. */
    public Map<Integer, Integer> flyers() {
        return flyers;
    }

    /** Los camiones al dia que van a cada terminal de mercancias abierta, por su edificio. */
    public Map<Integer, Integer> cargo() {
        return cargo;
    }

    /** Todos los viajeros al dia del transporte publico, de dentro y de fuera. */
    public int riders() {
        return lines.stream().mapToInt(Line::riders).sum() + Stream.of(tramRiders, metroRiders, trainRiders, ferryRiders).flatMap(List::stream).mapToInt(count -> count).sum();
    }

    /** Viajeros al dia de cada linea de tranvia. */
    public List<Integer> tramRiders() {
        return tramRiders;
    }

    /** Las lineas de autobus, en el orden de la ciudad. */
    public List<Line> lines() {
        return lines;
    }

    /** La vuelta que daria un autobus por unas paradas, o {@code null} si no puede. */
    @Nullable
    public static Route route(RoadNetwork network, List<Integer> stops) {
        return new Graph(network).route(stops);
    }

    /** Viajes al dia en coche o en camion en toda la ciudad. */
    public int trips() {
        return trips;
    }

    /** Cuanta de la gente que se mueve lo hace en un atasco, de 0 a 100. */
    public int jam() {
        return jam;
    }

    /** Los que van al dia en bici, de ida, en lugar de en coche. */
    public int cyclists() {
        return cyclists;
    }

    private static int way(Road road, boolean forward) {
        return road.key() << 1 | (forward ? 0 : 1);
    }

    /** Viajes al dia por un tramo. @param forward desde su celda hasta la vecina, o al reves */
    public int load(Road road, boolean forward) {
        return loads.getOrDefault(way(road, forward), 0);
    }

    /** Lo lleno que va un sentido: 1 es todo lo que cabe. */
    public double fullness(Road road, boolean forward) {
        return Math.max(flow(load(road, forward), road, forward), queues.getOrDefault(way(road, forward), 0.0));
    }

    /** Lo mismo, sin contar lo que se espera en el cruce. */
    private static double flow(int load, Road road, boolean forward) {
        int capacity = road.type().capacity(forward != road.reversed());
        return capacity == 0 ? 0 : (double) load / capacity;
    }

    /** Viajes al dia que en un cruce van de un sentido de un tramo a un brazo. */
    public int turning(Road road, boolean forward, int arm) {
        return turning.getOrDefault(way(road, forward) << 3 | arm, 0);
    }

    public double fullness(Road road) {
        return Math.max(fullness(road, true), fullness(road, false));
    }

    /** Si por un tramo se puede circular en un sentido. */
    public static boolean allows(Road road, boolean forward) {
        return !road.type().isOneWay() || forward != road.reversed();
    }

    // --- Giros ---

    /** Si quien llega por un tramo puede seguir por otro que sale del mismo nodo: hay algun carril que lleve a el. */
    public static boolean turns(RoadNetwork network, Road from, boolean fromForward, Road to, boolean toForward) {
        if (!canTurn(network, from, fromForward, to, toForward)) {
            return false;
        }
        int node = fromForward ? from.end() : from.start();
        if (network.crossing(node).links() == null || from.key() == to.key()) {
            return true;
        }
        int here = Lanes.arm(from, node);
        int there = Lanes.arm(to, node);
        return network.links(node).stream().anyMatch(link -> Lanes.fromArm(link) == here && Lanes.toArm(link) == there);
    }

    /** Si se podria, sin mirar los carriles. */
    static boolean canTurn(RoadNetwork network, Road from, boolean fromForward, Road to, boolean toForward) {
        int node = fromForward ? from.end() : from.start();
        if (from.key() == to.key()) {
            return network.at(node).size() == 1; // solo se da la vuelta donde se acaba la calle
        }
        if (!network.isHighway(node) || network.isJunction(node)) {
            return true; // donde se le une una calle hay un cruce, y se gira como en cualquier otro
        }
        // Si solo hay rampas no se cruza la mediana: por ellas se sale y se entra en el sentido de la marcha.
        int dx = (from.endX() - from.x()) * (to.endX() - to.x()) + (from.endZ() - from.z()) * (to.endZ() - to.z());
        return (fromForward == toForward ? dx : -dx) > 0;
    }

    // --- Reparto ---

    /** Adonde van los camiones que no salen de la ciudad: a los almacenes y las tiendas de mercancias, o si no, a otras fabricas. */
    private static List<Tree> hubs(City city, List<Building> jobs, Graph graph) {
        List<Building> trade = city.utilities().buildings().stream().filter(building -> building.kind().isTrade()).toList();
        return (trade.isEmpty() ? jobs.stream().filter(job -> job.kind().branch() != null && !job.kind().extracts()).toList() : trade).stream().filter(hub -> graph.access(hub) != null)
                .sorted(Comparator.comparingLong(hub -> Noise.hash(hub.key(), 6, 9))).limit(HUBS).map(hub -> graph.tree(graph.access(hub))).toList();
    }

    /** Un aeropuerto abierto, con los viajeros que aun le caben, en centesimas. */
    private static final class Field {
        private final int key;
        private final Tree tree;
        /** Como llegar en transporte publico. */
        private final Passengers.Way way;
        private final long room;
        private long left;

        Field(int key, Tree tree, Passengers.Way way, long room) {
            this.key = key;
            this.tree = tree;
            this.way = way;
            this.room = room;
            this.left = room;
        }
    }

    /** Una terminal de mercancias, con los camiones que aun le caben, en centesimas. */
    private static final class Dock {
        private final int key;
        private final Tree tree;
        private final long room;
        private long left;

        Dock(int key, Tree tree, long room) {
            this.key = key;
            this.tree = tree;
            this.room = room;
            this.left = room;
        }
    }

    /**
     * Reparte a unos visitantes entre lo que hay que ver.
     *
     * @param from por donde llegan, o {@code null} si vienen en coche; si no, solo cogen uno los que no van en transporte publico
     * @return los que acaban en la calle con un coche
     */
    private static long roam(Graph graph, Passengers passengers, List<Building> sights, List<Tree> trees, List<Passengers.Way> ways, @Nullable Building from, @Nullable Road door, long people, long[] load) {
        long all = sights.stream().mapToLong(Tourism::appeal).sum();
        long total = 0;
        for (int i = 0; i < sights.size() && door != null; i++) {
            Tree tree = trees.get(i);
            Building sight = sights.get(i);
            long going = people * Tourism.appeal(sight) / all;
            if (tree == null || from != null && Math.hypot(from.centerX() - sight.centerX(), from.centerZ() - sight.centerZ()) < STROLL * Grid.CELL) {
                continue; // hasta ahi se va andando
            }
            total += graph.travel(tree, door, from == null ? going : going - passengers.board(from, sight, ways.get(i), graph.driving(tree, door), going), load);
        }
        return total;
    }

    /** Lo lejos que puede quedar la calle de una estacion, en celdas. */
    private static final int OUT_OF_THE_WAY = 6;
    /** Las celdas que un visitante anda sin pensarselo. */
    private static final int STROLL = 12;

    /** Lleva unos camiones a la terminal mas cercana en la que quepan, y los demas, por la autopista. @return los que han podido ir */
    private static long haul(Graph graph, List<Dock> docks, Tree outside, Road door, long trucks, long[] load) {
        docks.sort(Comparator.comparingInt((Dock dock) -> graph.driving(dock.tree, door)).thenComparingInt(dock -> dock.key));
        long left = trucks;
        for (Dock dock : docks) {
            long here = graph.travel(dock.tree, door, Math.min(left, dock.left), load);
            dock.left -= here;
            left -= here;
        }
        return trucks - left + graph.travel(outside, door, left, load);
    }

    /**
     * Donde trabaja la gente de una vivienda. Cada trabajo saca un numero para cada vivienda, mejor cuanto mas grande es, y se
     * va a los mejores: asi, al levantar o tirar uno, los demas siguen yendo a donde iban.
     */
    static int[] choose(Building home, List<Building> places) {
        int[] best = new int[Math.min(CHOICES, places.size())];
        double[] scores = new double[best.length];
        Arrays.fill(scores, Double.MAX_VALUE);
        for (int place = 0; place < places.size(); place++) {
            double luck = ((Noise.hash(home.key(), places.get(place).key(), 21) >>> 11) + 1) * 0x1p-53;
            double score = -Math.log(luck) / Math.max(1, places.get(place).room());
            int at = place;
            for (int i = 0; i < best.length; i++) {
                if (score < scores[i]) {
                    double worse = scores[i];
                    int out = best[i];
                    scores[i] = score;
                    best[i] = at;
                    score = worse;
                    at = out;
                }
            }
        }
        return best;
    }

    /** Como llegar a cada sitio. Si son muchos, los de una misma manzana, y si hace falta los de un mismo barrio, comparten camino. */
    private static List<Tree> trees(Graph graph, List<Building> places) {
        int side = 1;
        while (blocks(places, side).size() > PLACES) {
            side++;
        }
        Map<Integer, Tree> trees = new HashMap<>();
        blocks(places, side).forEach((block, place) -> trees.put(block, graph.tree(graph.access(place))));
        int size = side;
        return places.stream().map(place -> trees.get(block(place, size))).toList();
    }

    /** El primer sitio de cada cuadro de unas celdas de lado. */
    private static Map<Integer, Building> blocks(List<Building> places, int side) {
        Map<Integer, Building> blocks = new HashMap<>();
        places.forEach(place -> blocks.putIfAbsent(block(place, side), place));
        return blocks;
    }

    private static int block(Building place, int side) {
        return Road.node(Math.floorDiv(place.x(), side), Math.floorDiv(place.z(), side));
    }

    public static Traffic of(City city) {
        return of(city, Coverage.NONE);
    }

    /** @param coverage para saber que maravillas funcionan */
    public static Traffic of(City city, Coverage coverage) {
        List<Building> homes = new ArrayList<>();
        List<Building> jobs = new ArrayList<>();
        int housing = 0;
        for (Building building : city.utilities().buildings()) {
            Zone zone = building.kind().zone;
            if (zone != null && !building.abandoned()) {
                (zone.group == Zone.Group.HOMES ? homes : jobs).add(building);
                housing += zone.group == Zone.Group.HOMES ? building.room() : 0;
            }
        }
        homes.sort(Comparator.comparingInt(Building::key));
        jobs.sort(Comparator.comparingInt(Building::key));
        Graph graph = new Graph(city.roads());
        List<Route> routes = new ArrayList<>();
        city.lines().forEach(line -> routes.add(graph.route(line.stops())));
        Trams trams = Trams.of(city);
        Passengers passengers = new Passengers(rides(city, routes, trams).stream().map(ride -> coverage.has(BuildingKind.TRANSIT_HUB) ? ride.better() : ride).toList(), city.transit());
        long[] load = new long[graph.size];
        List<Building> places = jobs.stream().filter(job -> graph.access(job) != null).toList();
        List<Tree> trees = trees(graph, places);
        List<Passengers.Way> ways = places.stream().map(passengers::way).toList();
        Road border = graph.border();
        Tree outside = border == null ? null : graph.tree(border);
        Passengers.Way away = passengers.abroad();
        List<Field> airports = new ArrayList<>();
        for (Building building : city.utilities().buildings()) {
            Road gate = Airport.isOpen(city, building) ? graph.access(building) : null;
            if (gate != null) {
                airports.add(new Field(building.key(), graph.tree(gate), passengers.way(Airport.entrance(building)), 100L * Airport.room(building.kind())));
            }
        }
        long total = 0;
        long bikes = 0;
        for (Building home : homes) {
            Road door = graph.access(home);
            if (door == null) {
                continue;
            }
            // En centesimas de viaje, para no perder los de las casas pequenas.
            long people = (long) city.population() * home.room() * TRIPS / housing;
            long abroad = outside == null ? 0 : trees.isEmpty() ? people : people * ABROAD / 100;
            long leaving = abroad;
            long flying = abroad * Airport.FLYING / 100;
            airports.sort(Comparator.comparingInt((Field field) -> graph.driving(field.tree, door)).thenComparingInt(field -> field.key));
            for (Field field : airports) {
                long here = Math.min(flying, field.left);
                if (here > 0 && graph.driving(field.tree, door) < Integer.MAX_VALUE / 8) {
                    long aboard = passengers.board(home, field.way, graph.driving(field.tree, door), here);
                    total += graph.travel(field.tree, door, here - aboard, load);
                    field.left -= here;
                    flying -= here;
                    leaving -= here;
                }
            }
            if (leaving > 0) {
                total += graph.travel(outside, door, leaving - passengers.board(home, away, graph.driving(outside, door), leaving), load);
            }
            int[] chosen = choose(home, places);
            for (int place : chosen) {
                long going = (people - abroad) / chosen.length;
                going -= passengers.board(home, places.get(place), ways.get(place), graph.driving(trees.get(place), door), going);
                long pedalling = graph.cycles(trees.get(place), door, going);
                bikes += pedalling;
                going -= pedalling;
                total += graph.travel(trees.get(place), door, going, load);
            }
        }
        Trade trade = Trade.of(city, Coverage.NONE);
        List<Tree> hubs = trade == Trade.NONE ? List.of() : hubs(city, jobs, graph);
        List<Dock> docks = new ArrayList<>();
        for (Freight.Gate gate : Freight.gates(city)) {
            Road door = graph.access(gate.building());
            if (door != null) {
                docks.add(new Dock(gate.building().key(), graph.tree(door), 100L * gate.trucks()));
            }
        }
        for (Building job : jobs) {
            Road door = graph.access(job);
            if (job.kind().zone == Zone.INDUSTRY && door != null && outside != null) {
                long freight = (long) job.room() * FREIGHT;
                Branch branch = job.kind().branch();
                // Lo de una fabrica corriente entra y sale todo de la ciudad; de una especializada, solo lo que no se queda.
                long abroad = branch == null || hubs.isEmpty() ? freight : freight * trade.abroad(branch) / 100;
                total += haul(graph, docks, outside, door, abroad, load);
                if (abroad < freight) {
                    total += graph.travel(hubs.get((int) Math.floorMod(Noise.hash(job.key(), 2, 33), (long) hubs.size())), door, freight - abroad, load);
                }
            }
        }
        for (Building shop : outside == null ? List.<Building>of() : city.utilities().buildings().stream().filter(building -> !building.kind().sells.isEmpty()).sorted(Comparator.comparingInt(Building::key)).toList()) {
            Road door = graph.access(shop);
            total += door == null ? 0 : haul(graph, docks, outside, door, trade.delivered(shop) * 100 / Freight.LOAD, load);
        }
        // Los visitantes: cada uno llega por donde puede y de ahi va a lo que haya que ver.
        List<Rail.Regional> regionals = city.rail().regionals(city.roads());
        List<Integer> calls = city.boats().calls(city.utilities());
        int calling = passengers.riders.length - calls.size();
        List<Building> sights = Tourism.sights(city);
        List<Tree> toSights = sights.stream().map(sight -> graph.access(sight) == null ? null : graph.tree(graph.access(sight))).toList();
        List<Passengers.Way> onFoot = sights.stream().map(passengers::way).toList();
        long wanting = 100L * Tourism.appeal(city) * (coverage.has(BuildingKind.GREAT_WHEEL) ? 100 + Tourism.WHEEL : 100) / 100;
        long visitors = 0;
        if (wanting > 0) {
            if (outside != null) {
                long driving = Math.min(wanting * Tourism.BY_ROAD / 100, graph.room(border, load));
                visitors += driving;
                total += roam(graph, passengers, sights, toSights, onFoot, null, border, driving, load);
            }
            for (int i = 0; i < regionals.size(); i++) {
                Building station = city.rail().buildingOf(city, regionals.get(i).station());
                Road gate = station == null ? null : graph.near(station);
                long riding = gate == null ? 0 : passengers.arrive(calling - regionals.size() + i, wanting * Tourism.BY_TRAIN / 100 / regionals.size());
                visitors += riding;
                total += roam(graph, passengers, sights, toSights, onFoot, station, gate, riding, load);
            }
            for (int i = 0; i < calls.size(); i++) {
                Building pier = city.utilities().building(calls.get(i));
                Road gate = graph.near(pier);
                long sailing = gate == null ? 0 : passengers.arrive(calling + i, wanting * Tourism.BY_BOAT / 100 / calls.size());
                visitors += sailing;
                total += roam(graph, passengers, sights, toSights, onFoot, pier, gate, sailing, load);
            }
            for (Field field : airports) {
                Building airport = city.utilities().building(field.key);
                long flying = Math.min(field.left, wanting * (airport.kind() == BuildingKind.AIRPORT ? Tourism.BY_JET : Tourism.BY_PROPELLER) / 100 / airports.size());
                field.left -= flying;
                visitors += flying;
                total += roam(graph, passengers, sights, toSights, onFoot, Airport.entrance(airport), graph.access(airport), flying, load);
            }
        }
        Map<Integer, Integer> flyers = new HashMap<>();
        airports.forEach(field -> flyers.put(field.key, (int) ((field.room - field.left) / 100)));
        int fees = flyers.values().stream().mapToInt(Integer::intValue).sum() * 2 * Airport.FEE / 100;
        Map<Integer, Integer> cargo = new HashMap<>();
        docks.forEach(dock -> cargo.put(dock.key, (int) ((dock.room - dock.left) / 100)));
        Map<Integer, Integer> loads = new HashMap<>();
        for (int way = 0; way < graph.size; way++) {
            if (load[way] > 0) {
                loads.put(way(graph.road(way), graph.forward[way]), (int) Math.ceilDiv(load[way], 100L));
            }
        }
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < routes.size(); i++) {
            lines.add(new Line(routes.get(i), (int) (passengers.riders[i] / 100)));
        }
        List<Integer> aboard = new ArrayList<>();
        List<Integer> under = new ArrayList<>();
        List<Integer> trains = new ArrayList<>();
        List<Integer> ferries = new ArrayList<>();
        int metro = routes.size() + trams.lines().size();
        int afloat = metro + city.metro().lines().size();
        int ashore = afloat + city.boats().lines().size();
        for (int i = routes.size(); i < passengers.riders.length; i++) {
            (i < metro ? aboard : i < afloat ? under : i < ashore || i >= calling ? ferries : trains).add((int) (passengers.riders[i] / 100));
        }
        Map<Integer, Integer> turning = new HashMap<>();
        for (int move = 0; move < graph.moves.length; move++) {
            if (graph.moves[move] > 0) {
                turning.put(way(graph.road(move >> 3), graph.forward[move >> 3]) << 3 | move & 7, (int) Math.ceilDiv(graph.moves[move], 100L));
            }
        }
        Map<Integer, Double> queues = graph.queues(loads, turning);
        Traffic traffic = new Traffic(loads, turning, queues, (int) (total / 100), 0, (int) (bikes / 100), lines, trams, aboard, under, trains, ferries, cargo, flyers, (int) (visitors / 100), passengers.income() + fees, (int) (passengers.changed / 100), city.roads());
        return new Traffic(loads, turning, queues, traffic.trips, traffic.countJam(graph), traffic.cyclists, lines, trams, aboard, under, trains, ferries, cargo, flyers, traffic.visitors, traffic.income, traffic.changes, city.roads());
    }

    /** De cada cien, los que suma al autobus que vaya siempre por su carril. */
    private static final int BUS_LANE_SHARE = 30;

    /** De cada cien que no cogen nada de eso, los que van en bici si todo el camino tiene carril, y hasta cuantas celdas. */
    private static final int BIKE_SHARE = 35;
    private static final int BIKE_REACH = 45;

    /** Los autobuses, los tranvias, el metro, los ferris, los trenes y los que vienen de fuera, en su orden. */
    private static List<Passengers.Ride> rides(City city, List<Route> routes, Trams trams) {
        List<Passengers.Ride> rides = new ArrayList<>();
        for (int i = 0; i < routes.size(); i++) {
            BusLine line = city.lines().get(i);
            Route route = routes.get(i);
            if (route == null) {
                rides.add(new Passengers.Ride(Transit.Mode.BUS, List.of(), new int[0], true, 0, 0, 0));
                continue;
            }
            List<Integer> stops = line.stops().stream().filter(stop -> BusLine.canStop(city.roads(), stop)).toList();
            int[] legs = new int[stops.size()];
            int from = 0;
            for (int j = 0; j < legs.length; j++) {
                for (int leg = from; leg <= route.stops.get(j); leg++) {
                    legs[j] += (int) (route.legs.get(leg).road.length() * 100 / route.legs.get(leg).road.type().speed());
                }
                from = route.stops.get(j) + 1;
                legs[j] += STOPPING_TIME;
            }
            double reserved = route.reserved();
            // Sin carril propio, el autobus se come los mismos atascos que los coches.
            rides.add(new Passengers.Ride(Transit.Mode.BUS, stops, legs, true, Transit.Mode.BUS.share + BUS_LANE_SHARE * reserved - 0.2 * city.jam() * (1 - reserved), line.room(),
                    Math.min(MOST_WAIT, Arrays.stream(legs).sum() / line.buses() / 2)));
        }
        for (int i = 0; i < trams.lines().size(); i++) {
            Trams.Line line = trams.lines().get(i);
            int[] legs = new int[line.stops().size() - 1];
            int stop = 0;
            for (Trams.Leg leg : line.legs()) {
                legs[Math.min(stop, legs.length - 1)] += (int) (leg.road().length() * 100 / TRAM_SPEED);
                stop += stop + 1 < line.stops().size() && leg.to() == line.stops().get(stop + 1) ? 1 : 0;
            }
            rides.add(new Passengers.Ride(Transit.Mode.TRAM, line.stops(), legs, false, Transit.Mode.TRAM.share, trams.room(i), Math.min(MOST_WAIT, Arrays.stream(legs).sum() / Math.max(1, trams.count(i)))));
        }
        for (Metro.Line line : city.metro().lines()) {
            Metro.Route route = city.metro().route(line.stops());
            if (route == null) {
                rides.add(new Passengers.Ride(Transit.Mode.METRO, List.of(), new int[0], false, 0, 0, 0));
                continue;
            }
            int[] legs = legs(route, Metro.SPEED);
            rides.add(new Passengers.Ride(Transit.Mode.METRO, route.stops().stream().map(route.cells()::get).toList(), legs, false, Transit.Mode.METRO.share, line.trains() * Metro.ROOM,
                    Math.min(MOST_WAIT, Arrays.stream(legs).sum() / line.trains())));
        }
        for (Boats.Line line : city.boats().lines()) {
            Metro.Route route = Boats.route(city.utilities(), line);
            int[] legs = route == null ? new int[0] : legs(route, Boats.SPEED);
            rides.add(new Passengers.Ride(Transit.Mode.FERRY, route == null ? List.of() : Boats.doors(city.utilities(), line), legs, false, route == null ? 0 : Transit.Mode.FERRY.share, line.plan().trains() * Boats.ROOM,
                    Math.min(MOST_WAIT, Arrays.stream(legs).sum() / line.plan().trains())));
        }
        for (Metro.Line line : city.rail().lines()) {
            Metro.Route route = city.rail().route(city.roads(), line.stops());
            int[] legs = route == null ? new int[0] : legs(route, Rail.SPEED);
            rides.add(new Passengers.Ride(Transit.Mode.TRAIN, route == null ? List.of() : route.stops().stream().map(route.cells()::get).toList(), legs, false, route == null ? 0 : Transit.Mode.TRAIN.share, line.trains() * Rail.ROOM,
                    Math.min(MOST_WAIT, Arrays.stream(legs).sum() / line.trains())));
        }
        for (Rail.Regional regional : city.rail().regionals(city.roads())) {
            rides.add(new Passengers.Ride(Transit.Mode.TRAIN, List.of(regional.exit(), regional.station()), legs(regional.route(), Rail.SPEED), false, Transit.Mode.TRAIN.share, REGIONALS * Rail.ROOM, MOST_WAIT / 2, true));
        }
        for (int pier : city.boats().calls(city.utilities())) {
            List<Integer> cells = city.boats().ports().get(pier).in();
            int[] legs = legs(new Metro.Route(cells, List.of(0, cells.size() - 1)), Boats.SPEED);
            rides.add(new Passengers.Ride(Transit.Mode.FERRY, List.of(cells.getFirst(), Boats.door(city.utilities().building(pier))), legs, false, Transit.Mode.FERRY.share, Boats.ROOM, MOST_WAIT / 2, true));
        }
        return rides;
    }

    /** Cuantos trenes de fuera llegan al dia por cada salida. */
    public static final int REGIONALS = 2;

    /** Lo que se tarda de cada parada a la siguiente. */
    private static int[] legs(Metro.Route route, double speed) {
        int[] legs = new int[route.stops().size() - 1];
        for (int i = 0; i < legs.length; i++) {
            legs[i] = (int) (route.length(route.stops().get(i), route.stops().get(i + 1)) * 100 / speed) + STOPPING_TIME;
        }
        return legs;
    }

    /** Lo que se pierde en cada parada, lo deprisa que va un tranvia y lo mas que se espera. */
    private static final int STOPPING_TIME = 800;
    private static final double TRAM_SPEED = 1.6;
    private static final int MOST_WAIT = 20_000;

    private int countJam(Graph graph) {
        double all = 0;
        double stuck = 0;
        for (int way = 0; way < graph.size; way++) {
            Road road = graph.road(way);
            double moving = load(road, graph.forward[way]) * road.length();
            all += moving;
            stuck += moving * Math.clamp((fullness(road, graph.forward[way]) - 0.9) / 0.6, 0, 1);
        }
        return all == 0 ? 0 : (int) Math.round(100 * stuck / all);
    }

    /** Lo que se tarda desde cada sentido de cada tramo hasta un sitio, y desde el sitio hasta cada uno, con el siguiente paso. */
    private record Tree(int[] costTo, int[] next, int[] costFrom, int[] previous) {
    }

    /** Numeros de menor a mayor: lo que se tarda en llegar a un arco, y el arco. */
    private static final class Heap {
        private long[] all = new long[256];
        private int size;

        void add(long value) {
            if (size == all.length) {
                all = Arrays.copyOf(all, size * 2);
            }
            int at = size++;
            while (at > 0 && all[(at - 1) / 2] > value) {
                all[at] = all[(at - 1) / 2];
                at = (at - 1) / 2;
            }
            all[at] = value;
        }

        long poll() {
            long top = all[0];
            long last = all[--size];
            int at = 0;
            for (int child = 1; child < size; child = at * 2 + 1) {
                if (child + 1 < size && all[child + 1] < all[child]) {
                    child++;
                }
                if (all[child] >= last) {
                    break;
                }
                all[at] = all[child];
                at = child;
            }
            all[at] = last;
            return top;
        }
    }

    /** La red con un arco por cada sentido de cada tramo. Los caminos van de arco en arco, que asi se saben los giros. */
    private static final class Graph {
        private final RoadNetwork network;
        private final Road[] roads;
        private final boolean[] forward;
        private final int size;
        private final Map<Integer, List<Integer>> leaving = new HashMap<>();
        private final Map<Integer, List<Integer>> arriving = new HashMap<>();
        private final Map<Integer, Integer> index = new HashMap<>();
        @Nullable
        private int[][] ahead;
        @Nullable
        private int[][] behind;
        /** Lo que en los cruces va de cada arco a cada brazo, en centesimas. */
        private final long[] moves;
        /** Los arcos que acaban en un cruce. */
        private final boolean[] meets;

        Graph(RoadNetwork network) {
            this.network = network;
            List<Road> sorted = network.roads().stream().filter(road -> road.type() != RoadType.RAIL).sorted(Comparator.comparingInt(Road::key)).toList();
            roads = new Road[sorted.size() * 2];
            forward = new boolean[roads.length];
            int count = 0;
            for (Road road : sorted) {
                for (boolean ahead : new boolean[] {true, false}) {
                    if (allows(road, ahead)) {
                        roads[count] = road;
                        forward[count] = ahead;
                        index.put(way(road, ahead), count);
                        leaving.computeIfAbsent(ahead ? road.start() : road.end(), node -> new ArrayList<>()).add(count);
                        arriving.computeIfAbsent(ahead ? road.end() : road.start(), node -> new ArrayList<>()).add(count);
                        count++;
                    }
                }
            }
            size = count;
            moves = new long[size << 3];
            meets = new boolean[size];
            Map<Integer, Boolean> known = new HashMap<>();
            for (int way = 0; way < size; way++) {
                meets[way] = known.computeIfAbsent(end(way), node -> network.at(node).size() > 2 && network.at(node).stream().noneMatch(road -> road.type().ring > 0));
            }
        }

        private int end(int way) {
            return forward[way] ? roads[way].end() : roads[way].start();
        }

        /** Lo que se espera en cada cruce: manda el carril mas lleno, y la cola llega hasta unos tramos mas atras. */
        Map<Integer, Double> queues(Map<Integer, Integer> loads, Map<Integer, Integer> turning) {
            Map<Integer, Double> queues = new HashMap<>();
            for (int way = 0; way < size; way++) {
                if (!meets[way] || !loads.containsKey(way(roads[way], forward[way]))) {
                    continue;
                }
                double full = waiting(way, loads, turning);
                int at = way;
                for (int back = 0; back < QUEUE && at >= 0 && full > 0; back++) {
                    queues.merge(way(roads[at], forward[at]), full, Math::max);
                    full -= EASING;
                    // Hacia atras, hasta el cruce anterior.
                    int start = forward[at] ? roads[at].start() : roads[at].end();
                    List<Integer> before = network.at(start).size() == 2 ? arriving.getOrDefault(start, List.of()) : List.of();
                    int here = at;
                    at = before.stream().filter(other -> roads[other] != roads[here]).findFirst().orElse(-1);
                }
            }
            return queues;
        }

        private double waiting(int way, Map<Integer, Integer> loads, Map<Integer, Integer> turning) {
            Road road = roads[way];
            int node = end(way);
            int count = road.type().lanes().length;
            int arm = Lanes.arm(road, node);
            int[] open = new int[Lanes.ARMS];
            for (int link : network.links(node)) {
                if (Lanes.fromArm(link) == arm) {
                    open[Lanes.toArm(link)] |= 1 << Lanes.fromLane(link);
                }
            }
            // Cada uno coge el carril menos lleno de los que le llevan: el que queda peor lo dice el grupo de carriles mas cargado.
            double most = 0;
            for (int group = 1; group < 1 << count; group++) {
                double sum = 0;
                for (int to = 0; to < Lanes.ARMS; to++) {
                    sum += open[to] != 0 && (open[to] & ~group) == 0 ? turning.getOrDefault(way(road, forward[way]) << 3 | to, 0) : 0;
                }
                most = Math.max(most, sum / Integer.bitCount(group));
            }
            return most * count / (road.type().capacity(forward[way] != road.reversed()) * passing(way, node, loads));
        }

        /** Que parte de lo que cabe deja pasar un cruce a quien llega por un arco. */
        private double passing(int way, int node, Map<Integer, Integer> loads) {
            if (network.hasLights(node)) {
                return LIGHTS;
            }
            Road road = roads[way];
            boolean signed = network.crossing(node).control() == Crossing.Control.SIGNS;
            Crossing.Sign sign = network.sign(node, road);
            if (network.isHighway(node) && !signed) {
                return 1;
            }
            double crossing = 0;
            for (int other : arriving.getOrDefault(node, List.of())) {
                boolean across = roads[other].direction() != road.direction();
                if (across && (!signed || sign != Crossing.Sign.PRIORITY && network.sign(node, roads[other]) == Crossing.Sign.PRIORITY)) {
                    crossing = Math.max(crossing, Math.min(1, flow(loads.getOrDefault(way(roads[other], forward[other]), 0), roads[other], forward[other])));
                }
            }
            return !signed ? 1 - LOOKING * crossing : switch (sign) {
                case PRIORITY -> 1;
                case YIELD -> 1 - YIELDING * crossing;
                case STOP -> 1 - STOPPING - YIELDING * crossing;
            };
        }

        Road road(int way) {
            return roads[way];
        }

        private int cost(int way) {
            return (int) (roads[way].length() * 100 / roads[way].type().speed());
        }

        /** Si puede pasar un autobus. */
        private boolean isOpen(int way) {
            return roads[way].type().hasCars();
        }

        /** Lo que le cuesta a un autobus, que se desvia un poco con tal de ir por su carril. */
        private int busCost(int way) {
            return roads[way].type().extra == RoadType.Extra.BUS ? cost(way) * 2 / 5 : cost(way);
        }

        @Nullable
        Route route(List<Integer> stops) {
            List<Integer> open = stops.stream().filter(stop -> BusLine.canStop(network, stop)).toList();
            if (open.size() < 2) {
                return null;
            }
            List<Integer> ways = new ArrayList<>();
            List<Integer> arrivals = new ArrayList<>();
            for (int i = 0; i < open.size(); i++) {
                List<Integer> leg = drive(ways.isEmpty() ? -1 : ways.getLast(), open.get(i), open.get((i + 1) % open.size()));
                if (leg == null) {
                    return null;
                }
                ways.addAll(leg);
                arrivals.add(ways.size() - 1);
            }
            return new Route(ways.stream().map(way -> new Leg(roads[way], forward[way])).toList(), arrivals);
        }

        /** De una parada a la siguiente. @param last el arco por el que se ha llegado, o -1 si se empieza */
        @Nullable
        private List<Integer> drive(int last, int from, int to) {
            int[] costs = new int[size];
            int[] steps = new int[size];
            Arrays.fill(costs, Integer.MAX_VALUE);
            Arrays.fill(steps, -1);
            PriorityQueue<Long> queue = new PriorityQueue<>();
            for (int way : leaving.getOrDefault(from, List.of())) {
                if (isOpen(way) && (last < 0 || turns(network, roads[last], forward[last], roads[way], forward[way]))) {
                    costs[way] = busCost(way);
                    queue.add((long) costs[way] << 32 | way);
                }
            }
            while (!queue.isEmpty()) {
                long top = queue.poll();
                int way = (int) top;
                if (top >>> 32 != costs[way]) {
                    continue;
                }
                int node = forward[way] ? roads[way].end() : roads[way].start();
                if (node == to) {
                    List<Integer> path = new ArrayList<>();
                    for (int at = way; at >= 0; at = steps[at]) {
                        path.add(at);
                    }
                    return path.reversed();
                }
                for (int other : leaving.getOrDefault(node, List.of())) {
                    int cost = costs[way] + busCost(other);
                    if (isOpen(other) && cost < costs[other] && turns(network, roads[way], forward[way], roads[other], forward[other])) {
                        costs[other] = cost;
                        steps[other] = way;
                        queue.add((long) cost << 32 | other);
                    }
                }
            }
            return null;
        }

        /** La calle a la que da un edificio. */
        @Nullable
        Road access(Building building) {
            Road best = null;
            for (int x = -2; x < building.width() + 2; x++) {
                for (int z = -2; z < building.depth() + 2; z++) {
                    for (Road road : network.at(Road.node(building.x() + x, building.z() + z))) {
                        if (road.type().street && !road.isOver() && !road.isUnder() && (best == null || road.key() < best.key()) && BuildingDraft.faces(building, road)) {
                            best = road;
                        }
                    }
                }
            }
            return best;
        }

        /** La calle a la que se sale andando desde una estacion o un muelle, que no hace falta que la toquen. */
        @Nullable
        Road near(Building building) {
            Road best = access(building);
            double least = best != null ? 0 : OUT_OF_THE_WAY * Grid.CELL;
            for (int x = -OUT_OF_THE_WAY; least > 0 && x < building.width() + OUT_OF_THE_WAY; x++) {
                for (int z = -OUT_OF_THE_WAY; z < building.depth() + OUT_OF_THE_WAY; z++) {
                    for (Road road : network.at(Road.node(building.x() + x, building.z() + z))) {
                        double away = building.distance(road.worldX(0.5), road.worldZ(0.5));
                        if (road.type().street && !road.isOver() && !road.isUnder() && away > 0 && away < least) {
                            least = away;
                            best = road;
                        }
                    }
                }
            }
            return best;
        }

        /** Por donde se sale del mapa: el tramo mas alejado de los de fuera. */
        @Nullable
        Road border() {
            Road best = null;
            int far = 0;
            for (int way = 0; way < size; way++) {
                Road road = roads[way];
                int away = Math.max(Math.max(Grid.MIN - road.x(), road.x() - Grid.MAX), Math.max(Grid.MIN - road.z(), road.z() - Grid.MAX));
                if (away > far) {
                    far = away;
                    best = road;
                }
            }
            return best;
        }

        /** Los visitantes que caben por la entrada, en centesimas: si va cargada, casi todos se quedan en casa. */
        long room(Road border, long[] load) {
            long room = Long.MAX_VALUE;
            for (boolean ahead : new boolean[] {true, false}) {
                Integer way = index.get(way(border, ahead));
                if (way != null) {
                    long full = border.type().capacity(ahead != border.reversed());
                    room = Math.min(room, Math.clamp(full * Tourism.ROAD_FULL - load[way], full * Tourism.ROAD_LEAST, full * Tourism.ROAD_MOST));
                }
            }
            return room == Long.MAX_VALUE ? 0 : room;
        }

        Tree tree(Road place) {
            int[][] to = search(place, true);
            int[][] from = search(place, false);
            return new Tree(to[0], to[1], from[0], from[1]);
        }

        /** Los arcos por los que se puede seguir desde cada uno, o desde los que se llega a el. Mirar los giros es lo que mas tarda. */
        private int[][] around(boolean back) {
            int[][] around = back ? behind : ahead;
            if (around == null) {
                around = new int[size][];
                for (int way = 0; way < size; way++) {
                    int here = way;
                    int node = back == forward[way] ? roads[way].start() : roads[way].end();
                    around[way] = (back ? arriving : leaving).getOrDefault(node, List.of()).stream().mapToInt(other -> other)
                            .filter(other -> back ? turns(network, roads[other], forward[other], roads[here], forward[here]) : turns(network, roads[here], forward[here], roads[other], forward[other])).toArray();
                }
                if (back) {
                    behind = around;
                } else {
                    ahead = around;
                }
            }
            return around;
        }

        /** @param back si se busca hacia atras: como llegar al sitio, y no como salir de el */
        private int[][] search(Road place, boolean back) {
            int[] costs = new int[size];
            int[] steps = new int[size];
            Arrays.fill(costs, Integer.MAX_VALUE);
            Arrays.fill(steps, -1);
            Heap queue = new Heap();
            for (boolean ahead : new boolean[] {true, false}) {
                Integer way = index.get(way(place, ahead));
                if (way != null) {
                    costs[way] = 0;
                    queue.add(way);
                }
            }
            int[][] around = around(back);
            while (queue.size > 0) {
                long top = queue.poll();
                int way = (int) top;
                if (top >>> 32 != costs[way]) {
                    continue;
                }
                for (int other : around[way]) {
                    int cost = costs[way] + cost(other);
                    if (cost < costs[other]) {
                        costs[other] = cost;
                        steps[other] = way;
                        queue.add((long) cost << 32 | other);
                    }
                }
            }
            return new int[][] {costs, steps};
        }

        /** Lleva unos viajes de una puerta a un sitio y los trae de vuelta. @return los que han podido ir */
        long travel(Tree tree, Road door, long trips, long[] load) {
            boolean went = follow(tree.costTo, tree.next, door, trips, load, false);
            follow(tree.costFrom, tree.previous, door, trips, load, true);
            return went ? trips : 0;
        }

        /** De unos viajes, los que se hacen en bici: tantos mas cuanto mas carril bici hay por el camino, si no queda lejos. */
        long cycles(Tree tree, Road door, long trips) {
            int best = start(tree.costTo, door);
            double ride = 0;
            double all = 0;
            for (int way = best; way >= 0; way = tree.next[way]) {
                double length = roads[way].length() / Grid.CELL;
                all += length;
                ride += roads[way].type().extra == RoadType.Extra.BIKE || !roads[way].type().hasCars() ? length : 0;
            }
            return all == 0 || all > BIKE_REACH || ride == 0 ? 0 : (long) (trips * BIKE_SHARE * ride / all / 100);
        }

        /** Lo que se tarda en coche desde una puerta. */
        int driving(Tree tree, Road door) {
            int best = start(tree.costTo, door);
            return best < 0 ? Integer.MAX_VALUE / 8 : tree.costTo[best];
        }

        /** Por que sentido se sale de una puerta, o -1 si no se puede. */
        private int start(int[] costs, Road door) {
            int best = -1;
            for (boolean ahead : new boolean[] {true, false}) {
                Integer way = index.get(way(door, ahead));
                if (way != null && costs[way] != Integer.MAX_VALUE && (best < 0 || costs[way] < costs[best])) {
                    best = way;
                }
            }
            return best;
        }

        private boolean follow(int[] costs, int[] steps, Road door, long trips, long[] load, boolean back) {
            int best = start(costs, door);
            for (int way = best; way >= 0; way = steps[way]) {
                // Por una calle peatonal se va andando hasta donde esta el coche.
                load[way] += roads[way].type().hasCars() ? trips : 0;
                int from = back ? steps[way] : way;
                int to = back ? way : steps[way];
                if (from >= 0 && to >= 0 && meets[from] && roads[from].type().hasCars()) {
                    moves[from << 3 | Lanes.arm(roads[to], end(from))] += trips;
                }
            }
            return best >= 0;
        }
    }
}
