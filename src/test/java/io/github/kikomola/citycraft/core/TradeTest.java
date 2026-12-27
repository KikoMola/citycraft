package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** La industria especializada: los yacimientos, las cadenas, los almacenes y las tiendas. */
class TradeTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);

    /** Una ciudad con gente de sobra y los edificios que se digan, en fila. */
    private static City with(int people, BuildingKind... kinds) {
        Utilities utilities = Utilities.EMPTY;
        int x = 2;
        int z = 2;
        for (BuildingKind kind : kinds) {
            if (x + kind.width >= Grid.HOME) {
                x = 2;
                z += 6;
            }
            utilities = utilities.with(new Building(kind, x, z, 70));
            x += kind.width + 1;
        }
        return new City(0, 0, people, RoadNetwork.EMPTY, utilities).with(0, 0, people, Budget.START.turn(0, 5_000));
    }

    private static Trade trade(City city) {
        return Trade.of(city, Coverage.NONE);
    }

    /** Todo se puede fabricar en orden, y transformar siempre deja mas que vender lo que se gasta, aunque haya que importarlo. */
    @Test
    void theChainsMakeSense() {
        Set<Good> known = EnumSet.noneOf(Good.class);
        for (Good good : Good.values()) {
            assertTrue(known.containsAll(good.needs), good + " va antes que lo que necesita");
            known.add(good);
            int cost = good.needs.stream().mapToInt(need -> need.price).sum();
            assertTrue(good.price * 100 > cost * Freight.Way.ROAD.price, good + " no compensa importando");
        }
        for (Branch branch : Branch.values()) {
            assertTrue(branch.products().size() >= 2, branch.id());
            assertEquals(branch.resource != null, branch.raw() != null);
            assertNotNull(BuildingKind.of(branch, false));
            if (branch.resource != null) {
                assertNotNull(BuildingKind.of(branch, true));
            }
        }
        for (Good good : Good.values()) {
            assertEquals(1, java.util.Arrays.stream(BuildingKind.values()).filter(kind -> kind.only == good).count(), "almacen de " + good);
            assertEquals(good.appetite() > 0, java.util.Arrays.stream(BuildingKind.values()).anyMatch(kind -> kind.sells.contains(good)), "tienda de " + good);
        }
    }

    /** En cualquier mapa hay de todo, sin cubrirlo entero, y algo cerca de donde se empieza. */
    @Test
    void everyMapHasEverything() {
        for (MapKind kind : MapKind.values()) {
            for (long seed = 1; seed <= 12; seed++) {
                Terrain terrain = new Terrain(kind, seed);
                int from = terrain.start();
                for (Resource resource : Resource.values()) {
                    int cells = 0;
                    double nearest = 999;
                    for (int x = 0; x < Grid.HOME; x++) {
                        for (int z = 0; z < Grid.HOME; z++) {
                            if (terrain.deposit(resource, x, z) >= Resource.LEAST) {
                                assertTrue(terrain.isDry(x, z));
                                cells++;
                                nearest = Math.min(nearest, Math.hypot(x - Grid.cellX(from), z - Grid.cellZ(from)));
                            }
                        }
                    }
                    String where = kind + " " + seed + " " + resource + ": " + cells + " celdas, a " + Math.round(nearest);
                    assertTrue(cells > 120 && cells < Grid.HOME * Grid.HOME / 4, where);
                    assertTrue(nearest < 40, where);
                }
            }
        }
        assertEquals(PLAINS.deposit(Resource.OIL, 40, 40), new Terrain(MapKind.PLAINS, 1).deposit(Resource.OIL, 40, 40));
    }

    /** Lo que se exporta de la madera no llega al aserradero, y si no hay bastante, se importa. */
    @Test
    void rawMaterialIsSplit() {
        City city = with(500, BuildingKind.LOGGING_CAMP, BuildingKind.LOGGING_CAMP, BuildingKind.SAWMILL);
        Trade.Flow logs = trade(city.plan(Good.LOGS, 0)).of(Good.LOGS);
        assertEquals(4_000, logs.made());
        assertEquals(2_000, logs.used());
        assertEquals(0, logs.bought());
        assertEquals(2_000, logs.sent(), "lo que sobra se vende igual");
        Trade.Flow half = trade(city.plan(Good.LOGS, 80)).of(Good.LOGS);
        assertEquals(1_200, half.bought());
        assertEquals(3_200, half.sent());
        assertTrue(trade(city.plan(Good.LOGS, 0)).balance() > trade(city.plan(Good.LOGS, 100)).balance(), "importar lo que se tiene sale mas caro");
        assertTrue(trade(city).balance() > trade(with(500, BuildingKind.LOGGING_CAMP, BuildingKind.LOGGING_CAMP, BuildingKind.LOGGING_CAMP)).balance(), "transformar deja mas");
    }

    /** El empeno reparte lo que hace una fabrica, y a cero no hace nada. */
    @Test
    void effortIsManual() {
        City city = with(500, BuildingKind.SAWMILL);
        assertEquals(trade(city).of(Good.PLANKS).made(), trade(city).of(Good.FIREWOOD).made());
        Trade planks = trade(city.plan(Good.FIREWOOD, 0));
        assertEquals(2_000, planks.of(Good.PLANKS).made());
        assertEquals(0, planks.of(Good.FIREWOOD).made());
        Trade nothing = trade(city.plan(Good.FIREWOOD, 0).plan(Good.PLANKS, 0));
        assertEquals(0, nothing.of(Good.LOGS).bought());
        assertSame(city, city.plan(Good.PLANKS, 101));
        assertSame(city, city.plan(Good.PLANKS, Industry.EFFORT));
    }

    /** Una fabrica de maquinas necesita cosas de tres ramas: lo que no se hace aqui se importa. */
    @Test
    void localComesFirst() {
        City alone = with(900, BuildingKind.MACHINE_WORKS).plan(Good.VEHICLES, 0);
        assertEquals(2_000, trade(alone).of(Good.STEEL).bought());
        assertEquals(2_000, trade(alone).of(Good.PLASTIC).bought());
        City helped = with(900, BuildingKind.MACHINE_WORKS, BuildingKind.STEELWORKS).plan(Good.VEHICLES, 0).plan(Good.CANS, 0);
        assertEquals(0, trade(helped).of(Good.STEEL).bought());
        assertEquals(0, trade(helped).of(Good.STEEL).sent());
        assertTrue(trade(helped).balance() > trade(alone).balance());
        assertTrue(trade(alone).abroad(Branch.MACHINERY) > trade(helped).abroad(Branch.MACHINERY));
    }

    /** Las tiendas venden segun los vecinos que hay, y mejor que fuera. */
    @Test
    void shopsFollowDemand() {
        City small = with(500, BuildingKind.SAWMILL, BuildingKind.BUILDERS_YARD);
        City big = with(1_000, BuildingKind.SAWMILL, BuildingKind.BUILDERS_YARD);
        assertEquals(2 * trade(small).of(Good.PLANKS).sold(), trade(big).of(Good.PLANKS).sold());
        City crowd = with(3_000, BuildingKind.BUILDERS_YARD);
        assertEquals(trade(crowd).of(Good.PLANKS).wanted(), 2 * trade(crowd).of(Good.PLANKS).sold(), "una tienda no da para todos");
        assertTrue(trade(small).earned() > trade(with(500, BuildingKind.SAWMILL)).earned());
        assertEquals(0, trade(with(500, BuildingKind.SAWMILL)).of(Good.PLANKS).sold());
    }

    /** Un almacen guarda cuando fuera se paga poco y suelta cuando se paga mucho, sin pasarse nunca de lo que cabe. */
    @Test
    void warehousesWaitForAGoodPrice() {
        City city = with(500, BuildingKind.LOGGING_CAMP, BuildingKind.LOGGING_CAMP, BuildingKind.DEPOT_LOGS).plan(Good.LOGS, 0);
        int most = 0;
        boolean sold = false;
        for (int turn = 1; turn <= 90 * Calendar.TURNS_PER_DAY; turn++) {
            city = city.with((long) turn * Calendar.STEPS_PER_TURN, 0, 500, city.budget());
            int before = city.industry().stock(Good.LOGS);
            city = city.with(trade(city).turn(city.industry()));
            int now = city.industry().stock(Good.LOGS);
            assertTrue(now >= 0 && now <= trade(city).room(Good.LOGS), "dentro: " + now);
            sold |= now < before;
            most = Math.max(most, now);
        }
        assertTrue(most > 20_000 && sold, "lo mas que ha habido: " + most);
        // Y lo guardado tapa una falta antes de importar.
        City short0 = with(500, BuildingKind.SAWMILL, BuildingKind.WAREHOUSE).with(new Industry(Map.of(), Map.of(Good.LOGS, 90_000)));
        assertEquals(0, trade(short0).of(Good.LOGS).bought());
        assertTrue(trade(short0).turn(short0.industry()).stock(Good.LOGS) < 90_000);
        // Sin almacen, lo que habia se vende.
        City gone = with(500, BuildingKind.SAWMILL).with(new Industry(Map.of(), Map.of(Good.LOGS, 90_000)));
        for (int turn = 0; turn < Calendar.TURNS_PER_DAY; turn++) {
            gone = gone.with(trade(gone).turn(gone.industry()));
        }
        assertTrue(gone.industry().stock(Good.LOGS) < 40_000);
    }

    /** Un barrio maderero acaba con tala y aserraderos; si se exporta todo, solo tala. Y quitarle la especialidad lo deshace. */
    @Test
    void districtsSpecialise() {
        City town = new Simulation(PLAINS).advance(ZoneTest.zoned(), 480 * Calendar.STEPS_PER_TURN);
        int all = Road.node(Grid.HOME - 1, Grid.HOME - 1);
        City grown = town.with(town.step(), 500_000, town.population(), Budget.START.turn(0, 5_000));
        Branch branch = best(grown);
        City special = grown.paintDistrict(0, Road.node(0, 0), all).setDistrict(0, District.NEW.specialised(branch));
        City later = new Simulation(PLAINS).advance(special, 300 * Calendar.STEPS_PER_TURN);
        List<Building> industry = new ArrayList<>(later.utilities().buildings().stream().filter(building -> building.kind().zone == Zone.INDUSTRY && !building.abandoned()).toList());
        assertFalse(industry.isEmpty());
        assertTrue(industry.stream().allMatch(building -> building.kind().branch() == branch), industry.toString());
        assertTrue(industry.stream().filter(building -> building.kind().extracts()).allMatch(building -> PLAINS.deposit(branch.resource, building) >= Resource.LEAST));
        assertTrue(Accounts.of(later).trade() > 0, Accounts.of(later).toString());
        City back = new Simulation(PLAINS).advance(later.setDistrict(0, District.NEW), 300 * Calendar.STEPS_PER_TURN);
        assertTrue(back.utilities().buildings().stream().noneMatch(building -> building.kind().branch() != null));
        // Un pueblo no puede con el petroleo.
        City village = grown.paintDistrict(0, Road.node(0, 0), all).with(0, 0, 100, Budget.START);
        assertSame(village, village.setDistrict(0, District.NEW.specialised(Branch.OIL)));
    }

    /** La rama con mas yacimiento bajo las fabricas de una ciudad. */
    private static Branch best(City city) {
        Branch best = Branch.LOGGING;
        double most = -1;
        for (Branch branch : Branch.values()) {
            double here = branch.resource == null ? -1 : city.utilities().buildings().stream().filter(building -> building.kind() == BuildingKind.FACTORY).mapToDouble(building -> PLAINS.deposit(branch.resource, building)).sum();
            if (here > most) {
                most = here;
                best = branch;
            }
        }
        return best;
    }
}
