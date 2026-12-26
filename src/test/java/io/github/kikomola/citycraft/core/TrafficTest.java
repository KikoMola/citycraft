package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;


import org.junit.jupiter.api.Test;

class TrafficTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int X = 40;
    private static final int Z = 40;

    /** Casas en una punta de una calle y una fabrica en la otra. */
    private static City commuters(RoadType type, int population) {
        RoadNetwork roads = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).build(PLAINS, new RoadOrder(type, X, Z, X + 20, Z, false)).roads();
        int away = type.half > 4 ? 2 : 1;
        int level = roads.level(Road.node(X, Z));
        Utilities buildings = Utilities.EMPTY.with(new Building(BuildingKind.APARTMENTS, X, Z + away, level)).with(new Building(BuildingKind.FACTORY, X + 17, Z + away, level));
        return new City(0, 0, population, roads, buildings);
    }

    private static Road at(City city, int x, int z) {
        return city.roads().road(Road.node(x, z) << 2);
    }

    @Test
    void peopleGoToWorkAndBack() {
        City city = commuters(RoadType.STREET, 100);
        Traffic traffic = Traffic.of(city);
        assertEquals(60, traffic.trips());
        Road middle = at(city, X + 10, Z);
        assertEquals(60, traffic.load(middle, true));
        assertEquals(60, traffic.load(middle, false));
        assertEquals(0, traffic.jam());
        assertEquals(0, Traffic.of(new City(0, 0, 0, city.roads(), Utilities.EMPTY)).trips());
    }

    @Test
    void wideRoadsHoldMore() {
        Traffic street = Traffic.of(commuters(RoadType.STREET, 400));
        assertTrue(street.jam() > 50, "atasco " + street.jam());
        assertTrue(Traffic.of(commuters(RoadType.AVENUE, 400)).jam() < 10);
    }

    @Test
    void jamsLowerDemand() {
        City city = commuters(RoadType.STREET, 40);
        assertTrue(Demand.of(city.withJam(90)).homes() < Demand.of(city).homes());
    }

    /** Por una calle de un sentido solo se va en ese: la vuelta, por la otra. */
    @Test
    void oneWayPairsShareTheTraffic() {
        City city = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
        city = city.build(PLAINS, new RoadOrder(RoadType.STREET, X, Z, X, Z + 6, false)).build(PLAINS, new RoadOrder(RoadType.STREET, X + 20, Z, X + 20, Z + 6, false));
        city = city.build(PLAINS, new RoadOrder(RoadType.ONE_WAY, X, Z, X + 20, Z, false)).build(PLAINS, new RoadOrder(RoadType.ONE_WAY, X + 20, Z + 6, X, Z + 6, false));
        int level = city.roads().level(Road.node(X, Z));
        city = new City(0, 0, 100, city.roads(), Utilities.EMPTY.with(new Building(BuildingKind.APARTMENTS, X - 2, Z + 2, level)).with(new Building(BuildingKind.STORE, X + 21, Z + 2, level)));
        Traffic traffic = Traffic.of(city);
        assertEquals(60, traffic.load(at(city, X + 10, Z), true));
        assertEquals(0, traffic.load(at(city, X + 10, Z), false));
        assertEquals(60, traffic.load(at(city, X + 10, Z + 6), false));
    }

    /** En una autopista no se cruza la mediana, y por un paso elevado no se gira hacia lo de abajo. */
    @Test
    void highwaysAreEnteredBySide() {
        City city = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).build(PLAINS, new RoadOrder(RoadType.HIGHWAY, X - 12, Z, X + 12, Z, false))
                .build(PLAINS, new RoadOrder(RoadType.RAMP, X, Z, X + 4, Z + 4, false));
        RoadNetwork network = city.roads();
        Road ramp = network.at(Road.node(X, Z)).stream().filter(road -> road.type() == RoadType.RAMP).findFirst().orElseThrow();
        assertTrue(Traffic.turns(network, at(city, X - 1, Z), true, ramp, true), "hacia el este se sale");
        assertFalse(Traffic.turns(network, at(city, X, Z), false, ramp, true), "hacia el oeste, no");
        assertFalse(Traffic.turns(network, at(city, X, Z), true, at(city, X, Z), false), "no se da la vuelta");
        assertTrue(Traffic.allows(ramp, true) && !Traffic.allows(ramp, false));
    }

    @Test
    void lanesFitTheirRoad() {
        for (RoadType type : RoadType.values()) {
            assertEquals(type.ahead - (type == RoadType.ONE_WAY_BUS ? 1 : 0), type.lanes().length, type.id());
            for (double lane : type.lanes()) {
                assertTrue(Math.abs(lane) + 1 <= type.asphalt && (type.isOneWay() || lane - 1 >= type.median), type.id());
                assertFalse(type.hasExtra(lane), type.id());
            }
        }
    }

    @Test
    void aBigCityIsQuick() {
        City city = new Simulation(PLAINS).advance(ZoneTest.zoned(), 360 * Calendar.STEPS_PER_DAY);
        Traffic traffic = Traffic.of(city);
        assertTrue(traffic.trips() > city.population() / 3);
        long start = System.nanoTime();
        for (int i = 0; i < 20; i++) {
            Traffic.of(city);
        }
        assertTrue(System.nanoTime() - start < 20 * 40_000_000L);
    }
}
