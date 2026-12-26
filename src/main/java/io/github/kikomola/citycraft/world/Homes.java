package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Las casas de la 0.2: cinco por nivel. Todas miden 8 por 16, con la calle en v = 0. */
final class Homes extends Plan {
    private Homes(Canvas canvas, Building building) {
        super(canvas, building);
    }

    /** @param form de 0 a 4 */
    static void paint(Canvas canvas, Building building, int form) {
        Homes homes = new Homes(canvas, building);
        homes.lawn();
        switch (building.grade() * 10 + form) {
            case 10 -> homes.cabin();
            case 11 -> homes.rowHouse();
            case 12 -> homes.cottage();
            case 13 -> homes.caravan();
            case 14 -> homes.village();
            case 20 -> homes.chalet();
            case 21 -> homes.bayWindows();
            case 22 -> homes.turret();
            case 23 -> homes.garage();
            case 24 -> homes.mediterranean();
            case 30 -> homes.mansion();
            case 31 -> homes.glassHouse();
            case 32 -> homes.townHouse();
            case 33 -> homes.crossed();
            default -> homes.greenRoof();
        }
    }

    // --- Nivel 1 ---

    /** Una cabana de troncos con el pinon a la calle y la lena apilada. */
    private void cabin() {
        path(3, 4, 0, 2, Blocks.COARSE_DIRT);
        Block log = pick(Blocks.SPRUCE_WOOD, Blocks.OAK_WOOD, Blocks.DARK_OAK_WOOD, Blocks.SPRUCE_WOOD);
        skin(1, 0, 4, 6, 3, 10, holes(log, GLASS, 4, 2));
        door(3, 4, 4, Blocks.OAK_PLANKS);
        gableDeep(0, 3, 7, 11, 4, Blocks.SPRUCE_PLANKS, log);
        // El porche
        box(1, 3, 2, 6, 3, 3, Blocks.SPRUCE_PLANKS);
        box(1, 0, 2, 1, 2, 2, Blocks.STRIPPED_SPRUCE_WOOD);
        box(6, 0, 2, 6, 2, 2, Blocks.STRIPPED_SPRUCE_WOOD);
        chimney(5, 0, 11, 8, Blocks.COBBLESTONE);
        box(1, 0, 12, 1, 1, 14, Blocks.OAK_WOOD);
        tree(5, 14, 3);
    }

    /** Una casa entre medianeras: de lado a lado del solar, con escalon, cornisa y patio detras. */
    private void rowHouse() {
        path(0, 7, 0, 1, Blocks.SMOOTH_STONE);
        Block wall = pick(Blocks.BRICKS, Blocks.WHITE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA);
        skin(0, 0, 2, 7, 7, 10, holes(wall, GLASS, 4, 2));
        box(0, 0, 2, 7, 0, 2, Blocks.STONE_BRICKS);
        door(4, 4, 2, Blocks.DARK_OAK_PLANKS);
        set(4, 0, 1, Blocks.STONE_BRICKS);
        box(0, 8, 1, 7, 8, 10, Blocks.SMOOTH_STONE);
        rim(0, 9, 2, 7, 10, wall);
        chimney(6, 9, 8, 11, Blocks.BRICKS);
        // El patio, con su tapia y la ropa tendida
        path(1, 6, 11, 14, Blocks.POLISHED_ANDESITE);
        box(0, 0, 11, 0, 1, 15, wall);
        box(7, 0, 11, 7, 1, 15, wall);
        box(1, 0, 15, 6, 1, 15, wall);
        box(2, 0, 13, 2, 1, 13, Blocks.OAK_FENCE);
        box(5, 0, 13, 5, 1, 13, Blocks.OAK_FENCE);
        set(3, 1, 13, Blocks.WHITE_WOOL);
        set(4, 1, 13, Blocks.RED_WOOL);
    }

    /** Una casa de campo de piedra con techo de paja y huerto. */
    private void cottage() {
        path(2, 3, 0, 4, Blocks.DIRT_PATH);
        Block wall = pick(Blocks.COBBLESTONE, Blocks.WHITE_TERRACOTTA, Blocks.STONE_BRICKS, Blocks.WHITE_TERRACOTTA);
        skin(0, 0, 5, 7, 2, 10, holes(wall, GLASS, 4, 2));
        door(2, 2, 5, Blocks.SPRUCE_PLANKS);
        gableWide(0, 4, 7, 11, 3, Blocks.HAY_BLOCK, wall);
        chimney(6, 3, 8, 8, Blocks.COBBLESTONE);
        low(0, 0, 1, 0);
        low(4, 0, 7, 0);
        flowers(5, 3, 6, 3);
        // El huerto
        for (int v = 12; v <= 14; v++) {
            path(1, 5, v, v, v % 2 == 0 ? Blocks.COARSE_DIRT : Blocks.MOSS_BLOCK);
        }
        set(2, 0, 13, Blocks.PUMPKIN);
        set(4, 0, 13, Blocks.MELON);
        set(6, 0, 12, Blocks.BARREL);
        hedges(12);
    }

