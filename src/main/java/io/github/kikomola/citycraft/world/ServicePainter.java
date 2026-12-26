package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.Landscape;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Los edificios publicos. */
public final class ServicePainter extends Lot {
    /** Donde esta la boca de la chimenea de la incineradora, y su altura. */
    public static final double FLUE_U = 19.5;
    public static final double FLUE_V = 19.5;
    public static final int FLUE = 26;

    private static final Block[] RUBBISH = {Blocks.BROWN_TERRACOTTA, Blocks.ROOTED_DIRT, Blocks.LIGHT_GRAY_CONCRETE_POWDER, Blocks.GRAY_TERRACOTTA, Blocks.CYAN_TERRACOTTA,
            Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.PODZOL, Blocks.GREEN_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.COARSE_DIRT};
    private static final Block[] BALES = {Blocks.BLUE_CONCRETE_POWDER, Blocks.YELLOW_CONCRETE_POWDER, Blocks.GREEN_CONCRETE_POWDER, Blocks.LIGHT_GRAY_CONCRETE_POWDER};

    private ServicePainter(Canvas canvas, Building building) {
        super(canvas, building);
    }

    static void paint(Canvas canvas, Building building, Landscape landscape) {
        ServicePainter painter = new ServicePainter(canvas, building);
        switch (building.kind()) {
            case LANDFILL -> painter.landfill(landscape.stage(building));
            case RECYCLER -> painter.recycler();
            case INCINERATOR -> painter.incinerator();
            default -> throw new IllegalArgumentException(building.kind().id());
        }
    }

    private static int mix(int u, int y, int v) {
        int hash = (u * 73_428_767 ^ y * 91_231_331 ^ v * 19_349_663) * 0x5BD1E995;
        return Math.floorMod(hash >>> 13, 10);
    }

    /** Un solar vallado con montones de basura que crecen segun se llena. Mide 32 por 32. */
    private void landfill(int stage) {
        for (int u = 0; u < width; u++) {
            for (int v = 0; v < depth; v++) {
                set(u, -1, v, mix(u, 0, v) < 8 ? Blocks.COARSE_DIRT : mix(u, 0, v) < 9 ? Blocks.ROOTED_DIRT : Blocks.GRAVEL);
            }
        }
        // El camino de los camiones: entra, y rodea los montones
        box(13, -1, 0, 18, -1, 8, Blocks.GRAY_CONCRETE);
        box(2, -1, 7, 29, -1, 9, Blocks.GRAY_CONCRETE);
        // La valla, abierta en la entrada
        for (int u = 0; u < width; u++) {
            if (u < 13 || u > 18) {
                fence(u, 0);
            }
            fence(u, depth - 1);
        }
        for (int v = 1; v < depth - 1; v++) {
            fence(0, v);
            fence(width - 1, v);
        }
        // La caseta y la bascula
        walls(3, 0, 2, 9, 3, 5, Blocks.WHITE_TERRACOTTA, 4, 2);
        box(2, 4, 1, 10, 4, 6, Blocks.GREEN_TERRACOTTA);
        box(14, -1, 3, 17, -1, 5, Blocks.IRON_BLOCK);
        // Tres montones, que acaban por juntarse
        double grown = 0.45 + 0.55 * stage / 6;
        heap(9, 20, 8.5 * grown, 10 * grown);
        heap(22, 18, 7.5 * grown, 8 * grown);
        heap(20, 25, 8.5 * grown, 12 * grown);
        // Una excavadora
        box(26, 0, 11, 28, 1, 14, Blocks.YELLOW_CONCRETE);
        box(26, 2, 12, 28, 3, 13, Blocks.BLACK_STAINED_GLASS);
        box(25, 0, 10, 29, 0, 10, Blocks.IRON_BLOCK);
    }

    private void fence(int u, int v) {
        set(u, 0, v, Blocks.STONE_BRICKS);
        box(u, 1, v, u, 1, v, (u + v) % 4 == 0 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.GREEN_STAINED_GLASS);
    }

    private void heap(double centerU, double centerV, double radius, double height) {
        for (int u = 1; u < width - 1; u++) {
            for (int v = 10; v < depth - 1; v++) {
                double part = 1 - Math.hypot(u - centerU, v - centerV) / radius;
                int top = (int) Math.round(Math.min(1, part * 1.35) * height + mix(u, 5, v) * 0.08 - 0.4);
                for (int y = 0; y < top; y++) {
                    set(u, y, v, RUBBISH[mix(u, y, v)]);
                }
            }
        }
    }

