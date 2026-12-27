package io.github.kikomola.citycraft.game;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.kikomola.citycraft.core.Budget;
import io.github.kikomola.citycraft.core.BusLine;
import io.github.kikomola.citycraft.core.Boats;
import io.github.kikomola.citycraft.core.Branch;
import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.CitySetup;
import io.github.kikomola.citycraft.core.District;
import io.github.kikomola.citycraft.core.Districts;
import io.github.kikomola.citycraft.core.Feat;
import io.github.kikomola.citycraft.core.Feats;
import io.github.kikomola.citycraft.core.Good;
import io.github.kikomola.citycraft.core.Grade;
import io.github.kikomola.citycraft.core.Industry;
import io.github.kikomola.citycraft.core.Life;
import io.github.kikomola.citycraft.core.Loan;
import io.github.kikomola.citycraft.core.MapKind;
import io.github.kikomola.citycraft.core.Interchange;
import io.github.kikomola.citycraft.core.Metro;
import io.github.kikomola.citycraft.core.Rail;
import io.github.kikomola.citycraft.core.Parcels;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.Span;
import io.github.kikomola.citycraft.core.Speed;
import io.github.kikomola.citycraft.core.Span;
import io.github.kikomola.citycraft.core.Transit;
import io.github.kikomola.citycraft.core.Utilities;
import io.github.kikomola.citycraft.core.Zone;
import io.github.kikomola.citycraft.core.Zones;

/** Como se guardan y se mandan los datos de la simulacion. */
public final class GameCodecs {
    private static final Codec<String> NAME = Codec.STRING.validate(name -> !name.isBlank() && name.strip().length() <= CitySetup.NAME_LENGTH
            ? DataResult.success(name) : DataResult.error(() -> "Nombre de ciudad no valido"));
    public static final Codec<MapKind> MAP = byId(MapKind.values(), MapKind::id);
    public static final Codec<Interchange> INTERCHANGE = byId(Interchange.values(), Interchange::id);
    public static final Codec<RoadType> ROAD_TYPE = byId(RoadType.values(), RoadType::id);
    public static final Codec<Speed> SPEED = byId(Speed.values(), Speed::id);

    public static final Codec<CitySetup> SETUP = RecordCodecBuilder.create(i -> i.group(
            NAME.fieldOf("name").forGetter(CitySetup::name),
            MAP.fieldOf("map").forGetter(CitySetup::map),
            Codec.LONG.fieldOf("seed").forGetter(CitySetup::seed),
            Codec.BOOL.optionalFieldOf("creative", false).forGetter(CitySetup::creative)
    ).apply(i, CitySetup::new));

    /** Cada tramo y cada altura van en un solo numero. */
    private static final Codec<List<Integer>> NUMBERS = Codec.INT_STREAM.xmap(numbers -> numbers.boxed().toList(),
            numbers -> numbers.stream().mapToInt(Integer::intValue));
    public static final Codec<RoadNetwork> ROADS = RecordCodecBuilder.create(i -> i.group(
            NUMBERS.fieldOf("roads").forGetter(RoadNetwork::packRoads),
            NUMBERS.fieldOf("levels").forGetter(RoadNetwork::packLevels),
            NUMBERS.optionalFieldOf("crossings", List.of()).forGetter(RoadNetwork::packCrossings),
            Codec.INT.xmap(Parcels::new, Parcels::owned).optionalFieldOf("parcels", Parcels.HOME).forGetter(RoadNetwork::parcels)
    ).apply(i, RoadNetwork::unpack));

