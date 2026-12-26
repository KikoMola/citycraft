package io.github.kikomola.citycraft.world;

import java.util.Set;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.Grid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Un solar en el que se dibuja como si la calle quedara siempre delante: {@code u} va a lo largo de ella, {@code v} hacia
 * el fondo e {@code y} desde el suelo. Solo con bloques que no miran a ningun lado.
 */
abstract class Lot {
    /** Los cristales: de noche se encienden, y en un edificio abandonado estan tapiados o rotos. */
    static final Set<Block> PANES = Set.of(Blocks.GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.BLUE_STAINED_GLASS, Blocks.CYAN_STAINED_GLASS, Blocks.GREEN_STAINED_GLASS,
            Blocks.LIGHT_GRAY_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS, Blocks.PURPLE_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS, Blocks.RED_STAINED_GLASS);

    final Canvas canvas;
    final Building building;
    /** Lo que mide el solar en bloques, a lo largo de la calle y de fondo. */
    final int width;
    final int depth;

    Lot(Canvas canvas, Building building) {
        this.canvas = canvas;
        this.building = building;
        this.width = building.kind().width * Grid.CELL;
        this.depth = building.kind().depth * Grid.CELL;
    }

    /** Cuatro paredes con ventanas, y un suelo por dentro arriba para que no se vea hueco. @param floor de cuanto en cuanto hay planta; @param gap de cuanto en cuanto falta una ventana */
    final void walls(int u0, int y0, int v0, int u1, int y1, int v1, Block wall, int floor, int gap) {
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
    final void rim(int u0, int y, int v0, int u1, int v1, Block block) {
        box(u0, y, v0, u1, y, v0, block);
        box(u0, y, v1, u1, y, v1, block);
        box(u0, y, v0, u0, y, v1, block);
        box(u1, y, v0, u1, y, v1, block);
    }

    final void tree(int u, int v, int height) {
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

    final void box(int u0, int y0, int v0, int u1, int y1, int v1, Block block) {
        for (int u = u0; u <= u1; u++) {
            for (int y = y0; y <= y1; y++) {
                for (int v = v0; v <= v1; v++) {
                    set(u, y, v, block);
                }
            }
        }
    }

    /** Un seto bajo. */
    final void low(int u0, int v0, int u1, int v1) {
        for (int u = u0; u <= u1; u++) {
            for (int v = v0; v <= v1; v++) {
                leaf(u, 0, v, Blocks.AZALEA_LEAVES);
            }
        }
    }

    /** Un cilindro. */
    final void round(double centerU, int y0, double centerV, double radius, int y1, Block block) {
        for (int u = (int) Math.floor(centerU - radius); u <= centerU + radius; u++) {
            for (int v = (int) Math.floor(centerV - radius); v <= centerV + radius; v++) {
                if (Math.hypot(u - centerU, v - centerV) <= radius) {
                    box(u, y0, v, u, y1, v, block);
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

    final void leaf(int u, int y, int v, Block leaves) {
        if (u >= 0 && u < width && v >= 0 && v < depth && !building.abandoned() && building.level() + 1 + y < Canvas.HEIGHT) {
            canvas.leaf(worldX(u, v), building.level() + 1 + y, worldZ(u, v), leaves);
        }
    }

    final void set(int u, int y, int v, Block block) {
        if (block == Blocks.AZALEA_LEAVES) {
            leaf(u, y, v, block);
            return;
        }
        if (building.level() + 1 + y >= Canvas.HEIGHT) {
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
        if (PANES.contains(block)) {
            return chance < 3 ? Blocks.SPRUCE_PLANKS : Blocks.BLACK_CONCRETE;
        }
        return chance == 0 && block != Blocks.OAK_LOG ? Blocks.MOSSY_COBBLESTONE : block;
    }
}