    /** Una casa prefabricada con toldo, y la caravana aparcada al lado. */
    private void caravan() {
        path(0, 7, 0, 1, Blocks.GRAVEL);
        path(5, 7, 2, 9, Blocks.GRAVEL);
        Block stripe = pick(Blocks.LIGHT_BLUE_CONCRETE, Blocks.LIME_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.PINK_CONCRETE);
        box(0, 0, 3, 4, 0, 14, Blocks.GRAY_CONCRETE);
        skin(0, 1, 3, 4, 3, 14, (along, y, last) -> y == 1 && along % 4 != 0 ? GLASS : y == 0 ? stripe : Blocks.WHITE_CONCRETE);
        box(0, 4, 3, 4, 4, 14, Blocks.LIGHT_GRAY_CONCRETE);
        box(4, 1, 6, 4, 2, 6, Blocks.OAK_PLANKS);
        awning(5, 6, 3, 5, 8, stripe);
        box(6, 0, 5, 6, 2, 5, Blocks.OAK_FENCE);
        box(6, 0, 8, 6, 2, 8, Blocks.OAK_FENCE);
        // La caravana
        box(5, 0, 11, 7, 0, 14, Blocks.BLACK_CONCRETE);
        box(5, 1, 11, 7, 2, 14, Blocks.WHITE_CONCRETE);
        box(7, 2, 12, 7, 2, 13, GLASS);
        box(5, 3, 12, 7, 3, 14, Blocks.WHITE_CONCRETE);
        flowers(0, 2, 2, 2);
    }

    /** Una casa de pueblo encalada, con zocalo de color, azotea y un patio con un limonero. */
    private void village() {
        path(0, 7, 0, 0, Blocks.SMOOTH_SANDSTONE);
        Block trim = pick(Blocks.BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.RED_TERRACOTTA);
        skin(0, 0, 1, 7, 3, 7, (along, y, last) -> y == 0 ? trim : y == 2 && along % 3 == 2 ? GLASS : Blocks.WHITE_CONCRETE);
        door(3, 4, 1, Blocks.DARK_OAK_PLANKS);
        box(0, 4, 1, 7, 4, 7, Blocks.TERRACOTTA);
        rim(0, 5, 1, 7, 7, Blocks.WHITE_CONCRETE);
        skin(0, 5, 4, 4, 7, 7, (along, y, last) -> y == 1 && along == 2 ? GLASS : Blocks.WHITE_CONCRETE);
        box(0, 8, 4, 4, 8, 7, Blocks.RED_TERRACOTTA);
        // El patio
        path(1, 6, 8, 14, Blocks.TERRACOTTA);
        box(0, 0, 8, 0, 1, 15, Blocks.WHITE_CONCRETE);
        box(7, 0, 8, 7, 1, 15, Blocks.WHITE_CONCRETE);
        box(1, 0, 15, 6, 1, 15, Blocks.WHITE_CONCRETE);
        path(3, 4, 11, 12, Blocks.GRASS_BLOCK);
        tree(3, 11, 3);
        leaf(6, 0, 14, Blocks.FLOWERING_AZALEA_LEAVES);
        leaf(1, 0, 14, Blocks.FLOWERING_AZALEA_LEAVES);
    }

    // --- Nivel 2 ---

