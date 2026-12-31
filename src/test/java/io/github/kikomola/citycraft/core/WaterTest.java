package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class WaterTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);

    /** Una calle, una central de carbon, una bomba y un desague en la orilla, con luz, y una fuente. */
    private static final class Town {
        City city = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
        final Building pump;
        final Building drain;
        final int streetX;
        final int row = 48;

        Town() {
            pump = shore(40);
            drain = shore(56);
            streetX = Math.min(pump.x(), drain.x()) - 14;
            city = city.build(PLAINS, new RoadOrder(RoadType.STREET, streetX, row, streetX + 8, row, false));
            city = city.place(PLAINS, BuildingKind.COAL, streetX, row + 1);
            city = city.place(PLAINS, BuildingKind.FOUNTAIN, streetX + 5, row + 1);
            int plant = Road.node(streetX, row + 1);
            city = city.wire(PLAINS, plant, Road.node(pump.x() - 1, pump.z())).wire(PLAINS, plant, Road.node(drain.x() - 1, drain.z()));
        }

        /** El primer sitio de la orilla en una fila, y lo coloca: una bomba si aun no hay ninguna. */
        private Building shore(int z) {
            BuildingKind kind = city.utilities().buildings().isEmpty() ? BuildingKind.PUMP : BuildingKind.DRAIN;
            for (int x = 40; x < Grid.HOME - 2; x++) {
                City next = city.place(PLAINS, kind, x, z);
                if (next != city) {
                    city = next;
                    return city.utilities().at(Road.node(x, z));
                }
            }
            throw new AssertionError("No hay orilla en la fila " + z);
        }

        int street() {
            return Road.node(streetX + 8, row);
        }

        WaterStatus water() {
            return new Landscape(PLAINS, city).water();
        }
    }

    @Test
    void pumpsStandOnTheShore() {
        City city = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
        int start = PLAINS.start();
        assertEquals(BuildingDraft.Problem.NO_SHORE, BuildingDraft.of(PLAINS, city, BuildingKind.PUMP, Grid.cellX(start), Grid.cellZ(start)).problem());
        Building pump = new Town().pump;
        // Apuntando al agua de al lado o un poco tierra adentro, se engancha a la orilla.
        for (int aside = -2; aside <= 3; aside++) {
            assertNull(BuildingDraft.near(PLAINS, city, BuildingKind.PUMP, pump.x() + aside, pump.z()).problem(), "a " + aside);
        }
        assertEquals(BuildingDraft.Problem.NO_SHORE, BuildingDraft.near(PLAINS, city, BuildingKind.PUMP, Grid.cellX(start), Grid.cellZ(start)).problem());
    }

    @Test
    void waterNeedsPumpDrainAndPower() {
        Town town = new Town();
        assertEquals(0, town.water().stopped());
        assertEquals(10, town.water().places());
        assertTrue(town.water().served().isEmpty());
        town.city = town.city.pipe(town.pump.key(), town.street());
        assertTrue(town.water().served().isEmpty(), "Sin desague no corre");
        town.city = town.city.pipe(town.drain.key(), town.street());
        assertEquals(0, town.water().dry());
        assertTrue(town.water().served().contains(Road.node(town.streetX + 5, town.row + 1)), "La fuente");
        // Sin central, las bombas se paran.
        town.city = town.city.clear(Road.node(town.streetX, town.row + 1));
        assertEquals(2, town.water().stopped());
        assertTrue(town.water().served().isEmpty());
    }

    @Test
    void towersNeedNoShore() {
        Town town = new Town();
        town.city = town.city.pipe(town.drain.key(), town.street());
        assertTrue(town.water().served().isEmpty());
        town.city = town.city.place(PLAINS, BuildingKind.TOWER, town.streetX + 4, town.row - 1);
        assertEquals(0, town.water().dry());
        assertEquals(BuildingKind.TOWER.flow + BuildingKind.PUMP.flow, town.water().supply());
    }

    @Test
    void pipesRunUnderEverythingAndSkipStreets() {
        Town town = new Town();
        PipeDraft along = PipeDraft.of(town.city, Road.node(town.streetX, town.row), town.street());
        assertTrue(along.pipes().isEmpty());
        PipeDraft draft = PipeDraft.of(town.city, Road.node(5, 5), Road.node(12, 9));
        assertNull(draft.problem());
        assertEquals(7, draft.pipes().size());
        City piped = town.city.pipe(Road.node(5, 5), Road.node(12, 9));
        assertEquals(town.city.money() - 7 * PipeDraft.COST, piped.money());
        assertSame(piped, piped.pipe(Road.node(5, 5), Road.node(12, 9)));
        City cut = piped.clear(Road.node(12, 9));
        assertEquals(6, cut.utilities().pipes().size());
        assertEquals(piped.money() + PipeDraft.COST / 2, cut.money());
        assertSame(town.city, town.city.pipe(Road.node(5, 5), Road.node(-3, 9)));
    }

    /** Por las calles pasa el agua, pero no la gastan: llega igual a la mas lejana, por muchas que haya. */
    @Test
    void waterReachesTheFarthestStreet() {
        Town town = new Town();
        town.city = town.city.pipe(town.pump.key(), town.street()).pipe(town.drain.key(), town.street());
        int before = town.water().demand();
        for (int row = 20; row < 44; row += 3) {
            town.city = town.city.build(PLAINS, new RoadOrder(RoadType.STREET, 5, row, 50, row, false));
        }
        town.city = town.city.build(PLAINS, new RoadOrder(RoadType.STREET, 30, 20, 30, 48, false)).pipe(Road.node(30, 48), Road.node(town.streetX, town.row));
        WaterStatus water = town.water();
        assertTrue(water.places() > 300);
        assertEquals(before, water.demand());
        assertTrue(water.served().contains(town.street()));
        assertTrue(water.served().contains(Road.node(5, 20)));
        assertEquals(0, water.dry());
    }

    /** Si no hay para todos, se quedan sin ella algunas casas, esten donde esten, pero no las calles ni los servicios. */
    @Test
    void shortageSparesTheServices() {
        Town town = new Town();
        town.city = town.city.pipe(town.pump.key(), town.street()).pipe(town.drain.key(), town.street());
        Utilities utilities = town.city.utilities();
        int level = town.city.roads().level(town.street());
        List<Building> homes = new ArrayList<>();
        // Mucho mas de lo que saca la bomba, todas enganchadas por una tuberia a la misma calle.
        for (int i = 0; i < 40; i++) {
            Building home = new Building(BuildingKind.APARTMENTS, 4 + i * 2, 10, level);
            homes.add(home);
            utilities = utilities.with(home);
        }
        Building hospital = new Building(BuildingKind.HOSPITAL, 4, 13, level);
        utilities = utilities.with(hospital);
        town.city = town.city.with(town.city.roads(), utilities).pipe(Road.node(4, 12), Road.node(84, 12)).pipe(Road.node(town.streetX, 12), Road.node(town.streetX, town.row));
        WaterStatus water = town.water();
        assertTrue(water.demand() > water.supply(), water.demand() + " " + water.supply());
        assertTrue(water.served().contains(town.street()));
        assertTrue(water.served().contains(hospital.key()), "el hospital");
        long wet = homes.stream().filter(home -> water.served().contains(home.key())).count();
        assertTrue(wet > 0 && wet < homes.size(), "con agua " + wet);
        assertTrue(water.dry() > 0);
    }
}
