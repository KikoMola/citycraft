package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Los edificios que crecen en las zonas. */
final class ZonePainter extends Lot {
    private static final Block[] WALLS = {Blocks.WHITE_TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.BRICKS, Blocks.LIGHT_GRAY_TERRACOTTA};
    private static final Block[] ROOFS = {Blocks.BRICKS, Blocks.DEEPSLATE_TILES, Blocks.DARK_OAK_PLANKS, Blocks.RED_TERRACOTTA};
    private static final Block[] AWNINGS = {Blocks.RED_WOOL, Blocks.GREEN_WOOL, Blocks.BLUE_WOOL, Blocks.ORANGE_WOOL};

    /** Para que no todas las casas sean del mismo color. */
    private final int look;
    private final int grade;

    private ZonePainter(Canvas canvas, Building building) {
        super(canvas, building);
        this.grade = building.grade();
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
        if (grade > 1) {
            // Porche, jardineras y camino de piedra buena
            box(2, 3, 1, 5, 3, 2, Blocks.SMOOTH_STONE_SLAB);
            box(2, 0, 1, 2, 2, 1, Blocks.STRIPPED_SPRUCE_WOOD);
            box(5, 0, 1, 5, 2, 1, Blocks.STRIPPED_SPRUCE_WOOD);
            box(3, -1, 0, 4, -1, 2, Blocks.POLISHED_ANDESITE);
            leaf(1, 0, 2, Blocks.FLOWERING_AZALEA_LEAVES);
            leaf(6, 0, 2, Blocks.FLOWERING_AZALEA_LEAVES);
        }
        if (grade > 2) {
            // Piscina, con su borde, y placas en el tejado
            int pool = look % 2 == 0 ? 4 : 1;
            box(pool, -1, 11, pool + 2, -1, 14, Blocks.SMOOTH_QUARTZ);
            box(pool, 0, 11, pool + 2, 0, 14, Blocks.AIR);
            box(pool + 1, -1, 12, pool + 1, -1, 13, Blocks.LIGHT_BLUE_CONCRETE);
            box(1, 8, 4, 1, 8, 6, Blocks.BLUE_STAINED_GLASS);
            box(2, 9, 4, 2, 9, 6, Blocks.BLUE_STAINED_GLASS);
        }
    }

