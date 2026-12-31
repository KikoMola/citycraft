package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RoadUpgradeTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int X = 40;
    private static final int Z = 40;

    /** Una calle de este a oeste con otra que la cruza por la mitad. */
    private static City crossed(RoadType type) {
        return new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).with(0, 1_000_000, 0, Budget.START.turn(0, 1_000)).build(PLAINS, new RoadOrder(type, X, Z, X + 20, Z, false))
                .build(PLAINS, new RoadOrder(RoadType.STREET, X + 10, Z - 6, X + 10, Z + 6, false));
    }

    private static int key(int x) {
        return Road.node(x, Z) << 2;
    }

    private static City upgrade(City city, int x, RoadType type, boolean onward) {
        return city.upgrade(PLAINS, new RoadUpgrade.Order(key(x), type, onward));
    }

    private static long count(City city, RoadType type) {
        return city.roads().roads().stream().filter(road -> road.type() == type).count();
    }

    /** Se cambia hasta el cruce, pagando solo la diferencia, y se puede volver a estrechar. */
    @Test
    void upgradesUpToTheNextCrossing() {
        City city = crossed(RoadType.STREET);
        City wide = upgrade(city, X + 3, RoadType.AVENUE, true);
        assertEquals(10, count(wide, RoadType.AVENUE));
        assertEquals(city.money() - 10L * (RoadType.AVENUE.cost - RoadType.STREET.cost), wide.money());
        City back = upgrade(wide, X + 3, RoadType.STREET, true);
        assertEquals(0, count(back, RoadType.AVENUE));
        assertEquals(wide.money(), back.money());
        assertSame(back, upgrade(back, X + 3, RoadType.STREET, true));
    }

    @Test
    void oneWayStreetsTurnAroundWithAClick() {
        City one = upgrade(crossed(RoadType.STREET), X + 3, RoadType.ONE_WAY, false);
        assertEquals(10, count(one, RoadType.ONE_WAY));
        assertTrue(one.roads().roads().stream().filter(road -> road.type() == RoadType.ONE_WAY).allMatch(Road::reversed));
        City turned = upgrade(one, X + 3, RoadType.ONE_WAY, false);
        assertTrue(turned.roads().roads().stream().noneMatch(Road::reversed));
        assertEquals(one.money(), turned.money());
        // Al cambiar de clase no cambia el sentido.
        City same = upgrade(one, X + 3, RoadType.ONE_WAY_DOUBLE, true);
        assertTrue(same.roads().roads().stream().filter(road -> road.type() == RoadType.ONE_WAY_DOUBLE).allMatch(Road::reversed));
    }

    /** Lo que ha crecido solo se derriba; lo que ha puesto el jugador lo impide. */
    @Test
    void wideningTearsDownWhatGrew() {
        City city = crossed(RoadType.STREET);
        int level = city.roads().level(Road.node(X, Z));
        City built = city.with(city.roads(), Utilities.EMPTY.with(new Building(BuildingKind.APARTMENTS, X + 2, Z + 1, level)));
        RoadUpgrade upgrade = RoadUpgrade.of(PLAINS, built, new RoadUpgrade.Order(key(X + 3), RoadType.AVENUE, true));
        assertNull(upgrade.problem());
        assertEquals(1, upgrade.razed().size());
        assertTrue(upgrade(built, X + 3, RoadType.AVENUE, true).utilities().buildings().isEmpty());
        assertEquals(1, upgrade(built, X + 3, RoadType.ONE_WAY, true).utilities().buildings().size());
        City clinic = city.with(city.roads(), Utilities.EMPTY.with(new Building(BuildingKind.FOUNTAIN, X + 2, Z + 1, level)));
        assertSame(clinic, upgrade(clinic, X + 3, RoadType.AVENUE, true));
    }

    @Test
    void streetsAndHighwaysDoNotMix() {
        City city = crossed(RoadType.STREET);
        assertEquals(RoadDraft.Problem.KIND, RoadUpgrade.of(PLAINS, city, new RoadUpgrade.Order(key(X + 3), RoadType.HIGHWAY, true)).problem());
        City highway = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).build(PLAINS, new RoadOrder(RoadType.HIGHWAY, X, Z, X + 20, Z, false));
        City quiet = upgrade(highway, X + 3, RoadType.HIGHWAY_WALLS, true);
        assertNotSame(highway, quiet);
        assertEquals(20, count(quiet, RoadType.HIGHWAY_WALLS));
        assertTrue(Land.of(quiet).pollution(X + 5, Z + 2) < Land.of(highway).pollution(X + 5, Z + 2));
        assertSame(quiet, upgrade(quiet, X + 3, RoadType.STREET, true));
        // Donde se unen las dos no hay un cruce.
        City half = highway.with(highway.roads().without(java.util.List.of(key(X + 10))), Utilities.EMPTY).build(PLAINS, new RoadOrder(RoadType.HIGHWAY_WALLS, X + 10, Z, X + 11, Z, false));
        assertTrue(!half.roads().isJunction(Road.node(X + 10, Z)));
    }

    /** Con otro clic, la fila de coches aparcados pasa al otro lado. Y la de bateria de antes se puede estrechar. */
    @Test
    void parkingChangesSides() {
        City city = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).build(PLAINS, new RoadOrder(RoadType.STREET_PARKING, X, Z, X + 6, Z, false));
        City kerb = upgrade(city, X + 3, RoadType.STREET_KERB, true);
        assertEquals(6, count(kerb, RoadType.STREET_KERB));
        boolean side = kerb.roads().road(key(X + 3)).reversed();
        City turned = upgrade(kerb, X + 3, RoadType.STREET_KERB, true);
        assertEquals(6, count(turned, RoadType.STREET_KERB));
        assertEquals(!side, turned.roads().road(key(X + 3)).reversed());
    }

    /** Las clases nuevas se guardan igual que las demas. */
    @Test
    void newRoadsSurviveSaving() {
        for (RoadType type : RoadType.values()) {
            if (type.buildable && type != RoadType.RAMP) {
                RoadNetwork network = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).with(0, 1_000_000, 0, Budget.START.turn(0, 1_000)).build(PLAINS, new RoadOrder(type, X + 6, Z, X, Z, false)).roads();
                assertEquals(6, network.roads().size(), type.id());
                assertEquals(network, RoadNetwork.unpack(network.packRoads(), network.packLevels()), type.id());
            }
        }
    }
}
