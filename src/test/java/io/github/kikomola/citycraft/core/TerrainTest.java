package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.LongStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class TerrainTest {
    private static final long[] SEEDS = LongStream.concat(LongStream.range(0, 30), LongStream.of(-7, 123456789L, Long.MIN_VALUE)).toArray();

    @ParameterizedTest
    @EnumSource(MapKind.class)
    void sameSeedSameTerrain(MapKind kind) {
        Terrain one = new Terrain(kind, 42);
        Terrain two = new Terrain(kind, 42);
        Terrain other = new Terrain(kind, 43);
        int different = 0;
        // Recorridos al reves, para que no dependa del orden en que se pregunte.
        for (int i = 0; i < 4000; i++) {
            int x = i * 37 % 900 - 60;
            int z = i * 91 % 900 - 60;
            int back = 3999 - i;
            one.groundY(back * 37 % 900 - 60, back * 91 % 900 - 60);
            assertEquals(two.groundY(x, z), one.groundY(x, z));
            assertEquals(two.surface(x, z), one.surface(x, z));
            different += other.groundY(x, z) != one.groundY(x, z) ? 1 : 0;
        }
        assertTrue(different > 1000, "Otra semilla tiene que dar otro terreno");
        assertEquals(one.start(), two.start());
    }

    @Test
    void plainsAreFlat() {
        for (long seed : SEEDS) {
            Terrain.Survey survey = new Terrain(MapKind.PLAINS, seed).survey();
            assertTrue(survey.buildable() > 0.8, seed + ": " + survey);
            assertTrue(survey.highest() - Terrain.WATER_Y <= 7, seed + ": " + survey);
            assertTrue(survey.water() > 0.03 && survey.water() < 0.15, seed + ": " + survey);
        }
    }

    @Test
    void bayHasHillsAndSea() {
        for (long seed : SEEDS) {
            Terrain.Survey survey = new Terrain(MapKind.BAY, seed).survey();
            assertTrue(survey.buildable() > 0.35 && survey.buildable() < 0.8, seed + ": " + survey);
            assertTrue(survey.highest() - Terrain.WATER_Y >= 18, seed + ": " + survey);
            assertTrue(survey.water() > 0.12 && survey.water() < 0.45, seed + ": " + survey);
        }
    }

    @ParameterizedTest
    @EnumSource(MapKind.class)
    void startsOnGoodLand(MapKind kind) {
        for (long seed : SEEDS) {
            Terrain terrain = new Terrain(kind, seed);
            int start = terrain.start();
            int good = 0;
            for (int dz = -4; dz <= 4; dz++) {
                for (int dx = -4; dx <= 4; dx++) {
                    good += terrain.isBuildable(Grid.cellX(start) + dx, Grid.cellZ(start) + dz) ? 1 : 0;
                }
            }
            assertTrue(good >= 60, kind + " " + seed + ": " + good + " de 81");
        }
    }

    @ParameterizedTest
    @EnumSource(MapKind.class)
    void heightsStayInsideTheWorld(MapKind kind) {
        for (long seed : SEEDS) {
            Terrain terrain = new Terrain(kind, seed);
            for (int z = -400; z < 1200; z += 23) {
                for (int x = -400; x < 1200; x += 23) {
                    int y = terrain.groundY(x, z);
                    assertTrue(y >= Terrain.MIN_Y && y <= Terrain.MAX_Y);
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(MapKind.class)
    void treesStandOnGrass(MapKind kind) {
        Terrain terrain = new Terrain(kind, 5);
        int trees = 0;
        for (int gz = 0; gz < Grid.HOME * Grid.CELL / Terrain.GROVE; gz++) {
            for (int gx = 0; gx < Grid.HOME * Grid.CELL / Terrain.GROVE; gx++) {
                Terrain.Tree tree = terrain.tree(gx, gz);
                if (tree != null) {
                    trees++;
                    assertEquals(Terrain.Surface.GRASS, terrain.surface(tree.x(), tree.z()));
                    assertEquals(gx, Math.floorDiv(tree.x(), Terrain.GROVE));
                    assertEquals(gz, Math.floorDiv(tree.z(), Terrain.GROVE));
                }
            }
        }
        assertTrue(trees > 300, "arboles: " + trees);
    }

    @Test
    void mapsAreDifferent() {
        assertNotEquals(new Terrain(MapKind.PLAINS, 1).survey(), new Terrain(MapKind.BAY, 1).survey());
    }
}
