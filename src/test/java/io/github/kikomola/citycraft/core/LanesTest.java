package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

class LanesTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int X = 40;
    private static final int Z = 40;
    private static final int NODE = Road.node(X, Z);
    private static final int EAST = 0;
    private static final int SOUTH = 2;
    private static final int WEST = 4;
    private static final int NORTH = 6;

    private static City cross(RoadType one, RoadType other) {
        return new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).build(PLAINS, new RoadOrder(one, X - 12, Z, X + 12, Z, false))
                .build(PLAINS, new RoadOrder(other, X, Z - 12, X, Z + 12, false));
    }

    /** Los carriles de salida, como {brazo}{carril}, de un carril de entrada. */
    private static Set<String> from(Set<Integer> links, int arm, int lane) {
        return links.stream().filter(link -> Lanes.fromArm(link) == arm && Lanes.fromLane(link) == lane).map(link -> Lanes.toArm(link) + "" + Lanes.toLane(link)).collect(Collectors.toCollection(TreeSet::new));
    }

    @Test
    void turnsAreMeasuredFromTheHeading() {
        // Quien llega por el oeste va hacia el este.
        assertEquals(0, Lanes.turn(WEST, EAST));
        assertEquals(2, Lanes.turn(WEST, SOUTH));
        assertEquals(-2, Lanes.turn(WEST, NORTH));
        int link = Lanes.link(6, 2, 7, 1);
        assertEquals(List.of(6, 2, 7, 1), List.of(Lanes.fromArm(link), Lanes.fromLane(link), Lanes.toArm(link), Lanes.toLane(link)));
    }

    /** En una avenida, el carril de la izquierda sigue y gira a la izquierda, y el de la derecha, a la derecha. */
    @Test
    void lanesHaveTheirUsualTurns() {
        RoadNetwork network = cross(RoadType.AVENUE, RoadType.AVENUE).roads();
        Set<Integer> links = network.links(NODE);
        assertEquals(Set.of(EAST + "0", NORTH + "0", NORTH + "1"), from(links, WEST, 0));
        assertEquals(Set.of(EAST + "1", SOUTH + "0", SOUTH + "1"), from(links, WEST, 1));
        assertTrue(Lanes.possible(network, NODE).containsAll(links));
        // Con tres carriles, el de en medio solo sigue.
        Set<Integer> wide = cross(RoadType.BOULEVARD, RoadType.STREET).roads().links(NODE);
        assertEquals(Set.of(EAST + "1"), from(wide, WEST, 1));
        assertEquals(Set.of(EAST + "2", SOUTH + "0"), from(wide, WEST, 2));
    }

    /** Lo que pidio el dueno: el de la derecha, solo a la derecha, y el central sigue y se reparte entre los de despues. */
    @Test
    void lanesCanBeSetApart() {
        RoadNetwork three = cross(RoadType.BOULEVARD, RoadType.STREET).roads();
        Set<Integer> links = Lanes.apart(three, NODE);
        assertEquals(Set.of(NORTH + "0"), from(links, WEST, 0));
        assertEquals(Set.of(EAST + "0", EAST + "1", EAST + "2"), from(links, WEST, 1));
        assertEquals(Set.of(SOUTH + "0"), from(links, WEST, 2));
        RoadNetwork two = cross(RoadType.AVENUE, RoadType.STREET).roads();
        assertEquals(Set.of(NORTH + "0", EAST + "0", EAST + "1"), from(Lanes.apart(two, NODE), WEST, 0));
        assertEquals(Set.of(SOUTH + "0"), from(Lanes.apart(two, NODE), WEST, 1));
    }

    @Test
    void whatIsDecidedIsKept() {
        City city = cross(RoadType.AVENUE, RoadType.STREET);
        assertTrue(city.roads().hasLights(NODE));
        City signs = city.cross(NODE, Crossing.NORMAL.with(NORTH, Crossing.Sign.STOP).withLinks(Lanes.apart(city.roads(), NODE)));
        assertFalse(signs.roads().hasLights(NODE));
        Road north = Lanes.road(signs.roads(), NODE, NORTH);
        assertEquals(Crossing.Sign.STOP, signs.roads().sign(NODE, north));
        RoadNetwork network = signs.roads();
        assertEquals(network, RoadNetwork.unpack(network.packRoads(), network.packLevels(), network.packCrossings(), Parcels.HOME));
        assertEquals(network, city.roads().apply(city.roads().patchTo(network)));
        assertEquals(city.roads(), network.apply(network.patchTo(city.roads())));
        // Una obra en otro sitio no lo toca; en el cruce, los carriles vuelven a lo normal.
        City far = signs.build(PLAINS, new RoadOrder(RoadType.STREET, X + 12, Z, X + 12, Z + 6, false));
        assertEquals(network.crossing(NODE), far.roads().crossing(NODE));
        City changed = signs.upgrade(PLAINS, new RoadUpgrade.Order(Road.node(X + 2, Z) << 2, RoadType.BOULEVARD, true));
        assertNull(changed.roads().crossing(NODE).links());
        assertEquals(Crossing.Sign.STOP, changed.roads().sign(NODE, north));
        assertSame(city, city.cross(NODE, Crossing.NORMAL));
        assertSame(city, city.cross(Road.node(X + 5, Z), Crossing.NORMAL.with(Crossing.Control.LIGHTS)));
        // Lo que no se puede unir se descarta.
        assertSame(city, city.cross(NODE, Crossing.NORMAL.withLinks(union(city.roads().links(NODE), Lanes.link(3, 0, 5, 0)))));
    }

    private static Set<Integer> union(Set<Integer> links, int more) {
        Set<Integer> all = new java.util.HashSet<>(links);
        all.add(more);
        return all;
    }

    /** Si ningun carril lleva a un sitio, por ahi no se va: se da un rodeo. */
    @Test
    void forbiddenTurnsAreNotTaken() {
        City city = cross(RoadType.STREET, RoadType.STREET);
        Road west = Lanes.road(city.roads(), NODE, WEST);
        Road south = Lanes.road(city.roads(), NODE, SOUTH);
        Set<Integer> links = new java.util.HashSet<>(city.roads().links(NODE));
        links.removeIf(link -> Lanes.fromArm(link) == WEST && Lanes.toArm(link) == SOUTH);
        City now = city.cross(NODE, Crossing.NORMAL.withLinks(links));
        assertTrue(Traffic.turns(city.roads(), west, true, south, true));
        assertFalse(Traffic.turns(now.roads(), west, true, south, true));
        assertTrue(Traffic.turns(now.roads(), south, false, west, false));
    }

    /** Casas al oeste y fabricas al este y al sur: casi todos siguen recto o giran a la derecha. */
    private static City busy(int people) {
        City city = cross(RoadType.AVENUE, RoadType.STREET);
        int level = city.roads().level(NODE);
        Utilities buildings = Utilities.EMPTY;
        for (int i = 0; i < 4; i++) {
            buildings = buildings.with(new Building(BuildingKind.APARTMENTS, X - 11 + 2 * i, Z + 2, level));
        }
        buildings = buildings.with(new Building(BuildingKind.FACTORY, X + 8, Z + 2, level)).with(new Building(BuildingKind.FACTORY, X + 1, Z + 9, level));
        return new City(0, 0, people, city.roads(), buildings);
    }

    /** Las colas dependen de los carriles y de quien manda en el cruce. */
    @Test
    void crossingsHoldPeopleUp() {
        City city = busy(700);
        Road west = Lanes.road(city.roads(), NODE, WEST);
        Road north = Lanes.road(city.roads(), NODE, SOUTH);
        double lights = Traffic.of(city).fullness(west, true);
        assertTrue(lights > 0.5, "cola " + lights);
        City signs = city.cross(NODE, Crossing.NORMAL.with(SOUTH, Crossing.Sign.STOP).with(NORTH, Crossing.Sign.STOP));
        assertTrue(Traffic.of(signs).fullness(west, true) < lights - 0.05);
        assertTrue(Traffic.of(signs).fullness(north, false) > Traffic.of(city).fullness(north, false));
        // Todos por un solo carril: se llena mas.
        Set<Integer> one = city.roads().links(NODE).stream().filter(link -> Lanes.fromArm(link) != WEST || Lanes.fromLane(link) == 1).collect(Collectors.toSet());
        assertTrue(Traffic.of(city.cross(NODE, Crossing.NORMAL.withLinks(one))).fullness(west, true) > lights + 0.1);
        Traffic traffic = Traffic.of(city);
        assertTrue(traffic.turning(west, true, EAST) > 0 && traffic.turning(west, true, SOUTH) > 0);
        assertEquals(0, traffic.turning(west, true, NORTH));
        assertEquals(Map.of(), Crossing.unpack(List.of()));
    }
}
