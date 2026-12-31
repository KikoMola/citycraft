package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

/** Zona marcada en la que no crece nada: se dice por que. */
class StallTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int Z = 48;
    private static final Demand WANTED = new Demand(100, 0, 0, 0, 0, 0, 0);

    private static Stall stall(City city) {
        return Stall.of(city, new Landscape(PLAINS, city), WANTED);
    }

    private static Stall.Reason at(City city, int x, int z) {
        return Stall.at(city, new Landscape(PLAINS, city), WANTED, Road.node(x, z));
    }

    @Test
    void everyReasonIsTold() {
        City city = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
        int shore = 40;
        while (city.place(PLAINS, BuildingKind.DRAIN, shore, Z) == city) {
            shore++;
        }
        int x = shore - 20;
        int first = x + 8;
        city = city.build(PLAINS, new RoadOrder(RoadType.STREET, x, Z, x + 17, Z, false));
        assertEquals(new Stall(Zone.Group.HOMES, Stall.Reason.FULL, -1), stall(city));
        assertNull(Stall.of(city, new Landscape(PLAINS, city), new Demand(50, 0, 0, 0, 0, 0, 0)), "aun no corre prisa");
        assertNull(at(city, x, Z - 1));
        city = city.paint(PLAINS, Zone.RES_HIGH, Road.node(x, Z - 4), Road.node(x + 17, Z - 1));
        assertEquals(Stall.Reason.NO_POWER, stall(city).reason());
        assertEquals(Zone.Group.HOMES, stall(city).group());
        assertEquals(Stall.Reason.NO_POWER, at(city, x + 2, Z - 2));
        // La segunda fila no da a la calle: ahi no crece nada nunca.
        assertEquals(Stall.Reason.NO_PLOT, at(city, x + 2, Z - 4));
        // Solo donde llega el molino. Lo de la otra punta sigue a oscuras.
        for (int i = 0; i < 5; i++) {
            city = city.place(PLAINS, BuildingKind.WIND, x + 17 - i, Z + 1);
        }
        assertEquals(Stall.Reason.NO_WATER, stall(city).reason());
        assertEquals(Zone.Group.HOMES, stall(city).group());
        assertEquals(Stall.Reason.NO_WATER, at(city, x + 16, Z - 1));
        assertEquals(Stall.Reason.NO_POWER, at(city, x + 2, Z - 1));
        city = city.place(PLAINS, BuildingKind.TOWER, x + 11, Z + 1).place(PLAINS, BuildingKind.TOWER, x + 10, Z + 1).place(PLAINS, BuildingKind.DRAIN, shore, Z)
                .pipe(Road.node(shore, Z), Road.node(x + 17, Z));
        assertNull(stall(city));
        assertEquals(Stall.Reason.SOON, at(city, x + 16, Z - 1));
        assertEquals(Stall.Reason.NO_DEMAND, Stall.at(city, new Landscape(PLAINS, city), Demand.NONE, Road.node(x + 16, Z - 1)));
        // Y con el tiempo, los edificios llevan la luz hasta la otra punta sin un solo poste.
        city = city.paint(PLAINS, Zone.RES_LOW, Road.node(x, Z - 4), Road.node(x + 17, Z - 1));
        City later = new Simulation(PLAINS).advance(city, 40 * Calendar.TURNS_PER_DAY * Calendar.STEPS_PER_TURN);
        assertTrue(later.population() > 0);
        assertTrue(later.utilities().buildings().stream().anyMatch(building -> building.kind() == BuildingKind.HOUSE && building.x() < first), later.utilities().buildings().toString());
    }

    /** Lo que se dibuja encima de las zonas: lo que falta, y nada donde solo sobran celdas. */
    @Test
    void blockedZonesAreMarked() {
        City city = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).build(PLAINS, new RoadOrder(RoadType.STREET, 20, 30, 40, 30, false));
        city = city.paint(PLAINS, Zone.OFFICES, Road.node(21, 27), Road.node(24, 29)).paint(PLAINS, Zone.OFFICES, Road.node(30, 29), Road.node(30, 29)).paint(PLAINS, Zone.RES_LOW, Road.node(35, 28), Road.node(35, 29));
        Map<Integer, Stall.Reason> blocked = blocked(city);
        assertEquals(Stall.Reason.NO_POWER, blocked.get(Road.node(21, 29)));
        assertNull(blocked.get(Road.node(21, 27)), "la tercera fila sobra, y no tiene arreglo");
        assertEquals(Stall.Reason.NO_PLOT, blocked.get(Road.node(30, 29)), "en una celda no cabe una oficina");
        assertEquals(Stall.Reason.NO_POWER, blocked.get(Road.node(35, 28)));
        City grown = city.with(city.roads(), city.utilities().with(new Building(BuildingKind.OFFICE, 21, 28, 70)).with(new Building(BuildingKind.OFFICE, 23, 28, 70)));
        assertNull(blocked(grown).get(Road.node(21, 27)), "un hueco detras de los edificios");
        city = city.place(PLAINS, BuildingKind.COAL, 22, 31);
        assertEquals(Stall.Reason.NO_WATER, blocked(city).get(Road.node(21, 29)));
        assertTrue(blocked(ZoneTest.zoned()).values().stream().noneMatch(reason -> reason == Stall.Reason.SOON));
    }

    private static Map<Integer, Stall.Reason> blocked(City city) {
        return Stall.blocked(city, new Landscape(PLAINS, city), Zones.available(PLAINS, city.roads(), city.utilities()));
    }

    /** Con mas zona que agua, se deja de construir a tiempo: a nadie se le quita la que tenia. */
    @Test
    void nothingGrowsWithoutWaterToSpare() {
        City city = ZoneTest.zoned();
        while (city.utilities().buildings().stream().filter(building -> building.kind().isSource()).count() > 5) {
            city = city.clear(city.utilities().buildings().stream().filter(building -> building.kind().isSource()).mapToInt(Building::key).max().orElseThrow());
        }
        boolean told = false;
        for (int day = 0; day < 40; day++) {
            city = new Simulation(PLAINS).advance(city, Calendar.TURNS_PER_DAY * Calendar.STEPS_PER_TURN);
            Landscape landscape = new Landscape(PLAINS, city);
            // Una casa pequena aun puede caber; una fabrica, no.
            Stall stall = Stall.of(city, landscape, new Demand(0, 0, 100, 0, 0, 0, 0));
            told |= stall != null && stall.reason() == Stall.Reason.SHORT_WATER;
            assertTrue(city.utilities().buildings().stream().noneMatch(Building::abandoned), "abandonados el dia " + day);
        }
        assertTrue(city.population() > 0);
        assertTrue(told, Stall.of(city, new Landscape(PLAINS, city), new Demand(0, 0, 100, 0, 0, 0, 0)) + " " + new Landscape(PLAINS, city).water().supply() + " " + city.population());
    }

    /** En una casa en obras no vive nadie. */
    @Test
    void nobodyMovesIntoABuildingSite() {
        Building flats = new Building(BuildingKind.APARTMENTS, 20, 20, 64);
        Building house = new Building(BuildingKind.HOUSE, 20, 20, 64);
        assertTrue(Life.rising(flats).people() < Life.rising(house).people() && Life.rising(house).people() < 0);
        assertTrue(new Building(BuildingKind.HOSPITAL, 20, 20, 64).effort() > house.effort());
    }
}