    /** Un chalet de montana: piedra abajo, madera arriba, un tejado que casi toca el suelo y su balcon. */
    private void chalet() {
        path(3, 4, 0, 3, Blocks.STONE_BRICKS);
        skin(1, 0, 4, 6, 3, 11, holes(Blocks.STONE_BRICKS, GLASS, 4, 2));
        Block wood = pick(Blocks.SPRUCE_PLANKS, Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS);
        skin(1, 4, 4, 6, 6, 11, holes(wood, GLASS, 4, 2));
        door(3, 4, 4, Blocks.DARK_OAK_PLANKS);
        balcony(1, 6, 3, 2, 3, wood, Blocks.OAK_FENCE);
        box(1, 0, 2, 1, 2, 2, Blocks.STRIPPED_SPRUCE_WOOD);
        box(6, 0, 2, 6, 2, 2, Blocks.STRIPPED_SPRUCE_WOOD);
        box(1, 7, 4, 6, 8, 11, wood);
        // Mas empinado de lo normal: sube de dos en dos
        for (int step = 0; step < 4; step++) {
            box(step, 5 + 2 * step, 2, step, 6 + 2 * step, 12, Blocks.DEEPSLATE_TILES);
            box(7 - step, 5 + 2 * step, 2, 7 - step, 6 + 2 * step, 12, Blocks.DEEPSLATE_TILES);
            if (step < 3) {
                box(step + 1, 5 + 2 * step, 4, 6 - step, 6 + 2 * step, 4, wood);
                box(step + 1, 5 + 2 * step, 11, 6 - step, 6 + 2 * step, 11, wood);
            }
        }
        box(3, 8, 4, 4, 9, 4, GLASS);
        box(3, 5, 4, 4, 5, 4, GLASS);
        chimney(6, 7, 9, 13, Blocks.STONE_BRICKS);
        tree(1, 14, 4);
        tree(6, 14, 3);
    }

    /** Una casa estrecha de tres plantas con miradores y mansarda. */
    private void bayWindows() {
        path(0, 7, 0, 1, Blocks.POLISHED_ANDESITE);
        Block wall = pick(Blocks.RED_TERRACOTTA, Blocks.CYAN_TERRACOTTA, Blocks.BRICKS, Blocks.PINK_TERRACOTTA);
        skin(0, 0, 3, 7, 7, 10, holes(wall, GLASS, 4, 2));
        // Los miradores
        box(0, 0, 1, 3, 7, 2, Blocks.WHITE_CONCRETE);
        for (int y = 1; y < 8; y += 4) {
            box(1, y, 1, 2, y + 1, 1, GLASS);
            box(3, y, 2, 3, y + 1, 2, GLASS);
        }
        box(0, 8, 1, 3, 8, 2, Blocks.DEEPSLATE_TILES);
        door(5, 5, 3, Blocks.DARK_OAK_PLANKS);
        box(4, 0, 1, 6, 0, 2, Blocks.STONE_BRICKS);
        box(4, 3, 2, 6, 3, 2, Blocks.WHITE_CONCRETE);
        box(0, 8, 3, 7, 8, 10, Blocks.WHITE_CONCRETE);
        skin(0, 9, 4, 7, 10, 9, (along, y, last) -> along % 3 == 2 && y == 0 ? GLASS : Blocks.DEEPSLATE_TILES);
        box(1, 11, 5, 6, 11, 8, Blocks.DEEPSLATE_TILES);
        chimney(7, 9, 7, 13, Blocks.BRICKS);
        flowers(1, 12, 6, 12);
        tree(2, 14, 3);
        hedges(11);
    }

    /** Una casa senorial de madera con un torreon en la esquina y porche alrededor. */
    private void turret() {
        path(4, 5, 0, 2, Blocks.STONE_BRICKS);
        Block wall = pick(Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.GREEN_TERRACOTTA, Blocks.YELLOW_TERRACOTTA);
        Block roof = pick(Blocks.DEEPSLATE_TILES, Blocks.RED_TERRACOTTA, Blocks.DARK_OAK_PLANKS, Blocks.DEEPSLATE_TILES);
        skin(1, 0, 4, 7, 6, 11, holes(wall, GLASS, 4, 2));
        gableDeep(1, 3, 7, 12, 7, roof, wall);
        door(5, 5, 4, Blocks.DARK_OAK_PLANKS);
        box(3, 3, 2, 7, 3, 3, Blocks.WHITE_CONCRETE);
        box(7, 0, 2, 7, 2, 2, Blocks.WHITE_CONCRETE);
        // El torreon
        box(0, 0, 2, 3, 9, 5, wall);
        for (int y = 1; y < 10; y += 4) {
            box(1, y, 2, 2, y + 1, 2, GLASS);
            box(0, y, 3, 0, y + 1, 4, GLASS);
        }
        box(0, 3, 2, 3, 3, 5, Blocks.WHITE_CONCRETE);
        box(0, 7, 2, 3, 7, 5, Blocks.WHITE_CONCRETE);
        box(0, 10, 2, 3, 10, 5, roof);
        box(1, 11, 3, 2, 12, 4, roof);
        set(1, 13, 3, Blocks.GOLD_BLOCK);
        flowers(4, 1, 7, 1);
        leaf(4, 0, 0, Blocks.AZALEA_LEAVES);
        hedges(12);
        tree(2, 14, 3);
    }

