package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class AirportTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);

    /** Una calle que sigue fuera del mapa, con casas y un aerodromo. */
    private static City city(int population) {
        City city = new City(0, 10_000_000, population, RoadNetwork.EMPTY, Utilities.EMPTY).with(0, 10_000_000, population, Budget.START.turn(0, 5_000));
        for (int z = 6; z < Grid.SIZE - 16; z += 2) {
            for (int x = 4; x + 24 < Grid.SIZE; x += 4) {
                City street = city.build(PLAINS, new RoadOrder(RoadType.AVENUE, x, z, x + 23, z, false));
                City built = street.place(PLAINS, BuildingKind.AIRFIELD, x, z + 1, 0);
                built = built == street ? street.place(PLAINS, BuildingKind.AIRFIELD, x, z + 2, 0) : built;
                if (street != city && built != street) {
                    return settle(built, x, z);
                }
            }
        }
        throw new AssertionError("no cabe");
    }

    private static City settle(City built, int x, int z) {
        int level = built.roads().level(Road.node(x + 10, z));
        List<Road> street = new ArrayList<>();
        Map<Integer, Integer> levels = new HashMap<>();
        for (int at = x + 23; at < Grid.SIZE + 20; at++) {
            street.add(Road.between(Road.node(at, z), Road.node(at + 1, z), RoadType.AVENUE));
            levels.put(Road.node(at + 1, z), level);
        }
        Utilities utilities = built.utilities();
        for (int i = 0; i < 6; i++) {
            utilities = utilities.with(new Building(BuildingKind.APARTMENTS, x + i * 3, z - 3, level));
        }
        return new City(0, 1_000_000, built.population(), built.roads().with(street, levels), utilities).with(0, 1_000_000, built.population(), Budget.START.turn(0, 5_000));
    }

    @Test
    void someFlyInsteadOfDriving() {
        City city = city(3_000);
        Building airport = city.utilities().buildings().stream().filter(building -> building.kind().isAirport()).findFirst().orElseThrow();
        City without = city.clear(airport.key());
        assertNotSame(city, without);
        Traffic flying = Traffic.of(city);
        int flyers = flying.flyers().get(airport.key());
        assertEquals(Airport.room(BuildingKind.AIRFIELD), flyers, "se llena");
        assertEquals(flyers * 2 * Airport.FEE / 100, flying.income());
        assertTrue(Traffic.of(without).flyers().isEmpty());
        assertEquals(0, Traffic.of(without).income());
        assertTrue(Accounts.of(city).transport() > Accounts.of(without).transport());
        assertTrue(Traffic.of(city(300)).flyers().values().iterator().next() < 100);
    }

    @Test
    void itIsLoudAndNeedsAStreet() {
        City city = city(1_000);
        Building airport = city.utilities().buildings().stream().filter(building -> building.kind().isAirport()).findFirst().orElseThrow();
        City without = city.clear(airport.key());
        Building home = city.utilities().buildings().stream().filter(building -> building.kind() == BuildingKind.APARTMENTS).findFirst().orElseThrow();
        assertTrue(Land.of(city, Coverage.NONE).value(home) < Land.of(without, Coverage.NONE).value(home));
        City empty = new City(0, 10_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).with(0, 10_000_000, 0, Budget.START.turn(0, 5_000));
        assertSame(empty, empty.place(PLAINS, BuildingKind.AIRFIELD, airport.x(), airport.z(), 0));
        assertEquals(BuildingDraft.Problem.NO_ROAD, BuildingDraft.of(PLAINS, empty, BuildingKind.AIRFIELD, airport.x(), airport.z(), 0).problem());
        // Y en una ciudad pequena, tampoco.
        assertEquals(BuildingDraft.Problem.TOO_SMALL, BuildingDraft.of(PLAINS, empty.with(0, 0, 0, Budget.START), BuildingKind.AIRPORT, airport.x(), airport.z(), 0).problem());
    }
}
