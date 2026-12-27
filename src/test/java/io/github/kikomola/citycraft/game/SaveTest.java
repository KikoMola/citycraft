package io.github.kikomola.citycraft.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Crossing;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.MapKind;
import io.github.kikomola.citycraft.core.Rail;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.core.Zone;

/**
 * Las partidas de la 1.0.0 se tienen que poder abrir siempre. Lo guardado con ella no se toca: si esto falla, lo que hay que
 * arreglar es como se lee.
 */
class SaveTest {
    private static JsonObject saved() throws IOException {
        try (InputStream file = SaveTest.class.getResourceAsStream("/partidas/1.0.0.json")) {
            assertNotNull(file);
            return JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static City open(String name) throws IOException {
        return GameCodecs.CITY.parse(JsonOps.INSTANCE, saved().get(name)).getOrThrow();
    }

    @Test
    void oldCitiesOpen() throws IOException {
        City trains = open("trenes");
        JsonObject written = saved().getAsJsonObject("trenes");
        assertEquals(written.get("population").getAsInt(), trains.population());
        assertEquals(written.getAsJsonObject("utilities").getAsJsonArray("buildings").size(), trains.utilities().buildings().size());
        assertTrue(trains.metro().stations().size() > 0 && trains.rail().stations().size() > 0 && trains.lines().size() > 0);
        City boats = open("barcos");
        assertTrue(boats.boats().lines().size() > 0 && !boats.districts().all().isEmpty());
        City wonders = open("maravillas");
        assertTrue(wonders.budget().creative());
        assertEquals(5, wonders.utilities().buildings().stream().filter(building -> building.kind().isWonder()).count());
        assertTrue(wonders.roads().parcels().contains(Grid.MAX - 1, Grid.MAX - 1), "el terreno comprado");
        for (String name : List.of("trenes", "barcos", "maravillas")) {
            City city = open(name);
            assertEquals(city, GameCodecs.CITY.parse(JsonOps.INSTANCE, GameCodecs.CITY.encodeStart(JsonOps.INSTANCE, city).getOrThrow()).getOrThrow(), name);
        }
    }

    /** Estos se guardan por su numero de orden: lo nuevo va siempre al final. */
    @Test
    void whatIsSavedByNumberKeepsItsPlace() {
        starts(RoadType.values(), "STREET AVENUE ONE_WAY ONE_WAY_DOUBLE HIGHWAY STREET_PARKING AVENUE_PARKING AVENUE_BUS ONE_WAY_PARKING ONE_WAY_BUS RAMP "
                + "AVENUE_TRAM STREET_TRAM STREET_TRAM_SIDE ROUNDABOUT_FLOWERS ROUNDABOUT_OBELISK ROUNDABOUT_FOUNTAIN ROUNDABOUT_TREES DIRT_ROAD "
                + "PEDESTRIAN BOULEVARD HIGHWAY_ONE_WAY STREET_BIKE AVENUE_BIKE HIGHWAY_WALLS RAIL");
        starts(Zone.values(), "RES_LOW RES_HIGH COM_LOW COM_HIGH INDUSTRY LEISURE_LOW LEISURE_HIGH CULTURE_LOW CULTURE_HIGH OFFICES");
        starts(Rail.Kind.values(), "HALT TERMINAL CARGO");
        starts(Crossing.Control.values(), "AUTO LIGHTS SIGNS");
        starts(Crossing.Sign.values(), "PRIORITY YIELD STOP");
    }

    private static void starts(Enum<?>[] now, String then) {
        String names = String.join(" ", Arrays.stream(now).map(Enum::name).toList()) + " ";
        assertTrue(names.startsWith(then + " "), names);
    }

    /** El terreno no se guarda: sale de la semilla, y una ciudad antigua tiene que encontrar el suyo. */
    @Test
    void theLandIsTheSame() throws IOException {
        for (MapKind map : MapKind.values()) {
            Terrain terrain = new Terrain(map, 6);
            JsonArray heights = saved().getAsJsonObject("terreno").getAsJsonArray(map.id());
            int i = 0;
            for (int x = Grid.FROM; x < Grid.TO; x += 64) {
                for (int z = Grid.FROM; z < Grid.TO; z += 64) {
                    assertEquals(heights.get(i++).getAsInt(), terrain.groundY(x, z), 1, map + " " + x + " " + z);
                }
            }
        }
    }

    /** Los edificios se guardan por su nombre: se pueden anadir donde se quiera, pero no quitar ni cambiar de nombre. */
    @Test
    void buildingsKeepTheirName() {
        assertTrue(Arrays.stream(BuildingKind.values()).map(BuildingKind::id).toList().containsAll(Arrays.asList(NAMES.split(" "))));
    }

    private static final String NAMES = "wind coal pump tower drain fountain house apartments shop store factory landfill recycler incinerator station headquarters "
            + "prison clinic health_centre hospital cemetery crematorium nursery primary_school secondary_school university fire_station "
            + "fire_headquarters playground park sports venue leisure_centre gallery culture_centre square rose_garden dog_park pond "
            + "zen_garden botanic basketball tennis skate_park climbing swimming_pool gymnasium stadium statue obelisk clock_tower old_mill "
            + "lighthouse arch castle colossus office logging_camp sawmill farm grain_mill fishery fish_plant mine ore_plant quarry "
            + "cement_works oil_field refinery steelworks chemical_plant machine_works food_factory paper_mill warehouse_small warehouse "
            + "warehouse_large depot_logs depot_crops depot_fish depot_ore depot_stone depot_crude depot_planks depot_firewood depot_flour "
            + "depot_cloth depot_frozen depot_fishmeal depot_coal depot_copper depot_concrete depot_glass depot_petrol depot_diesel "
            + "depot_steel depot_cans depot_plastic depot_fertilizer depot_machines depot_vehicles depot_bread depot_canned depot_meals "
            + "depot_paper depot_furniture grocery builders_yard home_store gas_station garden_centre dealership rail_halt rail_terminal "
            + "rail_cargo ferry_pier cargo_port airfield airport life_institute olympic_stadium great_library watchtower palace_of_justice "
            + "transit_hub expo_palace ancient_tree solar_crown great_wheel";
}
