package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LandTest {
    private static City with(Building... buildings) {
        Utilities utilities = Utilities.EMPTY;
        for (Building building : buildings) {
            utilities = utilities.with(building);
        }
        return new City(0, 0, 40, RoadNetwork.EMPTY, utilities);
    }

    private static final Building HOME = new Building(BuildingKind.APARTMENTS, 40, 40, 70);

    @Test
    void bareLandIsAllTheSame() {
        Land land = Land.of(with());
        assertEquals(land.value(0, 0), land.value(50, 50));
        assertEquals(0, land.pollution(50, 50));
    }

    @Test
    void neighboursAndPlazasRaiseIt() {
        double alone = Land.of(with(HOME)).value(HOME);
        double plaza = Land.of(with(HOME, new Building(BuildingKind.FOUNTAIN, 43, 40, 70))).value(HOME);
        double crowd = Land.of(with(HOME, new Building(BuildingKind.APARTMENTS, 43, 40, 70), new Building(BuildingKind.STORE, 40, 43, 70))).value(HOME);
        assertTrue(plaza > alone + 8, alone + " " + plaza);
        assertTrue(crowd > alone + 3, alone + " " + crowd);
    }

    /** El ocio paga mas, pero al lado se vive peor; la cultura, al reves. Diez bares juntos molestan lo mismo que uno. */
    @Test
    void leisureIsNoisyAndCultureIsNice() {
        Building bar = new Building(BuildingKind.VENUE, 42, 40, 70);
        Building shop = new Building(BuildingKind.SHOP, 42, 40, 70);
        Building gallery = new Building(BuildingKind.GALLERY, 42, 40, 70);
        double beside = Land.of(with(HOME, shop)).value(HOME);
        double noisy = Land.of(with(HOME, bar)).value(HOME);
        double nice = Land.of(with(HOME, gallery)).value(HOME);
        assertTrue(noisy < beside - 4 && nice > beside + 4, noisy + " " + beside + " " + nice);
        double party = Land.of(with(HOME, bar, new Building(BuildingKind.VENUE, 39, 40, 70))).value(HOME);
        assertTrue(party > noisy - 4, noisy + " " + party);
        assertTrue(Land.of(with(bar)).taxed(bar) > Land.of(with(shop)).taxed(shop));
        assertTrue(Land.of(with(gallery)).taxed(gallery) < Land.of(with(shop)).taxed(shop));
    }

    /** Un parque anima mas que un parque infantil, y los dos, algo. */
    @Test
    void parksRaiseIt() {
        double alone = Land.of(with(HOME)).value(HOME);
        double small = Land.of(with(HOME, new Building(BuildingKind.PLAYGROUND, 43, 40, 70))).value(HOME);
        double big = Land.of(with(HOME, new Building(BuildingKind.PARK, 43, 40, 70))).value(HOME);
        assertTrue(small > alone + 4 && big > small + 4, alone + " " + small + " " + big);
    }

    @Test
    void dirtLowersItUpToADistance() {
        double clean = Land.of(with(HOME)).value(HOME);
        Building near = new Building(BuildingKind.COAL, 44, 40, 70);
        Building far = new Building(BuildingKind.COAL, 60, 40, 70);
        assertTrue(Land.of(with(HOME, near)).value(HOME) < clean - 15);
        assertEquals(clean, Land.of(with(HOME, far)).value(HOME), 0.01);
        assertTrue(Land.of(with(HOME, near)).averagePollution() > 30);
    }

    /** Entre el peor suelo y el mejor, los impuestos van del 70 al 150 por ciento. */
    @Test
    void goodLandPaysMore() {
        City plain = with(HOME);
        City nice = with(HOME, new Building(BuildingKind.FOUNTAIN, 43, 40, 70), new Building(BuildingKind.FOUNTAIN, 40, 43, 70));
        City dirty = with(HOME, new Building(BuildingKind.COAL, 44, 40, 70), new Building(BuildingKind.COAL, 40, 44, 70));
        assertTrue(Accounts.of(nice).homes() > Accounts.of(plain).homes());
        assertTrue(Accounts.of(dirty).homes() < Accounts.of(plain).homes());
        for (City city : new City[] {plain, nice, dirty}) {
            int taxed = Land.of(city).taxed(HOME);
            assertTrue(taxed >= 70 && taxed <= 150, "" + taxed);
        }
    }

    /** Una fabrica ensucia su propio suelo: eso no le abarata los impuestos. */
    @Test
    void industryAlwaysPaysTheSame() {
        Building factory = new Building(BuildingKind.FACTORY, 40, 40, 70);
        assertEquals(100, Land.of(with(factory)).taxed(factory));
    }

    @Test
    void itKnowsWhenItIsOld() {
        City city = with(HOME);
        assertTrue(Land.of(city).fits(city.next(), Coverage.NONE));
        assertNotEquals(true, Land.of(city).fits(city.withJam(50), Coverage.NONE));
        assertEquals(Land.of(city), Land.of(with(HOME)));
    }
}