    public static final Codec<Zone> ZONE = byId(Zone.values(), Zone::id);
    public static final Codec<BuildingKind> BUILDING_KIND = byId(BuildingKind.values(), BuildingKind::id);
    private static final Codec<Building> BUILDING = RecordCodecBuilder.create(i -> i.group(
            BUILDING_KIND.fieldOf("kind").forGetter(Building::kind),
            Codec.INT.fieldOf("x").forGetter(Building::x),
            Codec.INT.fieldOf("z").forGetter(Building::z),
            Codec.INT.fieldOf("level").forGetter(Building::level),
            Codec.intRange(0, 3).optionalFieldOf("facing", 0).forGetter(Building::facing),
            Codec.BOOL.optionalFieldOf("abandoned", false).forGetter(Building::abandoned),
            Codec.intRange(1, Grade.HIGHEST).optionalFieldOf("grade", 1).forGetter(Building::grade)
    ).apply(i, Building::new));
    /** Cada cable o tramo de tuberia son dos numeros seguidos. */
    private static final Codec<Collection<Span>> SPANS = NUMBERS.xmap(
            numbers -> IntStream.range(0, numbers.size() / 2).mapToObj(i -> Span.between(numbers.get(2 * i), numbers.get(2 * i + 1))).toList(),
            spans -> spans.stream().flatMap(span -> Stream.of(span.from(), span.to())).toList());
    public static final Codec<Utilities> UTILITIES = RecordCodecBuilder.create(i -> i.group(
            BUILDING.listOf().fieldOf("buildings").forGetter(utilities -> List.copyOf(utilities.buildings())),
            SPANS.fieldOf("spans").forGetter(Utilities::spans),
            SPANS.optionalFieldOf("pipes", List.of()).forGetter(Utilities::pipes)
    ).apply(i, Utilities::new));

    /** Los numeros de cada edificio, que van seguidos: su clave y lo que hay en {@link Life}. Delante de todos, cuantos son, en negativo. */
    private static final int LIFE_SIZE = 5;
    private static final Codec<Map<Integer, Life>> LIFE = NUMBERS.xmap(GameCodecs::readLife,
            life -> Stream.concat(Stream.of(-LIFE_SIZE), life.entrySet().stream().sorted(Map.Entry.comparingByKey())
                    .flatMap(entry -> Stream.of(entry.getKey(), entry.getValue().people(), entry.getValue().trouble(), entry.getValue().trash(), entry.getValue().dead()))).toList());

    private static Map<Integer, Life> readLife(List<Integer> numbers) {
        // Antes de que hubiera servicios eran tres y no se decia.
        boolean told = !numbers.isEmpty() && numbers.getFirst() < 0;
        int size = told ? -numbers.getFirst() : 3;
        Map<Integer, Life> life = new HashMap<>();
        for (int at = told ? 1 : 0; at + size <= numbers.size(); at += size) {
            life.put(numbers.get(at), new Life(numbers.get(at + 1), numbers.get(at + 2), size > 3 ? numbers.get(at + 3) : 0, size > 4 ? numbers.get(at + 4) : 0));
        }
        return life;
    }

    /** Lo que llevan dentro los edificios que se llenan: su clave y cuanto. */
    public static final Codec<Map<Integer, Integer>> FILL = NUMBERS.xmap(
            numbers -> IntStream.range(0, numbers.size() / 2).boxed().collect(Collectors.toMap(i -> numbers.get(2 * i), i -> numbers.get(2 * i + 1), (one, other) -> one)),
            fill -> fill.entrySet().stream().sorted(Map.Entry.comparingByKey()).flatMap(entry -> Stream.of(entry.getKey(), entry.getValue())).toList());

