package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CityTest {
    private static final Terrain TERRAIN = new Terrain(MapKind.PLAINS, 1);

    @Test
    void speedDoesNotChangeTheResult() {
        int steps = 2400;
        for (Speed speed : Speed.values()) {
            if (speed != Speed.PAUSED) {
                City city = City.found(TERRAIN);
                Simulation simulation = new Simulation(TERRAIN);
                for (int tick = 0; tick < steps / speed.stepsPerTick; tick++) {
                    city = simulation.advance(city, speed.stepsPerTick);
                }
                assertEquals(new Simulation(TERRAIN).advance(City.found(TERRAIN), steps), city, speed.id());
            }
        }
    }

    @Test
    void pauseStopsTime() {
        assertEquals(City.found(TERRAIN), new Simulation(TERRAIN).advance(City.found(TERRAIN), Speed.PAUSED.stepsPerTick));
    }

    @Test
    void calendarTurnsOver() {
        long day = Calendar.STEPS_PER_DAY;
        assertEquals(new Calendar(1, 1, 1), Calendar.at(0));
        assertEquals(new Calendar(1, 1, 1), Calendar.at(day - 1));
        assertEquals(new Calendar(2, 1, 1), Calendar.at(day));
        assertEquals(new Calendar(30, 1, 1), Calendar.at(day * 29));
        assertEquals(new Calendar(1, 2, 1), Calendar.at(day * 30));
        assertEquals(new Calendar(30, 12, 1), Calendar.at(day * 359));
        assertEquals(new Calendar(1, 1, 2), Calendar.at(day * 360));
    }

    @Test
    void namesAreChecked() {
        assertEquals("Villa", new CitySetup("  Villa ", MapKind.PLAINS, 0, false).name());
        assertThrows(IllegalArgumentException.class, () -> new CitySetup("   ", MapKind.PLAINS, 0, false));
        assertThrows(IllegalArgumentException.class, () -> new CitySetup("x".repeat(33), MapKind.PLAINS, 0, false));
    }

    @Test
    void cellsAndBlocksMatch() {
        for (int index : new int[] {0, 5, 96, 1234, Grid.SIZE * Grid.SIZE - 1}) {
            assertEquals(index, Grid.index(Grid.cellX(index), Grid.cellZ(index)));
            assertEquals(Grid.cellX(index), Grid.cell(Grid.center(Grid.cellX(index))));
        }
        assertEquals(-1, Grid.cell(-0.1));
    }
}
