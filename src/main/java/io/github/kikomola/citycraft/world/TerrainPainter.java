package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Terrain;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** El terreno virgen en bloques: suelo, agua, hierba y arboles. */
final class TerrainPainter {
    /** Por debajo no hay nada: no se ve nunca. */
    private static final int FLOOR_Y = Terrain.MIN_Y - 4;
    /** Lo que sobresale la copa de un arbol. */
    private static final int CROWN = 3;
    private static final Block[] FLOWERS = {Blocks.DANDELION, Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER};

    private final Terrain terrain;

    TerrainPainter(Terrain terrain) {
        this.terrain = terrain;
    }

    void paint(Canvas canvas) {
        for (int x = canvas.pos.getMinBlockX(); x <= canvas.pos.getMaxBlockX(); x++) {
            for (int z = canvas.pos.getMinBlockZ(); z <= canvas.pos.getMaxBlockZ(); z++) {
                column(canvas, x, z);
            }
        }
        for (int gx = grove(canvas.pos.getMinBlockX() - CROWN); gx <= grove(canvas.pos.getMaxBlockX() + CROWN); gx++) {
            for (int gz = grove(canvas.pos.getMinBlockZ() - CROWN); gz <= grove(canvas.pos.getMaxBlockZ() + CROWN); gz++) {
                Terrain.Tree tree = terrain.tree(gx, gz);
                if (tree != null) {
                    tree(canvas, tree);
                }
            }
        }
    }

    private static int grove(int block) {
        return Math.floorDiv(block, Terrain.GROVE);
    }

    private void column(Canvas canvas, int x, int z) {
        int top = terrain.groundY(x, z);
        Terrain.Surface surface = terrain.surface(x, z);
        BlockState under = (switch (surface) {
            case GRASS -> Blocks.DIRT;
            case ROCK -> Blocks.STONE;
            case SAND, SEABED -> Blocks.SAND;
        }).defaultBlockState();
        canvas.set(x, FLOOR_Y, z, Blocks.BEDROCK.defaultBlockState());
        for (int y = FLOOR_Y + 1; y < top; y++) {
            canvas.set(x, y, z, y < top - 3 ? Blocks.STONE.defaultBlockState() : under);
        }
        double roll = terrain.scatter(x, z, 0);
        canvas.set(x, top, z, (switch (surface) {
            case GRASS -> Blocks.GRASS_BLOCK;
            case ROCK -> roll < 0.3 ? Blocks.ANDESITE : roll < 0.4 ? Blocks.COBBLESTONE : Blocks.STONE;
            case SAND -> Blocks.SAND;
            case SEABED -> roll < 0.12 ? Blocks.GRAVEL : Blocks.SAND;
        }).defaultBlockState());
        for (int y = top + 1; y <= Terrain.WATER_Y; y++) {
            canvas.set(x, y, z, Blocks.WATER.defaultBlockState());
        }
        if (surface == Terrain.Surface.GRASS) {
            // Las flores salen en corros: el mismo tipo en cada cuadro de 24 bloques.
            boolean meadow = terrain.scatter(x >> 3, z >> 3, 1) < 0.12;
            if (meadow && roll < 0.14) {
                canvas.set(x, top + 1, z, FLOWERS[(int) (terrain.scatter(Math.floorDiv(x, 24), Math.floorDiv(z, 24), 2) * FLOWERS.length)].defaultBlockState());
            } else if (roll > 0.94) {
                canvas.set(x, top + 1, z, Blocks.SHORT_GRASS.defaultBlockState());
            }
        }
    }

    // --- Arboles ---

    private void tree(Canvas canvas, Terrain.Tree tree) {
        int y = terrain.groundY(tree.x(), tree.z()) + 1;
        if (tree.species() == Terrain.Species.SPRUCE) {
            spruce(canvas, tree.x(), y, tree.z(), tree.size());
        } else {
            boolean birch = tree.species() == Terrain.Species.BIRCH;
            round(canvas, tree.x(), y, tree.z(), 4 + tree.size(), birch ? Blocks.BIRCH_LOG : Blocks.OAK_LOG,
                    birch ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES);
        }
    }

    private void round(Canvas canvas, int x, int y, int z, int height, Block log, Block leaves) {
        canvas.set(x, y - 1, z, Blocks.DIRT.defaultBlockState());
        for (int i = 0; i < height; i++) {
            canvas.set(x, y + i, z, log.defaultBlockState());
        }
        for (int dy = -2; dy <= 1; dy++) {
            int radius = dy < 0 ? 2 : 1;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    boolean corner = Math.abs(dx) == radius && Math.abs(dz) == radius;
                    if (!corner || dy == -2 && terrain.scatter(x + dx, z + dz, 3) < 0.5) {
                        canvas.leaf(x + dx, y + height - 1 + dy, z + dz, leaves);
                    }
                }
            }
        }
    }

    private static void spruce(Canvas canvas, int x, int y, int z, int size) {
        int height = 6 + size;
        canvas.set(x, y - 1, z, Blocks.DIRT.defaultBlockState());
        for (int i = 0; i < height; i++) {
            canvas.set(x, y + i, z, Blocks.SPRUCE_LOG.defaultBlockState());
        }
        canvas.leaf(x, y + height, z, Blocks.SPRUCE_LEAVES);
        for (int i = 2; i < height; i++) {
            int fromTop = height - i;
            int radius = fromTop <= 1 ? 1 : fromTop % 2 == 0 ? 1 : Math.min(3, 1 + fromTop / 3);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= radius + (radius > 1 ? 1 : 0)) {
                        canvas.leaf(x + dx, y + i, z + dz, Blocks.SPRUCE_LEAVES);
                    }
                }
            }
        }
    }
}
