package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.Grid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Los edificios que crecen en las zonas. Se dibujan como si la calle quedara siempre delante: {@code u} va a lo largo de
 * ella, {@code v} hacia el fondo del solar e {@code y} desde el suelo. Solo con bloques que no miran a ningun lado.
 */
final class ZonePainter {
    private static final Block[] WALLS = {Blocks.WHITE_TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.BRICKS, Blocks.LIGHT_GRAY_TERRACOTTA};
    private static final Block[] ROOFS = {Blocks.BRICKS, Blocks.DEEPSLATE_TILES, Blocks.DARK_OAK_PLANKS, Blocks.RED_TERRACOTTA};
    private static final Block[] AWNINGS = {Blocks.RED_WOOL, Blocks.GREEN_WOOL, Blocks.BLUE_WOOL, Blocks.ORANGE_WOOL};

    private final Canvas canvas;
    private final Building building;
    /** Lo que mide el solar en bloques, a lo largo de la calle y de fondo. */
    private final int width;
    private final int depth;
    /** Para que no todas las casas sean del mismo color. */
    private final int look;

    private ZonePainter(Canvas canvas, Building building) {
        this.canvas = canvas;
        this.building = building;
        this.width = building.kind().width * Grid.CELL;
        this.depth = building.kind().depth * Grid.CELL;
        this.look = Math.floorMod(building.x() * 7 + building.z() * 13, 4);
    }

    static void paint(Canvas canvas, Building building) {
        ZonePainter painter = new ZonePainter(canvas, building);
        switch (building.kind()) {
            case HOUSE -> painter.house();
            case APARTMENTS -> painter.apartments();
            case SHOP -> painter.shop();
            case STORE -> painter.store();
            case FACTORY -> painter.factory();
            default -> throw new IllegalArgumentException(building.kind().id());
        }
    }

    /** Dos plantas, tejado a dos aguas, camino de entrada y jardin detras. Mide 8 por 16. */
    private void house() {
        box(0, -1, 0, 7, -1, 15, Blocks.GRASS_BLOCK);
        box(3, -1, 0, 4, -1, 2, Blocks.STONE_BRICKS);
        walls(1, 0, 3, 6, 6, 9, WALLS[look], 3, 2);
        box(3, 0, 3, 3, 1, 3, Blocks.DARK_OAK_PLANKS);
        // El tejado sube un bloque por fila desde los dos lados.
        for (int step = 0; step < 4; step++) {
            for (int v = 2; v <= 10; v++) {
                if (v > 2 && v < 10) {
                    box(step, 6, v, 7 - step, 5 + step, v, WALLS[look]);
                }
                set(step, 6 + step, v, ROOFS[look]);
                set(7 - step, 6 + step, v, ROOFS[look]);
            }
        }
        box(1, 6, 3, 6, 6, 3, WALLS[look]);
        box(1, 6, 9, 6, 6, 9, WALLS[look]);
        box(2, 7, 3, 5, 7, 3, WALLS[look]);
        box(2, 7, 9, 5, 7, 9, WALLS[look]);
        box(3, 8, 3, 4, 8, 3, WALLS[look]);
        box(3, 8, 9, 4, 8, 9, WALLS[look]);
        box(5, 7, 7, 5, 10, 7, Blocks.STONE_BRICKS);
        // Setos y un arbol
        for (int v = 11; v < 16; v++) {
            leaf(0, 0, v, Blocks.AZALEA_LEAVES);
            leaf(7, 0, v, Blocks.AZALEA_LEAVES);
        }
        box(1, 0, 15, 6, 0, 15, Blocks.AZALEA_LEAVES);
        tree(look % 2 == 0 ? 2 : 5, 13, 3);
    }