    /** Una casa de ahora con garaje, celosia de madera y un patio al fondo. */
    private void garage() {
        path(0, 4, 0, 3, Blocks.LIGHT_GRAY_CONCRETE);
        path(6, 6, 0, 3, Blocks.SMOOTH_STONE);
        Block wood = pick(Blocks.STRIPPED_SPRUCE_WOOD, Blocks.STRIPPED_DARK_OAK_WOOD, Blocks.STRIPPED_OAK_WOOD, Blocks.STRIPPED_SPRUCE_WOOD);
        skin(0, 0, 4, 7, 3, 11, (along, y, last) -> y > 0 && y < 3 && along % 4 != 0 ? GLASS : Blocks.WHITE_CONCRETE);
        box(0, 0, 4, 4, 2, 4, Blocks.GRAY_CONCRETE);
        box(1, 1, 4, 3, 1, 4, Blocks.LIGHT_GRAY_CONCRETE);
        door(6, 6, 4, wood);
        box(0, 4, 2, 7, 4, 11, Blocks.GRAY_CONCRETE);
        skin(1, 5, 2, 7, 7, 8, (along, y, last) -> along % 2 == 0 ? wood : GLASS);
        box(0, 8, 1, 7, 8, 9, Blocks.WHITE_CONCRETE);
        panels(2, 9, 4, 5, 7);
        rim(0, 5, 9, 7, 11, Blocks.LIGHT_BLUE_STAINED_GLASS);
        // El coche
        box(1, 0, 0, 3, 0, 3, pick(Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.ORANGE_CONCRETE));
        box(1, 1, 1, 3, 1, 2, Blocks.GRAY_STAINED_GLASS);
        path(1, 6, 12, 13, Blocks.SPRUCE_PLANKS);
        hedges(12);
        tree(5, 14, 3);
    }

    /** Dos plantas ocres con arcos abajo, terraza cubierta arriba y teja. */
    private void mediterranean() {
        path(0, 7, 0, 3, Blocks.TERRACOTTA);
        Block wall = pick(Blocks.SMOOTH_SANDSTONE, Blocks.ORANGE_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA);
        skin(0, 0, 4, 7, 7, 11, holes(wall, GLASS, 4, 2));
        // La arcada, y la terraza encima
        box(0, 3, 2, 7, 3, 3, wall);
        for (int u : new int[] {0, 3, 4, 7}) {
            box(u, 0, 2, u, 2, 2, wall);
        }
        box(1, 2, 2, 1, 2, 2, wall);
        box(6, 2, 2, 6, 2, 2, wall);
        rim(0, 4, 2, 7, 4, Blocks.SMOOTH_QUARTZ);
        box(1, 4, 3, 6, 4, 3, Blocks.AIR);
        skin(0, 4, 4, 7, 7, 11, holes(wall, GLASS, 4, 2));
        door(3, 4, 4, Blocks.DARK_OAK_PLANKS);
        hip(0, 3, 7, 12, 8, Blocks.BRICKS, 3);
        flowers(1, 0, 2, 0);
        flowers(5, 0, 6, 0);
        // La fuente del jardin
        path(2, 5, 13, 15, Blocks.SMOOTH_SANDSTONE);
        path(3, 4, 14, 14, Blocks.LIGHT_BLUE_CONCRETE);
        tree(1, 14, 4);
        leaf(6, 0, 15, Blocks.FLOWERING_AZALEA_LEAVES);
        leaf(6, 0, 13, Blocks.FLOWERING_AZALEA_LEAVES);
    }

    // --- Nivel 3 ---

