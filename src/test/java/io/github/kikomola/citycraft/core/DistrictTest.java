package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

class DistrictTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int ALL = Road.node(Grid.HOME - 1, Grid.HOME - 1);

    private static City ruled(City city, District.Rule... rules) {
        return city.paintDistrict(0, Road.node(0, 0), ALL).setDistrict(0, new District("Centro", Set.of(rules)));
    }

    @Test
    void theyArePaintedAndRemoved() {
        City city = City.found(PLAINS).paintDistrict(2, Road.node(10, 10), Road.node(12, 11));
        assertEquals(6, city.districts().cells(2).size());
        assertEquals(Map.of(2, District.NEW), city.districts().all());
        assertSame(city, city.paintDistrict(2, Road.node(11, 10), Road.node(12, 11)));
        assertSame(city, city.paintDistrict(Districts.MOST, Road.node(1, 1), Road.node(2, 2)));
        assertSame(city, city.paintDistrict(0, Road.node(Grid.MIN - 1, 1), Road.node(2, 2)));
        assertEquals(5, city.paintDistrict(Districts.NONE, Road.node(10, 10), Road.node(10, 10)).districts().cells(2).size());
        assertEquals(Districts.EMPTY, city.removeDistrict(2).districts());
    }

    @Test
    void theyTravelAndAreSaved() {
        City city = City.found(PLAINS).paintDistrict(2, Road.node(10, 10), Road.node(12, 11)).paintDistrict(5, Road.node(12, 11), Road.node(20, 20))
                .setDistrict(5, new District("Puerto", Set.of(District.Rule.CARE)));
        assertEquals(city.districts(), Districts.of(city.districts().pack(), city.districts().all()));
        Districts later = city.removeDistrict(2).paintDistrict(Districts.NONE, Road.node(15, 15), Road.node(16, 16)).districts();
        assertEquals(later, city.districts().apply(city.districts().patchTo(later), later.all()));
    }

    @Test
    void rulesAreChecked() {
        City city = City.found(PLAINS).paintDistrict(0, Road.node(1, 1), Road.node(2, 2));
        assertSame(city, city.setDistrict(1, new District("No esta", Set.of())));
        assertSame(city, city.setDistrict(0, new District("x".repeat(District.NAME_LENGTH + 1), Set.of())));
        assertSame(city, city.setDistrict(0, new District("", Set.of(District.Rule.LOW_TAX, District.Rule.HIGH_TAX))));
        District low = District.NEW.toggle(District.Rule.LOW_TAX);
        assertEquals(Set.of(District.Rule.HIGH_TAX), low.toggle(District.Rule.HIGH_TAX).rules());
        assertEquals(District.NEW, low.toggle(District.Rule.LOW_TAX));
    }

    @Test
    void taxesAndValueFollowTheRules() {
        City city = new Simulation(PLAINS).advance(ZoneTest.zoned(), 60 * Calendar.STEPS_PER_TURN);
        Accounts normal = Accounts.of(ruled(city));
        assertEquals(Accounts.of(city), normal);
        assertTrue(Accounts.of(ruled(city, District.Rule.LOW_TAX)).homes() < normal.homes());
        assertTrue(Accounts.of(ruled(city, District.Rule.HIGH_TAX)).homes() > normal.homes());
        assertTrue(Accounts.of(ruled(city, District.Rule.CARE)).services() > normal.services());
        assertTrue(Land.of(ruled(city, District.Rule.CARE)).averageValue() > Land.of(city).averageValue());
        assertTrue(Land.of(ruled(city, District.Rule.HIGH_TAX)).averageValue() < Land.of(city).averageValue());
        assertTrue(Accounts.of(ruled(city, District.Rule.CLEAN)).industry() < normal.industry());
        Building factory = city.utilities().buildings().stream().filter(building -> building.kind() == BuildingKind.FACTORY).findFirst().orElseThrow();
        assertTrue(Land.of(ruled(city, District.Rule.CLEAN)).pollution(factory) < Land.of(city).pollution(factory));
        assertFalse(Land.of(city).fits(ruled(city), Coverage.NONE));
    }

    @Test
    void towersDoNotGrowWhereTheyAreBanned() {
        City start = ZoneTest.zoned();
        for (int cell : start.zones().cells()) {
            start = start.paint(PLAINS, start.zones().at(cell).group == Zone.Group.HOMES ? Zone.RES_HIGH : start.zones().at(cell), cell, cell);
        }
        City free = new Simulation(PLAINS).advance(start, 40 * Calendar.STEPS_PER_TURN);
        City low = new Simulation(PLAINS).advance(ruled(start, District.Rule.LOW_BUILDINGS), 40 * Calendar.STEPS_PER_TURN);
        assertTrue(free.utilities().buildings().stream().anyMatch(building -> building.kind() == BuildingKind.APARTMENTS));
        assertTrue(low.utilities().buildings().stream().noneMatch(building -> building.kind() == BuildingKind.APARTMENTS || building.kind() == BuildingKind.STORE));
    }

    /** Lo que sube el suelo un barrio cuidado, lo sube en sus celdas y no en otras. */
    @Test
    void careOnlyChangesItsOwnLand() {
        City city = City.found(PLAINS);
        City cared = city.paintDistrict(0, Road.node(10, 20), Road.node(12, 22)).setDistrict(0, new District("", Set.of(District.Rule.CARE)));
        Land before = Land.of(city);
        Land after = Land.of(cared);
        for (int x = Grid.MIN; x < Grid.MAX; x++) {
            for (int z = Grid.MIN; z < Grid.MAX; z++) {
                assertEquals(x >= 10 && x <= 12 && z >= 20 && z <= 22, after.value(x, z) > before.value(x, z), x + ", " + z);
            }
        }
    }
}
