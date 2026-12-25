package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.Road;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;

/** Los edificios, los postes y las farolas en bloques. */
public final class WorksPainter {
    /** Altura del eje de las aspas y de la boca de las chimeneas sobre el solar, y del brazo de un poste sobre el suelo. */
    public static final int HUB = 23;
    public static final int CHIMNEY = 24;
    public static final int ARM = 9;

    private final Landscape landscape;

    WorksPainter(Landscape landscape) {
        this.landscape = landscape;
    }

    void building(Canvas canvas, Building building) {
        int x = building.x() * Grid.CELL;
        int y = building.level() + 1;
        int z = building.z() * Grid.CELL;
        switch (building.kind()) {
            case WIND -> wind(canvas, x, y, z);
            case COAL -> coal(canvas, x, y, z);
        }
    }

    private static void wind(Canvas canvas, int x, int y, int z) {
        box(canvas, x + 2, y - 1, z + 2, x + 5, y, z + 5, Blocks.LIGHT_GRAY_CONCRETE);
        box(canvas, x + 3, y + 1, z + 3, x + 4, y + HUB, z + 4, Blocks.WHITE_CONCRETE);
        box(canvas, x + 3, y + HUB - 1, z + 2, x + 4, y + HUB, z + 5, Blocks.WHITE_CONCRETE);
    }

    /** Nave de calderas, torre de refrigeracion, dos chimeneas y el monton de carbon. Mide 32 por 24. */
    private static void coal(Canvas canvas, int x, int y, int z) {
        // Nave baja y sala de calderas
        hall(canvas, x + 2, y, z + 3, 15, 11, 8, Blocks.BRICKS);
        hall(canvas, x + 2, y, z + 15, 11, 7, 12, Blocks.IRON_BLOCK);
        // Chimeneas, con las franjas de aviso arriba
        for (int cx : new int[] {x + 15, x + 20}) {
            for (int dy = 0; dy < CHIMNEY; dy++) {
                Block block = dy < CHIMNEY - 6 ? Blocks.BRICKS : dy / 2 % 2 == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE;
                ring(canvas, cx + 1, y + dy, z + 19, 1.5, 0.6, block);
            }
        }
        // Torre de refrigeracion: se estrecha hacia la mitad
        for (int dy = 0; dy < 16; dy++) {
            double radius = 4.4 + 1.6 * Math.pow((dy - 10) / 10.0, 2);
            ring(canvas, x + 24.5, y + dy, z + 7.5, radius, 1.4, Blocks.LIGHT_GRAY_CONCRETE);
        }
        // Carbon
        for (int dx = 0; dx < 8; dx++) {
            for (int dz = 0; dz < 7; dz++) {
                int height = (int) Math.round(3.4 - Math.hypot(dx - 3.5, dz - 3) * 0.75);
                for (int dy = 0; dy < height; dy++) {
                    canvas.set(x + 23 + dx, y + dy, z + 16 + dz, Blocks.COAL_BLOCK.defaultBlockState());
                }
            }
        }
    }

    /** Una nave con ventanas y tejado de lucernarios. */
    private static void hall(Canvas canvas, int x, int y, int z, int width, int depth, int height, Block walls) {
        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < depth; dz++) {
                boolean corner = (dx == 0 || dx == width - 1) && (dz == 0 || dz == depth - 1);
                boolean wall = dx == 0 || dx == width - 1 || dz == 0 || dz == depth - 1;
                for (int dy = 0; dy < height && wall; dy++) {
                    boolean window = !corner && dy % 4 == 2 && (dx + dz) % 3 != 0;
                    canvas.set(x + dx, y + dy, z + dz, (window ? Blocks.YELLOW_STAINED_GLASS : walls).defaultBlockState());
                }
                boolean skylight = !wall && dx % 4 == 2;
                canvas.set(x + dx, y + height, z + dz, (skylight ? Blocks.LIGHT_BLUE_STAINED_GLASS : wall ? Blocks.SMOOTH_STONE_SLAB : Blocks.GRAY_CONCRETE).defaultBlockState());
            }
        }
    }

    private static void box(Canvas canvas, int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    canvas.set(x, y, z, block.defaultBlockState());
                }
            }
        }
    }

    private static void ring(Canvas canvas, double centerX, int y, double centerZ, double radius, double thickness, Block block) {
        for (int x = (int) Math.floor(centerX - radius); x <= centerX + radius; x++) {
            for (int z = (int) Math.floor(centerZ - radius); z <= centerZ + radius; z++) {
                double distance = Math.hypot(x - centerX, z - centerZ);
                if (distance <= radius && distance > radius - thickness) {
                    canvas.set(x, y, z, block.defaultBlockState());
                }
            }
        }
    }

    void pylon(Canvas canvas, int node) {
        int x = (int) Grid.center(Road.nodeX(node));
        int z = (int) Grid.center(Road.nodeZ(node));
        int y = landscape.column(x, z).ground() + 1;
        for (int dy = 0; dy <= ARM; dy++) {
            canvas.set(x, y + dy, z, Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
        }
        boolean alongX = landscape.isArmAlongX(node);
        for (int side = -2; side <= 2; side++) {
            if (side != 0) {
                canvas.set(x + (alongX ? side : 0), y + ARM - 1, z + (alongX ? 0 : side), Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
            }
        }
    }

    void lamp(Canvas canvas, Landscape.Lamp lamp) {
        int y = (landscape.column(lamp.x(), lamp.z()).deck() + 1) / 2;
        for (int dy = 0; dy < 3; dy++) {
            canvas.set(lamp.x(), y + dy, lamp.z(), Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
        }
        canvas.set(lamp.x(), y + 3, lamp.z(), Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, lamp.lit()));
    }
}