    /** Una mansion blanca con columnas, fronton y dos chimeneas. */
    private void mansion() {
        path(3, 4, 0, 1, Blocks.POLISHED_DIORITE);
        box(0, 0, 2, 7, 0, 12, Blocks.STONE_BRICKS);
        skin(0, 1, 4, 7, 8, 12, holes(Blocks.QUARTZ_BLOCK, GLASS, 4, 2));
        for (int u : new int[] {0, 2, 5, 7}) {
            box(u, 1, 2, u, 7, 2, Blocks.QUARTZ_PILLAR);
        }
        box(3, 1, 4, 4, 3, 4, pick(Blocks.DARK_OAK_PLANKS, Blocks.BLUE_CONCRETE, Blocks.RED_CONCRETE, Blocks.GREEN_CONCRETE));
        box(3, 5, 4, 4, 7, 4, GLASS);
        box(3, 0, 1, 4, 0, 1, Blocks.STONE_BRICKS);
        box(0, 8, 2, 7, 8, 12, Blocks.SMOOTH_QUARTZ);
        gableDeep(0, 2, 7, 12, 9, Blocks.DEEPSLATE_TILES, Blocks.QUARTZ_BLOCK);
        set(3, 10, 3, Blocks.GOLD_BLOCK);
        set(4, 10, 3, Blocks.GOLD_BLOCK);
        chimney(1, 9, 7, 13, Blocks.BRICKS);
        chimney(6, 9, 7, 13, Blocks.BRICKS);
        low(0, 0, 2, 0);
        low(5, 0, 7, 0);
        flowers(0, 1, 2, 1);
        flowers(5, 1, 7, 1);
        hedges(13);
        pool(2, 13, 5, 14);
    }

    /** Una caja de cristal sobre un muro de hormigon, con la piscina delante. */
    private void glassHouse() {
        path(0, 7, 0, 15, Blocks.SMOOTH_QUARTZ);
        path(0, 7, 0, 1, Blocks.GRASS_BLOCK);
        path(6, 6, 0, 1, Blocks.SMOOTH_QUARTZ);
        pool(0, 2, 4, 6);
        skin(1, 0, 8, 7, 3, 13, (along, y, last) -> Blocks.GRAY_CONCRETE);
        box(2, 0, 8, 5, 2, 8, GLASS);
        // La planta de arriba vuela sobre el jardin
        skin(0, 4, 5, 7, 7, 14, (along, y, last) -> y == 0 || y == 3 || along == 0 || along == last ? Blocks.WHITE_CONCRETE : GLASS);
        box(1, 4, 6, 6, 4, 13, Blocks.WHITE_CONCRETE);
        box(0, 8, 5, 7, 8, 14, Blocks.WHITE_CONCRETE);
        box(6, 0, 5, 6, 3, 5, Blocks.IRON_BLOCK);
        box(1, 9, 7, 3, 9, 9, Blocks.GRASS_BLOCK);
        planter(1, 10, 7, 3, 9);
        box(5, 9, 11, 6, 10, 12, Blocks.LIGHT_GRAY_CONCRETE);
        low(0, 0, 4, 0);
        box(0, 0, 15, 7, 1, 15, pick(Blocks.STRIPPED_SPRUCE_WOOD, Blocks.STRIPPED_OAK_WOOD, Blocks.STRIPPED_DARK_OAK_WOOD, Blocks.STRIPPED_SPRUCE_WOOD));
        // Tumbonas
        box(6, 0, 2, 7, 0, 2, Blocks.WHITE_WOOL);
        box(6, 0, 4, 7, 0, 4, Blocks.WHITE_WOOL);
    }

    /** Una casa de ciudad de cuatro plantas en piedra oscura, con escalinata y jardin en la azotea. */
    private void townHouse() {
        path(0, 7, 0, 2, Blocks.POLISHED_ANDESITE);
        Block wall = pick(Blocks.BROWN_TERRACOTTA, Blocks.GRAY_TERRACOTTA, Blocks.SMOOTH_RED_SANDSTONE, Blocks.POLISHED_DEEPSLATE);
        skin(0, 0, 3, 7, 15, 12, holes(wall, GLASS, 4, 2));
        for (int y = 3; y < 16; y += 4) {
            box(0, y, 2, 7, y, 3, Blocks.SMOOTH_QUARTZ);
        }
        box(0, 0, 2, 2, 11, 2, wall);
        for (int y = 1; y < 12; y += 4) {
            box(0, y, 2, 2, y + 1, 2, GLASS);
            box(0, y + 2, 2, 2, y + 2, 2, Blocks.SMOOTH_QUARTZ);
        }
        // La escalinata
        box(4, 0, 1, 6, 0, 2, Blocks.SMOOTH_QUARTZ);
        box(5, 1, 3, 5, 2, 3, pick(Blocks.RED_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.BLACK_CONCRETE));
        box(0, 16, 3, 7, 16, 12, Blocks.GRASS_BLOCK);
        rim(0, 17, 3, 7, 12, wall);
        planter(1, 17, 9, 6, 11);
        skin(1, 17, 5, 4, 19, 8, (along, y, last) -> y < 2 ? GLASS : Blocks.WHITE_CONCRETE);
        box(1, 20, 5, 4, 20, 8, Blocks.WHITE_CONCRETE);
        tree(5, 14, 4);
        hedges(13);
    }

