package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

class RoundaboutTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int X = 40;
    private static final int Z = 30;
    private static final List<RoadType> TYPES = Stream.of(RoadType.values()).filter(type -> type.ring > 0).toList();

    /** Dos calles que se cruzan. */
    private static City cross(RoadType along, RoadType across) {
        City city = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).build(PLAINS, new RoadOrder(along, X - 10, Z, X + 10, Z, false))
                .build(PLAINS, new RoadOrder(across, X, Z - 10, X, Z + 10, false));
        assertEquals(4, city.roads().at(Road.node(X, Z)).size());
        return city;
    }

    @Test
    void theRingGoesRoundOnce() {
        for (RoadType type : TYPES) {
            Roundabout ring = new Roundabout(X, Z, type);
            List<Integer> nodes = ring.nodes();
            assertEquals(nodes.size(), new HashSet<>(nodes).size());
            assertTrue(nodes.containsAll(ring.ports()));
            assertEquals(nodes.size(), ring.roads().size());
            // En el sur se va hacia el este: contra las agujas del reloj.
            assertEquals(Road.node(X, Z + type.ring), nodes.getFirst());
            assertEquals(Road.node(X + 1, Z + type.ring), nodes.get(1));
            for (int node : nodes) {
                double away = ring.distance(Grid.center(Road.nodeX(node)), Grid.center(Road.nodeZ(node)));
                assertTrue(away > ring.inner() && away < ring.outer(), type + " " + away);
            }
        }
    }

    @Test
    void itReplacesACrossing() {
        for (RoadType type : TYPES) {
            City before = cross(RoadType.AVENUE, RoadType.STREET);
            City city = before.roundabout(PLAINS, type, X, Z);
            assertNotNull(city.roads().roundabouts().stream().findFirst().orElse(null), type.id());
            assertEquals(List.of(new Roundabout(X, Z, type)), city.roads().roundabouts());
            assertFalse(city.roads().hasNode(Road.node(X, Z)));
            assertEquals(before.money() - RoundaboutDraft.of(PLAINS, before, type, X, Z).cost(), city.money());
            for (int port : List.of(Road.node(X, Z - type.ring), Road.node(X + type.ring, Z))) {
                assertEquals(3, city.roads().at(port).size());
            }
            // Viaja y se guarda como cualquier carretera.
            assertEquals(city.roads(), RoadNetwork.unpack(city.roads().packRoads(), city.roads().packLevels()));
            assertEquals(city.roads().roundabouts(), RoadNetwork.unpack(city.roads().packRoads(), city.roads().packLevels()).roundabouts());
        }
    }

    @Test
    void itIsDemolishedWhole() {
        City before = cross(RoadType.STREET, RoadType.STREET);
        City city = before.roundabout(PLAINS, RoadType.ROUNDABOUT_FLOWERS, X, Z);
        Road any = city.roads().roundabouts().getFirst().roads().get(5);
        City after = city.demolish(any.key());
        assertTrue(after.roads().roads().stream().noneMatch(road -> road.type().ring > 0));
        assertEquals((before.money() - city.money()) / 2, after.money() - city.money());
    }

    @Test
    void streetsJoinItOnlyAtItsPorts() {
        City city = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).roundabout(PLAINS, RoadType.ROUNDABOUT_FLOWERS, X, Z);
        assertEquals(1, city.roads().roundabouts().size());
        assertSame(city, city.build(PLAINS, new RoadOrder(RoadType.STREET, X - 10, Z, X + 10, Z, false)), "no se cruza por en medio");
        assertSame(city, city.build(PLAINS, new RoadOrder(RoadType.STREET, X + 1, Z - 10, X + 1, Z - 2, false)), "ni se llega de lado");
        assertSame(city, city.build(PLAINS, new RoadOrder(RoadType.STREET, X - 10, Z, X + 10, Z, false, true)), "ni se pasa por encima");
        City joined = city.build(PLAINS, new RoadOrder(RoadType.STREET, X - 10, Z, X - 2, Z, false));
        assertEquals(3, joined.roads().at(Road.node(X - 2, Z)).size());
        assertEquals(Road.node(X - 2, Z), city.roads().snap(Grid.center(X - 2) + 9, Grid.center(Z) + 3));
        assertSame(joined, joined.roundabout(PLAINS, RoadType.ROUNDABOUT_TREES, X + 3, Z), "no caben dos juntas");
        assertSame(joined, joined.roundabout(PLAINS, RoadType.STREET, X + 20, Z), "una calle no es una rotonda");
    }

    @Test
    void nothingIsBuiltOnIt() {
        City city = cross(RoadType.STREET, RoadType.STREET).roundabout(PLAINS, RoadType.ROUNDABOUT_TREES, X, Z);
        assertSame(city, city.place(PLAINS, BuildingKind.WIND, X, Z));
        assertTrue(Zones.available(PLAINS, city.roads(), city.utilities()).stream()
                .noneMatch(cell -> city.roads().roundaboutAt(Grid.center(Road.nodeX(cell)), Grid.center(Road.nodeZ(cell)), 0) != null));
        City built = cross(RoadType.STREET, RoadType.STREET).place(PLAINS, BuildingKind.WIND, X + 1, Z + 1);
        assertSame(built, built.roundabout(PLAINS, RoadType.ROUNDABOUT_FLOWERS, X, Z), "ni tira lo que haya");
    }

    @Test
    void itIsRound() {
        City city = cross(RoadType.AVENUE, RoadType.STREET).roundabout(PLAINS, RoadType.ROUNDABOUT_FOUNTAIN, X, Z);
        Landscape landscape = new Landscape(PLAINS, city);
        Roundabout ring = city.roads().roundabouts().getFirst();
        for (int i = 0; i < 64; i++) {
            double angle = i * Math.PI / 32;
            for (double away : new double[] {ring.inner() + 1, ring.radius(), ring.outer() - 1}) {
                int x = (int) Math.floor(ring.centerX() + Math.cos(angle) * away);
                int z = (int) Math.floor(ring.centerZ() + Math.sin(angle) * away);
                assertEquals(Landscape.Paving.ASPHALT, landscape.column(x, z).paving());
            }
            Landscape.Column island = landscape.column((int) (ring.centerX() + Math.cos(angle) * 10), (int) (ring.centerZ() + Math.sin(angle) * 10));
            assertEquals(Landscape.Paving.VERGE, island.paving());
        }
    }

    @Test
    void itLetsMoreTrafficThroughThanLights() {
        City lights = cross(RoadType.AVENUE, RoadType.STREET);
        assertTrue(lights.roads().hasLights(Road.node(X, Z)));
        assertFalse(cross(RoadType.STREET, RoadType.STREET).roads().hasLights(Road.node(X, Z)));
        City round = lights.roundabout(PLAINS, RoadType.ROUNDABOUT_FOUNTAIN, X, Z);
        assertTrue(round.roads().roundabouts().getFirst().nodes().stream().noneMatch(round.roads()::hasLights));
        assertNull(round.roads().roundabout(round.roads().at(Road.node(X - 10, Z)).getFirst()));
    }

    /** Se da la vuelta en ella y se sale por cualquier entrada. */
    @Test
    void busesGoThroughIt() {
        City city = cross(RoadType.STREET, RoadType.STREET).roundabout(PLAINS, RoadType.ROUNDABOUT_OBELISK, X, Z);
        Traffic.Route route = Traffic.route(city.roads(), List.of(Road.node(X - 8, Z), Road.node(X, Z - 8), Road.node(X + 8, Z)));
        assertNotNull(route);
        assertTrue(route.legs().stream().anyMatch(leg -> leg.road().type().ring > 0));
        assertTrue(route.legs().stream().allMatch(leg -> Traffic.allows(leg.road(), leg.forward())));
    }
}
