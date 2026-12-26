package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Una ciudad a medias: se dice que falta, y al arreglarlo llega gente. */
class HitchTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int Z = 48;

    private static Hitch hitch(City city) {
        return Hitch.of(city, new Landscape(PLAINS, city));
    }

    private static WaterStatus water(City city) {
        return new Landscape(PLAINS, city).water();
    }

    @Test
    void everyMissingThingIsTold() {
        // Un desague en la orilla con su molino al lado, y una calle a unas celdas.
        City city = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
        int shore = 40;
        while (city.place(PLAINS, BuildingKind.DRAIN, shore, Z) == city) {
            shore++;
        }
        int x = shore - 16;
        city = city.build(PLAINS, new RoadOrder(RoadType.STREET, x, Z, x + 7, Z, false));
        assertEquals(Hitch.NO_HOMES, hitch(city));
        city = city.paint(PLAINS, Zone.RES_LOW, Road.node(x, Z - 3), Road.node(x + 7, Z - 1));
        assertEquals(Hitch.NO_POWER, hitch(city));
        for (int i = 0; i < 3; i++) {
            city = city.place(PLAINS, BuildingKind.WIND, x + 1 + i * 2, Z + 1);
        }
        assertEquals(Hitch.NO_PUMP, hitch(city));
        city = city.place(PLAINS, BuildingKind.TOWER, x + 8, Z);
        assertEquals(Hitch.NO_DRAIN, hitch(city));
        city = city.place(PLAINS, BuildingKind.DRAIN, shore, Z);
        assertEquals(Hitch.STOPPED, hitch(city));
        for (int dz = -1; city.utilities().buildings().stream().filter(building -> building.kind() == BuildingKind.WIND).count() < 4; dz++) {
            city = city.place(PLAINS, BuildingKind.WIND, shore - 1, Z + dz);
        }
        assertEquals(Hitch.APART, hitch(city));
        assertEquals(2, water(city).apart());
        assertEquals(0, new Simulation(PLAINS).advance(city, 40 * Calendar.TURNS_PER_DAY * Calendar.STEPS_PER_TURN).population());
        // Hasta la acera basta: no hace falta acertar con el centro de la calle.
        city = city.pipe(Road.node(shore, Z), Road.node(x + 4, Z + 1));
        assertNull(hitch(city));
        assertEquals(0, water(city).apart());
        City later = new Simulation(PLAINS).advance(city, 10 * Calendar.TURNS_PER_DAY * Calendar.STEPS_PER_TURN);
        assertTrue(later.population() > 0);
        assertNull(hitch(later));
    }
}
