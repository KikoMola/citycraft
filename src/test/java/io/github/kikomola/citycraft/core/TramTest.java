package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class TramTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int X = 24;
    private static final int Z = 40;

    private static City empty() {
        return new City(0, 10_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
    }

    private static City track(City city, RoadType type, int x0, int z0, int x1, int z1) {
        City next = city.build(PLAINS, new RoadOrder(type, x0, z0, x1, z1, false));
        assertFalse(next == city, type + " " + x0 + "," + z0);
        return next;
    }

    private static City stop(City city, int x, int z, boolean end) {
        City next = city.addStation(Road.node(x, z), end);
        assertFalse(next == city, "estacion " + x + "," + z);
        return next;
    }

    /** Una recta con un final en cada punta y una estacion en medio. */
    private static City line(RoadType type) {
        City city = track(empty(), type, X, Z, X + 30, Z);
        return stop(stop(stop(city, X, Z, true), X + 30, Z, true), X + 15, Z, false);
    }

    /** Ni chocan, ni dan saltos, ni se salen de la via. */
    private static void check(City city) {
        Trams trams = Trams.of(city);
        List<List<Trams.Module>> before = null;
        double step = 0.13;
        for (double time = 0; time < trams.period() + 5; time += step) {
            List<List<Trams.Module>> now = trams.at(time);
            for (int i = 0; i < now.size(); i++) {
                for (int j = 0; j < i; j++) {
                    for (Trams.Module one : now.get(i)) {
                        for (Trams.Module other : now.get(j)) {
                            assertTrue(Math.hypot(one.x() - other.x(), one.z() - other.z()) > 2.6, "chocan a los " + time);
                        }
                    }
                }
                for (int part = 0; part < 3; part++) {
                    Trams.Module module = now.get(i).get(part);
                    if (before != null) {
                        // Al dar la vuelta, la cabeza pasa a ser la cola.
                        Trams.Module same = before.get(i).get(part);
                        Trams.Module turned = before.get(i).get(2 - part);
                        double moved = Math.min(Math.hypot(module.x() - same.x(), module.z() - same.z()), Math.hypot(module.x() - turned.x(), module.z() - turned.z()));
                        assertTrue(moved < 12 * step, "salta " + moved + " a los " + time);
                    }
                    Road road = city.roads().roadAt(module.x(), module.z());
                    assertTrue(road != null && road.type().hasTram(), "fuera de la via");
                }
            }
            before = now;
        }
    }

    @Test
    void joiningTwoEndsMakesALine() {
        City city = line(RoadType.STREET_TRAM);
        Trams trams = Trams.of(city);
        assertEquals(1, trams.lines().size());
        assertEquals(3, trams.lines().getFirst().stops().size());
        assertEquals(30, trams.lines().getFirst().legs().size());
        // Sin el segundo final no hay linea, ni tampoco con la via cortada.
        assertEquals(0, Trams.of(city.removeStation(Road.node(X + 30, Z))).lines().size());
        City cut = city.demolish(city.roads().at(Road.node(X + 8, Z)).getFirst().key());
        assertEquals(0, Trams.of(cut).lines().size());
        assertEquals(3, cut.stations().size());
        // Al quitar la via de una estacion, se va con ella.
        assertEquals(2, city.demolish(city.roads().at(Road.node(X, Z)).getFirst().key()).stations().size());
    }

    /** Por una via unica solo va uno, y por la doble, varios que se cruzan sin tocarse. */
    @Test
    void tramsNeverMeetHeadOn() {
        for (RoadType type : new RoadType[] {RoadType.STREET_TRAM, RoadType.STREET_TRAM_SIDE}) {
            City single = line(type);
            assertEquals(1, Trams.of(single).count(), type.id());
            check(single);
        }
        City twin = line(RoadType.AVENUE_TRAM);
        assertTrue(Trams.of(twin).count() >= 2, "hay " + Trams.of(twin).count());
        check(twin);
        // Via unica en las puntas y doble en medio: ahi se cruzan.
        City mixed = track(track(track(empty(), RoadType.STREET_TRAM, X, Z, X + 14, Z), RoadType.AVENUE_TRAM, X + 14, Z, X + 30, Z), RoadType.STREET_TRAM, X + 30, Z, X + 44, Z);
        mixed = stop(stop(mixed, X, Z, true), X + 44, Z, true);
        assertEquals(2, Trams.of(mixed).count());
        check(mixed);
    }

    @Test
    void branchesShareTheirTrams() {
        City city = track(track(empty(), RoadType.AVENUE_TRAM, X, Z, X + 30, Z), RoadType.AVENUE_TRAM, X + 15, Z, X + 15, Z + 20);
        city = stop(stop(stop(city, X, Z, true), X + 30, Z, true), X + 15, Z + 20, true);
        Trams trams = Trams.of(city);
        assertEquals(3, trams.lines().size());
        assertTrue(trams.count() >= 2);
        check(city);
        // Un final en medio de una linea la parte en dos.
        City split = stop(track(empty(), RoadType.STREET_TRAM, X, Z, X + 30, Z), X + 15, Z, true);
        split = stop(stop(split, X, Z, true), X + 30, Z, true);
        assertEquals(2, Trams.of(split).lines().size());
        check(split);
    }

    @Test
    void stationsNeedAStraightTrack() {
        City city = track(track(empty(), RoadType.STREET_TRAM, X, Z, X + 12, Z), RoadType.STREET, X + 6, Z, X + 6, Z + 8);
        assertSame(city, city.addStation(Road.node(X + 6, Z), true), "en un cruce");
        assertSame(city, city.addStation(Road.node(X + 7, Z), true), "pegada a un cruce");
        assertSame(city, city.addStation(Road.node(X + 6, Z + 5), true), "sin via");
        City with = stop(city, X + 3, Z, false);
        assertEquals(Trams.STATION_COST, city.money() - with.money());
        assertSame(with, with.addStation(Road.node(X + 3, Z), false));
        assertEquals(Map.of(Road.node(X + 3, Z), true), with.addStation(Road.node(X + 3, Z), true).stations());
        assertEquals(with.money() + Trams.STATION_COST / 2, with.removeStation(Road.node(X + 3, Z)).money());
        assertSame(city, city.removeStation(Road.node(X, Z)));
    }

    @Test
    void theTrackHasItsPlace() {
        assertEquals(RoadType.AVENUE_TRAM, RoadType.AVENUE.with(RoadType.Extra.TRAM));
        assertEquals(RoadType.STREET_TRAM_SIDE, RoadType.STREET.with(RoadType.Extra.TRAM_SIDE));
        for (RoadType type : new RoadType[] {RoadType.AVENUE_TRAM, RoadType.STREET_TRAM, RoadType.STREET_TRAM_SIDE}) {
            Landscape landscape = new Landscape(PLAINS, track(empty(), type, X, Z, X + 12, Z));
            int x = (int) Grid.center(X + 6);
            double side = Trams.side(new Trams.Leg(landscape.network().road(Road.node(X + 6, Z) << 2), true), false);
            assertEquals(Landscape.Paving.TRAM, landscape.column(x, (int) Math.floor(Grid.center(Z) + side)).paving(), type.id());
        }
        Landscape side = new Landscape(PLAINS, track(empty(), RoadType.STREET_TRAM_SIDE, X, Z, X + 12, Z));
        assertEquals(Landscape.Paving.PARKING, side.column((int) Grid.center(X + 6), (int) Grid.center(Z) - 5).paving());
        // Trazada al reves, cambia de lado.
        City turned = track(track(empty(), RoadType.STREET_TRAM_SIDE, X, Z, X + 12, Z), RoadType.STREET_TRAM_SIDE, X + 12, Z, X, Z);
        assertEquals(Landscape.Paving.TRAM, new Landscape(PLAINS, turned).column((int) Grid.center(X + 6), (int) Grid.center(Z) - 5).paving());
    }

    /** Mas gente que en el autobus, y al mes cuesta mas. */
    @Test
    void tramsCarryMorePeople() {
        City city = line(RoadType.AVENUE_TRAM);
        int level = city.roads().level(Road.node(X, Z));
        Utilities buildings = Utilities.EMPTY;
        for (int i = 0; i < 4; i++) {
            buildings = buildings.with(new Building(BuildingKind.APARTMENTS, X + 2 * i, Z + 2, level)).with(new Building(BuildingKind.STORE, X + 24 + 2 * i, Z + 2, level));
        }
        city = city.with(city.roads(), buildings).with(0, 100_000, 160, Budget.START);
        City bus = city.withStations(Map.of()).addLine(new BusLine(List.of(Road.node(X, Z), Road.node(X + 30, Z))));
        int tram = Traffic.of(city).tramRiders().getFirst();
        assertTrue(tram > Traffic.of(bus).lines().getFirst().riders() * 3 / 2, "tranvia " + tram);
        assertTrue(Traffic.of(city).trips() < Traffic.of(bus).trips());
        assertTrue(Accounts.of(city).transport() > Accounts.of(bus).transport());
        assertTrue(Land.of(city).averageValue() > Land.of(city.withStations(Map.of())).averageValue());
    }
}
