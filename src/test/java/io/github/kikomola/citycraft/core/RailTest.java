package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class RailTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int X = 30;
    private static final int Z = 40;

    private static int at(int x, int z) {
        return Road.node(X + x, Z + z);
    }

    private static RoadOrder rail(int x, int z, int toX, int toZ, boolean over) {
        return new RoadOrder(RoadType.RAIL, X + x, Z + z, X + toX, Z + toZ, false, over);
    }

    private static City empty() {
        return new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).with(0, 1_000_000, 0, Budget.START.turn(0, 1_000));
    }

    /** Una via recta con dos estaciones. */
    private static City line() {
        City city = empty().build(PLAINS, rail(0, 0, 36, 0, false));
        return city.addRailStation(PLAINS, at(3, 0), new Rail.Station(Rail.Kind.TERMINAL, 1)).addRailStation(PLAINS, at(32, 0), new Rail.Station(Rail.Kind.HALT, -1));
    }

    @Test
    void tracksCrossRoadsOnlyAboveOrBelow() {
        City street = empty().build(PLAINS, new RoadOrder(RoadType.STREET, X + 16, Z - 8, X + 16, Z + 8, false));
        assertEquals(RoadDraft.Problem.LEVEL, RoadDraft.of(PLAINS, street, rail(0, 0, 32, 0, false)).problem());
        assertSame(street, street.build(PLAINS, rail(0, 0, 32, 0, false)));
        assertEquals(RoadDraft.Problem.LEVEL, RoadDraft.of(PLAINS, street, rail(16, 0, 32, 0, true)).problem(), "no se puede acabar en la calle");
        assertNotSame(street, street.build(PLAINS, rail(0, 0, 32, 0, true)));
        assertNotSame(street, street.build(PLAINS, new RoadOrder(RoadType.RAIL, X, Z, X + 34, Z, false, false, true)));
        City track = empty().build(PLAINS, rail(0, 0, 32, 0, false));
        assertEquals(32, track.roads().roads().size());
        assertEquals(RoadDraft.Problem.LEVEL, RoadDraft.of(PLAINS, track, new RoadOrder(RoadType.AVENUE, X + 16, Z - 8, X + 16, Z + 8, false)).problem());
        // En una ciudad pequena aun no hay trenes.
        City small = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
        assertSame(small, small.build(PLAINS, rail(0, 0, 32, 0, false)));
    }

    @Test
    void stationsTakeRoomOnBothSides() {
        City track = empty().build(PLAINS, rail(0, 0, 36, 0, false));
        assertSame(track, track.addRailStation(PLAINS, at(0, 0), new Rail.Station(Rail.Kind.HALT, 1)), "no cabe el anden");
        assertSame(track, track.addRailStation(PLAINS, at(3, 4), new Rail.Station(Rail.Kind.HALT, 1)), "no hay via");
        City city = track.addRailStation(PLAINS, at(3, 0), new Rail.Station(Rail.Kind.TERMINAL, 1));
        assertEquals(2, city.utilities().buildings().size());
        assertEquals(BuildingKind.RAIL_TERMINAL, city.utilities().at(at(3, 2)).kind());
        assertEquals(BuildingKind.RAIL_HALT, city.utilities().at(at(3, -1)).kind());
        assertEquals(track.money() - BuildingKind.RAIL_TERMINAL.cost - BuildingKind.RAIL_HALT.cost, city.money());
        assertSame(city, city.addRailStation(PLAINS, at(5, 0), new Rail.Station(Rail.Kind.HALT, 1)), "se pisan");
        // Se quita entera desde cualquiera de sus dos edificios, y tambien al quitar la via.
        for (City less : List.of(city.clear(at(3, -1)), city.clear(at(4, 3)), city.demolish(Road.between(at(3, 0), at(4, 0), RoadType.RAIL).key()))) {
            assertTrue(less.rail().stations().isEmpty());
            assertTrue(less.utilities().buildings().isEmpty());
            assertTrue(less.money() > city.money());
        }
    }

    @Test
    void linesFollowTheTracks() {
        City city = line();
        assertEquals(2, city.rail().stations().size());
        Metro.Route route = city.rail().route(city.roads(), List.of(at(3, 0), at(32, 0)));
        assertNotNull(route);
        assertEquals(30, route.cells().size());
        City lined = city.addRailLine(new Metro.Line(List.of(at(3, 0), at(32, 0))));
        assertEquals(1, lined.rail().lines().size());
        assertTrue(lined.rail().upkeep() > city.rail().upkeep());
        assertEquals("Norte", lined.changeRailLine(0, "Norte", 2, 3).rail().lines().getFirst().name());
        City cut = lined.demolish(Road.between(at(16, 0), at(17, 0), RoadType.RAIL).key());
        assertNull(cut.rail().route(cut.roads(), List.of(at(3, 0), at(32, 0))));
        assertTrue(lined.removeRailLine(0).rail().lines().isEmpty());
    }

    @Test
    void trainsDoNotTakeSharpTurns() {
        City square = empty().build(PLAINS, rail(0, 0, 16, 0, false)).build(PLAINS, rail(16, 0, 16, 16, false))
                .addRailStation(PLAINS, at(3, 0), new Rail.Station(Rail.Kind.HALT, 1)).addRailStation(PLAINS, at(16, 12), new Rail.Station(Rail.Kind.HALT, 1));
        assertEquals(2, square.rail().stations().size());
        assertNull(square.rail().route(square.roads(), List.of(at(3, 0), at(16, 12))));
        City round = empty().build(PLAINS, rail(0, 0, 10, 0, false)).build(PLAINS, rail(10, 0, 16, 6, false)).build(PLAINS, rail(16, 6, 16, 20, false))
                .addRailStation(PLAINS, at(3, 0), new Rail.Station(Rail.Kind.HALT, 1)).addRailStation(PLAINS, at(16, 12), new Rail.Station(Rail.Kind.HALT, 1));
        assertNotNull(round.rail().route(round.roads(), List.of(at(3, 0), at(16, 12))));
        // En angulo, una via dobla en diagonal.
        assertTrue(new RoadOrder(RoadType.RAIL, 0, 0, 10, 4, true).path().contains(Road.node(6, 0)));
        assertTrue(new RoadOrder(RoadType.RAIL, 0, 0, 10, 4, true).path().contains(Road.node(8, 2)));
    }

    @Test
    void tracksToTheEdgeBringTrainsFromOutside() {
        City city = line();
        assertTrue(city.rail().regionals(city.roads()).isEmpty());
        City joined = city.build(PLAINS, new RoadOrder(RoadType.RAIL, X + 36, Z, Grid.HOME - 1, Z, false));
        assertNotSame(city, joined);
        assertEquals(List.of(Road.node(Grid.HOME - 1, Z)), Rail.exits(joined.roads()));
        List<Rail.Regional> trains = joined.rail().regionals(joined.roads());
        assertEquals(1, trains.size());
        assertEquals(at(3, 0), trains.getFirst().station());
        assertTrue(Road.nodeX(trains.getFirst().route().cells().getFirst()) > Grid.HOME + 50);
        // Lo de fuera no se toca, y se va con el ultimo tramo de dentro.
        Road outer = joined.roads().roads().stream().filter(road -> !joined.roads().owns(road)).findFirst().orElseThrow();
        assertSame(joined, joined.demolish(outer.key()));
        City cut = joined.demolish(Road.between(Road.node(Grid.HOME - 2, Z), Road.node(Grid.HOME - 1, Z), RoadType.RAIL).key());
        assertTrue(cut.roads().roads().stream().allMatch(cut.roads()::owns));
        assertTrue(Rail.exits(cut.roads()).isEmpty());
    }
}
