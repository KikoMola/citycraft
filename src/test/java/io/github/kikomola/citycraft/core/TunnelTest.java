package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class TunnelTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int X = 40;
    private static final int Z = 40;

    private static City empty() {
        return new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
    }

    private static RoadOrder dig(RoadType type, int x, int z, int toX, int toZ) {
        return new RoadOrder(type, x, z, toX, toZ, false, false, true);
    }

    /** Baja en zanja, pasa por debajo de una avenida sin cruzarse con ella y vuelve a subir. */
    @Test
    void tunnelsGoUnderRoads() {
        City city = empty().build(PLAINS, new RoadOrder(RoadType.AVENUE, X + 8, Z - 6, X + 8, Z + 6, false));
        City dug = city.build(PLAINS, dig(RoadType.STREET, X, Z, X + 16, Z));
        assertNotSame(city, dug);
        RoadNetwork network = dug.roads();
        int under = Road.node(X + 8, Z) | Road.DOWN;
        assertTrue(network.hasNode(under));
        assertTrue(network.level(under) <= network.level(Road.node(X + 8, Z)) - RoadDraft.COVER);
        assertEquals(2, network.at(Road.node(X + 8, Z)).size(), "la avenida no tiene un cruce ahi");
        Landscape.Column column = new Landscape(PLAINS, dug).column((int) Grid.center(X + 8), (int) Grid.center(Z));
        assertNotNull(column.under());
        assertEquals(network.level(under), column.under().top());
        // En la zanja de la entrada no hay techo, y la calzada va por debajo del terreno.
        Landscape.Column trench = new Landscape(PLAINS, dug).column((int) Grid.center(X + 2), (int) Grid.center(Z));
        assertNull(trench.under());
        assertTrue(trench.ground() < PLAINS.groundY((int) Grid.center(X + 2), (int) Grid.center(Z)) - 1);
        assertEquals(network, RoadNetwork.unpack(network.packRoads(), network.packLevels()));
        // Se va por el de punta a punta.
        assertEquals(16, Traffic.route(network, List.of(Road.node(X, Z), Road.node(X + 16, Z))).legs().size() / 2);
    }

    @Test
    void shortTunnelsDoNotFit() {
        assertEquals(RoadDraft.Problem.SHORT, RoadDraft.of(PLAINS, empty(), dig(RoadType.STREET, X, Z, X + 5, Z)).problem());
        City avenue = empty().build(PLAINS, new RoadOrder(RoadType.AVENUE, X + 2, Z - 6, X + 2, Z + 6, false));
        assertNotNull(RoadDraft.of(PLAINS, avenue, dig(RoadType.STREET, X, Z, X + 16, Z)).problem());
    }

    /** Por debajo de los edificios si; por debajo de otro tunel, no. Y se quita entero. */
    @Test
    void tunnelsGoUnderBuildings() {
        int level = PLAINS.groundY((int) Grid.center(X + 8), (int) Grid.center(Z));
        City city = empty().with(RoadNetwork.EMPTY, Utilities.EMPTY.with(new Building(BuildingKind.FOUNTAIN, X + 7, Z, level)));
        City dug = city.build(PLAINS, dig(RoadType.STREET, X, Z, X + 16, Z));
        assertNotSame(city, dug);
        assertEquals(RoadDraft.Problem.BLOCKED, RoadDraft.of(PLAINS, dug, dig(RoadType.STREET, X + 8, Z - 9, X + 8, Z + 9)).problem());
        Road buried = dug.roads().roads().stream().filter(Road::isBuried).findFirst().orElseThrow();
        City gone = dug.demolish(buried.key());
        assertTrue(gone.roads().roads().stream().noneMatch(Road::isUnder));
        assertFalse(gone.roads().roads().isEmpty());
        assertSame(gone, gone.demolish(buried.key()));
    }

    /** Lo que se construye encima no lo toca, y por arriba se puede seguir trazando. */
    @Test
    void lifeGoesOnAbove() {
        City dug = empty().build(PLAINS, dig(RoadType.STREET, X, Z, X + 18, Z));
        City above = dug.build(PLAINS, new RoadOrder(RoadType.STREET, X + 9, Z - 6, X + 9, Z + 6, false));
        assertNotSame(dug, above);
        assertEquals(2, above.roads().at(Road.node(X + 9, Z)).size());
        assertNull(BuildingDraft.of(PLAINS, above, BuildingKind.FOUNTAIN, X + 10, Z, 0).problem());
    }

    /** Si hay una colina, la atraviesa: no sube por ella. */
    @Test
    void tunnelsCrossHills() {
        Terrain bay = new Terrain(MapKind.BAY, 3);
        int found = 0;
        for (int z = 4; z < 92 && found < 3; z += 4) {
            for (int x = 4; x < 60 && found < 3; x += 4) {
                int one = bay.groundY((int) Grid.center(x), (int) Grid.center(z));
                int middle = bay.groundY((int) Grid.center(x + 10), (int) Grid.center(z));
                int two = bay.groundY((int) Grid.center(x + 20), (int) Grid.center(z));
                if (middle < Math.max(one, two) + 12) {
                    continue;
                }
                RoadDraft draft = RoadDraft.of(bay, empty(), dig(RoadType.AVENUE, x, z, x + 20, z));
                if (draft.problem() == null) {
                    found++;
                    int highest = draft.levels().values().stream().mapToInt(Integer::intValue).max().orElseThrow();
                    assertTrue(highest <= Math.max(one, two) + 1, "sube a " + highest);
                }
            }
        }
        assertTrue(found > 0, "no hay colinas");
    }
}
