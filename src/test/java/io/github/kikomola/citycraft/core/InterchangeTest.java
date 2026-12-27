package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class InterchangeTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 6);
    private static final int X = 48;
    private static final int Z = 48;

    private static City empty() {
        return new City(0, 10_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
    }

    /** Un sitio llano en el que cabe con cualquier giro. */
    private static int[] room(Interchange kind) {
        for (int z = 16; z < 80; z += 4) {
            for (int x = 16; x < 80; x += 4) {
                boolean fits = true;
                for (int turn = 0; turn < 4 && fits; turn++) {
                    fits = kind.at(PLAINS, empty(), x, z, turn).problem() == null;
                }
                if (fits) {
                    return new int[] {x, z};
                }
            }
        }
        throw new AssertionError("no cabe: " + kind + " " + kind.at(PLAINS, empty(), X, Z, 0).problem());
    }

    /** Las puntas a las que se llega entrando por una. */
    private static Set<Integer> reached(RoadNetwork network, int from) {
        Set<Integer> ends = new HashSet<>();
        Set<List<Integer>> seen = new HashSet<>();
        Deque<List<Integer>> queue = new ArrayDeque<>();
        Road first = network.at(from).getFirst();
        queue.add(List.of(first.key(), first.start() == from ? 1 : 0));
        while (!queue.isEmpty()) {
            List<Integer> at = queue.poll();
            if (!seen.add(at)) {
                continue;
            }
            Road road = network.road(at.get(0));
            boolean forward = at.get(1) == 1;
            int node = forward ? road.end() : road.start();
            if (network.at(node).size() == 1) {
                ends.add(node);
                continue;
            }
            for (Road next : network.at(node)) {
                boolean onward = next.start() == node;
                if (next != road && Traffic.allows(next, onward) && Traffic.turns(network, road, forward, next, onward)) {
                    queue.add(List.of(next.key(), onward ? 1 : 0));
                }
            }
        }
        ends.remove(from);
        return ends;
    }

    /** Por todas las puntas se entra, y desde cada una se llega a todas las demas. */
    @ParameterizedTest
    @EnumSource
    void everyWayLeadsToEveryOther(Interchange kind) {
        int[] at = room(kind);
        for (int turn = 0; turn < 4; turn++) {
            City city = empty().interchange(PLAINS, kind, at[0], at[1], turn);
            RoadNetwork network = city.roads();
            Set<Integer> ends = new HashSet<>();
            network.roads().forEach(road -> {
                for (int node : new int[] {road.start(), road.end()}) {
                    if (network.at(node).size() == 1) {
                        ends.add(node);
                    }
                }
            });
            assertEquals(kind == Interchange.TRUMPET ? 3 : 4, ends.size(), kind + " " + turn);
            for (int end : ends) {
                Set<Integer> others = new HashSet<>(ends);
                others.remove(end);
                assertEquals(others, reached(network, end), kind + " girado " + turn + " desde " + (Road.nodeX(end) - at[0]) + "," + (Road.nodeZ(end) - at[1]));
            }
        }
    }

    /** Sobre una autopista que ya esta no se paga otra vez, y se ajusta a ella. */
    @Test
    void theyFitExistingHighways() {
        int[] at = room(Interchange.DIAMOND);
        City highway = empty().build(PLAINS, new RoadOrder(RoadType.HIGHWAY, at[0] - 7, at[1], at[0] + 7, at[1], false));
        assertEquals(1, Interchange.fit(highway.roads(), at[0], at[1], 0));
        assertEquals(3, Interchange.fit(highway.roads(), at[0], at[1], 3));
        Interchange.Draft draft = Interchange.DIAMOND.at(PLAINS, highway, at[0], at[1], 1);
        assertNull(draft.problem());
        assertTrue(draft.cost() < Interchange.DIAMOND.at(PLAINS, empty(), at[0], at[1], 1).cost());
        assertNotSame(highway, highway.interchange(PLAINS, Interchange.DIAMOND, at[0], at[1], 1));
        assertSame(highway, highway.interchange(PLAINS, Interchange.DIAMOND, 1, 1, 0));
        City poor = new City(0, 100, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
        assertEquals(RoadDraft.Problem.MONEY, Interchange.DIAMOND.at(PLAINS, poor, at[0], at[1], 0).problem());
    }
}
