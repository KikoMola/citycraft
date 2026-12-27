package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

class WonderTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int X = 40;
    private static final int Z = 40;

    /** Una calle con casas y tiendas, y ningun servicio. */
    private static City town(Feat... done) {
        City city = new City(0, 10_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).build(PLAINS, new RoadOrder(RoadType.STREET, X, Z, X + 30, Z, false));
        int level = city.roads().level(Road.node(X, Z));
        Utilities utilities = Utilities.EMPTY;
        for (int i = 0; i < 6; i++) {
            utilities = utilities.with(new Building(i < 4 ? BuildingKind.APARTMENTS : BuildingKind.STORE, X + 2 * i, Z + 1, level));
        }
        return new City(0, 10_000_000, 2_000, city.roads(), utilities).with(0, 10_000_000, 2_000, Budget.START.turn(0, 2_000).with(new Feats(Map.of(), Set.of(done))));
    }

    /** La misma ciudad con su central, su deposito y su desague. */
    private static City supplied(City city) {
        int level = city.roads().level(Road.node(X, Z));
        Utilities utilities = city.utilities().with(new Building(BuildingKind.COAL, X + 4, Z - 4, level, 2, false)).with(new Building(BuildingKind.DRAIN, X + 16, Z - 2, level)).with(new Building(BuildingKind.DRAIN, X + 18, Z - 2, level));
        for (int i = 0; i < 8; i++) {
            utilities = utilities.with(new Building(BuildingKind.TOWER, X + 10 + i % 4, Z - 1 - i / 4, level));
        }
        return city.with(city.roads(), utilities);
    }

    private static Coverage coverage(City city) {
        return new Landscape(PLAINS, city).coverage();
    }

    /** Se abren con su logro y no por los vecinos, y solo hay una de cada. */
    @Test
    void aFeatOpensEachOne() {
        City city = town();
        assertFalse(city.budget().allows(BuildingKind.WATCHTOWER));
        assertSame(city, city.place(PLAINS, BuildingKind.WATCHTOWER, X + 20, Z + 1));
        assertEquals(BuildingDraft.Problem.NO_FEAT, BuildingDraft.of(PLAINS, city, BuildingKind.WATCHTOWER, X + 20, Z + 1).problem());
        City ready = town(Feat.FIRES);
        assertFalse(ready.budget().allows(BuildingKind.GREAT_LIBRARY));
        City built = ready.place(PLAINS, BuildingKind.WATCHTOWER, X + 20, Z + 1);
        assertNotSame(ready, built);
        assertEquals(BuildingDraft.Problem.UNIQUE, BuildingDraft.of(PLAINS, built, BuildingKind.WATCHTOWER, X + 25, Z + 1).problem());
        assertTrue(new City(0, 0, 0, RoadNetwork.EMPTY, Utilities.EMPTY).with(0, 0, 0, Budget.CREATIVE).budget().allows(BuildingKind.WATCHTOWER));
        assertTrue(Milestone.HAMLET.buildings().stream().noneMatch(BuildingKind::isWonder));
    }

    /** Llega a toda la ciudad, hasta donde no hay ni calle, pero solo si tiene luz y agua. */
    @Test
    void theyServeTheWholeCity() {
        City city = town(Feat.FIRES);
        int level = city.roads().level(Road.node(X, Z));
        city = city.with(city.roads(), city.utilities().with(new Building(BuildingKind.APARTMENTS, 80, 80, level)));
        assertEquals(7, coverage(supplied(city)).missing(Service.FIRE));
        City built = city.with(city.roads(), city.utilities().with(new Building(BuildingKind.WATCHTOWER, X + 20, Z + 1, level)));
        assertEquals(7, coverage(built).missing(Service.FIRE));
        assertFalse(coverage(built).has(BuildingKind.WATCHTOWER));
        Coverage lit = coverage(supplied(built));
        assertTrue(lit.has(BuildingKind.WATCHTOWER));
        assertEquals(0, lit.missing(Service.FIRE));
        assertEquals(lit.asked(Service.FIRE), lit.given(Service.FIRE));
        assertEquals(7, lit.missing(Service.POLICE), "lo demas, igual");
    }

    /** Cada una da lo suyo. */
    @Test
    void eachOneGivesItsOwn() {
        Map<BuildingKind, Service> all = Map.of(BuildingKind.LIFE_INSTITUTE, Service.HEALTH, BuildingKind.OLYMPIC_STADIUM, Service.LEISURE, BuildingKind.GREAT_LIBRARY, Service.UNIVERSITY,
                BuildingKind.PALACE_OF_JUSTICE, Service.POLICE);
        City city = town();
        int level = city.roads().level(Road.node(X, Z));
        all.forEach((kind, service) -> {
            City built = supplied(city.with(city.roads(), city.utilities().with(new Building(kind, X + 18, Z + 1, level))));
            assertEquals(0, coverage(built).missing(service), kind.id());
            assertTrue(Accounts.of(built).services() >= kind.upkeep, kind.id());
        });
    }

    /** Con el instituto, a los cementerios les cabe el doble. */
    @Test
    void cemeteriesHoldTwice() {
        City city = supplied(town());
        int level = city.roads().level(Road.node(X, Z));
        Building cemetery = new Building(BuildingKind.CEMETERY, X + 24, Z + 1, level);
        City buried = city.with(city.roads(), city.utilities().with(cemetery));
        City longer = buried.with(buried.roads(), buried.utilities().with(new Building(BuildingKind.LIFE_INSTITUTE, X + 16, Z + 1, level)));
        assertEquals(2 * coverage(buried).most(cemetery), coverage(longer).most(cemetery));
    }

    private static City with(City city, BuildingKind kind) {
        return supplied(city.with(city.roads(), city.utilities().with(new Building(kind, X + 18, Z + 1, city.roads().level(Road.node(X, Z))))));
    }

    /** El arbol limpia el aire de toda la ciudad, y la noria trae la mitad mas de gente. */
    @Test
    void someChangeTheWholeCity() {
        City city = town();
        City green = with(city, BuildingKind.ANCIENT_TREE);
        assertTrue(coverage(green).has(BuildingKind.ANCIENT_TREE));
        double before = Land.of(supplied(city), coverage(supplied(city))).pollution(X + 5, Z - 3);
        assertEquals(before / 2, Land.of(green, coverage(green)).pollution(X + 5, Z - 3), 0.01);
        assertTrue(before > 10);
        City fair = with(city, BuildingKind.GREAT_WHEEL);
        List<Road> street = new ArrayList<>();
        Map<Integer, Integer> levels = new HashMap<>();
        for (int x = X + 30; x < Grid.MAX + 20; x++) {
            street.add(Road.between(Road.node(x, Z), Road.node(x + 1, Z), RoadType.HIGHWAY));
            levels.put(Road.node(x + 1, Z), city.roads().level(Road.node(X, Z)));
        }
        fair = fair.with(fair.roads().with(street, levels), fair.utilities());
        int dark = Traffic.of(fair).visitors();
        assertTrue(dark > 50, "visitantes " + dark);
        assertEquals(dark * 1.5, Traffic.of(fair, coverage(fair)).visitors(), 1);
    }

    /** La corona da luz ella sola, sin humo. */
    @Test
    void theCrownLightsTheCity() {
        City city = town();
        int level = city.roads().level(Road.node(X, Z));
        City crowned = city.with(city.roads(), city.utilities().with(new Building(BuildingKind.SOLAR_CROWN, X + 18, Z + 1, level)));
        PowerStatus power = new Landscape(PLAINS, crowned).power();
        assertEquals(20_000, power.supply());
        assertEquals(0, power.dark());
        assertEquals(0, BuildingKind.SOLAR_CROWN.pollution());
        assertEquals(BuildingKind.SOLAR_CROWN, Feat.CLEAN.wonder());
    }

    /** Lo que se exporta vale mas, pero no se exporta mas. */
    @Test
    void exportsSellForMore() {
        City city = supplied(town());
        int level = city.roads().level(Road.node(X, Z));
        for (int i = 0; i < 3; i++) {
            city = city.with(city.roads(), city.utilities().with(new Building(BuildingKind.QUARRY, X + 20 + 3 * i, Z - 2, level)));
        }
        City shown = city.with(city.roads(), city.utilities().with(new Building(BuildingKind.EXPO_PALACE, X + 16, Z + 1, level)));
        Trade plain = Trade.of(city, coverage(city));
        Trade best = Trade.of(shown, coverage(shown));
        assertTrue(coverage(shown).has(BuildingKind.EXPO_PALACE));
        assertTrue(plain.sent() > 0);
        assertEquals(plain.sent(), best.sent());
        assertEquals(plain.earned() * 1.3, best.earned(), 1);
    }

    /** Con el intercambiador, las lineas llevan a mas gente. */
    @Test
    void linesCarryMore() {
        City city = town().addLine(new BusLine(List.of(Road.node(X + 1, Z), Road.node(X + 10, Z))));
        int level = city.roads().level(Road.node(X, Z));
        city = city.with(city.roads(), city.utilities().with(new Building(BuildingKind.STORE, X + 26, Z + 1, level))).addLine(new BusLine(List.of(Road.node(X + 1, Z), Road.node(X + 26, Z))));
        City joined = with(city, BuildingKind.TRANSIT_HUB);
        assertTrue(Traffic.of(joined, coverage(joined)).riders() > Traffic.of(joined).riders());
    }
}
