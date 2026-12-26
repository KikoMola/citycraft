package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class GradeTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final Building HOME = new Building(BuildingKind.HOUSE, 40, 40, 70);
    private static final Building FACTORY = new Building(BuildingKind.FACTORY, 40, 40, 70);

    @Test
    void homesNeedGoodLandAndFactoriesNeedStudies() {
        assertFalse(Grade.rises(HOME, 54, 1_000));
        assertTrue(Grade.rises(HOME, 55, 0));
        assertFalse(Grade.rises(HOME.graded(2), 80, 399));
        assertTrue(Grade.rises(HOME.graded(2), 70, 400));
        assertFalse(Grade.rises(HOME.graded(3), 100, 1_000));
        assertFalse(Grade.rises(FACTORY, 100, 249));
        assertTrue(Grade.rises(FACTORY, 0, 250));
        // Por perder un poco no se baja.
        assertFalse(Grade.falls(HOME.graded(2), 44, 0));
        assertTrue(Grade.falls(HOME.graded(2), 42, 0));
        assertFalse(Grade.falls(HOME, 0, 0));
    }

    @Test
    void betterBuildingsHoldMore() {
        assertTrue(HOME.graded(2).room() > HOME.room() && HOME.graded(3).room() == 2 * HOME.room());
        assertTrue(HOME.graded(3).load() > HOME.load());
        assertTrue(FACTORY.graded(3).pollution() < FACTORY.pollution());
        for (int grade = 1; grade <= Grade.HIGHEST; grade++) {
            Building office = new Building(BuildingKind.OFFICE, 9, 80, 70, 3, true, grade);
            assertEquals(office, Building.unpack(office.packPlace(), office.packKind()));
        }
        Building best = new Building(BuildingKind.UNIVERSITY, 9, 80, 70, 3, true, 3);
        assertEquals(best, Building.unpack(best.packPlace(), best.packKind()));
    }

    /** Las oficinas llegan al nivel cinco, y cada uno pide mas que el anterior. */
    @Test
    void officesHaveFiveGrades() {
        Building office = new Building(BuildingKind.OFFICE, 40, 40, 70);
        for (int grade = 1; grade < Grade.HIGHEST; grade++) {
            int value = Grade.value(Zone.OFFICES, grade + 1);
            int studies = Grade.studies(Zone.OFFICES, grade + 1) * City.EDUCATED / 100;
            assertTrue(value > Grade.value(Zone.OFFICES, grade) && studies > Grade.studies(Zone.OFFICES, grade) * City.EDUCATED / 100);
            assertTrue(Grade.rises(office.graded(grade), value, studies));
            assertFalse(Grade.rises(office.graded(grade), value - 1, studies) || Grade.rises(office.graded(grade), value, studies - 1));
            assertTrue(office.graded(grade + 1).room() > office.graded(grade).room());
        }
        assertFalse(Grade.rises(office.graded(Grade.HIGHEST), 100, City.EDUCATED));
    }

    /** En una calle salen todas las formas, y mejorar un edificio no se la cambia. */
    @Test
    void thereAreSeveralDesigns() {
        Set<Integer> designs = new HashSet<>();
        for (int x = 0; x < 60; x++) {
            Building house = new Building(BuildingKind.HOUSE, x, 40, 70);
            designs.add(house.design());
            assertEquals(house.design(), house.graded(3).design());
        }
        assertEquals(BuildingKind.HOUSE.designs(), designs.size());
    }

    private static long above(City city, int grade) {
        return city.utilities().buildings().stream().filter(building -> building.grade() > grade).count();
    }

    /** Con estudios, las fabricas mejoran; si se olvidan, bajan otra vez. Y mejorar no deja a nadie sin luz ni agua. */
    @Test
    void theCityImproves() {
        Simulation simulation = new Simulation(PLAINS);
        City city = simulation.advance(ZoneTest.zoned(), 200 * Calendar.STEPS_PER_TURN);
        for (int day = 0; day < 200; day++) {
            city = simulation.advance(city.withStudies(City.EDUCATED), Calendar.STEPS_PER_TURN);
        }
        assertTrue(above(city, 1) > 0, "ninguno sube");
        Landscape landscape = new Landscape(PLAINS, city);
        assertTrue(city.life().keySet().stream().allMatch(key -> landscape.power().spare(key) >= 0));
        assertTrue(city.life().keySet().stream().allMatch(key -> landscape.water().spare(key) >= 0));
        assertTrue(city.utilities().buildings().stream().noneMatch(Building::abandoned));
        for (Building building : city.utilities().buildings()) {
            assertEquals(1, building.kind().zone == null ? building.grade() : 1);
        }
        City forgotten = city;
        for (int day = 0; day < 300; day++) {
            forgotten = simulation.advance(forgotten.withStudies(0), Calendar.STEPS_PER_TURN);
        }
        assertEquals(0, forgotten.utilities().buildings().stream().filter(b -> b.kind() == BuildingKind.FACTORY && b.grade() > 1).count());
    }
}
