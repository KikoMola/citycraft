package io.github.kikomola.citycraft.game;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.kikomola.citycraft.core.Budget;
import io.github.kikomola.citycraft.core.BusLine;
import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.CitySetup;
import io.github.kikomola.citycraft.core.Life;
import io.github.kikomola.citycraft.core.Loan;
import io.github.kikomola.citycraft.core.MapKind;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.Span;
import io.github.kikomola.citycraft.core.Speed;
import io.github.kikomola.citycraft.core.Utilities;
import io.github.kikomola.citycraft.core.Zone;
import io.github.kikomola.citycraft.core.Zones;

/** Como se guardan y se mandan los datos de la simulacion. */
public final class GameCodecs {
    private static final Codec<String> NAME = Codec.STRING.validate(name -> !name.isBlank() && name.strip().length() <= CitySetup.NAME_LENGTH
            ? DataResult.success(name) : DataResult.error(() -> "Nombre de ciudad no valido"));
    public static final Codec<MapKind> MAP = byId(MapKind.values(), MapKind::id);
    public static final Codec<RoadType> ROAD_TYPE = byId(RoadType.values(), RoadType::id);
    public static final Codec<Speed> SPEED = byId(Speed.values(), Speed::id);

    public static final Codec<CitySetup> SETUP = RecordCodecBuilder.create(i -> i.group(
            NAME.fieldOf("name").forGetter(CitySetup::name),
            MAP.fieldOf("map").forGetter(CitySetup::map),
            Codec.LONG.fieldOf("seed").forGetter(CitySetup::seed)
    ).apply(i, CitySetup::new));

    /** Cada tramo y cada altura van en un solo numero. */
    private static final Codec<List<Integer>> NUMBERS = Codec.INT_STREAM.xmap(numbers -> numbers.boxed().toList(),
            numbers -> numbers.stream().mapToInt(Integer::intValue));
    public static final Codec<RoadNetwork> ROADS = RecordCodecBuilder.create(i -> i.group(
            NUMBERS.fieldOf("roads").forGetter(RoadNetwork::packRoads),
            NUMBERS.fieldOf("levels").forGetter(RoadNetwork::packLevels)
    ).apply(i, RoadNetwork::unpack));

    public static final Codec<Zone> ZONE = byId(Zone.values(), Zone::id);
    public static final Codec<BuildingKind> BUILDING_KIND = byId(BuildingKind.values(), BuildingKind::id);
    private static final Codec<Building> BUILDING = RecordCodecBuilder.create(i -> i.group(
            BUILDING_KIND.fieldOf("kind").forGetter(Building::kind),
            Codec.INT.fieldOf("x").forGetter(Building::x),
            Codec.INT.fieldOf("z").forGetter(Building::z),
            Codec.INT.fieldOf("level").forGetter(Building::level),
            Codec.intRange(0, 3).optionalFieldOf("facing", 0).forGetter(Building::facing),
            Codec.BOOL.optionalFieldOf("abandoned", false).forGetter(Building::abandoned)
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

    /** De cada edificio, tres numeros seguidos: su clave, sus vecinos y los dias que lleva sin algo. */
    private static final Codec<Map<Integer, Life>> LIFE = NUMBERS.xmap(
            numbers -> IntStream.range(0, numbers.size() / 3).boxed()
                    .collect(Collectors.toMap(i -> numbers.get(3 * i), i -> new Life(numbers.get(3 * i + 1), numbers.get(3 * i + 2)), (one, other) -> one)),
            life -> life.entrySet().stream().sorted(Map.Entry.comparingByKey())
                    .flatMap(entry -> Stream.of(entry.getKey(), entry.getValue().people(), entry.getValue().trouble())).toList());

    public static final Codec<List<BusLine>> BUS_LINES = NUMBERS.xmap(BusLine::new, BusLine::stops).listOf();
    private static final Codec<Integer> TAX = Codec.intRange(0, Budget.MAX_TAX);
    public static final Codec<Loan> LOAN = byId(Loan.values(), Loan::id);
    public static final Codec<Zone.Group> ZONE_GROUP = byId(Zone.Group.values(), group -> group.name().toLowerCase(Locale.ROOT));
    public static final Codec<Budget> BUDGET = RecordCodecBuilder.create(i -> i.group(
            TAX.fieldOf("homes").forGetter(Budget::homes),
            TAX.fieldOf("shops").forGetter(Budget::shops),
            TAX.fieldOf("industry").forGetter(Budget::industry),
            LOAN.optionalFieldOf("loan").forGetter(budget -> Optional.ofNullable(budget.loan())),
            Codec.INT.fieldOf("loan_days").forGetter(Budget::loanDays),
            Codec.INT.fieldOf("red_days").forGetter(Budget::redDays),
            Codec.INT.fieldOf("peak").forGetter(Budget::peak),
            Codec.BOOL.fieldOf("broke").forGetter(Budget::broke)
    ).apply(i, (homes, shops, industry, loan, loanDays, redDays, peak, broke) ->
            new Budget(homes, shops, industry, loan.orElse(null), loanDays, redDays, peak, broke)));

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
            BUS_LINES.optionalFieldOf("bus_lines", List.of()).forGetter(City::lines)
    ).apply(i, City::new));

    private GameCodecs() {
    }

    private static <T> Codec<T> byId(T[] values, Function<T, String> id) {
        return Codec.STRING.comapFlatMap(text -> Arrays.stream(values).filter(value -> id.apply(value).equals(text)).findFirst()
                .map(DataResult::success).orElseGet(() -> DataResult.error(() -> "Valor desconocido: " + text)), id);
    }
}
