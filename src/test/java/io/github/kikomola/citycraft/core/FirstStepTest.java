package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

class FirstStepTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);

    private static FirstStep of(City city) {
        return FirstStep.of(city, new Landscape(PLAINS, city), RoadNetwork.EMPTY);
    }

    @Test
    void theyFollowTheCity() {
        City empty = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
        assertEquals(FirstStep.ROAD, of(empty));
        City streets = empty.build(PLAINS, new RoadOrder(RoadType.STREET, 30, 30, 40, 30, false));
        assertEquals(FirstStep.POWER, of(streets));
        City city = ZoneTest.zoned();
        assertEquals(FirstStep.LIFE, of(city));
        assertEquals(FirstStep.ZONES, of(city.paint(PLAINS, null, Road.node(0, 0), Road.node(Grid.HOME - 1, Grid.HOME - 1))));
        City lived = city;
        for (int turn = 0; turn < 20 && lived.population() == 0; turn++) {
            lived = new Simulation(PLAINS).advance(lived, Calendar.STEPS_PER_TURN);
        }
        assertTrue(lived.population() > 0 && lived.population() < 100);
        assertNull(of(lived), "ya tiene tiendas");
    }

    @Test
    void theStreetsOfTheHighwayDoNotCount() {
        City city = City.found(PLAINS);
        assertEquals(FirstStep.ROAD, FirstStep.of(city, new Landscape(PLAINS, city), city.roads()));
        City village = city.with(0, 0, 0, Budget.START.turn(0, 100));
        assertNull(FirstStep.of(village, new Landscape(PLAINS, village), city.roads()));
    }

    @Test
    void aFullLandfillIsToldInTime() {
        City city = new Simulation(PLAINS).advance(ZoneTest.zoned(), 60 * Calendar.STEPS_PER_TURN);
        city = city.with(city.step(), city.money(), city.population(), Budget.START.turn(0, 400));
        Building landfill = city.utilities().building(ZoneTest.LANDFILL);
        assertEquals(BuildingKind.LANDFILL, landfill.kind());
        assertEquals(Set.of(), city.filling(new Landscape(PLAINS, city).coverage()));
        Map<Integer, Integer> fill = new HashMap<>(city.fill());
        fill.put(landfill.key(), (int) (BuildingKind.LANDFILL.store() * 0.9));
        City nearly = city.withFill(fill);
        assertEquals(Set.of(Service.GARBAGE), nearly.filling(new Landscape(PLAINS, nearly).coverage()));
    }
}
