package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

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

    private static BusLine line(int... cells) {
        return new BusLine(IntStream.range(0, cells.length / 2).mapToObj(i -> Road.node(cells[2 * i], cells[2 * i + 1])).toList());
    }

    @Test
    void busesTakeCarsOffTheRoad() {
        City city = commuters(RoadType.AVENUE, 200).with(0, 10_000, 200, Budget.START);
        City served = city.addLine(line(X + 1, Z, X + 18, Z));
        assertEquals(10_000 - 2 * BusLine.STOP_COST, served.money());
        Traffic before = Traffic.of(city);
        Traffic after = Traffic.of(served);
        assertEquals(1, after.lines().size());
        assertTrue(after.lines().getFirst().riders() > 20, "viajeros " + after.lines().getFirst().riders());
        assertTrue(Math.abs(before.trips() - after.trips() - after.lines().getFirst().riders()) <= 1);
        assertTrue(Accounts.of(served).balance() < Accounts.of(city).balance());
        // Con carril bus sube mas gente.
        City reserved = commuters(RoadType.AVENUE_BUS, 200).with(0, 10_000, 200, Budget.START).addLine(line(X + 1, Z, X + 18, Z));
        assertTrue(Traffic.of(reserved).lines().getFirst().riders() > after.lines().getFirst().riders());
        assertEquals(city.lines(), served.removeLine(0).lines());
        assertSame(city, city.removeLine(0));
    }

    @Test
    void linesNeedStreets() {
        City city = commuters(RoadType.STREET, 0).with(0, 10_000, 0, Budget.START);
        assertSame(city, city.addLine(line(X, Z)));
        assertSame(city, city.addLine(line(X, Z, X, Z)));
        assertSame(city, city.addLine(line(X, Z, X, Z + 9)));
        City full = city;
        for (int i = 0; i < BusLine.MOST_LINES + 4; i++) {
            full = full.addLine(line(X, Z, X + 5, Z));
        }
        assertEquals(BusLine.MOST_LINES, full.lines().size());
        // Si se corta la calle, la linea deja de funcionar.
        City cut = city.addLine(line(X + 1, Z, X + 18, Z)).demolish(Road.node(X + 10, Z) << 2);
        assertNull(Traffic.of(cut).lines().getFirst().route());
    }

    /** Una linea acaba donde empieza la otra: se llega cambiando de una a otra. */
    @Test
    void peopleChangeLines() {
        City city = commuters(RoadType.AVENUE, 200).with(0, 10_000, 200, Budget.START);
        City half = city.addLine(line(X + 1, Z, X + 7, Z));
        assertEquals(0, Traffic.of(half).lines().getFirst().riders());
        Traffic both = Traffic.of(half.addLine(line(X + 9, Z, X + 18, Z)));
        assertTrue(both.lines().get(0).riders() > 5, "viajeros " + both.lines().get(0).riders());
        assertEquals(both.lines().get(0).riders(), both.lines().get(1).riders());
        assertEquals(both.changes(), both.lines().get(0).riders());
        // Mejor una directa.
        assertTrue(Traffic.of(city.addLine(line(X + 1, Z, X + 18, Z))).lines().getFirst().riders() > both.lines().get(0).riders());
        // Y si quedan lejos una de otra, nadie anda tanto.
        assertEquals(0, Traffic.of(half.addLine(line(X + 15, Z, X + 18, Z))).changes());
    }

    @Test
    void faresAndBusesMoveRiders() {
        City city = commuters(RoadType.AVENUE, 300).with(0, 10_000, 300, Budget.START).addLine(line(X + 1, Z, X + 18, Z));
        Traffic free = Traffic.of(city);
        assertEquals(0, free.income());
        City paid = city.fare(Transit.Mode.BUS, 100);
        Traffic dear = Traffic.of(paid);
        assertTrue(dear.lines().getFirst().riders() < free.lines().getFirst().riders());
        assertTrue(Math.abs(dear.income() - 2 * dear.lines().getFirst().riders()) <= 2);
        City booked = paid.with(dear);
        assertEquals(dear.income(), Accounts.of(booked).tickets());
        assertEquals(Accounts.of(paid).balance() + dear.income(), Accounts.of(booked).balance());
        // Con mas autobuses se espera menos y caben mas.
        City more = city.changeLine(0, "La larga", 3, 4);
        assertTrue(Traffic.of(more).lines().getFirst().riders() > free.lines().getFirst().riders());
        assertEquals("La larga", more.lines().getFirst().name());
        assertTrue(Accounts.of(more).transport() > Accounts.of(city).transport());
        assertSame(city, city.changeLine(0, "", -1, 0));
        assertSame(city, city.changeLine(0, "", 99, 1));
        assertSame(city, city.changeLine(1, "", 0, 1));
        assertSame(city, city.fare(Transit.Mode.BUS, 999));
    }

    /** Entre dos calles paralelas igual de largas, va por la que tiene carril bus. */
    @Test
    void busesPreferTheirLane() {
        City city = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
        city = city.build(PLAINS, new RoadOrder(RoadType.STREET, X, Z - 4, X, Z + 4, false)).build(PLAINS, new RoadOrder(RoadType.STREET, X + 20, Z - 4, X + 20, Z + 4, false));
        city = city.build(PLAINS, new RoadOrder(RoadType.AVENUE, X, Z - 4, X + 20, Z - 4, false)).build(PLAINS, new RoadOrder(RoadType.AVENUE_BUS, X, Z + 4, X + 20, Z + 4, false));
        Traffic.Route route = Traffic.route(city.roads(), List.of(Road.node(X, Z), Road.node(X + 20, Z)));
        // La vuelta no la elige: en mitad de una calle no se da media vuelta.
        assertEquals(20, route.legs().subList(0, route.stops().getFirst() + 1).stream().filter(Traffic.Leg::hasBusLane).count());
        assertEquals(2, route.stops().size());
        for (int i = 0; i + 1 < route.legs().size(); i++) {
            Traffic.Leg one = route.legs().get(i);
            Traffic.Leg two = route.legs().get(i + 1);
            assertEquals(one.forward() ? one.road().end() : one.road().start(), two.forward() ? two.road().start() : two.road().end());
        }
    }

    @Test
    void lanesFitTheirRoad() {
        for (RoadType type : RoadType.values()) {
            assertEquals(type.ahead - (type == RoadType.ONE_WAY_BUS ? 1 : 0), type.lanes().length, type.id());
            for (boolean along : type.isOneWay() ? new boolean[] {true} : new boolean[] {true, false}) {
                for (double lane : type.lanes(along)) {
                    assertTrue(Math.abs(lane) + 0.9 <= (type.hasCars() ? type.asphalt : type.sidewalk) && (type.isOneWay() || type == RoadType.STREET_KERB || lane - 1 >= type.median), type.id());
                    assertFalse(type.hasExtra(along ? lane : -lane), type.id());
                }
            }
        }
    }

    /** Con carril bici, parte de los que no cogen nada mas deja el coche; si queda muy lejos, no. */
    @Test
    void cyclistsLeaveTheirCar() {
        Traffic cars = Traffic.of(commuters(RoadType.STREET, 200));
        Traffic bikes = Traffic.of(commuters(RoadType.STREET_BIKE, 200));
        assertEquals(0, cars.cyclists());
        assertTrue(bikes.cyclists() > 30, "en bici " + bikes.cyclists());
        assertTrue(Math.abs(cars.trips() - bikes.trips() - bikes.cyclists()) <= 1);
    }

    /** Por una calle peatonal se llega a la puerta, pero nadie pasa por ella si hay otro camino, ni el autobus. */
    @Test
    void pedestrianStreetsHaveNoCars() {
        City city = commuters(RoadType.PEDESTRIAN, 100).with(0, 10_000, 100, Budget.START);
        Traffic traffic = Traffic.of(city);
        assertTrue(traffic.trips() > 0);
        assertTrue(city.roads().roads().stream().allMatch(road -> traffic.load(road, true) == 0));
        assertSame(city, city.addLine(line(X + 1, Z, X + 18, Z)));
        assertTrue(Land.of(city).value(X + 10, Z + 1) > Land.of(commuters(RoadType.STREET, 100)).value(X + 10, Z + 1) + 5);
    }

    @Test
    void aBigCityIsQuick() {
        City city = new Simulation(PLAINS).advance(ZoneTest.zoned(), 360 * Calendar.STEPS_PER_TURN);
        Traffic traffic = Traffic.of(city);
        assertTrue(traffic.trips() > city.population() / 3);
        long start = System.nanoTime();
        for (int i = 0; i < 20; i++) {
            Traffic.of(city);
        }
        assertTrue(System.nanoTime() - start < 20 * 40_000_000L);
    }

    /** A cualquier trabajo va alguien, y levantar uno mas no cambia adonde van casi todos los demas. */
    @Test
    void everyJobGetsSomebody() {
        List<Building> jobs = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            jobs.add(new Building(BuildingKind.STORE, 4 + i % 10 * 4, 4 + i / 10 * 4, 64));
        }
        List<Building> homes = IntStream.range(0, 200).mapToObj(i -> new Building(BuildingKind.APARTMENTS, 50 + i % 20 * 2, 40 + i / 20 * 2, 64)).toList();
        Set<Integer> visited = new HashSet<>();
        int moved = 0;
        List<Building> more = new ArrayList<>(jobs);
        more.add(new Building(BuildingKind.STORE, 90, 90, 64));
        for (Building home : homes) {
            List<Integer> before = Arrays.stream(Traffic.choose(home, jobs)).boxed().toList();
            assertEquals(4, before.stream().distinct().count());
            visited.addAll(before);
            moved += (int) Arrays.stream(Traffic.choose(home, more)).filter(job -> !before.contains(job)).count();
        }
        assertEquals(jobs.size(), visited.size());
        assertTrue(moved < 40, "cambian " + moved);
        assertEquals(1, Traffic.choose(homes.getFirst(), jobs.subList(0, 1)).length);
        assertEquals(0, Traffic.choose(homes.getFirst(), List.of()).length);
    }
}
