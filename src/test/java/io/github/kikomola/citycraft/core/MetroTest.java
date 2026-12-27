package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class MetroTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int X = 30;
    private static final int Z = 40;

    private static int at(int x, int z) {
        return Road.node(X + x, Z + z);
    }

    /** Una calle larga, con casas en una punta y fabricas en la otra, en una ciudad de mil vecinos. */
    private static City town(int people) {
        RoadNetwork roads = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).build(PLAINS, new RoadOrder(RoadType.STREET, X, Z, X + 36, Z, false)).roads();
        int level = roads.level(at(0, 0));
        Utilities buildings = Utilities.EMPTY.with(new Building(BuildingKind.APARTMENTS, X, Z + 1, level)).with(new Building(BuildingKind.APARTMENTS, X + 3, Z + 1, level))
                .with(new Building(BuildingKind.FACTORY, X + 33, Z + 1, level));
        return new City(0, 100_000, people, roads, buildings).with(0, 100_000, people, Budget.START.turn(0, 1_000));
    }

    private static City metro(int people) {
        return town(people).digMetro(at(1, 0), at(34, 0)).addMetroStation(at(1, 0)).addMetroStation(at(16, 0)).addMetroStation(at(34, 0));
    }

    @Test
    void tunnelsAndStationsCostMoney() {
        City town = town(300);
        City dug = town.digMetro(at(1, 0), at(34, 0));
        assertEquals(33, dug.metro().tracks().size());
        assertEquals(town.money() - 33L * Metro.TRACK_COST, dug.money());
        assertSame(dug, dug.digMetro(at(1, 0), at(20, 0)));
        City station = dug.addMetroStation(at(16, 0));
        assertEquals(dug.money() - Metro.STATION_COST, station.money());
        assertSame(station, station.addMetroStation(at(16, 0)));
        assertSame(station, station.addMetroStation(at(16, 5)), "no hay calle");
        // Se quita hasta la estacion, y la otra mitad se queda.
        City half = station.removeMetro(at(5, 0));
        assertEquals(18, half.metro().tracks().size());
        assertEquals(station.money() + 15L * Metro.TRACK_COST / 2, half.money());
        assertTrue(station.removeMetro(at(16, 0)).metro().stations().isEmpty());
        assertSame(half, half.removeMetro(at(5, 0)));
        // En una ciudad pequena aun no se puede.
        City small = new City(0, 100_000, 0, town.roads(), Utilities.EMPTY);
        assertSame(small, small.digMetro(at(1, 0), at(9, 0)));
        assertSame(small, small.addMetroStation(at(1, 0)));
    }

    @Test
    void linesFollowTheirTunnels() {
        City city = metro(300);
        Metro.Route route = city.metro().route(List.of(at(34, 0), at(1, 0)));
        assertEquals(34, route.cells().size());
        assertEquals(33 * Grid.CELL, route.length(0, 33));
        City lined = city.addMetroLine(new Metro.Line(List.of(at(1, 0), at(16, 0), at(34, 0))));
        assertEquals(1, lined.metro().lines().size());
        assertSame(city, city.addMetroLine(new Metro.Line(List.of(at(1, 0)))));
        assertSame(city, city.addMetroLine(new Metro.Line(List.of(at(1, 0), at(9, 0)))));
        City cut = lined.removeMetro(at(5, 0));
        assertNull(cut.metro().route(lined.metro().lines().getFirst().stops()));
        assertEquals(List.of(0), Traffic.of(cut).metroRiders());
        assertEquals("Roja", lined.changeMetroLine(0, "Roja", 2, 3).metro().lines().getFirst().name());
        assertSame(lined, lined.changeMetroLine(0, "", -1, 99));
        assertTrue(lined.removeMetroLine(0).metro().lines().isEmpty());
        // Si se quita la calle, la boca se pierde.
        City demolished = lined.demolish(Road.node(X + 16, Z) << 2).demolish(Road.node(X + 15, Z) << 2);
        assertFalse(demolished.metro().stations().contains(at(16, 0)));
        assertEquals(2, demolished.metro().route(lined.metro().lines().getFirst().stops()).stops().size());
    }

    /** Lleva a mucha mas gente que un autobus, y eso son coches menos. */
    @Test
    void theMetroCarriesACrowd() {
        City city = metro(900);
        City metro = city.addMetroLine(new Metro.Line(List.of(at(1, 0), at(16, 0), at(34, 0))));
        City bus = city.addLine(new BusLine(List.of(at(1, 0), at(16, 0), at(34, 0))));
        Traffic below = Traffic.of(metro);
        Traffic above = Traffic.of(bus);
        assertTrue(below.metroRiders().getFirst() > 2 * above.lines().getFirst().riders(), below.metroRiders() + " contra " + above.lines().getFirst().riders());
        assertTrue(below.trips() < above.trips());
        assertTrue(below.jam() < Traffic.of(city).jam());
        assertTrue(Accounts.of(metro).transport() > Accounts.of(city).transport());
        assertNotSame(metro, metro.fare(Transit.Mode.METRO, 100));
        assertTrue(Traffic.of(metro.fare(Transit.Mode.METRO, 100)).income() > 0);
        assertTrue(Land.of(metro).value(X + 16, Z + 2) > Land.of(town(900)).value(X + 16, Z + 2) + 5);
    }

    /** Un autobus lleva hasta el metro. */
    @Test
    void busesFeedTheMetro() {
        City city = metro(300).addMetroLine(new Metro.Line(List.of(at(16, 0), at(34, 0)))).removeMetro(at(1, 0));
        assertEquals(0, Traffic.of(city).changes());
        City fed = city.addLine(new BusLine(List.of(at(1, 0), at(15, 0))));
        assertTrue(Traffic.of(fed).changes() > 5, "transbordos " + Traffic.of(fed).changes());
    }
}
