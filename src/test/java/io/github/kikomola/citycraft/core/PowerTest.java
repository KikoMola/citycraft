package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

class PowerTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int X = Grid.cellX(PLAINS.start());
    private static final int Z = Grid.cellZ(PLAINS.start());

    private static City empty() {
        return new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
    }

    private static City street(City city, int fromX, int fromZ, int toX, int toZ) {
        return city.build(PLAINS, new RoadOrder(RoadType.STREET, X + fromX, Z + fromZ, X + toX, Z + toZ, false));
    }

    private static int cell(int x, int z) {
        return Road.node(X + x, Z + z);
    }

    private static PowerStatus power(City city) {
        return new Landscape(PLAINS, city).power();
    }

    @Test
    void windChangesFromPlaceToPlace() {
        for (MapKind kind : MapKind.values()) {
            for (long seed = 0; seed < 20; seed++) {
                Terrain terrain = new Terrain(kind, seed);
                int calm = 0;
                int windy = 0;
                for (int x = 0; x < Grid.HOME; x += 2) {
                    for (int z = 0; z < Grid.HOME; z += 2) {
                        int power = BuildingKind.WIND.power(terrain, x, z);
                        assertTrue(power >= BuildingKind.CALM && power <= BuildingKind.GALE);
                        calm += power < 140 ? 1 : 0;
                        windy += power > 270 ? 1 : 0;
                    }
                }
                assertTrue(calm > 100 && windy > 100, kind + " " + seed + ": " + calm + " y " + windy);
            }
        }
    }

    @Test
    void placingChecksTheSite() {
        City city = street(empty(), 0, 0, 6, 0);
        assertEquals(BuildingDraft.Problem.OCCUPIED, BuildingDraft.of(PLAINS, city, BuildingKind.WIND, X + 3, Z).problem());
        assertNull(BuildingDraft.of(PLAINS, city, BuildingKind.WIND, X + 3, Z + 1).problem());
        assertNull(BuildingDraft.of(PLAINS, city, BuildingKind.COAL, X + 1, Z + 1).problem());
        assertEquals(BuildingDraft.Problem.NO_ROAD, BuildingDraft.of(PLAINS, city, BuildingKind.COAL, X + 1, Z + 3).problem());
        assertEquals(BuildingDraft.Problem.OUTSIDE, BuildingDraft.of(PLAINS, city, BuildingKind.COAL, Grid.HOME - 2, 5).problem());
        assertEquals(BuildingDraft.Problem.OUTSIDE, BuildingDraft.of(PLAINS, city, BuildingKind.COAL, Integer.MAX_VALUE, 5).problem());
        City built = city.place(PLAINS, BuildingKind.COAL, X + 1, Z + 1);
        assertEquals(city.money() - BuildingKind.COAL.cost, built.money());
        assertEquals(BuildingDraft.Problem.OCCUPIED, BuildingDraft.of(PLAINS, built, BuildingKind.WIND, X + 4, Z + 3).problem());
        RoadOrder through = new RoadOrder(RoadType.STREET, X + 2, Z + 6, X + 2, Z + 3, false);
        assertEquals(RoadDraft.Problem.BLOCKED, RoadDraft.of(PLAINS, built, through).problem());
        assertSame(empty().roads(), new City(0, 10, 0, RoadNetwork.EMPTY, Utilities.EMPTY).place(PLAINS, BuildingKind.WIND, X, Z).roads());
    }

    @Test
    void plantsAreOnFlatGround() {
        City city = empty().place(PLAINS, BuildingKind.WIND, X, Z);
        Landscape landscape = new Landscape(PLAINS, city);
        int level = city.utilities().buildings().iterator().next().level();
        for (int dx = 0; dx < Grid.CELL; dx++) {
            for (int dz = 0; dz < Grid.CELL; dz++) {
                Landscape.Column column = landscape.column(X * Grid.CELL + dx, Z * Grid.CELL + dz);
                assertEquals(Landscape.Paving.LOT, column.paving());
                assertEquals(level, column.ground());
            }
        }
    }

    @Test
    void linesCarryPowerFarAway() {
        City city = street(empty(), 22, 0, 26, 0).place(PLAINS, BuildingKind.WIND, X, Z + 1);
        assertTrue(power(city).served().isEmpty());
        assertEquals(5 * PowerStatus.STREET, power(city).demand());
        City wired = city.wire(PLAINS, cell(0, 1), cell(24, 1)); // con un rio en medio;
        assertEquals(5, power(wired).served().size());
        assertTrue(wired.utilities().spans().stream().allMatch(span -> Span.length(span.from(), span.to()) <= Span.LONGEST));
        // Sin un poste del medio, lo de detras se queda a oscuras.
        int middle = wired.utilities().pylons().stream().filter(node -> Road.nodeX(node) > X + 4 && Road.nodeX(node) < X + 12).findFirst().orElseThrow();
        assertTrue(power(wired.clear(middle)).served().isEmpty());
        assertEquals(wired.money() + LineDraft.PYLON_COST / 2, wired.clear(middle).money());
    }

    /** Un tendido que nace al lado de la central, y no en ella: parece unido, asi que lo esta. */
    @Test
    void aLineStartingNextToAPlantIsJoined() {
        City city = street(empty(), 12, 0, 16, 0).place(PLAINS, BuildingKind.WIND, X, Z + 1);
        City wired = city.wire(PLAINS, cell(3, 1), cell(14, 1));
        assertTrue(wired.utilities().spans().stream().noneMatch(span -> span.from() == cell(0, 1) || span.to() == cell(0, 1)));
        assertEquals(5, power(wired).served().size());
        assertTrue(power(wired).idle().isEmpty());
        // Ni siquiera tiene que llegar a la central: basta con que las dos zonas se toquen.
        City apart = city.wire(PLAINS, cell(8, 1), cell(14, 1));
        assertEquals(5, power(apart).served().size());
        assertTrue(power(city).touches(PowerStatus.around(X + 8, Z + 1, 1, 1)));
        assertFalse(power(city).touches(PowerStatus.around(X + 12, Z + 1, 1, 1)));
        // Si no se tocan, se dice que postes no llevan nada.
        City far = city.wire(PLAINS, cell(12, 1), cell(14, 1));
        assertTrue(power(far).served().isEmpty());
        assertEquals(far.utilities().pylons(), power(far).idle());
        assertTrue(power(far).loose().contains(cell(12, 1)));
        // Y al reves: un poste entre medias las junta.
        City joined = far.wire(PLAINS, cell(6, 1), cell(8, 1));
        assertEquals(5, power(joined).served().size());
        assertTrue(power(joined).loose().isEmpty());
    }

    /** Los edificios se pasan la corriente: una calle se enciende casa a casa, sin postes. */
    @Test
    void buildingsPassItOn() {
        City city = street(empty(), 0, 0, 20, 0).place(PLAINS, BuildingKind.WIND, X, Z + 1);
        assertFalse(power(city).served().contains(cell(16, 0)));
        Utilities houses = city.utilities();
        for (int x = 3; x < 17; x += 3) {
            houses = houses.with(new Building(BuildingKind.HOUSE, X + x, Z + 1, 64, 0, false));
        }
        PowerStatus lit = power(new City(0, 0, 0, city.roads(), houses));
        assertTrue(lit.served().contains(cell(15, 1)));
        assertTrue(lit.served().contains(cell(16, 0)));
        // Los abandonados cortan el paso.
        Utilities broken = houses.replace(List.of(houses.building(cell(9, 1)).abandon(), houses.building(cell(12, 1)).abandon()), List.of());
        PowerStatus cut = power(new City(0, 0, 0, city.roads(), broken));
        assertTrue(cut.served().contains(cell(6, 1)));
        assertFalse(cut.served().contains(cell(15, 1)));
    }

    @Test
    void linesJumpOverRoads() {
        City city = empty().build(PLAINS, new RoadOrder(RoadType.AVENUE, X + 5, Z - 4, X + 5, Z + 4, false));
        City wired = city.wire(PLAINS, cell(0, 0), cell(10, 0));
        assertFalse(wired.utilities().spans().isEmpty());
        for (int node : wired.utilities().pylons()) {
            assertNull(wired.roads().roadAt(Grid.center(Road.nodeX(node)), Grid.center(Road.nodeZ(node))));
        }
        assertEquals(LineDraft.Problem.LINE_BLOCKED, LineDraft.of(PLAINS, city, cell(0, 0), cell(5, 0)).problem());
        assertSame(wired, wired.wire(PLAINS, cell(0, 0), cell(10, 0)));
    }

    @Test
    void shortageLeavesTheFarthestInTheDark() {
        City city = empty().place(PLAINS, BuildingKind.WIND, X, Z + 1);
        for (int row = 0; row < 4; row++) {
            city = street(city, 2, -3 - row, 32, -3 - row);
        }
        city = city.wire(PLAINS, cell(0, 1), cell(2, -1)).wire(PLAINS, cell(2, -1), cell(32, -1));
        PowerStatus status = power(city);
        assertEquals(status.supply() / PowerStatus.STREET, status.served().size());
        assertTrue(status.demand() > status.supply());
        assertTrue(status.served().contains(cell(2, -3)));
        assertFalse(status.served().contains(cell(32, -3)));
        // Con otra central unida, para todos los que alcanza.
        City more = city.place(PLAINS, BuildingKind.WIND, X + 33, Z - 1).wire(PLAINS, cell(32, -1), cell(33, -1));
        assertTrue(power(more).served().contains(cell(32, -3)));
    }

    @Test
    void removingAPlantRemovesItsWires() {
        City city = empty().place(PLAINS, BuildingKind.WIND, X, Z).wire(PLAINS, cell(0, 0), cell(4, 0));
        assertEquals(1, city.utilities().spans().size());
        City cleared = city.clear(cell(0, 0));
        assertEquals(Utilities.EMPTY, cleared.utilities());
        assertSame(cleared, cleared.clear(cell(0, 0)));
    }

    /** Obras al azar: nunca se pisan calles, solares y postes. */
    @Test
    void nothingOverlaps() {
        for (int seed = 0; seed < 4; seed++) {
            Terrain terrain = new Terrain(MapKind.BAY, seed);
            Random random = new Random(seed);
            City city = new City(0, 50_000_000, 0, City.found(terrain).roads(), Utilities.EMPTY);
            for (int i = 0; i < 150; i++) {
                int x = 20 + random.nextInt(40);
                int z = 20 + random.nextInt(40);
                city = switch (random.nextInt(4)) {
                    case 0 -> city.place(terrain, BuildingKind.values()[random.nextInt(BuildingKind.values().length)], x, z);
                    case 1 -> city.wire(terrain, Road.node(x, z), Road.node(x + random.nextInt(20) - 10, z + random.nextInt(20) - 10));
                    default -> city.build(terrain, new RoadOrder(random.nextBoolean() ? RoadType.STREET : RoadType.AVENUE, x, z, x + random.nextInt(15) - 7, z + random.nextInt(15) - 7, true));
                };
            }
            List<Integer> pylons = List.copyOf(city.utilities().pylons());
            for (Road road : city.roads().roads()) {
                for (Building building : city.utilities().buildings()) {
                    assertTrue(BuildingDraft.gap(building, road) >= road.type().half - 0.5);
                }
                for (int node : pylons) {
                    assertTrue(road.distance(Grid.center(Road.nodeX(node)), Grid.center(Road.nodeZ(node))) >= road.type().half);
                }
            }
            for (int node : pylons) {
                assertNull(city.utilities().at(node));
                assertFalse(terrain.isWater((int) Grid.center(Road.nodeX(node)), (int) Grid.center(Road.nodeZ(node))));
            }
            assertEquals(city.utilities(), Utilities.EMPTY.apply(Utilities.EMPTY.patchTo(city.utilities())));
            assertEquals(city.utilities(), new Utilities(city.utilities().buildings(), city.utilities().spans(), city.utilities().pipes()));
        }
    }
}
