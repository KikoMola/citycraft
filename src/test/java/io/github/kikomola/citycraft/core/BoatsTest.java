package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.kikomola.citycraft.game.GameCodecs;
import com.mojang.serialization.JsonOps;

class BoatsTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final Terrain BAY = new Terrain(MapKind.BAY, 1);

    private static City empty() {
        return new City(0, 10_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).with(0, 10_000_000, 0, Budget.START.turn(0, 5_000));
    }

    /** Todos los sitios buenos de un mapa, separados. */
    private static List<Building> spots(Terrain terrain, City city, BuildingKind kind, int apart) {
        List<Building> found = new ArrayList<>();
        for (int x = 4; x < Grid.HOME; x += 4) {
            for (int z = 4; z < Grid.HOME; z += 4) {
                BuildingDraft draft = BuildingDraft.ashore(terrain, city, kind, Grid.center(x), Grid.center(z));
                if (draft.problem() == null && found.stream().allMatch(other -> Math.hypot(other.centerX() - draft.building().centerX(), other.centerZ() - draft.building().centerZ()) > apart * Grid.CELL)) {
                    found.add(draft.building());
                }
            }
        }
        return found;
    }

    private static City build(Terrain terrain, City city, Building building) {
        City now = city.place(terrain, building.kind(), building.x(), building.z(), building.facing());
        assertTrue(now != city);
        return now;
    }

    /** Un rio cruza el mapa entero, y fuera sigue. */
    @Test
    void riversLeadOutside() {
        for (Terrain terrain : List.of(PLAINS, BAY)) {
            int exits = 0;
            for (int x = Grid.MIN; x < Grid.MAX; x++) {
                for (int z = Grid.MIN; z < Grid.MAX; z++) {
                    if (terrain.waterway().outwards(x, z) >= 0) {
                        exits++;
                        assertTrue(terrain.waterway().beyond(Road.node(x, z), false).size() >= Waterway.BEYOND - 1);
                    }
                }
            }
            assertTrue(exits >= 4, "" + exits);
        }
    }

    @Test
    void piersFaceTheWater() {
        City city = empty();
        assertEquals(BuildingDraft.Problem.NO_SHORE, BuildingDraft.of(PLAINS, city, BuildingKind.FERRY_PIER, 2, 2, 0).problem());
        List<Building> piers = spots(PLAINS, city, BuildingKind.FERRY_PIER, 10);
        assertTrue(piers.size() >= 4, "" + piers.size());
        for (Building pier : piers) {
            int berth = Boats.berth(PLAINS, pier);
            assertTrue(PLAINS.waterway().isOpen(Road.nodeX(berth), Road.nodeZ(berth)));
            assertFalse(pier.covers(Road.nodeX(berth), Road.nodeZ(berth)));
            assertTrue(pier.covers(Road.nodeX(Boats.door(pier)), Road.nodeZ(Boats.door(pier))));
        }
        City small = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
        assertSame(small, small.place(PLAINS, BuildingKind.FERRY_PIER, piers.getFirst().x(), piers.getFirst().z(), piers.getFirst().facing()));
    }

    /** Una linea va solo por el agua, y sin sus muelles se queda parada. */
    @Test
    void ferriesFollowTheWater() {
        City city = empty();
        List<Building> piers = spots(BAY, city, BuildingKind.FERRY_PIER, 14).subList(0, 3);
        for (Building pier : piers) {
            city = build(BAY, city, pier);
        }
        City lined = city.addFerryLine(BAY, new Metro.Line(piers.stream().map(Building::key).toList()));
        assertEquals(1, lined.boats().lines().size());
        assertEquals(Accounts.of(city).transport() + 2 * Boats.FERRY_UPKEEP, Accounts.of(lined).transport());
        Metro.Route route = Boats.route(lined.utilities(), lined.boats().lines().getFirst());
        assertNotNull(route);
        assertEquals(3, route.stops().size());
        for (int i = 0; i < route.cells().size(); i++) {
            assertTrue(BAY.waterway().isOpen(Road.nodeX(route.cells().get(i)), Road.nodeZ(route.cells().get(i))));
            assertTrue(i == 0 || Span.length(route.cells().get(i - 1), route.cells().get(i)) < 1.5);
        }
        City two = lined.clear(piers.get(2).key());
        assertEquals(2, Boats.route(two.utilities(), two.boats().lines().getFirst()).stops().size());
        City one = two.clear(piers.get(0).key());
        assertNull(Boats.route(one.utilities(), one.boats().lines().getFirst()));
        assertEquals(0, Traffic.of(one).ferryRiders().getFirst());
        assertEquals(1, one.boats().calls(one.utilities()).size(), "y al que queda llega uno de fuera");
        assertEquals("Costa", lined.changeFerryLine(0, "Costa", 3, 4).boats().lines().getFirst().plan().name());
        assertTrue(lined.removeFerryLine(0).boats().lines().isEmpty());
        assertSame(city, city.addFerryLine(BAY, new Metro.Line(List.of(piers.get(0).key(), Road.node(2, 2)))));
        City read = GameCodecs.CITY.parse(JsonOps.INSTANCE, GameCodecs.CITY.encodeStart(JsonOps.INSTANCE, lined).getOrThrow()).getOrThrow();
        assertEquals(lined.boats(), read.boats());
    }

    /** Al rio solo llegan barcazas; al mar, barcos grandes, mientras no haya un puente por medio. */
    @Test
    void portsTakeWhatFits() {
        City inland = empty();
        for (Building port : spots(PLAINS, inland, BuildingKind.CARGO_PORT, 20)) {
            City city = build(PLAINS, inland, port);
            assertFalse(city.boats().takesShips(city.roads(), port.key()));
            Boats.Passage passage = city.boats().ports().get(port.key());
            assertEquals(Boats.berth(port), passage.in().getLast());
            assertEquals(Boats.berth(port), passage.out().getFirst());
        }
        int big = 0;
        for (Building port : spots(BAY, inland, BuildingKind.CARGO_PORT, 8)) {
            City city = build(BAY, inland, port);
            Boats.Passage passage = city.boats().ports().get(port.key());
            if (city.boats().takesShips(city.roads(), port.key())) {
                big++;
                int cell = passage.in().get(passage.in().size() / 2);
                Road bridge = Road.between(cell, Road.node(Road.nodeX(cell) + 1, Road.nodeZ(cell)), RoadType.STREET);
                assertFalse(city.boats().takesShips(RoadNetwork.EMPTY.with(List.of(bridge), java.util.Map.of(bridge.start(), 66, bridge.end(), 66)), port.key()));
            }
            City gone = city.clear(port.key());
            assertTrue(Freight.gates(gone).isEmpty());
        }
        assertTrue(big >= 2, "" + big);
    }
}