    /** Antes de la 0.4 una linea era solo sus paradas. */
    private static final Codec<BusLine> BUS_LINE = Codec.withAlternative(RecordCodecBuilder.<BusLine>create(i -> i.group(
            NUMBERS.fieldOf("stops").forGetter(BusLine::stops),
            Codec.STRING.optionalFieldOf("name", "").forGetter(BusLine::name),
            Codec.INT.optionalFieldOf("color", -1).forGetter(BusLine::color),
            Codec.INT.fieldOf("buses").forGetter(BusLine::buses)
    ).apply(i, BusLine::new)), NUMBERS, BusLine::new);
    public static final Codec<List<BusLine>> BUS_LINES = BUS_LINE.listOf();
    public static final Codec<Transit.Mode> RIDE = byId(Transit.Mode.values(), Transit.Mode::id);
    private static final Codec<Metro.Line> METRO_LINE = RecordCodecBuilder.create(i -> i.group(
            NUMBERS.fieldOf("stops").forGetter(Metro.Line::stops),
            Codec.STRING.optionalFieldOf("name", "").forGetter(Metro.Line::name),
            Codec.INT.optionalFieldOf("color", -1).forGetter(Metro.Line::color),
            Codec.INT.fieldOf("trains").forGetter(Metro.Line::trains)
    ).apply(i, Metro.Line::new));
    /** Los tuneles, de dos en dos celdas. */
    private static final Codec<Set<Span>> TRACKS = NUMBERS.xmap(
            numbers -> IntStream.range(0, numbers.size() / 2).mapToObj(i -> Span.between(numbers.get(2 * i), numbers.get(2 * i + 1))).collect(Collectors.toSet()),
            tracks -> tracks.stream().sorted(Comparator.comparingInt(Span::from).thenComparingInt(Span::to)).flatMap(track -> Stream.of(track.from(), track.to())).toList());
    private static final Codec<Metro> METRO = RecordCodecBuilder.create(i -> i.group(
            TRACKS.optionalFieldOf("tracks", Set.of()).forGetter(Metro::tracks),
            NUMBERS.optionalFieldOf("stations", List.of()).forGetter(metro -> metro.stations().stream().sorted().toList()),
            METRO_LINE.listOf().optionalFieldOf("lines", List.of()).forGetter(Metro::lines)
    ).apply(i, (tracks, stations, lines) -> new Metro(tracks, Set.copyOf(stations), lines)));
    /** Cada estacion de tren en un numero: su celda, a que lado esta y su clase. */
    private static final Codec<Map<Integer, Rail.Station>> RAIL_STATIONS = NUMBERS.xmap(
            numbers -> numbers.stream().collect(Collectors.toMap(packed -> packed >> 3, packed -> new Rail.Station(Rail.Kind.values()[Math.min(packed & 3, Rail.Kind.values().length - 1)], (packed & 4) != 0 ? 1 : -1), (one, other) -> one)),
            stations -> stations.entrySet().stream().map(entry -> entry.getKey() << 3 | (entry.getValue().side() > 0 ? 4 : 0) | entry.getValue().kind().ordinal()).sorted().toList());
    private static final Codec<Rail> RAIL = RecordCodecBuilder.create(i -> i.group(
            RAIL_STATIONS.optionalFieldOf("stations", Map.of()).forGetter(Rail::stations),
            METRO_LINE.listOf().optionalFieldOf("lines", List.of()).forGetter(Rail::lines)
    ).apply(i, Rail::new));
    private static final Codec<Boats.Line> FERRY_LINE = RecordCodecBuilder.create(i -> i.group(
            METRO_LINE.fieldOf("plan").forGetter(Boats.Line::plan),
            NUMBERS.fieldOf("cells").forGetter(line -> line.route().cells()),
            NUMBERS.fieldOf("at").forGetter(line -> line.route().stops())
    ).apply(i, (plan, cells, at) -> new Boats.Line(plan, new Metro.Route(cells, at))));
    private static final Codec<Boats.Passage> PASSAGE = RecordCodecBuilder.create(i -> i.group(
            NUMBERS.fieldOf("in").forGetter(Boats.Passage::in),
            NUMBERS.fieldOf("out").forGetter(Boats.Passage::out),
            Codec.BOOL.fieldOf("big").forGetter(Boats.Passage::big)
    ).apply(i, Boats.Passage::new));
    private static final Codec<Map.Entry<Integer, Boats.Passage>> PORT = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("port").forGetter(Map.Entry::getKey),
            PASSAGE.fieldOf("passage").forGetter(Map.Entry::getValue)
    ).apply(i, Map::entry));
    private static final Codec<Boats> BOATS = RecordCodecBuilder.create(i -> i.group(
            FERRY_LINE.listOf().optionalFieldOf("lines", List.of()).forGetter(Boats::lines),
            PORT.listOf().optionalFieldOf("ports", List.of()).forGetter(boats -> boats.ports().entrySet().stream().sorted(Map.Entry.comparingByKey()).toList())
    ).apply(i, (lines, ports) -> new Boats(lines, ports.stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (one, other) -> one)))));
    public static final Codec<Transit> TRANSIT = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(RIDE, Codec.intRange(0, Transit.MOST_FARE)).optionalFieldOf("fares", Map.of()).forGetter(Transit::fares),
            Codec.INT.optionalFieldOf("income", 0).forGetter(Transit::income),
            Codec.INT.optionalFieldOf("visitors", 0).forGetter(Transit::visitors),
            METRO.optionalFieldOf("metro", Metro.NONE).forGetter(Transit::metro),
            RAIL.optionalFieldOf("rail", Rail.NONE).forGetter(Transit::rail),
            BOATS.optionalFieldOf("boats", Boats.NONE).forGetter(Transit::boats)
    ).apply(i, Transit::new));
    private static final Codec<Integer> TAX = Codec.intRange(0, Budget.MAX_TAX);
    public static final Codec<Loan> LOAN = byId(Loan.values(), Loan::id);
    public static final Codec<Zone.Group> ZONE_GROUP = byId(Zone.Group.values(), group -> group.name().toLowerCase(Locale.ROOT));
    private static final Codec<Feat> FEAT = byId(Feat.values(), Feat::id);
    private static final Codec<Feats> FEATS = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(FEAT, Codec.INT).optionalFieldOf("progress", Map.of()).forGetter(Feats::progress),
            FEAT.listOf().optionalFieldOf("done", List.of()).forGetter(feats -> feats.done().stream().sorted().toList())
    ).apply(i, (progress, done) -> new Feats(progress, Set.copyOf(done))));
    public static final Codec<Budget> BUDGET = RecordCodecBuilder.create(i -> i.group(
            TAX.fieldOf("homes").forGetter(Budget::homes),
            TAX.fieldOf("shops").forGetter(Budget::shops),
            TAX.fieldOf("industry").forGetter(Budget::industry),
            TAX.optionalFieldOf("offices", Budget.FAIR_TAX).forGetter(Budget::offices),
            LOAN.optionalFieldOf("loan").forGetter(budget -> Optional.ofNullable(budget.loan())),
            Codec.INT.fieldOf("loan_days").forGetter(Budget::loanTurns),
            Codec.INT.fieldOf("red_days").forGetter(Budget::redTurns),
            Codec.INT.fieldOf("peak").forGetter(Budget::peak),
            Codec.BOOL.fieldOf("broke").forGetter(Budget::broke),
            Codec.BOOL.optionalFieldOf("creative", false).forGetter(Budget::creative),
            FEATS.optionalFieldOf("feats", Feats.NONE).forGetter(Budget::feats)
    ).apply(i, (homes, shops, industry, offices, loan, loanTurns, redTurns, peak, broke, creative, feats) ->
            new Budget(homes, shops, industry, offices, loan.orElse(null), loanTurns, redTurns, peak, broke, creative, feats)));

    /** Cada estacion de tranvia en un numero: su celda y si es un final. */
    public static final Codec<Map<Integer, Boolean>> STATIONS = NUMBERS.xmap(
            numbers -> numbers.stream().collect(Collectors.toMap(packed -> packed >> 1, packed -> (packed & 1) != 0, (one, other) -> one)),
            stations -> stations.entrySet().stream().map(entry -> entry.getKey() << 1 | (entry.getValue() ? 1 : 0)).sorted().toList());

    public static final Codec<Branch> BRANCH = byId(Branch.values(), Branch::id);
    public static final Codec<Good> GOOD = byId(Good.values(), Good::id);
    public static final Codec<Map<Good, Integer>> GOODS = Codec.unboundedMap(GOOD, Codec.INT);
    public static final Codec<Industry> INDUSTRY = RecordCodecBuilder.create(i -> i.group(
            GOODS.optionalFieldOf("plan", Map.of()).forGetter(Industry::plan),
            GOODS.optionalFieldOf("stock", Map.of()).forGetter(Industry::stock)
    ).apply(i, Industry::new));

    private static final Codec<District.Rule> RULE = byId(District.Rule.values(), District.Rule::id);
    public static final Codec<District> DISTRICT = RecordCodecBuilder.<District>create(i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(District::name),
            RULE.listOf().fieldOf("rules").forGetter(district -> district.rules().stream().sorted().toList()),
            BRANCH.optionalFieldOf("branch").forGetter(district -> Optional.ofNullable(district.branch()))
    ).apply(i, (name, rules, branch) -> new District(name, Set.copyOf(rules), branch.orElse(null)))).validate(district -> district.isValid() ? DataResult.success(district) : DataResult.error(() -> "Barrio no valido"));
    /** Los barrios por su numero, que como clave tiene que ir en texto. */
    public static final Codec<Map<Integer, District>> DISTRICT_LIST = Codec.unboundedMap(Codec.STRING.comapFlatMap(GameCodecs::districtId, String::valueOf), DISTRICT);
    private static final Codec<Districts> DISTRICTS = RecordCodecBuilder.create(i -> i.group(
            NUMBERS.fieldOf("cells").forGetter(Districts::pack),
            DISTRICT_LIST.fieldOf("all").forGetter(Districts::all)
    ).apply(i, Districts::of));

    private static DataResult<Integer> districtId(String text) {
        return text.matches("\\d{1,2}") && Integer.parseInt(text) < Districts.MOST ? DataResult.success(Integer.parseInt(text))
                : DataResult.error(() -> "Barrio desconocido: " + text);
    }

    /** Lo que ya no cabe suelto, que un registro no pasa de dieciseis partes. */
    private record Rest(Industry industry, Transit transit) {
        private static final MapCodec<Rest> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                INDUSTRY.optionalFieldOf("industry", Industry.NONE).forGetter(Rest::industry),
                TRANSIT.optionalFieldOf("transit", Transit.FREE).forGetter(Rest::transit)
        ).apply(i, Rest::new));
    }

    public static final Codec<City> CITY = RecordCodecBuilder.create(i -> i.group(
            Codec.LONG.fieldOf("step").forGetter(City::step),
            Codec.LONG.fieldOf("money").forGetter(City::money),
            Codec.INT.fieldOf("population").forGetter(City::population),
            ROADS.optionalFieldOf("network", RoadNetwork.EMPTY).forGetter(City::roads),
            UTILITIES.optionalFieldOf("utilities", Utilities.EMPTY).forGetter(City::utilities),
            NUMBERS.xmap(Zones::unpack, Zones::pack).optionalFieldOf("zones", Zones.EMPTY).forGetter(City::zones),
            LIFE.optionalFieldOf("life", Map.of()).forGetter(City::life),
            BUDGET.optionalFieldOf("budget", Budget.START).forGetter(City::budget),
            Codec.intRange(0, 100).optionalFieldOf("jam", 0).forGetter(City::jam),
            BUS_LINES.optionalFieldOf("bus_lines", List.of()).forGetter(City::lines),
            FILL.optionalFieldOf("fill", Map.of()).forGetter(City::fill),
            Codec.intRange(0, City.EDUCATED).optionalFieldOf("studies", 0).forGetter(City::studies),
            STATIONS.optionalFieldOf("stations", Map.of()).forGetter(City::stations),
            FILL.optionalFieldOf("fires", Map.of()).forGetter(City::fires),
            DISTRICTS.optionalFieldOf("districts", Districts.EMPTY).forGetter(City::districts),
            Rest.CODEC.forGetter(city -> new Rest(city.industry(), city.transit()))
    ).apply(i, (step, money, population, roads, utilities, zones, life, budget, jam, lines, fill, studies, stations, fires, districts, rest) ->
            new City(step, money, population, roads, utilities, zones, life, budget, jam, lines, fill, studies, stations, fires, districts, rest.industry, rest.transit)));

    private GameCodecs() {
    }

    private static <T> Codec<T> byId(T[] values, Function<T, String> id) {
        return Codec.STRING.comapFlatMap(text -> Arrays.stream(values).filter(value -> id.apply(value).equals(text)).findFirst()
                .map(DataResult::success).orElseGet(() -> DataResult.error(() -> "Valor desconocido: " + text)), id);
    }
}