    /** Seis plantas con balcones corridos y jardin alrededor. Mide 16 por 16. */
    private void apartments() {
        box(0, -1, 0, 15, -1, 15, Blocks.GRASS_BLOCK);
        box(6, -1, 0, 9, -1, 2, Blocks.SMOOTH_STONE);
        Block wall = grade == 3 ? look % 2 == 0 ? Blocks.QUARTZ_BLOCK : Blocks.SMOOTH_SANDSTONE : look % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.ORANGE_TERRACOTTA;
        // Seis plantas, y tres mas en cada nivel.
        int top = 12 * (grade + 1);
        walls(1, 0, 3, 14, top - 1, 12, wall, 4, 2);
        box(6, 0, 3, 9, 2, 3, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(5, 3, 2, 10, 3, 2, Blocks.SMOOTH_STONE_SLAB);
        for (int floor = 4; floor < top; floor += 4) {
            for (int u : new int[] {2, 10}) {
                box(u, floor - 1, 2, u + 3, floor - 1, 2, Blocks.SMOOTH_STONE);
                box(u, floor, 2, u + 3, floor, 2, Blocks.LIGHT_BLUE_STAINED_GLASS);
            }
            box(1, floor - 1, 3, 14, floor - 1, 3, Blocks.SMOOTH_STONE);
            box(1, floor - 1, 12, 14, floor - 1, 12, Blocks.SMOOTH_STONE);
        }
        box(1, top, 3, 14, top, 12, Blocks.SMOOTH_STONE);
        rim(1, top + 1, 3, 14, 12, wall);
        box(3, top + 1, 5, 5, top + 3, 7, Blocks.LIGHT_GRAY_CONCRETE);
        if (grade < 3) {
            box(10, top + 1, 8, 12, top + 1, 10, Blocks.IRON_BLOCK);
        } else {
            // Una terraza con jardin
            box(7, top, 4, 13, top, 11, Blocks.GRASS_BLOCK);
            for (int u = 8; u <= 12; u += 2) {
                leaf(u, top + 1, 10, Blocks.AZALEA_LEAVES);
                leaf(u, top + 1, 5, Blocks.FLOWERING_AZALEA_LEAVES);
            }
        }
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
        if (grade > 1) {
            // Un atico retranqueado, y en el nivel mas alto otro encima
            int roof = 9 + 4 * (grade - 1);
            walls(1, 9, 5, 6, roof - 1, 10, grade == 3 ? Blocks.QUARTZ_BLOCK : wall, 4, 2);
            box(1, roof, 5, 6, roof, 10, Blocks.GRAY_CONCRETE);
            rim(1, roof + 1, 5, 6, 10, AWNINGS[look]);
        }
    }

    /** Una torre de cristal sobre dos plantas de tiendas. Mide 16 por 16. */
    private void store() {
        box(0, -1, 0, 15, -1, 15, Blocks.POLISHED_ANDESITE);
        walls(0, 0, 1, 15, 6, 14, Blocks.QUARTZ_BLOCK, 4, 5);
        box(1, 0, 1, 14, 2, 1, Blocks.GLASS);
        box(6, 0, 1, 9, 2, 1, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(0, 3, 0, 15, 3, 1, look % 2 == 0 ? Blocks.CYAN_CONCRETE : Blocks.MAGENTA_CONCRETE);
        box(0, 7, 1, 15, 7, 14, Blocks.SMOOTH_STONE);
        // Siete plantas de cristal, y tres mas en cada nivel.
        int top = 23 + 12 * grade;
        for (int y = 8; y < top; y++) {
            boolean slab = y % 4 == 3;
            for (int u = 2; u <= 13; u++) {
                for (int v = 3; v <= 12; v++) {
                    if (u == 2 || u == 13 || v == 3 || v == 12) {
                        boolean post = (u == 2 || u == 13) && (v == 3 || v == 12);
                        set(u, y, v, slab || post ? Blocks.QUARTZ_BLOCK : grade == 3 ? Blocks.LIGHT_BLUE_STAINED_GLASS : look < 2 ? Blocks.BLUE_STAINED_GLASS : Blocks.CYAN_STAINED_GLASS);
                    } else if (slab) {
                        set(u, y, v, Blocks.SMOOTH_STONE);
                    } else if (u == 3 || u == 12 || v == 4 || v == 11) {
                        set(u, y, v, Blocks.LIGHT_BLUE_TERRACOTTA); // que no se vea el edificio hueco
                    }
                }
            }
        }
        box(2, top, 3, 13, top, 12, Blocks.SMOOTH_STONE);
        rim(2, top + 1, 3, 13, 12, Blocks.QUARTZ_BLOCK);
        box(5, top + 1, 6, 9, top + 2, 9, Blocks.LIGHT_GRAY_CONCRETE);
        box(11, top + 1, 10, 11, top + 6, 10, Blocks.IRON_BLOCK);
    }

    /** Nave con tejado en diente de sierra, chimenea y muelle de carga. Mide 24 por 16. */
    private void factory() {
        box(0, -1, 0, 23, -1, 15, Blocks.GRAY_CONCRETE);
        box(0, -1, 0, 23, -1, 0, Blocks.YELLOW_CONCRETE);
        Block wall = grade == 3 ? Blocks.WHITE_CONCRETE : grade == 2 ? Blocks.CYAN_TERRACOTTA : look % 2 == 0 ? Blocks.BRICKS : Blocks.LIGHT_GRAY_TERRACOTTA;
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
        if (grade == 3) {
            // Sin chimenea: laboratorios de cristal y placas solares
            walls(18, 0, 10, 22, 11, 14, Blocks.QUARTZ_BLOCK, 4, 5);
            box(18, 12, 10, 22, 12, 14, Blocks.LIGHT_GRAY_CONCRETE);
            box(19, 13, 11, 21, 13, 13, Blocks.BLUE_STAINED_GLASS);
            box(18, 0, 3, 22, 0, 7, Blocks.GRASS_BLOCK);
            low(18, 3, 22, 3);
            tree(20, 6, 3);
            return;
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
}
