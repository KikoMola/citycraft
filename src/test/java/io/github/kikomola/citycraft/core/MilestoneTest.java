package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MilestoneTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);

    @Test
    void theyGoInOrder() {
        for (Milestone milestone : Milestone.values()) {
            assertSame(milestone, Milestone.at(milestone.population));
            if (milestone.next() != null) {
                assertTrue(milestone.next().population > milestone.population && milestone.next().prize > milestone.prize);
                assertSame(milestone, Milestone.at(milestone.next().population - 1));
            }
        }
        assertNull(Milestone.MEGALOPOLIS.next());
    }

    @Test
    void prizesAreGivenOnce() {
        assertEquals(0, Milestone.prizes(0, 99));
        assertEquals(Milestone.VILLAGE.prize, Milestone.prizes(99, 100));
        assertEquals(0, Milestone.prizes(100, 100));
        assertEquals(Milestone.VILLAGE.prize + Milestone.TOWN.prize, Milestone.prizes(20, 320));
        assertEquals(0, Milestone.prizes(320, 20), "encoger no quita nada");
    }

    @Test
    void theCityIsPaidOnReachingThem() {
        City city = ZoneTest.zoned();
        Simulation simulation = new Simulation(PLAINS);
        long before = 0;
        while (city.population() < Milestone.VILLAGE.population && city.step() < 200 * Calendar.STEPS_PER_DAY) {
            before = city.money();
            city = simulation.advance(city, Calendar.STEPS_PER_TURN);
        }
        assertSame(Milestone.VILLAGE, city.budget().milestone());
        assertTrue(city.money() > before + Milestone.VILLAGE.prize - 200);
        long paid = city.money();
        city = simulation.advance(city, Calendar.STEPS_PER_TURN);
        assertTrue(city.money() < paid + 200);
    }

    /** Lo que se echa en falta tiene que poderse construir ya. */
    @Test
    void whatIsMissedCanBeBuilt() {
        for (Service service : Service.values()) {
            assertTrue(java.util.Arrays.stream(BuildingKind.values()).anyMatch(kind -> kind.service == service && kind.serves > 0 && kind.from.population <= service.from), service.id());
        }
    }
}