    /** Dos volumenes largos cruzados, uno sobre otro, con un hueco debajo para el coche. */
    private void crossed() {
        path(0, 7, 0, 4, Blocks.POLISHED_DEEPSLATE);
        Block dark = pick(Blocks.GRAY_CONCRETE, Blocks.POLISHED_DEEPSLATE, Blocks.CYAN_TERRACOTTA, Blocks.BLACK_CONCRETE);
        skin(2, 0, 5, 6, 3, 14, (along, y, last) -> y > 0 && y < 3 && along % 5 != 0 ? GLASS : Blocks.STONE_BRICKS);
        box(2, 4, 5, 6, 4, 14, Blocks.GRASS_BLOCK);
        planter(3, 5, 11, 5, 13);
        skin(0, 4, 1, 7, 7, 9, (along, y, last) -> y == 0 || y == 3 || along == 0 || along == last ? dark : GLASS);
        box(1, 4, 2, 6, 4, 8, dark);
        box(0, 8, 1, 7, 8, 9, dark);
        skin(0, 9, 5, 7, 11, 8, (along, y, last) -> y < 2 && along > 0 && along < last ? GLASS : Blocks.WHITE_CONCRETE);
        box(0, 12, 4, 7, 12, 9, Blocks.WHITE_CONCRETE);
        balcony(0, 7, 8, 1, 4, Blocks.SPRUCE_PLANKS, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(0, 0, 1, 0, 3, 1, Blocks.IRON_BLOCK);
        box(7, 0, 1, 7, 3, 1, Blocks.IRON_BLOCK);
        box(3, 0, 5, 3, 1, 5, Blocks.OAK_PLANKS);
        box(4, 0, 1, 6, 0, 4, pick(Blocks.BLACK_CONCRETE, Blocks.RED_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.YELLOW_CONCRETE));
        box(4, 1, 2, 6, 1, 3, Blocks.GRAY_STAINED_GLASS);
        hedges(10);
    }

    /** Una casa ecologica: madera clara, el tejado verde que baja hasta el jardin, y placas. */
    private void greenRoof() {
        path(5, 6, 0, 3, Blocks.GRAVEL);
        Block wood = pick(Blocks.STRIPPED_BIRCH_WOOD, Blocks.STRIPPED_OAK_WOOD, Blocks.BIRCH_PLANKS, Blocks.STRIPPED_SPRUCE_WOOD);
        // El tejado sube desde el suelo por el fondo hasta la calle
        for (int v = 4; v <= 14; v++) {
            int top = Math.min(9, (14 - v) * 9 / 7);
            for (int y = 0; y < top; y++) {
                boolean end = v == 4;
                set(0, y, v, y % 4 == 3 || v % 3 == 1 ? wood : GLASS);
                set(7, y, v, y % 4 == 3 || v % 3 == 1 ? wood : GLASS);
                box(1, y, v, 6, y, v, end ? y % 4 == 3 ? wood : GLASS : Blocks.GRAY_TERRACOTTA);
            }
            box(0, top, v, 7, top, v, Blocks.MOSS_BLOCK);
            if (v % 3 == 0) {
                leaf(2, top + 1, v, Blocks.FLOWERING_AZALEA_LEAVES);
                leaf(6, top + 1, v, Blocks.AZALEA_LEAVES);
            }
        }
        box(0, 9, 3, 7, 9, 5, wood);
        box(2, 10, 5, 5, 10, 7, Blocks.BLUE_STAINED_GLASS);
        door(5, 6, 4, wood);
        box(3, 0, 4, 3, 8, 4, wood);
        balcony(0, 4, 4, 2, 3, wood, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(0, 0, 2, 0, 3, 2, wood);
        box(4, 0, 2, 4, 3, 2, wood);
        // El estanque y el compost
        path(1, 3, 0, 1, Blocks.LIGHT_BLUE_CONCRETE);
        leaf(0, 0, 0, Blocks.FLOWERING_AZALEA_LEAVES);
        set(7, 0, 15, Blocks.COMPOSTER);
        low(0, 15, 6, 15);
    }
}
