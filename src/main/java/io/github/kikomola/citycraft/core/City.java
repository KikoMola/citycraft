package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import javax.annotation.Nullable;

/**
 * El estado de la ciudad: la unica fuente de verdad. Es inmutable y avanza a pasos fijos, asi que da lo mismo a que
 * velocidad se juegue: el mismo paso trae siempre el mismo resultado.
 *
 * @param step       pasos de la simulacion desde la fundacion
 * @param money      dinero en caja
 * @param population vecinos
 * @param roads      las carreteras
 * @param utilities  los edificios, el tendido y las tuberias
 * @param zones      las celdas reservadas
 * @param life       lo que pasa dentro de cada edificio de una zona, por su clave
 * @param budget     los impuestos, el prestamo y los numeros rojos
 * @param jam        cuanto se atasca el trafico, de 0 a 100
 * @param lines      las lineas de autobus
 * @param fill       lo que llevan dentro los edificios que se llenan, por su clave
 * @param studies    lo que han estudiado los vecinos, de 0 a {@link #EDUCATED}: cambia despacio
 * @param stations   las estaciones de tranvia: su celda, y si es un final
 * @param fires      los edificios en llamas, por su clave, con los turnos que llevan
 * @param districts  los barrios
 * @param industry   lo que se ha decidido fabricar y lo que hay en los almacenes
 * @param transit    lo que cuesta ir en transporte publico
 */
