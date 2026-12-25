package io.github.kikomola.citycraft.game;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.CitySetup;
import io.github.kikomola.citycraft.core.MapKind;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.Speed;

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

    public static final Codec<City> CITY = RecordCodecBuilder.create(i -> i.group(
            Codec.LONG.fieldOf("step").forGetter(City::step),
            Codec.LONG.fieldOf("money").forGetter(City::money),
            Codec.INT.fieldOf("population").forGetter(City::population),
            ROADS.optionalFieldOf("network", RoadNetwork.EMPTY).forGetter(City::roads)
    ).apply(i, City::new));

    private GameCodecs() {
    }

    private static <T> Codec<T> byId(T[] values, Function<T, String> id) {
        return Codec.STRING.comapFlatMap(text -> Arrays.stream(values).filter(value -> id.apply(value).equals(text)).findFirst()
                .map(DataResult::success).orElseGet(() -> DataResult.error(() -> "Valor desconocido: " + text)), id);
    }
}