    /** Seis plantas con balcones corridos y jardin alrededor. Mide 16 por 16. */
    private void apartments() {
        box(0, -1, 0, 15, -1, 15, Blocks.GRASS_BLOCK);
        box(6, -1, 0, 9, -1, 2, Blocks.SMOOTH_STONE);
        Block wall = look % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.ORANGE_TERRACOTTA;
        walls(1, 0, 3, 14, 23, 12, wall, 4, 2);
        box(6, 0, 3, 9, 2, 3, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(5, 3, 2, 10, 3, 2, Blocks.SMOOTH_STONE_SLAB);
        for (int floor = 4; floor < 24; floor += 4) {
            for (int u : new int[] {2, 10}) {
                box(u, floor - 1, 2, u + 3, floor - 1, 2, Blocks.SMOOTH_STONE);
                box(u, floor, 2, u + 3, floor, 2, Blocks.LIGHT_BLUE_STAINED_GLASS);
            }
            box(1, floor - 1, 3, 14, floor - 1, 3, Blocks.SMOOTH_STONE);
            box(1, floor - 1, 12, 14, floor - 1, 12, Blocks.SMOOTH_STONE);
        }
        box(1, 24, 3, 14, 24, 12, Blocks.SMOOTH_STONE);
        rim(1, 25, 3, 14, 12, wall);
        box(3, 25, 5, 5, 27, 7, Blocks.LIGHT_GRAY_CONCRETE);
        box(10, 25, 8, 12, 25, 10, Blocks.IRON_BLOCK);
        tree(2, 14, 3);
        tree(13, 14, 4);
        for (int u = 0; u < 16; u++) {
            if (u < 5 || u > 10) {
                leaf(u, 0, 0, Blocks.AZALEA_LEAVES);
            }
        }
    }

    /** Un escaparate con toldo a rayas y un patio detras. Mide 8 por 16. */
    private void shop() {
        box(0, -1, 0, 7, -1, 15, Blocks.SMOOTH_STONE);
        Block wall = look % 2 == 0 ? Blocks.BRICKS : Blocks.YELLOW_TERRACOTTA;
        walls(0, 0, 2, 7, 7, 11, wall, 4, 5);
        box(1, 0, 2, 6, 2, 2, Blocks.GLASS);
        box(3, 0, 2, 4, 1, 2, Blocks.DARK_OAK_PLANKS);
        for (int u = 0; u < 8; u++) {
            set(u, 3, 1, u % 2 == 0 ? AWNINGS[look] : Blocks.WHITE_WOOL);
            set(u, 3, 2, u % 2 == 0 ? AWNINGS[look] : Blocks.WHITE_WOOL);
        }
        box(0, 8, 2, 7, 8, 11, Blocks.GRAY_CONCRETE);
        rim(0, 9, 2, 7, 11, Blocks.SMOOTH_STONE_SLAB);
        // El rotulo
        box(1, 9, 2, 6, 10, 2, AWNINGS[look]);
        box(4, 9, 8, 5, 9, 9, Blocks.IRON_BLOCK);
        // Cajas en el patio
        box(1, 0, 13, 2, 0, 14, Blocks.BARREL);
        set(1, 1, 13, Blocks.BARREL);
        box(5, 0, 13, 6, 0, 13, Blocks.OAK_PLANKS);
    }

    /** Una torre de cristal sobre dos plantas de tiendas. Mide 16 por 16. */
    private void store() {
        box(0, -1, 0, 15, -1, 15, Blocks.POLISHED_ANDESITE);
        walls(0, 0, 1, 15, 6, 14, Blocks.QUARTZ_BLOCK, 4, 5);
        box(1, 0, 1, 14, 2, 1, Blocks.GLASS);
        box(6, 0, 1, 9, 2, 1, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(0, 3, 0, 15, 3, 1, look % 2 == 0 ? Blocks.CYAN_CONCRETE : Blocks.MAGENTA_CONCRETE);
        box(0, 7, 1, 15, 7, 14, Blocks.SMOOTH_STONE);
        for (int y = 8; y <= 34; y++) {
            boolean slab = y % 4 == 3;
            for (int u = 2; u <= 13; u++) {
                for (int v = 3; v <= 12; v++) {
                    if (u == 2 || u == 13 || v == 3 || v == 12) {
                        boolean post = (u == 2 || u == 13) && (v == 3 || v == 12);
                        set(u, y, v, slab || post ? Blocks.QUARTZ_BLOCK : look < 2 ? Blocks.BLUE_STAINED_GLASS : Blocks.CYAN_STAINED_GLASS);
                    } else if (slab) {
                        set(u, y, v, Blocks.SMOOTH_STONE);
                    } else if (u == 3 || u == 12 || v == 4 || v == 11) {
                        set(u, y, v, Blocks.LIGHT_BLUE_TERRACOTTA); // que no se vea el edificio hueco
                    }
                }
            }
        }
        box(2, 35, 3, 13, 35, 12, Blocks.SMOOTH_STONE);
        rim(2, 36, 3, 13, 12, Blocks.QUARTZ_BLOCK);
        box(5, 36, 6, 9, 37, 9, Blocks.LIGHT_GRAY_CONCRETE);
        box(11, 36, 10, 11, 41, 10, Blocks.IRON_BLOCK);
    }

    /** Nave con tejado en diente de sierra, chimenea y muelle de carga. Mide 24 por 16. */
    private void factory() {
        box(0, -1, 0, 23, -1, 15, Blocks.GRAY_CONCRETE);
        box(0, -1, 0, 23, -1, 0, Blocks.YELLOW_CONCRETE);
        Block wall = look % 2 == 0 ? Blocks.BRICKS : Blocks.LIGHT_GRAY_TERRACOTTA;
        walls(1, 0, 4, 16, 6, 14, wall, 5, 3);
        for (int gate : new int[] {3, 10}) {
            box(gate, 0, 4, gate + 3, 3, 4, Blocks.IRON_BLOCK);
        }
        for (int u = 1; u <= 16; u++) {
            int rise = 3 - (u - 1) % 4;
            for (int v = 4; v <= 14; v++) {
                boolean end = v == 4 || v == 14;
                for (int y = 7; y < 7 + rise; y++) {
                    if (end || (u - 1) % 4 == 0) {
                        set(u, y, v, end ? wall : Blocks.LIGHT_BLUE_STAINED_GLASS);
                    }
                }
                set(u, 7 + rise, v, Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        for (int y = 0; y < 17; y++) {
            Block brick = y < 14 ? Blocks.BRICKS : y == 15 ? Blocks.WHITE_CONCRETE : Blocks.RED_CONCRETE;
            box(18, y, 12, 20, y, 14, brick);
            set(19, y, 13, Blocks.BLACK_CONCRETE);
        }
        // Contenedores
        box(18, 0, 3, 19, 1, 8, Blocks.BLUE_CONCRETE);
        box(21, 0, 3, 22, 1, 8, Blocks.ORANGE_CONCRETE);
        box(18, 2, 4, 19, 3, 9, Blocks.GREEN_CONCRETE);
        box(21, 0, 10, 22, 0, 13, Blocks.BARREL);
    }

    // --- Piezas ---

    /** Cuatro paredes con ventanas, y un suelo por dentro arriba para que no se vea hueco. @param floor de cuanto en cuanto hay planta; @param gap de cuanto en cuanto falta una ventana */
    private void walls(int u0, int y0, int v0, int u1, int y1, int v1, Block wall, int floor, int gap) {
        for (int u = u0; u <= u1; u++) {
            for (int v = v0; v <= v1; v++) {
                boolean side = u == u0 || u == u1;
                boolean face = v == v0 || v == v1;
                for (int y = y0; y <= y1 && (side || face); y++) {
                    int row = (y - y0) % floor;
                    int along = side ? v - v0 : u - u0;
                    boolean window = !(side && face) && row >= 1 && row < floor - (floor > 3 ? 1 : 0) && along % (gap + 1) != 0;
                    set(u, y, v, window ? Blocks.LIGHT_BLUE_STAINED_GLASS : wall);
                }
                if (!side && !face) {
                    for (int y = y0; y <= y1; y++) {
                        // Un paso por detras del cristal, oscuro: parece un cuarto y no se ve el otro lado.
                        if (u == u0 + 1 || u == u1 - 1 || v == v0 + 1 || v == v1 - 1) {
                            set(u, y, v, Blocks.GRAY_TERRACOTTA);
                        }
                    }
                }
            }
        }
    }

    /** El borde de una azotea. */
    private void rim(int u0, int y, int v0, int u1, int v1, Block block) {
        box(u0, y, v0, u1, y, v0, block);
        box(u0, y, v1, u1, y, v1, block);
        box(u0, y, v0, u0, y, v1, block);
        box(u1, y, v0, u1, y, v1, block);
    }

    private void tree(int u, int v, int height) {
        box(u, 0, v, u, height - 1, v, Blocks.OAK_LOG);
        for (int du = -1; du <= 1; du++) {
            for (int dv = -1; dv <= 1; dv++) {
                for (int y = height - 1; y <= height + 1; y++) {
                    if (y <= height || du == 0 || dv == 0) {
                        leaf(u + du, y, v + dv, Blocks.OAK_LEAVES);
                    }
                }
            }
        }
    }

    private void box(int u0, int y0, int v0, int u1, int y1, int v1, Block block) {
        for (int u = u0; u <= u1; u++) {
            for (int y = y0; y <= y1; y++) {
                for (int v = v0; v <= v1; v++) {
                    set(u, y, v, block);
                }
            }
        }
    }

    private int worldX(int u, int v) {
        return building.x() * Grid.CELL + switch (building.facing()) {
            case 0, 2 -> u;
            case 1 -> depth - 1 - v;
            default -> v;
        };
    }

    private int worldZ(int u, int v) {
        return building.z() * Grid.CELL + switch (building.facing()) {
            case 0 -> v;
            case 2 -> depth - 1 - v;
            default -> u;
        };
    }

    private void leaf(int u, int y, int v, Block leaves) {
        if (u >= 0 && u < width && v >= 0 && v < depth && !building.abandoned()) {
            canvas.leaf(worldX(u, v), building.level() + 1 + y, worldZ(u, v), leaves);
        }
    }

    private void set(int u, int y, int v, Block block) {
        if (block == Blocks.AZALEA_LEAVES) {
            leaf(u, y, v, block);
            return;
        }
        int x = worldX(u, v);
        int z = worldZ(u, v);
        canvas.set(x, building.level() + 1 + y, z, (building.abandoned() ? worn(block, Math.floorMod(x * 31 + y * 17 + z * 7, 5)) : block).defaultBlockState());
    }

    /** Como queda un bloque de un edificio abandonado: ventanas tapiadas o rotas y jardines secos. */
    private static Block worn(Block block, int chance) {
        if (block == Blocks.GRASS_BLOCK) {
            return chance < 3 ? Blocks.COARSE_DIRT : Blocks.PODZOL;
        }
        if (block == Blocks.GLASS || block == Blocks.LIGHT_BLUE_STAINED_GLASS || block == Blocks.LIGHT_GRAY_STAINED_GLASS || block == Blocks.BLUE_STAINED_GLASS
                || block == Blocks.CYAN_STAINED_GLASS) {
            return chance < 3 ? Blocks.SPRUCE_PLANKS : Blocks.BLACK_CONCRETE;
        }
        return chance == 0 && block != Blocks.OAK_LOG ? Blocks.MOSSY_COBBLESTONE : block;
    }
}