public record City(long step, long money, int population, RoadNetwork roads, Utilities utilities, Zones zones, Map<Integer, Life> life,
                   Budget budget, int jam, List<BusLine> lines, Map<Integer, Integer> fill, int studies,
                   Map<Integer, Boolean> stations, Map<Integer, Integer> fires, Districts districts, Industry industry, Transit transit) {
    public static final int EDUCATED = 1_000;
    public static final long STARTING_MONEY = 70_000;

    public City {
        money = budget.creative() ? Budget.ENDLESS : money;
    }

    /** Una ciudad recien fundada, solo con la autopista que la une con el resto del mundo. */
    public static City found(Terrain terrain) {
        return found(terrain, false);
    }

    /** @param creative si se juega sin cuentas */
    public static City found(Terrain terrain, boolean creative) {
        return new City(0, STARTING_MONEY, 0, Highway.lay(terrain), Utilities.EMPTY, Zones.EMPTY, Map.of(), creative ? Budget.CREATIVE : Budget.START, 0, List.of(), Map.of(), 0, Map.of(), Map.of(), Districts.EMPTY, Industry.NONE, Transit.START);
    }

    /** El terreno que es de la ciudad. */
    public Parcels parcels() {
        return roads.parcels();
    }

    /** Compra una casilla de terreno. Devuelve la misma ciudad si no se puede. */
    public City buy(Terrain terrain, int parcel) {
        if (!parcels().canReach(parcel) || parcels().price(terrain, parcel) > money) {
            return this;
        }
        // Las vias que salian por ahi pasan a ser de dentro, y las que se quedaban a las puertas ya llegan.
        return pay(parcels().price(terrain, parcel), Rail.extend(terrain, roads.with(parcels().with(parcel))), utilities);
    }

    public Calendar date() {
        return Calendar.at(step);
    }

    /** Una ciudad sin zonas ni vecinos. */
    public City(long step, long money, int population, RoadNetwork roads, Utilities utilities) {
        this(step, money, population, roads, utilities, Zones.EMPTY, Map.of(), Budget.START, 0, List.of(), Map.of(), 0, Map.of(), Map.of(), Districts.EMPTY, Industry.NONE, Transit.FREE);
    }

    /** Pasa un instante, sin que ocurra nada mas: de eso se encarga {@link Simulation}. */
    City next() {
        return new City(step + 1, money, population, roads, utilities, zones, life, budget, jam, lines, fill, studies, stations, fires, districts, industry, transit);
    }

    City with(Utilities now, Map<Integer, Life> lives, int people) {
        return new City(step, money, people, roads, now, zones, lives, budget, jam, lines, fill, studies, stations, fires, districts, industry, transit);
    }

    /** Con otras cifras. */
    public City with(long nowStep, long nowMoney, int people, Budget nowBudget) {
        return new City(nowStep, nowMoney, people, roads, utilities, zones, life, nowBudget, jam, lines, fill, studies, stations, fires, districts, industry, transit);
    }

    /** Con otras obras. */
    public City with(RoadNetwork network, Utilities now) {
        return new City(step, money, population, network, now, zones, life, budget, jam, lines, fill, studies, stations, fires, districts, industry, transit);
    }

    public City withJam(int nowJam) {
        return new City(step, money, population, roads, utilities, zones, life, budget, nowJam, lines, fill, studies, stations, fires, districts, industry, transit);
    }

    public City with(Zones painted) {
        return new City(step, money, population, roads, utilities, painted, life, budget, jam, lines, fill, studies, stations, fires, districts, industry, transit);
    }

    public City withFill(Map<Integer, Integer> nowFill) {
        return new City(step, money, population, roads, utilities, zones, life, budget, jam, lines, Map.copyOf(nowFill), studies, stations, fires, districts, industry, transit);
    }

    public City withStations(Map<Integer, Boolean> nowStations) {
        return new City(step, money, population, roads, utilities, zones, life, budget, jam, lines, fill, studies, Map.copyOf(nowStations), fires, districts, industry, transit);
    }

    /** Pone una estacion de tranvia, o cambia la que hay. Devuelve la misma ciudad si no se puede. @param end si es un final */
    public City addStation(int node, boolean end) {
        Boolean old = stations.get(node);
        long cost = (end ? Trams.END_COST : Trams.STATION_COST) - (old == null ? 0 : stationRefund(node));
        if (old != null && old == end || old == null && stations.size() >= Trams.MOST_STATIONS || !Trams.canStop(roads, node) || cost > money) {
            return this;
        }
        Map<Integer, Boolean> more = new HashMap<>(stations);
        more.put(node, end);
        return withStations(more).with(step, money - cost, population, budget);
    }

    /** Lo que se recupera al quitar una estacion. */
    public long stationRefund(int node) {
        return (stations.get(node) ? Trams.END_COST : Trams.STATION_COST) / 2;
    }

    /** Quita una estacion. Devuelve la misma ciudad si no la hay. */
    public City removeStation(int node) {
        if (!stations.containsKey(node)) {
            return this;
        }
        Map<Integer, Boolean> less = new HashMap<>(stations);
        less.remove(node);
        return withStations(less).with(step, money + stationRefund(node), population, budget);
    }

    // --- Metro ---

    public Metro metro() {
        return transit.metro();
    }

    public Boats boats() {
        return transit.boats();
    }

    public Rail rail() {
        return transit.rail();
    }

    private City pay(long cost, Rail now) {
        return with(step, money - cost, population, budget).with(transit.with(now));
    }

    private City pay(long cost, Metro now) {
        return with(step, money - cost, population, budget).with(transit.with(now));
    }

    /** Hace un tunel de metro. Devuelve la misma ciudad si no se puede. */
    public City digMetro(int from, int to) {
        Metro.Draft draft = metro().draft(parcels(), from, to, money);
        return !budget.reached(Metro.FROM) || draft.problem() != null || draft.tracks().isEmpty() ? this : pay(draft.cost(), metro().withTracks(draft.tracks()));
    }

    /** Pone una estacion de metro. Devuelve la misma ciudad si no se puede. */
    public City addMetroStation(int node) {
        if (!budget.reached(Metro.FROM) || metro().stations().contains(node) || metro().stations().size() >= Metro.MOST_STATIONS || !Metro.canStop(roads, node) || Metro.STATION_COST > money) {
            return this;
        }
        Set<Integer> more = new HashSet<>(metro().stations());
        more.add(node);
        return pay(Metro.STATION_COST, metro().withStations(more));
    }

    /** Lo que se recupera al quitar lo que hay de metro en una celda: la estacion, o si no, el tunel hasta la siguiente. */
    public long metroRefund(int cell) {
        return metro().stations().contains(cell) ? Metro.STATION_COST / 2 : (long) metro().stretch(cell).size() * Metro.TRACK_COST / 2;
    }

    public City removeMetro(int cell) {
        long back = metroRefund(cell);
        if (metro().stations().contains(cell)) {
            Set<Integer> less = new HashSet<>(metro().stations());
            less.remove(cell);
            return pay(-back, metro().withStations(less));
        }
        Set<Span> gone = metro().stretch(cell);
        return gone.isEmpty() ? this : pay(-back, metro().without(gone));
    }

    /** Pone una linea. No cuesta nada, que ya se han pagado los tuneles y las estaciones. */
    public City addMetroLine(Metro.Line line) {
        if (metro().lines().size() >= Metro.MOST_LINES || !metro().isValid(line)) {
            return this;
        }
        List<Metro.Line> more = new ArrayList<>(metro().lines());
        more.add(line);
        return pay(0, metro().withLines(more));
    }

    public City removeMetroLine(int index) {
        if (index < 0 || index >= metro().lines().size()) {
            return this;
        }
        List<Metro.Line> less = new ArrayList<>(metro().lines());
        less.remove(index);
        return pay(0, metro().withLines(less));
    }

    /** Cambia como es una linea, pero no sus estaciones. */
    public City changeMetroLine(int index, String name, int color, int trains) {
        if (index < 0 || index >= metro().lines().size()) {
            return this;
        }
        Metro.Line now = new Metro.Line(metro().lines().get(index).stops(), name, color, trains);
        if (!now.isFine() || now.equals(metro().lines().get(index))) {
            return this;
        }
        List<Metro.Line> all = new ArrayList<>(metro().lines());
        all.set(index, now);
        return pay(0, metro().withLines(all));
    }

    // --- Tren ---

    /** Pone una estacion de tren. Devuelve la misma ciudad si no se puede. */
    public City addRailStation(Terrain terrain, int node, Rail.Station station) {
        if (rail().stations().containsKey(node)) {
            return this;
        }
        Rail.Draft draft = Rail.draft(terrain, this, node, station);
        if (!draft.isValid()) {
            return this;
        }
        Utilities now = utilities;
        for (Building building : draft.buildings()) {
            now = now.with(building);
        }
        Map<Integer, Rail.Station> more = new HashMap<>(rail().stations());
        more.put(node, station);
        return pay(draft.cost(), Rail.level(roads, node), now).with(transit.with(rail().withStations(more)));
    }

    public City removeRailStation(int node) {
        Rail.Station station = rail().stations().get(node);
        if (station == null) {
            return this;
        }
        Utilities left = utilities;
        for (int key : Rail.lots(node, station, utilities)) {
            left = left.without(key);
        }
        Map<Integer, Rail.Station> less = new HashMap<>(rail().stations());
        less.remove(node);
        return pay(-railRefund(station), roads, left).with(transit.with(rail().withStations(less)));
    }

    private static long railRefund(Rail.Station station) {
        return station.kind().cost / 2;
    }

    /** Pone una linea de tren. No cuesta nada, que ya se han pagado las vias y las estaciones. */
    public City addRailLine(Metro.Line line) {
        if (rail().lines().size() >= Rail.MOST_LINES || !rail().isValid(roads, line)) {
            return this;
        }
        List<Metro.Line> more = new ArrayList<>(rail().lines());
        more.add(line);
        return pay(0, rail().withLines(more));
    }

    public City removeRailLine(int index) {
        if (index < 0 || index >= rail().lines().size()) {
            return this;
        }
        List<Metro.Line> less = new ArrayList<>(rail().lines());
        less.remove(index);
        return pay(0, rail().withLines(less));
    }

    /** Cambia como es una linea, pero no sus estaciones. */
    public City changeRailLine(int index, String name, int color, int trains) {
        if (index < 0 || index >= rail().lines().size()) {
            return this;
        }
        Metro.Line now = new Metro.Line(rail().lines().get(index).stops(), name, color, trains);
        if (!now.isFine() || now.equals(rail().lines().get(index))) {
            return this;
        }
        List<Metro.Line> all = new ArrayList<>(rail().lines());
        all.set(index, now);
        return pay(0, rail().withLines(all));
    }

    // --- Barcos ---

    /** Pone una linea de ferry entre muelles. No cuesta nada, que ya se han pagado. */
    public City addFerryLine(Terrain terrain, Metro.Line plan) {
        Metro.Route route = boats().lines().size() >= Boats.MOST_LINES || !Boats.isValid(plan) ? null : Boats.plot(terrain, utilities, plan.stops());
        if (route == null) {
            return this;
        }
        List<Boats.Line> more = new ArrayList<>(boats().lines());
        more.add(new Boats.Line(plan, route));
        return with(transit.with(boats().withLines(more)));
    }

    public City removeFerryLine(int index) {
        if (index < 0 || index >= boats().lines().size()) {
            return this;
        }
        List<Boats.Line> less = new ArrayList<>(boats().lines());
        less.remove(index);
        return with(transit.with(boats().withLines(less)));
    }

    /** Cambia como es una linea, pero no sus muelles. */
    public City changeFerryLine(int index, String name, int color, int ferries) {
        if (index < 0 || index >= boats().lines().size()) {
            return this;
        }
        Boats.Line old = boats().lines().get(index);
        Metro.Line now = new Metro.Line(old.plan().stops(), name, color, ferries);
        if (!now.isFine() || now.equals(old.plan())) {
            return this;
        }
        List<Boats.Line> all = new ArrayList<>(boats().lines());
        all.set(index, new Boats.Line(now, old.route()));
        return with(transit.with(boats().withLines(all)));
    }

    /** Sin las estaciones de tranvia que se han quedado sin via, ni las de metro que se han quedado sin calle. */
    private City withoutLostStations() {
        Set<Integer> mouths = new HashSet<>(metro().stations());
        if (mouths.removeIf(node -> !Metro.canStop(roads, node))) {
            return with(transit.with(metro().withStations(mouths))).withoutLostStations();
        }
        Integer lost = rail().stations().keySet().stream().filter(node -> Rail.track(roads, node) < 0).sorted().findFirst().orElse(null);
        if (lost != null) {
            return removeRailStation(lost).withoutLostStations();
        }
        Map<Integer, Boolean> left = new HashMap<>(stations);
        left.keySet().removeIf(node -> !Trams.canStop(roads, node));
        return left.size() == stations.size() ? this : withStations(left);
    }

    public City withFires(Map<Integer, Integer> nowFires) {
        return new City(step, money, population, roads, utilities, zones, life, budget, jam, lines, fill, studies, stations, Map.copyOf(nowFires), districts, industry, transit);
    }

    public City with(Districts painted) {
        return painted == districts ? this : new City(step, money, population, roads, utilities, zones, life, budget, jam, lines, fill, studies, stations, fires, painted, industry, transit);
    }

    /** Pinta de un barrio las celdas de un rectangulo. Devuelve la misma ciudad si no cambia ninguna. */
    public City paintDistrict(int id, int from, int to) {
        return with(districts.paint(parcels(), id, from, to));
    }

    /** Una especialidad solo se puede dar cuando la ciudad ya es bastante grande. */
    public City setDistrict(int id, District district) {
        return district.branch() != null && !budget.reached(district.branch().from) ? this : with(districts.with(id, district));
    }

    /** Decide cuanto se exporta de una materia prima, o cuanto empeno se pone en fabricar algo. Devuelve la misma ciudad si no vale. */
    public City plan(Good good, int amount) {
        return amount < 0 || amount > 100 || amount == industry.plan(good) ? this : with(industry.plan(good, amount));
    }

    public City with(Industry now) {
        return now == industry ? this : new City(step, money, population, roads, utilities, zones, life, budget, jam, lines, fill, studies, stations, fires, districts, now, transit);
    }

    public City removeDistrict(int id) {
        return with(districts.without(id));
    }

    public City withStudies(int nowStudies) {
        return new City(step, money, population, roads, utilities, zones, life, budget, jam, lines, fill, nowStudies, stations, fires, districts, industry, transit);
    }

    /** Lo lleno que esta un edificio, de 0 a 1. */
    public double full(Building building) {
        int store = building.kind().store();
        return store == 0 ? 0 : Math.min(1, (double) fill.getOrDefault(building.key(), 0) / store);
    }

    /** Desde lo lleno que esta un edificio se avisa. */
    private static final double FILLING = 0.85;

    /** Los servicios que se van a quedar cortos porque se esta llenando un edificio, y los demas no pueden con lo suyo. */
    public Set<Service> filling(Coverage coverage) {
        Set<Service> filling = new HashSet<>();
        for (Service service : needs()) {
            int going = 0;
            int spare = 0;
            for (Building building : utilities.buildings()) {
                if (building.kind().service == service) {
                    double full = full(building);
                    going += full >= FILLING && full < 1 ? coverage.used(building.key()) : 0;
                    spare += full < FILLING && coverage.most(building) > 0 ? coverage.most(building) - coverage.used(building.key()) : 0;
                }
            }
            if (going > spare) {
                filling.add(service);
            }
        }
        return filling;
    }

    /** Los edificios a los que ya no les cabe nada. */
    Set<Integer> stuffed() {
        return fill.keySet().stream().filter(key -> utilities.building(key) != null && full(utilities.building(key)) >= 1).collect(Collectors.toSet());
    }

    /** Los servicios que ya se echan en falta. */
    Set<Service> needs() {
        return Arrays.stream(Service.values()).filter(service -> budget.peak() >= service.from).collect(Collectors.toSet());
    }

    public City withLines(List<BusLine> nowLines) {
        return new City(step, money, population, roads, utilities, zones, life, budget, jam, List.copyOf(nowLines), fill, studies, stations, fires, districts, industry, transit);
    }

    public City with(Transit now) {
        return now == transit ? this : new City(step, money, population, roads, utilities, zones, life, budget, jam, lines, fill, studies, stations, fires, districts, industry, now);
    }

    /** Cambia el precio de un billete. Devuelve la misma ciudad si no vale. */
    public City fare(Transit.Mode mode, int fare) {
        return with(transit.with(mode, fare));
    }

    /** Apunta como va el trafico: los atascos, lo que se saca de los billetes y los que vienen de visita. */
    City with(Traffic traffic) {
        return withJam(traffic.jam()).with(transit.with(traffic.income(), traffic.visitors()));
    }

    /** Cambia como es una linea, pero no sus paradas. Devuelve la misma ciudad si no vale. */
    public City changeLine(int index, String name, int color, int buses) {
        if (index < 0 || index >= lines.size()) {
            return this;
        }
        BusLine now = new BusLine(lines.get(index).stops(), name, color, buses);
        if (!now.isFine() || now.equals(lines.get(index))) {
            return this;
        }
        List<BusLine> all = new ArrayList<>(lines);
        all.set(index, now);
        return withLines(all);
    }

    /** Pone una linea de autobus. Devuelve la misma ciudad si no se puede. */
    public City addLine(BusLine line) {
        long cost = BusLine.cost(line.stops().size());
        if (lines.size() >= BusLine.MOST_LINES || !line.isFine() || !line.isValid(roads) || cost > money) {
            return this;
        }
        List<BusLine> more = new ArrayList<>(lines);
        more.add(line);
        return withLines(more).with(step, money - cost, population, budget);
    }

    /** Quita una linea y devuelve la mitad de lo que costaron sus paradas. */
    public City removeLine(int index) {
        if (index < 0 || index >= lines.size()) {
            return this;
        }
        List<BusLine> less = new ArrayList<>(lines);
        long back = BusLine.cost(less.remove(index).stops().size()) / 2;
        return withLines(less).with(step, money + back, population, budget);
    }

    /** Cambia un impuesto. Devuelve la misma ciudad si no vale. */
    public City tax(Zone.Group group, int percent) {
        return percent < 0 || percent > Budget.MAX_TAX || percent == budget.tax(group) ? this : with(step, money, population, budget.tax(group, percent));
    }

    /** Pide un prestamo. Devuelve la misma ciudad si no se lo dan: solo hay uno a la vez. */
    public City borrow(Loan loan) {
        return budget.creative() || budget.loan() != null || !budget.reached(loan.from) ? this : with(step, money + loan.amount, population, budget.borrow(loan));
    }

    /** Acaba de pagar el prestamo. Devuelve la misma ciudad si no lo hay o no llega el dinero. */
    public City repay() {
        return budget.loan() == null || money < budget.owed() ? this : with(step, money - budget.owed(), population, budget.borrow(null));
    }

    private City pay(long cost, RoadNetwork network, Utilities now) {
        return new City(step, money - cost, population, network, now, zones, life, budget, jam, lines, fill, studies, stations, fires, districts, industry, transit);
    }

    /** Reserva las celdas de un rectangulo. Devuelve la misma ciudad si no cambia ninguna. @param zone {@code null} para quitarla */
    public City paint(Terrain terrain, @Nullable Zone zone, int from, int to) {
        if (!Grid.contains(Road.nodeX(from), Road.nodeZ(from)) || !Grid.contains(Road.nodeX(to), Road.nodeZ(to))) {
            return this;
        }
        Set<Integer> cells = Zones.inside(zone == null ? zones.cells() : Zones.available(terrain, roads, utilities), from, to);
        Zones painted = zones.paint(cells, zone);
        return painted == zones ? this : with(painted);
    }

    /** Construye una carretera. Devuelve la misma ciudad si no se puede. */
    public City build(Terrain terrain, RoadOrder order) {
        if (!order.type().buildable || order.type() == RoadType.RAIL && !budget.reached(Rail.FROM)) {
            return this;
        }
        RoadDraft draft = RoadDraft.of(terrain, this, order);
        if (!draft.isValid()) {
            return this;
        }
        RoadNetwork now = roads.with(draft.roads(), draft.levels());
        return pay(draft.cost(), order.type() == RoadType.RAIL ? Rail.extend(terrain, now) : now, utilities).withoutLostStations();
    }

    /** Decide lo que se hace en un cruce. No cuesta nada. Devuelve la misma ciudad si no cambia. */
    public City cross(int node, Crossing crossing) {
        RoadNetwork now = roads.cross(node, crossing);
        return now == roads ? this : with(now, utilities);
    }

    /** Cambia de clase una carretera. Devuelve la misma ciudad si no se puede. */
    public City upgrade(Terrain terrain, RoadUpgrade.Order order) {
        RoadUpgrade upgrade = RoadUpgrade.of(terrain, this, order);
        if (upgrade == null || upgrade.problem() != null) {
            return this;
        }
        Utilities left = utilities;
        for (Building building : upgrade.razed()) {
            left = left.without(building.key());
        }
        return pay(upgrade.cost(), roads.with(upgrade.roads(), Map.of()), left).withoutLostStations();
    }

    /** Coloca un enlace de autopista. Devuelve la misma ciudad si no se puede. */
    public City interchange(Terrain terrain, Interchange kind, int x, int z, int turn) {
        Interchange.Draft draft = kind.at(terrain, this, x, z, turn & 3);
        return draft.problem() != null || draft.roads().isEmpty() ? this : draft.city().withoutLostStations();
    }

    /** Coloca una rotonda alrededor de una celda. Devuelve la misma ciudad si no se puede. */
    public City roundabout(Terrain terrain, RoadType type, int x, int z) {
        if (type.ring == 0) {
            return this;
        }
        RoundaboutDraft draft = RoundaboutDraft.of(terrain, this, type, x, z);
        return draft.problem() != null ? this
                : pay(draft.cost(), roads.without(draft.removed()).with(draft.roundabout().roads(), draft.levels()), utilities).withoutLostStations();
    }

    /** Lo que se recupera al demoler un tramo: la mitad de lo que cuesta en tierra firme, y nada por una autopista. */
    public static long refund(Road road) {
        // Una rotonda se quita entera.
        int count = road.type().ring > 0 ? new Roundabout(0, 0, road.type()).nodes().size() : 1;
        return road.type().base == RoadType.HIGHWAY ? (road.type().cost - RoadType.HIGHWAY.cost) / 2 : (long) road.type().cost * count / 2;
    }

    /** Lo que no esta en terreno de la ciudad no se toca. */
    public boolean canDemolish(Road road) {
        return roads.owns(road);
    }

    /** Demuele un tramo por su clave. Devuelve la misma ciudad si no hay nada o no se puede. */
    public City demolish(int key) {
        Road road = roads.road(key);
        if (road == null || !canDemolish(road)) {
            return this;
        }
        Roundabout ring = roads.roundabout(road);
        // Medio tunel no lleva a ninguna parte: se quita entero, como una rotonda.
        List<Road> gone = ring != null ? ring.roads() : road.isUnder() ? roads.tunnel(road) : List.of(road);
        if (!gone.stream().allMatch(roads::owns)) {
            return this;
        }
        List<Integer> keys = gone.stream().map(Road::key).toList();
        return pay(-(ring == null ? gone.stream().mapToLong(City::refund).sum() : refund(road)), road.type() == RoadType.RAIL ? Rail.trim(roads.without(keys)) : roads.without(keys), utilities).withoutLostStations();
    }

    /** Coloca un edificio con su esquina en una celda. Devuelve la misma ciudad si no se puede. */
    public City place(Terrain terrain, BuildingKind kind, int x, int z) {
        return place(terrain, kind, x, z, 0);
    }

    /** @param facing hacia donde tiene la calle, como en {@link Building} */
    public City place(Terrain terrain, BuildingKind kind, int x, int z, int facing) {
        BuildingDraft draft = BuildingDraft.of(terrain, this, kind, x, z, facing);
        if (kind.zone != null || draft.problem() != null) {
            return this;
        }
        // Empieza vacio, aunque donde va hubiera otro lleno.
        Map<Integer, Integer> rest = new HashMap<>(fill);
        rest.remove(draft.building().key());
        City built = withFill(rest).pay(kind.cost, roads, utilities.with(draft.building()));
        Boats.Passage passage = kind.site == BuildingKind.Site.QUAY ? Boats.passage(terrain, roads, draft.building()) : null;
        return passage == null ? built : built.with(built.transit.with(boats().withPort(built.utilities, draft.building().key(), passage)));
    }

    /** Tiende un cable entre dos celdas. Devuelve la misma ciudad si no se puede. */
    public City wire(Terrain terrain, int from, int to) {
        LineDraft draft = LineDraft.of(terrain, this, from, to);
        return draft.isValid() ? pay(draft.cost(), roads, utilities.withWires(draft.spans())) : this;
    }

    /** Entierra una tuberia entre dos celdas. Devuelve la misma ciudad si no se puede. */
    public City pipe(int from, int to) {
        PipeDraft draft = PipeDraft.of(this, from, to);
        return draft.isValid() ? pay(draft.cost(), roads, utilities.withPipes(draft.pipes())) : this;
    }

    /** Quita el edificio o el poste de una celda, con sus cables, o si no las tuberias. Devuelve la misma ciudad si no hay nada. */
    public City clear(int cell) {
        Building building = utilities.at(cell);
        if (building == null && !utilities.pylons().contains(cell)) {
            return utilities.hasPipe(cell) ? pay(-clearRefund(cell), roads, utilities.withoutPipes(cell)) : this;
        }
        if (building != null && building.kind().isRail()) {
            return removeRailStation(rail().stationOf(roads, building));
        }
        return pay(-clearRefund(cell), roads, utilities.without(building == null ? cell : building.key()));
    }

    /** Lo que se recupera al quitar lo que hay en una celda. */
    public long clearRefund(int cell) {
        Building building = utilities.at(cell);
        if (building != null && building.kind().isRail()) {
            Rail.Station station = rail().stations().get(rail().stationOf(roads, building));
            return station == null ? 0 : railRefund(station);
        }
        return building != null ? building.refund() : utilities.pylons().contains(cell) ? LineDraft.PYLON_COST / 2
                : utilities.pipes().stream().filter(pipe -> pipe.touches(cell)).count() * PipeDraft.COST / 2;
    }
}
