package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

class ZoneTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int X = 30;
    private static final int Z = 30;
    static final int LANDFILL = Road.node(X - 6, Z + 4);
    private static final int DAY = Calendar.STEPS_PER_TURN;

    /** Cuatro calles paralelas de 26 celdas unidas por otra, con luz y agua para todos. */
    private static City town() {
        City city = new City(0, 10_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
        for (int row = 0; row < 4; row++) {
            city = city.build(PLAINS, new RoadOrder(RoadType.STREET, X, Z + row * 9, X + 26, Z + row * 9, false));
        }
        city = city.build(PLAINS, new RoadOrder(RoadType.STREET, X, Z, X, Z + 27, false));
        city = city.place(PLAINS, BuildingKind.COAL, X - 6, Z + 9).build(PLAINS, new RoadOrder(RoadType.STREET, X, Z + 8, X - 6, Z + 8, false))
                .place(PLAINS, BuildingKind.COAL, X - 6, Z + 9);
        int plant = Road.node(X - 6, Z + 9);
        for (int row = 0; row < 3; row++) {
            int from = Road.node(X + 2, Z + row * 9 + 5);
            city = city.wire(PLAINS, plant, from).wire(PLAINS, from, Road.node(X + 26, Z + row * 9 + 5));
        }
        // La primera calle queda lejos de esos cables.
        city = city.wire(PLAINS, Road.node(X + 2, Z + 5), Road.node(X + 2, Z - 3)).wire(PLAINS, Road.node(X + 2, Z - 3), Road.node(X + 26, Z - 3));
        for (int i = 0; i < 12; i++) {
            city = city.place(PLAINS, BuildingKind.TOWER, X - 3 + i % 3, Z + 12 + i / 3);
        }
        for (int i = 0; i < 12; i++) {
            city = city.pipe(Road.node(X - 3 + i % 3, Z + 12 + i / 3), Road.node(X, Z + 12));
        }
        city = city.place(PLAINS, BuildingKind.LANDFILL, X - 6, Z + 4, 2);
        city = city.place(PLAINS, BuildingKind.CEMETERY, X - 3, Z, 1);
        // Un desague, el primero que quepa en la orilla.
        for (int z = 40; city.utilities().buildings().stream().filter(b -> b.kind() == BuildingKind.DRAIN).count() < 4; z += 3) {
            for (int x = 40; x < 90; x++) {
                City next = city.place(PLAINS, BuildingKind.DRAIN, x, z);
                if (next != city) {
                    city = next.pipe(Road.node(x, z), Road.node(X + 26, Z + 27)).wire(PLAINS, Road.node(X + 26, Z + 23), Road.node(x - 1, z));
                    break;
                }
            }
        }
        return city;
    }

    static City zoned() {
        City city = town();
        city = city.paint(PLAINS, Zone.RES_LOW, Road.node(X, Z), Road.node(X + 26, Z + 5));
        city = city.paint(PLAINS, Zone.RES_HIGH, Road.node(X, Z + 6), Road.node(X + 26, Z + 9));
        city = city.paint(PLAINS, Zone.COM_LOW, Road.node(X, Z + 10), Road.node(X + 13, Z + 18));
        city = city.paint(PLAINS, Zone.COM_HIGH, Road.node(X + 14, Z + 10), Road.node(X + 26, Z + 18));
        return city.paint(PLAINS, Zone.INDUSTRY, Road.node(X, Z + 19), Road.node(X + 26, Z + 31));
    }

    /** Calcular aparte lo del turno que viene no cambia nada, aunque se construya entre medias. */
    @Test
    void preparingChangesNothing() {
        City plain = zoned();
        City ready = plain;
        Simulation slow = new Simulation(PLAINS);
        Simulation quick = new Simulation(PLAINS);
        for (int i = 0; i < 12 * Calendar.STEPS_PER_DAY; i++) {
            plain = slow.advance(plain, 1);
            ready = quick.advance(ready, 1);
            quick.prepare(ready);
            if (i % 777 == 0) {
                plain = plain.clear(Road.node(X + 2, Z)).tax(Zone.Group.HOMES, 5 + i % 7);
                ready = ready.clear(Road.node(X + 2, Z)).tax(Zone.Group.HOMES, 5 + i % 7);
            }
        }
        assertTrue(plain.population() > 0);
        assertEquals(plain, ready);
    }

    @Test
    void theTownWorks() {
        Landscape landscape = new Landscape(PLAINS, town());
        assertEquals(0, landscape.water().stopped(), "bombas y desagues sin luz");
        assertTrue(landscape.water().dry() == 0, "sin agua: " + landscape.water().dry());
        assertTrue(landscape.power().dark() < 10, "sin luz: " + landscape.power().dark());
    }

    @Test
    void onlyLandNextToStreetsIsZoned() {
        City city = zoned();
        assertFalse(city.zones().cells().isEmpty());
        for (int cell : city.zones().cells()) {
            assertFalse(Zones.isPaved(city.roads(), Road.nodeX(cell), Road.nodeZ(cell)));
            assertTrue(PLAINS.isDry(Road.nodeX(cell), Road.nodeZ(cell)));
        }
        assertEquals(Zone.RES_LOW, city.zones().at(Road.node(X + 5, Z + 1)));
        assertNull(city.zones().at(Road.node(X + 5, Z)));
        assertSame(city, city.paint(PLAINS, Zone.RES_LOW, Road.node(X + 5, Z + 1), Road.node(X + 5, Z + 1)));
        assertSame(city, city.paint(PLAINS, Zone.RES_LOW, Road.node(Grid.MIN - 1, 0), Road.node(X, Z)));
        City erased = city.paint(PLAINS, null, Road.node(0, 0), Road.node(Grid.HOME - 1, Grid.HOME - 1));
        assertTrue(erased.zones().cells().isEmpty());
        assertEquals(erased.zones(), city.zones().apply(city.zones().patchTo(erased.zones())));
        assertEquals(city.zones(), Zones.unpack(city.zones().pack()));
    }

    /** En dos anos salen los cinco edificios, sin pisarse, y viven en ellos. */
    @Test
    void theCityGrows() {
        City city = new Simulation(PLAINS).advance(zoned(), 720 * DAY);
        Set<BuildingKind> kinds = new HashSet<>();
        Set<Integer> taken = new HashSet<>();
        for (Building building : city.utilities().buildings()) {
            kinds.add(building.kind());
            for (int x = building.x(); x < building.x() + building.width(); x++) {
                for (int z = building.z(); z < building.z() + building.depth(); z++) {
                    assertTrue(taken.add(Road.node(x, z)), "se pisan");
                    assertFalse(Zones.isPaved(city.roads(), x, z));
                }
            }
        }
        for (Zone zone : List.of(Zone.RES_LOW, Zone.RES_HIGH, Zone.COM_LOW, Zone.COM_HIGH, Zone.INDUSTRY)) {
            assertTrue(kinds.contains(BuildingKind.of(zone)), zone.id());
        }
        assertTrue(city.population() > 150, "vecinos: " + city.population());
        assertEquals(city.population(), city.life().values().stream().mapToInt(Life::people).sum());
        assertTrue(city.utilities().buildings().stream().noneMatch(Building::abandoned), "nada nace condenado");
        // El reparto de empleos acompana a los vecinos.
        Demand demand = Demand.of(city);
        assertTrue(demand.jobs() > city.population() / 4 && demand.jobs() < city.population() * 2, demand + " con " + city.population());
    }

    /** Con gente suficiente, tambien se piden ocio y cultura, y crecen en sus zonas y no en las de las tiendas. */
    @Test
    void leisureAndCultureGrowToo() {
        City city = new Simulation(PLAINS).advance(zoned(), 480 * DAY);
        Demand before = Demand.of(city);
        assertTrue(before.leisure() > 0 && before.culture() > 0, before.toString());
        assertTrue(city.utilities().buildings().stream().noneMatch(building -> building.kind() == BuildingKind.VENUE || building.kind() == BuildingKind.GALLERY));
        // Lo que era industria al otro lado de la ultima calle, para ellos.
        Set<Integer> free = new HashSet<>(city.zones().cells());
        free.removeIf(cell -> !city.utilities().isFree(cell));
        int middle = X + 13;
        City mixed = city.paint(PLAINS, Zone.LEISURE_LOW, Road.node(X, Z), Road.node(middle, Z + 31)).paint(PLAINS, Zone.CULTURE_LOW, Road.node(middle + 1, Z), Road.node(X + 26, Z + 31));
        City later = new Simulation(PLAINS).advance(mixed, 480 * DAY);
        Set<BuildingKind> kinds = new HashSet<>();
        later.utilities().buildings().forEach(building -> kinds.add(building.kind()));
        assertTrue(kinds.contains(BuildingKind.VENUE) && kinds.contains(BuildingKind.GALLERY), kinds + " en " + free.size() + " celdas");
        assertTrue(Demand.of(later).leisure() < before.leisure(), Demand.of(later).toString());
    }

    /** Las oficinas se piden mas cuanto mas se ha estudiado, y le quitan empleos a la industria. Tienen su impuesto. */
    @Test
    void officesNeedStudies() {
        City city = new Simulation(PLAINS).advance(zoned(), 480 * DAY);
        City before = city.withStudies(0);
        City after = city.withStudies(City.EDUCATED);
        assertTrue(Demand.of(before).offices() > 0 && Demand.of(after).offices() > Demand.of(before).offices(), Demand.of(before) + " " + Demand.of(after));
        assertTrue(Demand.of(before.tax(Zone.Group.OFFICES, Budget.MAX_TAX)).offices() < Demand.of(before).offices());
        assertEquals(Demand.of(after).shops(), Demand.of(after.tax(Zone.Group.OFFICES, Budget.MAX_TAX)).shops());
        City later = new Simulation(PLAINS).advance(zoned().paint(PLAINS, Zone.OFFICES, Road.node(X + 14, Z + 10), Road.node(X + 26, Z + 18)), 480 * DAY);
        assertTrue(later.utilities().buildings().stream().anyMatch(building -> building.kind() == BuildingKind.OFFICE));
        assertTrue(Accounts.of(later).offices() > 0);
    }

    /** Las partidas de la 0.1 guardaban la zona en tres bits. */
    @Test
    void oldZonesStillLoad() {
        int cell = Road.node(X, Z);
        Zones old = Zones.unpack(List.of(cell << 3 | Zone.COM_HIGH.ordinal(), Road.node(X + 1, Z) << 3 | Zone.INDUSTRY.ordinal()));
        assertEquals(Zone.COM_HIGH, old.at(cell));
        assertEquals(Zone.INDUSTRY, old.at(Road.node(X + 1, Z)));
        assertEquals(old, Zones.unpack(old.pack()));
        for (Zone zone : Zone.values()) {
            Zones one = Zones.EMPTY.paint(Set.of(cell, 0), zone);
            assertEquals(one, Zones.unpack(one.pack()));
            assertEquals(Zones.EMPTY, one.apply(one.patchTo(Zones.EMPTY)));
        }
    }

    @Test
    void growthDoesNotDependOnThePace() {
        City slow = zoned();
        Simulation one = new Simulation(PLAINS);
        for (int i = 0; i < 60 * DAY; i++) {
            slow = one.advance(slow, 1);
        }
        assertEquals(slow, new Simulation(PLAINS).advance(zoned(), 60 * DAY));
    }

    @Test
    void nothingGrowsWithoutServices() {
        City dry = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY)
                .build(PLAINS, new RoadOrder(RoadType.STREET, X, Z, X + 10, Z, false)).paint(PLAINS, Zone.RES_LOW, Road.node(X, Z - 4), Road.node(X + 10, Z + 4));
        assertFalse(dry.zones().cells().isEmpty());
        assertTrue(new Simulation(PLAINS).advance(dry, 60 * DAY).utilities().buildings().isEmpty());
    }

    @Test
    void theCityEmptiesWithoutPower() {
        City city = new Simulation(PLAINS).advance(zoned(), 240 * DAY);
        assertTrue(city.population() > 0);
        City dark = city.clear(Road.node(X - 6, Z + 9));
        City later = new Simulation(PLAINS).advance(dark, 40 * DAY);
        assertEquals(0, later.population());
        assertTrue(later.utilities().buildings().stream().filter(b -> b.kind().zone != null).allMatch(Building::abandoned));
        City gone = new Simulation(PLAINS).advance(dark, 90 * DAY);
        assertTrue(gone.utilities().buildings().stream().allMatch(b -> b.kind().zone == null));
        assertTrue(gone.life().isEmpty());
    }

    @Test
    void demandStartsWithHomes() {
        Demand start = Demand.of(new City(0, 0, 0, RoadNetwork.EMPTY, Utilities.EMPTY));
        assertTrue(start.homes() > 40 && start.industry() > 0 && start.shops() == 0, start.toString());
        assertEquals(Map.of(), new City(0, 0, 0, RoadNetwork.EMPTY, Utilities.EMPTY).life());
        assertEquals(List.of(), Zones.EMPTY.pack());
    }
}
