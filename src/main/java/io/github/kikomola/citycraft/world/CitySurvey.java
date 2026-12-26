package io.github.kikomola.citycraft.world;

import java.util.ArrayList;
import java.util.List;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.Road;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lo que hace falta saber de los bloques de un chunk para alumbrarlo. Se calcula sin tocar el mundo, asi que vale tambien
 * para lo que queda lejos y se puede hacer en otro hilo.
 *
 * @param heights hasta donde llega lo mas alto de cada columna, por filas
 * @param windows los cristales que dan al aire
 * @param lamps   los bloques que dan luz
 */
public record CitySurvey(float[] heights, List<Window> windows, List<Lamp> lamps) {
    /** @param side la cara que da al aire: 0, norte; 1, este; 2, sur; 3, oeste */
    public record Window(int x, int y, int z, int side, Building building) {
    }

    public record Lamp(int x, int y, int z) {
    }

    private static final int[] DX = {0, 1, 0, -1};
    private static final int[] DZ = {-1, 0, 1, 0};

    public static CitySurvey of(Landscape landscape, int chunkX, int chunkZ) {
        Canvas.InMemory canvas = new Canvas.InMemory(new ChunkPos(chunkX, chunkZ));
        new TerrainPainter(landscape).paint(canvas);
        float[] heights = new float[256];
        List<Window> windows = new ArrayList<>();
        List<Lamp> lamps = new ArrayList<>();
        boolean built = !landscape.buildingsNear(chunkX, chunkZ).isEmpty();
        for (int i = 0; i < 256; i++) {
            int x = chunkX * 16 + i % 16;
            int z = chunkZ * 16 + i / 16;
            int y = Canvas.HEIGHT - 1;
            while (y > 0 && !casts(canvas.read(x, y, z))) {
                y--;
            }
            heights[i] = y + 1;
            Building building = built ? landscape.utilities().at(Road.node(Grid.cell(x), Grid.cell(z))) : null;
            for (int at = y; at > 50; at--) {
                BlockState state = canvas.read(x, at, z);
                if (state.is(Blocks.SEA_LANTERN) || state.is(Blocks.REDSTONE_LAMP) && state.getValue(RedstoneLampBlock.LIT)) {
                    lamps.add(new Lamp(x, at, z));
                } else if (building != null && !building.abandoned() && isWindow(state)) {
                    for (int side = 0; side < 4; side++) {
                        int nx = x + DX[side];
                        int nz = z + DZ[side];
                        if (canvas.contains(nx, nz) ? canvas.read(nx, at, nz).isAir() : true) {
                            windows.add(new Window(x, at, z, side, building));
                        }
                    }
                }
            }
        }
        return new CitySurvey(heights, windows, lamps);
    }

    /** Las flores y la hierba no dan sombra, ni el agua. */
    private static boolean casts(BlockState state) {
        return !state.isAir() && !state.is(Blocks.SHORT_GRASS) && !state.is(Blocks.WATER) && (state.blocksMotion() || state.is(Blocks.IRON_BARS));
    }

    private static boolean isWindow(BlockState state) {
        Block block = state.getBlock();
        return block == Blocks.LIGHT_BLUE_STAINED_GLASS || block == Blocks.BLUE_STAINED_GLASS || block == Blocks.CYAN_STAINED_GLASS || block == Blocks.GREEN_STAINED_GLASS
                || block == Blocks.LIGHT_GRAY_STAINED_GLASS || block == Blocks.GLASS || block == Blocks.YELLOW_STAINED_GLASS;
    }
}
