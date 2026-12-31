package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

class ServiceTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int X = 20;
    private static final int Z = 30;
    private static final Budget TOWN = Budget.START.turn(0, Service.GARBAGE.from);

    /** Una calle de este a oeste, una central y su edificio publico al principio. */
    private static City street(int length, BuildingKind kind) {
        City city = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).build(PLAINS, new RoadOrder(RoadType.STREET, X, Z, X + length, Z, false));
        city = city.place(PLAINS, BuildingKind.COAL, X, Z + 1);
        return city.place(PLAINS, kind, X, Z - kind.depth, 2);
    }

    private static City with(City city, BuildingKind kind, int x) {
        return city.with(city.roads(), city.utilities().with(new Building(kind, x, Z - 2, 70, 2, false)));
    }

    private static Coverage coverage(City city) {
        return new Landscape(PLAINS, city).coverage();
    }

    @Test
    void itReachesAlongTheStreets() {
        City city = with(with(street(75, BuildingKind.INCINERATOR), BuildingKind.HOUSE, X + 58), BuildingKind.HOUSE, X + 75);
        Coverage coverage = coverage(city);
        assertTrue(coverage.serves(Service.GARBAGE, Road.node(X + 58, Z - 2)));
        assertFalse(coverage.serves(Service.GARBAGE, Road.node(X + 75, Z - 2)), "demasiado lejos");
        assertEquals(1, coverage.missing(Service.GARBAGE));
        // Cortar la calle deja sin servicio aunque quede cerca.
        Road cut = city.roads().at(Road.node(X + 15, Z)).getFirst();
        assertEquals(2, coverage(city.demolish(cut.key())).missing(Service.GARBAGE));
    }

    @Test
    void theNearestGoFirst() {
        City city = street(60, BuildingKind.INCINERATOR);
        for (int x = X + 4; x < X + 44; x += 2) {
            city = with(city, BuildingKind.APARTMENTS, x);
        }
        Coverage coverage = coverage(city);
        int fit = BuildingKind.INCINERATOR.serves / BuildingKind.APARTMENTS.room;
        assertEquals(fit * BuildingKind.APARTMENTS.room, coverage.given(Service.GARBAGE));
        assertEquals(20 - fit, coverage.missing(Service.GARBAGE));
        assertTrue(coverage.serves(Service.GARBAGE, Road.node(X + 4, Z - 2)));
        assertFalse(coverage.serves(Service.GARBAGE, Road.node(X + 42, Z - 2)));
    }

    @Test
    void aLandfillFillsUp() {
        City city = with(street(20, BuildingKind.LANDFILL), BuildingKind.APARTMENTS, X + 10);
        int key = Road.node(X, Z - 4);
        // Le hace falta corriente.
        assertEquals(1, coverage(city.clear(Road.node(X, Z + 1))).missing(Service.GARBAGE));
        assertEquals(0, coverage(city).missing(Service.GARBAGE));
        City later = new Simulation(PLAINS).advance(city, 10 * Calendar.STEPS_PER_TURN);
        assertEquals(10 * BuildingKind.APARTMENTS.room, later.fill().get(key));
        City full = later.withFill(Map.of(key, BuildingKind.LANDFILL.store()));
        assertEquals(1, full.full(full.utilities().building(key)));
        assertEquals(1, coverage(full).missing(Service.GARBAGE));
        // Otro en el mismo sitio empieza vacio.
        assertTrue(full.clear(key).place(PLAINS, BuildingKind.LANDFILL, X, Z - 4, 2).fill().isEmpty());
    }

    /** Un pueblo no la necesita; una ciudad aguanta dos meses con la basura en la puerta y luego se vacia. */
    @Test
    void onlyATownNeedsCollection() {
        City grown = new Simulation(PLAINS).advance(ZoneTest.zoned().clear(ZoneTest.LANDFILL), 25 * Calendar.STEPS_PER_TURN);
        assertTrue(grown.population() > 0 && grown.budget().peak() < Service.GARBAGE.from, "" + grown.budget().peak());
        assertTrue(grown.life().values().stream().allMatch(life -> life.trash() == 0));
        City town = grown.with(grown.step(), grown.money(), grown.population(), TOWN);
        assertTrue(Land.of(town, coverage(town)).averageValue() < Land.of(grown, coverage(grown)).averageValue());
        assertTrue(Demand.of(town, coverage(town)).homes() <= Demand.of(grown, coverage(grown)).homes());
        City soon = new Simulation(PLAINS).advance(town, (Service.GARBAGE.patience - 5) * Calendar.STEPS_PER_TURN);
        assertTrue(soon.population() >= town.population() * 9 / 10, soon.population() + " de " + town.population());
        // Se va vaciando: al mes de empezar aun queda buena parte, y al final se nota.
        City month = new Simulation(PLAINS).advance(town, (Service.GARBAGE.patience + 30) * Calendar.STEPS_PER_TURN);
        assertTrue(month.population() > town.population() / 2, month.population() + " de " + town.population());
        City late = new Simulation(PLAINS).advance(town, (Service.GARBAGE.patience + Service.SPREAD + 20) * Calendar.STEPS_PER_TURN);
        // Solo las casas de entonces: mientras tanto se han levantado otras.
        assertTrue(living(late, town) < living(month, town), living(late, town) + " de " + living(month, town));
        assertTrue(late.utilities().buildings().stream().anyMatch(Building::abandoned));
    }

    /** Los que viven en los edificios que ya habia en otra ciudad. */
    private static int living(City city, City before) {
        return before.life().keySet().stream().filter(city.life()::containsKey).mapToInt(key -> Math.max(0, city.life().get(key).people())).sum();
    }

    @Test
    void someWaitUntilTheCityGrows() {
        City city = street(20, BuildingKind.INCINERATOR);
        assertSame(city, city.place(PLAINS, BuildingKind.RECYCLER, X + 10, Z - 3, 2));
        assertEquals(BuildingDraft.Problem.TOO_SMALL, BuildingDraft.of(PLAINS, city, BuildingKind.RECYCLER, X + 10, Z - 3, 2).problem());
        City grown = city.with(0, city.money(), 0, Budget.START.turn(0, BuildingKind.RECYCLER.from.population));
        assertTrue(grown.place(PLAINS, BuildingKind.RECYCLER, X + 10, Z - 3, 2).utilities().building(Road.node(X + 10, Z - 3)) != null);
    }

    /** Los muertos sin enterrar tambien vacian la ciudad, y una clinica solo le importa a quien vive alli. */
    @Test
    void healthIsForHomes() {
        City city = with(street(30, BuildingKind.TOWER), BuildingKind.APARTMENTS, X + 10);
        city = with(with(city, BuildingKind.STORE, X + 14), BuildingKind.CLINIC, X + 18).with(0, 1_000_000, 0, Budget.START.turn(0, 1_000));
        Coverage coverage = police(city);
        assertEquals(BuildingKind.APARTMENTS.room, coverage.asked(Service.HEALTH));
        assertEquals(0, coverage.missing(Service.HEALTH));
        assertEquals(1, coverage.wanting(Service.BURIAL));
        assertEquals(2, coverage.wanting(Service.GARBAGE));
        int wait = 0;
        for (int day = 0; day < 200; day++) {
            wait = Life.wait(Service.BURIAL, wait, true);
        }
        assertEquals(Service.BURIAL.patience + Service.SPREAD, wait);
        assertTrue(Life.wait(Service.BURIAL, wait, false) < wait);
        for (int key = 0; key < 500; key++) {
            int patience = Service.BURIAL.patience(key);
            assertTrue(patience >= Service.BURIAL.patience && patience < Service.BURIAL.patience + Service.SPREAD);
        }
    }

    /** Los estudios suben poco a poco hasta lo que ensenan las escuelas que hay, y con ellos los impuestos. */
    @Test
    void schoolsRaiseTaxesSlowly() {
        City city = with(street(30, BuildingKind.COAL), BuildingKind.APARTMENTS, X + 10);
        assertEquals(0, police(city).schooling());
        city = with(with(city, BuildingKind.NURSERY, X + 14), BuildingKind.PRIMARY_SCHOOL, X + 18);
        assertEquals(0.5, police(city).schooling(), 0.001);
        City taught = city.with(0, 0, 40, Budget.START);
        assertTrue(Accounts.of(taught.withStudies(City.EDUCATED)).homes() > Accounts.of(taught).homes() * 6 / 5);
        // Sin agua no dan clase, y lo aprendido se va olvidando.
        City later = new Simulation(PLAINS).advance(city.withStudies(500), 100 * Calendar.STEPS_PER_TURN);
        assertEquals(400, later.studies());
    }

    /** Con una carcel, las comisarias a las que se llega desde ella atienden a la mitad mas. */
    @Test
    void aPrisonHelpsTheStations() {
        City city = street(40, BuildingKind.TOWER).with(0, 1_000_000, 0, Budget.START.turn(0, 1_000));
        city = city.with(city.roads(), city.utilities().with(new Building(BuildingKind.STATION, X + 20, Z - 2, 70, 2, false)));
        for (int x = X + 4; x < X + 38; x += 2) {
            city = x == X + 20 ? city : with(city, BuildingKind.APARTMENTS, x);
        }
        // La luz y el agua van aparte: aqui se dan por puestas.
        City jailed = city.with(city.roads(), city.utilities().with(new Building(BuildingKind.PRISON, X + 20, Z + 1, 70, 0, false)));
        assertEquals(480, police(city).given(Service.POLICE));
        assertEquals(750, police(jailed).most(jailed.utilities().building(Road.node(X + 20, Z - 2))));
        assertTrue(police(jailed).given(Service.POLICE) > 480);
        Building home = city.utilities().building(Road.node(X + 22, Z - 2));
        assertTrue(Land.of(jailed).value(home) < Land.of(city).value(home) - 5);
    }

    private static Coverage police(City city) {
        Set<Integer> all = new HashSet<>();
        city.utilities().buildings().forEach(building -> all.add(building.key()));
        return Coverage.of(city.roads(), city.utilities(), new PowerStatus(Set.of(), Set.of(), all, 0, 0, 0, 0, Set.of(), Map.of()), new WaterStatus(all, 0, 0, 0, 0, 0, 0, 0, Map.of()), Set.of(), city.needs());
    }

    /** A los dos lados de una calle, la fachada mira hacia ella. */
    @Test
    void theyFaceTheStreet() {
        City city = street(20, BuildingKind.INCINERATOR);
        double x = Grid.center(X + 12);
        assertEquals(2, BuildingDraft.towardsStreet(PLAINS, city, BuildingKind.LANDFILL, x, (Z - 2) * Grid.CELL).building().facing());
        assertEquals(0, BuildingDraft.towardsStreet(PLAINS, city, BuildingKind.LANDFILL, x, (Z + 3) * Grid.CELL).building().facing());
    }

    @Test
    void theirAccountsGoApart() {
        City city = street(20, BuildingKind.INCINERATOR);
        assertEquals(BuildingKind.INCINERATOR.upkeep, Accounts.of(city).services());
        assertEquals(BuildingKind.COAL.upkeep, Accounts.of(city).power());
        assertEquals(4_600, new Landscape(PLAINS, city).power().supply());
        Set<Integer> marks = new HashSet<>();
        for (BuildingKind kind : BuildingKind.values()) {
            Building building = new Building(kind, 10, 10, 70, 1, false);
            assertTrue(marks.add(building.packKind()));
            assertEquals(building, Building.unpack(building.packPlace(), building.packKind()));
        }
    }
}