    /** Una nave verde con placas solares, y las balas de cada color fuera. Mide 24 por 24. */
    private void recycler() {
        box(0, -1, 0, 23, -1, 23, Blocks.LIGHT_GRAY_CONCRETE);
        box(1, -1, 0, 5, -1, 22, Blocks.GRAY_CONCRETE);
        walls(7, 0, 4, 22, 8, 17, Blocks.WHITE_CONCRETE, 9, 3);
        box(7, 6, 4, 22, 8, 4, Blocks.GREEN_CONCRETE);
        box(7, 6, 17, 22, 8, 17, Blocks.GREEN_CONCRETE);
        box(7, 6, 5, 7, 8, 16, Blocks.GREEN_CONCRETE);
        box(22, 6, 5, 22, 8, 16, Blocks.GREEN_CONCRETE);
        for (int gate : new int[] {9, 14}) {
            box(gate, 0, 4, gate + 3, 4, 4, Blocks.LIGHT_GRAY_TERRACOTTA);
        }
        box(7, 9, 4, 22, 9, 17, Blocks.LIME_TERRACOTTA);
        // Placas solares en filas
        for (int v = 6; v <= 15; v += 3) {
            box(9, 10, v, 20, 10, v + 1, Blocks.BLUE_STAINED_GLASS);
            box(9, 9, v, 20, 9, v + 1, Blocks.BLUE_TERRACOTTA);
        }
        // Las oficinas
        walls(17, 0, 1, 22, 4, 4, Blocks.QUARTZ_BLOCK, 5, 5);
        box(17, 5, 1, 22, 5, 3, Blocks.SMOOTH_STONE);
        // Una bala de cada cosa
        for (int i = 0; i < 4; i++) {
            int u = 7 + i * 4;
            box(u, 0, 19, u + 2, 1, 21, BALES[i]);
            box(u, 2, 19, u + 1, 2, 20, BALES[i]);
        }
        tree(2, 21, 3);
        for (int v = 5; v < 19; v++) {
            leaf(0, 0, v, Blocks.AZALEA_LEAVES);
        }
    }

    /** El foso donde descargan los camiones, la nave de los hornos y la chimenea. Mide 24 por 24. */
    private void incinerator() {
        box(0, -1, 0, 23, -1, 23, Blocks.GRAY_CONCRETE);
        // Foso
        walls(2, 0, 3, 12, 6, 9, Blocks.LIGHT_GRAY_CONCRETE, 7, 11);
        for (int gate : new int[] {3, 8}) {
            box(gate, 0, 3, gate + 3, 3, 3, Blocks.BLACK_CONCRETE);
            box(gate, 4, 3, gate + 3, 4, 3, Blocks.YELLOW_CONCRETE);
        }
        box(2, 7, 3, 12, 7, 9, Blocks.GRAY_TERRACOTTA);
        // Hornos
        walls(4, 0, 10, 16, 13, 21, Blocks.IRON_BLOCK, 7, 2);
        box(4, 13, 10, 16, 13, 21, Blocks.ORANGE_TERRACOTTA);
        box(4, 14, 10, 16, 14, 21, Blocks.LIGHT_GRAY_CONCRETE);
        for (int u = 6; u <= 14; u += 4) {
            box(u, 15, 12, u + 1, 15, 19, Blocks.GRAY_CONCRETE);
        }
        // Chimenea, con las franjas de aviso arriba
        for (int y = 0; y < FLUE; y++) {
            Block block = y < FLUE - 6 ? Blocks.LIGHT_GRAY_CONCRETE : y / 2 % 2 == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE;
            box(18, y, 18, 21, y, 21, block);
            box(19, y, 19, 20, y, 20, Blocks.BLACK_CONCRETE);
        }
        box(17, 8, 19, 17, 9, 20, Blocks.LIGHT_GRAY_CONCRETE);
        // Transformador y contenedores
        box(18, 0, 10, 21, 2, 13, Blocks.IRON_BLOCK);
        for (int u = 18; u <= 20; u += 2) {
            box(u, 3, 11, u, 4, 11, Blocks.WAXED_COPPER_BLOCK);
        }
        box(16, 0, 3, 18, 1, 7, Blocks.GREEN_CONCRETE);
        box(20, 0, 3, 22, 1, 7, Blocks.GREEN_CONCRETE);
    }
}
