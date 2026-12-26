package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

class AmbienceTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final City CITY = new Simulation(PLAINS).advance(ZoneTest.zoned(), 80 * Calendar.STEPS_PER_TURN);
    private static final Building HOME = CITY.utilities().buildings().stream().filter(building -> building.kind().zone != null).findFirst().orElseThrow();

    private static Ambience at(City city, double x, double z, double distance) {
        return Ambience.of(PLAINS, city, Traffic.of(city), x, z, distance);
    }

    @Test
    void theCitySoundsLikeCarsAndTheFieldLikeBirds() {
        Ambience street = at(CITY, HOME.centerX(), HOME.centerZ(), 60);
        Ambience field = at(new City(0, 0, 0, RoadNetwork.EMPTY, Utilities.EMPTY), HOME.centerX(), HOME.centerZ(), 60);
        assertTrue(street.traffic() > 0.15, "" + street);
        assertEquals(0, field.traffic());
        assertTrue(field.nature() > 0.6 && field.nature() > street.nature(), field + " " + street);
    }

    @Test
    void farAwayItIsQuiet() {
        Ambience near = at(CITY, HOME.centerX(), HOME.centerZ(), 60);
        Ambience far = at(CITY, HOME.centerX(), HOME.centerZ(), 600);
        assertTrue(far.traffic() < near.traffic() / 2 && far.nature() < near.nature());
    }

    @Test
    void firesAreHeardOnlyNearby() {
        City burning = CITY.withFires(Map.of(HOME.key(), 1));
        assertEquals(0, at(CITY, HOME.centerX(), HOME.centerZ(), 60).fire());
        assertTrue(at(burning, HOME.centerX(), HOME.centerZ(), 60).fire() > 0.9);
        assertEquals(0, at(burning, HOME.centerX() + 400, HOME.centerZ(), 60).fire());
    }

    @Test
    void theRiverIsHeard() {
        for (int cell = 0; cell < Grid.SIZE * Grid.SIZE; cell++) {
            double x = Grid.center(cell % Grid.SIZE);
            double z = Grid.center(cell / Grid.SIZE);
            if (PLAINS.isWater((int) x, (int) z)) {
                assertTrue(at(CITY, x, z, 60).water() > 0.05);
                return;
            }
        }
    }
}
