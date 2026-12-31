package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class RoadTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int X = Grid.cellX(PLAINS.start());
    private static final int Z = Grid.cellZ(PLAINS.start());

    private static City empty() {
        return new City(0, City.STARTING_MONEY, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
    }

    private static RoadOrder order(RoadType type, int fromX, int fromZ, int toX, int toZ) {
        return new RoadOrder(type, X + fromX, Z + fromZ, X + toX, Z + toZ, false);
    }

    private static RoadDraft draft(City city, RoadOrder order) {
        return RoadDraft.of(PLAINS, city, order);
    }

    @Test
    void pathsAreStraightOrCornered() {
        assertEquals(6, new RoadOrder(RoadType.STREET, 0, 0, 5, 1, false).path().size());
        List<Integer> diagonal = new RoadOrder(RoadType.STREET, 10, 10, 6, 14, false).path();
        assertEquals(Road.node(6, 14), diagonal.getLast());
        assertEquals(5, diagonal.size());
        List<Integer> corner = new RoadOrder(RoadType.STREET, 10, 10, 6, 13, true).path();
        assertEquals(8, corner.size());
        assertEquals(Road.node(6, 10), corner.get(4));
        assertEquals(Road.node(6, 13), corner.getLast());
        assertEquals(1, new RoadOrder(RoadType.STREET, 3, 3, 3, 3, true).path().size());
    }

    @Test
    void buildingCostsMoneyAndRepeatingIsFree() {
        City city = empty().build(PLAINS, order(RoadType.STREET, 0, 0, 5, 0));
        assertEquals(5, city.roads().roads().size());
        assertEquals(City.STARTING_MONEY - 5 * RoadType.STREET.cost, city.money());
        assertSame(city, city.build(PLAINS, order(RoadType.STREET, 5, 0, 0, 0)));
        City poor = new City(0, 100, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
        assertSame(poor, poor.build(PLAINS, order(RoadType.STREET, 0, 0, 5, 0)));
        assertEquals(RoadDraft.Problem.MONEY, draft(poor, order(RoadType.STREET, 0, 0, 5, 0)).problem());
    }

    @Test
    void oneWayRoadsTurnAround() {
        City city = empty().build(PLAINS, order(RoadType.ONE_WAY, 0, 0, 3, 0));
        assertTrue(city.roads().roads().stream().noneMatch(Road::reversed));
        City turned = city.build(PLAINS, order(RoadType.ONE_WAY, 3, 0, 0, 0));
        assertEquals(3, turned.roads().roads().size());
        assertTrue(turned.roads().roads().stream().allMatch(Road::reversed));
    }

    @Test
    void upgradingKeepsHeights() {
        City city = empty().build(PLAINS, order(RoadType.STREET, 0, 0, 6, 0));
        City wide = city.build(PLAINS, order(RoadType.AVENUE, 0, 0, 6, 0));
        assertTrue(wide.roads().roads().stream().allMatch(road -> road.type() == RoadType.AVENUE));
        assertEquals(city.roads().packLevels(), wide.roads().packLevels());
        // Una calle que empieza por encima de la avenida la alarga, pero no la estrecha.
        City longer = wide.build(PLAINS, order(RoadType.STREET, 3, 0, 9, 0));
        assertEquals(wide.money() - 3 * RoadType.STREET.cost, longer.money());
        assertEquals(6, longer.roads().roads().stream().filter(road -> road.type() == RoadType.AVENUE).count());
    }

    @Test
    void crossingsJoinAndBrushesDoNot() {
        City city = empty().build(PLAINS, order(RoadType.AVENUE, -6, 0, 6, 0));
        assertNull(draft(city, order(RoadType.STREET, 0, -5, 0, 5)).problem());
        assertNull(draft(city, order(RoadType.AVENUE, 0, -5, 0, 5)).problem());
        assertNull(draft(city, order(RoadType.STREET, 0, 0, 5, 5)).problem());
        assertNull(draft(city, order(RoadType.STREET, -6, 2, 6, 2)).problem());
        assertEquals(RoadDraft.Problem.TOO_CLOSE, draft(city, order(RoadType.STREET, -6, 1, 6, 1)).problem());
        assertEquals(RoadDraft.Problem.TOO_CLOSE, draft(city, order(RoadType.AVENUE, -6, 2, 6, 2)).problem());
        assertEquals(RoadDraft.Problem.TOO_CLOSE, draft(city, order(RoadType.STREET, 0, 5, 0, 1)).problem());
        City joined = city.build(PLAINS, order(RoadType.STREET, 0, -5, 0, 5));
        assertTrue(joined.roads().isJunction(Road.node(X, Z)));
        // Una calle pegada a otra si cabe: se tocan las aceras.
        City street = empty().build(PLAINS, order(RoadType.STREET, 0, 0, 5, 0));
        assertNull(draft(street, order(RoadType.STREET, 0, 1, 5, 1)).problem());
    }

    @Test
    void diagonalsCannotCrossBetweenCells() {
        City city = empty().build(PLAINS, order(RoadType.STREET, 0, 0, 5, 5));
        assertEquals(RoadDraft.Problem.CROSSING, draft(city, order(RoadType.STREET, 5, 0, 0, 5)).problem());
        assertNull(draft(city, order(RoadType.STREET, 4, 0, 0, 4)).problem());
    }

    @Test
    void demolishingGivesHalfBack() {
        City city = empty().build(PLAINS, order(RoadType.STREET, 0, 0, 2, 0));
        int key = Road.node(X, Z) << 2;
        City less = city.demolish(key);
        assertEquals(1, less.roads().roads().size());
        assertEquals(city.money() + RoadType.STREET.cost / 2, less.money());
        assertFalse(less.roads().hasNode(Road.node(X, Z)));
        assertSame(less, less.demolish(key));
    }

    @ParameterizedTest
    @EnumSource(MapKind.class)
    void highwayReachesTheCity(MapKind kind) {
        for (long seed = 0; seed < 25; seed++) {
            Terrain terrain = new Terrain(kind, seed);
            City city = City.found(terrain);
            RoadNetwork network = city.roads();
            List<Integer> path = network.roads().stream().filter(road -> road.type() == RoadType.HIGHWAY).flatMap(road -> Stream.of(road.start(), road.end()))
                    .distinct().toList();
            int inside = path.stream().filter(node -> network.at(node).size() == 1 && Grid.contains(Road.nodeX(node), Road.nodeZ(node))).findFirst().orElseThrow();
            assertTrue(terrain.isBuildable(Road.nodeX(inside), Road.nodeZ(inside)), kind + " " + seed);
            assertSlopes(network, seed);
            // El primer enlace: una calle por encima y cuatro rampas que llevan a ella.
            assertEquals(16, network.roads().stream().filter(road -> road.type() == RoadType.RAMP).count(), kind + " " + seed);
            assertTrue(network.roads().stream().anyMatch(Road::isOver));
            // Lo de dentro se puede quitar, sin que devuelvan nada; lo de fuera, no.
            Road one = network.at(inside).getFirst();
            assertEquals(city.money(), city.demolish(one.key()).money());
            assertFalse(city.demolish(one.key()).roads().hasNode(inside));
            Road outer = network.roads().stream().filter(road -> !Grid.contains(road.x(), road.z())).findFirst().orElseThrow();
            assertSame(city, city.demolish(outer.key()));
        }
    }

    /** A una autopista se une cualquier calle en cualquier punto, y tambien la puede cruzar a ras. */
    @Test
    void streetsJoinTheHighwayAnywhere() {
        City city = empty().build(PLAINS, order(RoadType.HIGHWAY, -12, 0, 12, 0));
        for (RoadType type : List.of(RoadType.STREET, RoadType.AVENUE, RoadType.ONE_WAY)) {
            for (int side : new int[] {-6, 6}) {
                assertNull(draft(city, order(type, 3, 0, 3, side)).problem(), type.id());
                assertNull(draft(city, order(type, 3, 0, 3 + side, side)).problem(), type.id());
            }
        }
        City crossed = city.build(PLAINS, order(RoadType.STREET, 0, -6, 0, 6));
        RoadNetwork network = crossed.roads();
        int node = Road.node(X, Z);
        assertTrue(network.isJunction(node));
        for (Road from : network.at(node)) {
            for (Road to : network.at(node)) {
                assertEquals(from != to, Traffic.turns(network, from, from.end() == node, to, to.start() == node));
            }
        }
        // Repasarla con otra clase no la cambia.
        assertFalse(draft(city, order(RoadType.AVENUE, -3, 0, 3, 0)).isValid());
    }

    private static void assertSlopes(RoadNetwork network, long seed) {
        for (Road road : network.roads()) {
            assertTrue(Math.abs(network.level(road.start()) - network.level(road.end())) <= road.type().maxRise, "semilla " + seed);
        }
    }

    /** Muchas obras al azar en el mapa dificil: nada se sale de las cuestas, y guardar y mandar los cambios da lo mismo. */
    @Test
    void randomCitiesStayConsistent() {
        RoadType[] types = Stream.of(RoadType.values()).filter(type -> type.buildable).toArray(RoadType[]::new);
        int built = 0;
        int bridges = 0;
        for (int seed = 0; seed < 6; seed++) {
            Terrain terrain = new Terrain(MapKind.BAY, seed);
            Random random = new Random(seed);
            City city = new City(0, 10_000_000, 0, City.found(terrain).roads(), Utilities.EMPTY).with(0, 10_000_000, 0, Budget.START.turn(0, 1_000));
            for (int i = 0; i < 80; i++) {
                int x = random.nextInt(Grid.HOME);
                int z = random.nextInt(Grid.HOME);
                RoadOrder order = new RoadOrder(types[random.nextInt(types.length)], x, z, x + random.nextInt(31) - 15, z + random.nextInt(31) - 15, random.nextBoolean(), random.nextInt(3) == 0);
                RoadDraft draft = RoadDraft.of(terrain, city, order);
                City next = city.build(terrain, order);
                assertEquals(draft.isValid(), next != city);
                built += draft.isValid() ? 1 : 0;
                bridges += draft.isValid() ? draft.bridges() : 0;
                if (i % 7 == 6 && !next.roads().roads().isEmpty()) {
                    next = next.demolish(next.roads().roads().iterator().next().key());
                }
                assertEquals(next.roads(), city.roads().apply(city.roads().patchTo(next.roads())));
                city = next;
            }
            assertSlopes(city.roads(), seed);
            assertEquals(city.roads(), RoadNetwork.unpack(city.roads().packRoads(), city.roads().packLevels()));
        }
        assertTrue(built > 60, "construidas " + built);
        assertTrue(bridges > 20, "puentes " + bridges);
    }

    @Test
    void unknownPlacesAreRefused() {
        City city = empty();
        assertSame(city, city.build(PLAINS, new RoadOrder(RoadType.STREET, 0, 0, -3, 0, false)));
        assertSame(city, city.build(PLAINS, new RoadOrder(RoadType.STREET, 0, 0, Integer.MAX_VALUE, Integer.MIN_VALUE, true)));
    }

    @Test
    void columnsFollowTheCrossSection() {
        City city = empty().build(PLAINS, order(RoadType.AVENUE, -6, 0, 6, 0));
        Landscape landscape = new Landscape(PLAINS, city);
        int x = (int) Grid.center(X);
        int z = (int) Grid.center(Z);
        assertEquals(Landscape.Paving.MEDIAN, landscape.column(x, z).paving());
        assertEquals(Landscape.Paving.ASPHALT, landscape.column(x, z + 4).paving());
        assertEquals(Landscape.Paving.SIDEWALK, landscape.column(x, z + 8).paving());
        assertEquals(Landscape.Paving.VERGE, landscape.column(x, z + 11).paving());
        assertNull(landscape.column(x, z + 13).paving());
        assertEquals(PLAINS.groundY(x, z + 40), landscape.column(x, z + 40).ground());
    }

    /** Un paso elevado sobre una avenida: no se une a ella, deja sitio debajo y por los dos sitios se puede ir. */
    @Test
    void overpassesGoOver() {
        City city = empty().build(PLAINS, order(RoadType.AVENUE, -8, 0, 8, 0));
        RoadOrder over = new RoadOrder(RoadType.STREET, X, Z - 9, X, Z + 9, false, true);
        RoadDraft draft = draft(city, over);
        assertNull(draft.problem());
        City crossed = city.build(PLAINS, over);
        int below = Road.node(X, Z);
        assertFalse(crossed.roads().isJunction(below));
        assertEquals(2, crossed.roads().at(below).size());
        assertEquals(2, crossed.roads().at(below | Road.UP).size());
        assertTrue(crossed.roads().level(below | Road.UP) - crossed.roads().level(below) >= RoadDraft.CLEARANCE);
        assertSlopes(crossed.roads(), 1);
        Landscape landscape = new Landscape(PLAINS, crossed);
        Landscape.Column column = landscape.column((int) Grid.center(X) + 1, (int) Grid.center(Z) + 4);
        assertEquals(Landscape.Paving.ASPHALT, column.paving());
        assertNotNull(column.over());
        assertTrue(column.over().deck() / 2 - column.deck() / 2 >= 5);
        assertEquals(crossed.roads(), RoadNetwork.unpack(crossed.roads().packRoads(), crossed.roads().packLevels()));
        // Entre dos calles sin sitio para subir no se puede, y encima de otro paso tampoco.
        City tight = city.build(PLAINS, order(RoadType.STREET, -5, -3, 5, -3)).build(PLAINS, order(RoadType.STREET, -5, 3, 5, 3));
        assertEquals(RoadDraft.Problem.STEEP, draft(tight, new RoadOrder(RoadType.STREET, X, Z - 3, X, Z + 3, false, true)).problem());
        assertEquals(RoadDraft.Problem.BLOCKED, draft(crossed, new RoadOrder(RoadType.STREET, X - 9, Z - 1, X + 9, Z - 1, false, true)).problem());
        // Por debajo de lo que ya esta alto cabe otra calle.
        City gone = crossed;
        for (Road road : List.copyOf(city.roads().roads())) {
            gone = gone.demolish(road.key());
        }
        City under = gone.build(PLAINS, order(RoadType.STREET, -5, 0, 5, 0));
        assertEquals(10, under.roads().roads().size() - gone.roads().roads().size());
        assertFalse(under.roads().isJunction(below));
    }

    /** La calzada no da saltos al pasar de la cuesta al paso elevado. */
    @Test
    void overpassesAreSmooth() {
        City city = empty().build(PLAINS, order(RoadType.HIGHWAY, -12, 0, 12, 0)).build(PLAINS, new RoadOrder(RoadType.AVENUE, X, Z - 11, X, Z + 11, false, true));
        assertTrue(city.roads().hasNode(Road.node(X, Z) | Road.UP));
        Landscape landscape = new Landscape(PLAINS, city);
        int x = (int) Grid.center(X) + 4;
        for (int z = (int) Grid.center(Z - 11) + 1; z < Grid.center(Z + 11) - 2; z++) {
            assertTrue(Math.abs(landscape.standY(x, z) - landscape.standY(x, z + 1)) <= 0.5, "z " + z);
        }
        // Y la autopista de debajo sigue como estaba.
        Landscape alone = new Landscape(PLAINS, empty().build(PLAINS, order(RoadType.HIGHWAY, -12, 0, 12, 0)));
        for (int side = -11; side < 11; side++) {
            for (int along = -40; along < 40; along++) {
                int cx = (int) Grid.center(X) + along;
                int cz = (int) Grid.center(Z) + side;
                assertEquals(alone.column(cx, cz).deck(), landscape.column(cx, cz).deck(), along + " " + side);
            }
        }
    }

    @Test
    void rampsFollowTheTraffic() {
        // Hacia el este se circula por el sur de la autopista, y hacia el oeste, por el norte.
        City city = empty().build(PLAINS, order(RoadType.HIGHWAY, -12, 0, 12, 0));
        assertEquals(RoadDraft.Problem.RAMP, draft(city, order(RoadType.RAMP, 0, 0, 0, 5)).problem());
        assertEquals(List.of(Road.node(X, Z), Road.node(X + 4, Z + 4)), ends(city, order(RoadType.RAMP, 0, 0, 4, 4)), "salida al sudeste");
        assertEquals(List.of(Road.node(X - 4, Z + 4), Road.node(X, Z)), ends(city, order(RoadType.RAMP, 0, 0, -4, 4)), "entrada desde el sudoeste");
        assertEquals(List.of(Road.node(X, Z), Road.node(X - 4, Z - 4)), ends(city, order(RoadType.RAMP, -4, -4, 0, 0)), "salida al noroeste");
        assertEquals(List.of(Road.node(X + 4, Z - 4), Road.node(X, Z)), ends(city, order(RoadType.RAMP, 0, 0, 4, -4)), "entrada desde el nordeste");
        City joined = city.build(PLAINS, order(RoadType.RAMP, 0, 0, 4, 4));
        assertFalse(joined.roads().isJunction(Road.node(X, Z)));
        assertEquals(joined.roads().level(Road.node(X, Z)), joined.roads().level(Road.node(X + 1, Z + 1)));
        assertEquals(Landscape.Paving.MEDIAN, new Landscape(PLAINS, joined).column((int) Grid.center(X) + 1, (int) Grid.center(Z)).paving());
    }

    private static List<Integer> ends(City city, RoadOrder order) {
        RoadDraft draft = draft(city, order);
        assertNull(draft.problem());
        return List.of(draft.path().getFirst(), draft.path().getLast());
    }

    @Test
    void waterCrossesOverpassesAndHighwaysHaveNoStreetlife() {
        City city = empty().build(PLAINS, order(RoadType.HIGHWAY, -12, 0, 12, 0)).build(PLAINS, new RoadOrder(RoadType.STREET, X, Z - 9, X, Z + 9, false, true));
        PowerStatus power = PowerStatus.of(PLAINS, city.roads(), city.utilities());
        long onGround = city.roads().roads().stream().filter(road -> road.type().street).flatMap(road -> Stream.of(road.start(), road.end())).distinct()
                .filter(node -> !Road.isUp(node)).count();
        assertEquals(onGround, power.places());
        assertTrue(Zones.available(PLAINS, city.roads(), city.utilities()).stream()
                .noneMatch(cell -> Zones.isPaved(city.roads(), Road.nodeX(cell), Road.nodeZ(cell))));
    }

    @Test
    void parkingAndBusLanesGoByTheKerb() {
        int x = (int) Grid.center(X) + 4;
        int z = (int) Grid.center(Z);
        Landscape bus = new Landscape(PLAINS, empty().build(PLAINS, order(RoadType.AVENUE_BUS, -6, 0, 6, 0)));
        assertEquals(Landscape.Paving.BUS, bus.column(x, z + 8).paving());
        assertEquals(Landscape.Paving.BUS, bus.column(x, z - 9).paving());
        Landscape bays = new Landscape(PLAINS, empty().build(PLAINS, order(RoadType.STREET_PARKING, -6, 0, 6, 0)));
        assertEquals(Landscape.Paving.PARKING, bays.column(x, z + 5).paving());
        // En linea, a un solo lado, y no ocupa mas que una calle.
        Landscape kerb = new Landscape(PLAINS, empty().build(PLAINS, order(RoadType.STREET_KERB, -6, 0, 6, 0)));
        assertEquals(Landscape.Paving.PARKING, kerb.column(x, z + 1).paving());
        assertEquals(Landscape.Paving.ASPHALT, kerb.column(x, z - 2).paving());
        assertEquals(Landscape.Paving.SIDEWALK, kerb.column(x, z - 4).paving());
        assertEquals(RoadType.STREET.half, RoadType.STREET_KERB.half);
        // La de bateria solo queda en las ciudades de antes.
        assertEquals(RoadType.STREET_KERB, RoadType.STREET.with(RoadType.Extra.PARKING));
        assertEquals(RoadType.STREET, RoadType.STREET_PARKING.with(RoadType.Extra.NONE));
        // De un sentido, solo a la derecha de quien circula.
        Landscape east = new Landscape(PLAINS, empty().build(PLAINS, order(RoadType.ONE_WAY_BUS, -6, 0, 6, 0)));
        assertEquals(Landscape.Paving.BUS, east.column(x, z + 1).paving());
        assertEquals(Landscape.Paving.ASPHALT, east.column(x, z - 2).paving());
        Landscape west = new Landscape(PLAINS, empty().build(PLAINS, order(RoadType.ONE_WAY_BUS, 6, 0, -6, 0)));
        assertEquals(Landscape.Paving.ASPHALT, west.column(x, z + 1).paving());
        assertEquals(Landscape.Paving.BUS, west.column(x, z - 2).paving());
        // Junto a un cruce no se aparca.
        City crossed = empty().build(PLAINS, order(RoadType.STREET_PARKING, -6, 0, 6, 0)).build(PLAINS, order(RoadType.STREET, 0, -5, 0, 5));
        assertEquals(Landscape.Paving.SIDEWALK, new Landscape(PLAINS, crossed).column((int) Grid.center(X) + 6, z + 5).paving());
        assertNull(RoadType.STREET.with(RoadType.Extra.BUS));
        assertEquals(RoadType.AVENUE, RoadType.AVENUE_BUS.with(RoadType.Extra.NONE));
    }

    /** Por el eje de una carretera nunca hay un escalon de mas de medio bloque. */
    @Test
    void slopesAreSmooth() {
        Terrain terrain = new Terrain(MapKind.BAY, 3);
        City city = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
        int checked = 0;
        for (int row = 8; row < 90; row += 9) {
            City next = city.build(terrain, new RoadOrder(RoadType.STREET, 5, row, 90, row, false));
            Landscape landscape = new Landscape(terrain, next);
            if (next == city) {
                continue;
            }
            int z = (int) Grid.center(row);
            for (int x = 5 * 8 + 5; x < 90 * 8; x++) {
                Landscape.Column one = landscape.column(x, z);
                Landscape.Column two = landscape.column(x + 1, z);
                assertNotNull(one.paving());
                assertTrue(Math.abs(one.deck() - two.deck()) <= 1, "fila " + row + " x " + x);
                checked++;
            }
        }
        assertTrue(checked > 3000);
    }

    @Test
    void onlyNearbyChunksChange() {
        City city = empty().build(PLAINS, order(RoadType.AVENUE, 0, 0, 1, 0));
        Landscape after = new Landscape(PLAINS, city);
        Set<Long> touched = city.roads().roads().stream().flatMap(road -> Landscape.regions(road).stream()).collect(Collectors.toSet());
        int cx = (int) Grid.center(X);
        int cz = (int) Grid.center(Z);
        for (int x = cx - 60; x < cx + 60; x++) {
            for (int z = cz - 60; z < cz + 60; z++) {
                if (after.column(x, z).paving() != null || after.column(x, z).ground() != PLAINS.groundY(x, z)) {
                    assertTrue(touched.contains((long) Math.floorDiv(x, 16) << 32 | Math.floorDiv(z, 16) & 0xFFFFFFFFL));
                }
            }
        }
        assertEquals(Map.of().size(), RoadNetwork.EMPTY.roads().size());
    }
}
