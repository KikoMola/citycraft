package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** La cultura de alta densidad: cinco centros por nivel. Todos miden 16 por 16, con la calle en v = 0. */
final class Museums extends Plan {
    private Museums(Canvas canvas, Building building) {
        super(canvas, building);
    }

    /** @param form de 0 a 4 */
    static void paint(Canvas canvas, Building building, int form) {
        Museums museums = new Museums(canvas, building);
        museums.ground(Blocks.POLISHED_DIORITE);
        switch (building.grade() * 10 + form) {
            case 10 -> museums.temple();
            case 11 -> museums.library();
            case 12 -> museums.amphitheatre();
            case 13 -> museums.bones();
            case 14 -> museums.cloister();
            case 20 -> museums.opera();
            case 21 -> museums.stack();
            case 22 -> museums.science();
            case 23 -> museums.organ();
            case 24 -> museums.readingTower();
            case 30 -> museums.spiral();
            case 31 -> museums.shells();
            case 32 -> museums.pyramids();
            case 33 -> museums.media();
            default -> museums.ribbons();
        }
    }

    // --- Nivel 1 ---

    /** Un museo clasico: escalinata, ocho columnas y fronton. */
    private void temple() {
        Block stone = pick(Blocks.QUARTZ_BLOCK, Blocks.SMOOTH_SANDSTONE, Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE);
        for (int step = 0; step < 3; step++) {
            box(1, step, 1 + step, 14, step, 15, Blocks.STONE_BRICKS);
        }
        skin(2, 3, 6, 13, 11, 14, (along, y, last) -> y > 4 && y < 7 && along % 3 == 1 ? GLASS : stone);
        for (int u = 1; u <= 14; u += 2) {
            box(u + (u > 7 ? 1 : 0) - (u > 13 ? 1 : 0), 3, 4, u + (u > 7 ? 1 : 0) - (u > 13 ? 1 : 0), 10, 4, Blocks.QUARTZ_PILLAR);
        }
        box(1, 11, 4, 14, 12, 15, stone);
        box(1, 12, 4, 14, 12, 4, Blocks.SMOOTH_QUARTZ);
        // El fronton, bajo un tejado con poca pendiente
        for (int step = 0; step < 7; step++) {
            int y = 13 + step / 2;
            box(1 + step, y, 4, 14 - step, y, 15, step % 2 == 0 ? stone : Blocks.DEEPSLATE_TILES);
            box(1 + step, y + (step % 2 == 0 ? 0 : 1), 3, 14 - step, y + (step % 2 == 0 ? 0 : 1), 3, Blocks.SMOOTH_QUARTZ);
        }
        box(6, 13, 3, 9, 13, 3, Blocks.GOLD_BLOCK);
        box(7, 3, 6, 8, 7, 6, Blocks.DARK_OAK_PLANKS);
        Block banner = pick(Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.PURPLE_WOOL, Blocks.GREEN_WOOL);
        box(4, 5, 5, 5, 10, 5, banner);
        box(10, 5, 5, 11, 10, 5, banner);
        for (int u : new int[] {0, 15}) {
            low(u, 0, u, 15);
        }
        flowers(1, 0, 3, 0);
        flowers(12, 0, 14, 0);
    }

    /** Una biblioteca publica de ladrillo, con grandes ventanales y una torre con reloj. */
    private void library() {
        Block wall = pick(Blocks.BRICKS, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.RED_TERRACOTTA);
        path(0, 15, 0, 15, Blocks.GRASS_BLOCK);
        path(6, 9, 0, 3, Blocks.STONE_BRICKS);
        skin(0, 0, 4, 15, 9, 14, (along, y, last) -> y == 0 || y == 9 ? Blocks.STONE_BRICKS : along % 5 == 0 ? wall : along % 5 == 1 || along % 5 == 4 ? y > 6 ? wall : GLASS : y < 8 ? GLASS : wall);
        gableWide(0, 4, 15, 14, 10, Blocks.DEEPSLATE_TILES, wall);
        // Las estanterias se ven por los ventanales
        for (int u = 2; u < 15; u += 5) {
            box(u, 1, 5, u + 1, 5, 5, Blocks.BOOKSHELF);
        }
        box(5, 0, 3, 10, 19, 7, wall);
        for (int y : new int[] {9, 15, 19}) {
            box(5, y, 3, 10, y, 7, Blocks.SMOOTH_SANDSTONE);
        }
        box(7, 0, 3, 8, 3, 3, Blocks.DARK_OAK_PLANKS);
        box(7, 5, 3, 8, 8, 3, GLASS);
        box(6, 11, 3, 9, 13, 3, Blocks.WHITE_CONCRETE);
        box(7, 10, 3, 8, 14, 3, Blocks.WHITE_CONCRETE);
        box(7, 12, 3, 7, 13, 3, Blocks.BLACK_CONCRETE);
        set(8, 12, 3, Blocks.BLACK_CONCRETE);
        for (int step = 0; step < 3; step++) {
            box(5 + step, 20 + 2 * step, 3 + Math.min(step, 2), 10 - step, 21 + 2 * step, 7 - Math.min(step, 2), Blocks.OXIDIZED_CUT_COPPER);
        }
        box(7, 26, 5, 8, 27, 5, Blocks.GOLD_BLOCK);
        tree(2, 1, 4);
        tree(13, 1, 4);
        low(0, 0, 0, 3);
        low(15, 0, 15, 3);
    }

    /** Un teatro al aire libre: gradas en media luna alrededor de un escenario con concha. */
    private void amphitheatre() {
        path(0, 15, 0, 15, Blocks.GRASS_BLOCK);
        path(6, 9, 0, 6, Blocks.SMOOTH_SANDSTONE);
        for (int u = 0; u < 16; u++) {
            for (int v = 0; v < 10; v++) {
                double away = Math.hypot(u - 7.5, v - 9.5);
                if (away > 4 && away < 10) {
                    int row = (int) ((away - 4) / 1.2);
                    boolean aisle = u > 6 && u < 9;
                    box(u, 0, v, u, row, v, Blocks.SMOOTH_SANDSTONE);
                    if (!aisle && row > 0 && row < 5) {
                        set(u, row, v, row % 2 == 0 ? Blocks.STONE_BRICKS : pick(Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE));
                    }
                }
            }
        }
        // El paso desde la calle
        box(7, 0, 0, 8, 3, 5, Blocks.AIR);
        // El escenario y su concha
        box(2, 0, 10, 13, 0, 14, Blocks.OAK_PLANKS);
        for (int layer = 0; layer < 4; layer++) {
            double r = 6.8 - layer * 0.6;
            for (int u = 0; u < 16; u++) {
                for (int y = 1; y < 9; y++) {
                    double away = Math.hypot(u - 7.5, (y - 0.5) * 0.95);
                    if (away <= r && (away > r - 1.2 || layer == 3)) {
                        set(u, y, 12 + layer, layer % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_BLUE_CONCRETE);
                    }
                }
            }
        }
        box(4, 1, 11, 4, 1, 11, Blocks.BLACK_CONCRETE);
        box(11, 1, 11, 11, 1, 11, Blocks.BLACK_CONCRETE);
        box(7, 1, 12, 8, 1, 13, Blocks.DARK_OAK_PLANKS);
    }

    /** Un museo de historia natural con un esqueleto de dinosaurio en la puerta. */
    private void bones() {
        path(0, 15, 0, 6, Blocks.GRASS_BLOCK);
        path(1, 14, 1, 4, Blocks.SAND);
        Block wall = pick(Blocks.SMOOTH_SANDSTONE, Blocks.BROWN_TERRACOTTA, Blocks.STONE_BRICKS, Blocks.GREEN_TERRACOTTA);
        skin(0, 0, 7, 15, 10, 15, (along, y, last) -> along % 5 == 0 ? wall : y == 10 || y == 5 ? Blocks.SMOOTH_STONE : GLASS);
        box(0, 11, 7, 15, 11, 15, Blocks.LIGHT_GRAY_CONCRETE);
        rim(0, 12, 7, 15, 15, wall);
        box(4, 12, 9, 11, 14, 13, GLASS);
        box(5, 15, 10, 10, 15, 12, GLASS);
        // El dinosaurio: cola, lomo, patas, cuello y cabeza
        int[] spine = {3, 4, 5, 6, 6, 6, 6, 6, 7, 9, 11, 12};
        for (int u = 0; u < spine.length; u++) {
            set(u + 1, spine[u], 3, Blocks.BONE_BLOCK);
            if (u > 2 && u < 8) {
                box(u + 1, spine[u] - 3, 2, u + 1, spine[u] - 1, 2, u % 2 == 0 ? Blocks.BONE_BLOCK : Blocks.AIR);
                box(u + 1, spine[u] - 3, 4, u + 1, spine[u] - 1, 4, u % 2 == 0 ? Blocks.BONE_BLOCK : Blocks.AIR);
            }
        }
        box(10, 8, 3, 10, 10, 3, Blocks.BONE_BLOCK);
        box(12, 12, 2, 14, 13, 4, Blocks.BONE_BLOCK);
        set(13, 13, 2, Blocks.BLACK_CONCRETE);
        set(14, 11, 3, Blocks.BONE_BLOCK);
        for (int u : new int[] {4, 9}) {
            box(u, 0, 2, u, 5, 2, Blocks.BONE_BLOCK);
            box(u, 0, 4, u, 5, 4, Blocks.BONE_BLOCK);
        }
        box(6, 0, 7, 9, 4, 7, Blocks.DARK_OAK_PLANKS);
        box(7, 0, 7, 8, 3, 7, Blocks.GLASS);
        leaf(0, 0, 0, Blocks.JUNGLE_LEAVES);
        leaf(1, 0, 5, Blocks.JUNGLE_LEAVES);
        leaf(14, 0, 5, Blocks.JUNGLE_LEAVES);
        leaf(15, 0, 0, Blocks.JUNGLE_LEAVES);
        leaf(15, 1, 0, Blocks.JUNGLE_LEAVES);
    }

    /** Un antiguo convento: claustro con pozo, iglesia pequena y campanario. */
    private void cloister() {
        Block wall = pick(Blocks.SMOOTH_SANDSTONE, Blocks.STONE_BRICKS, Blocks.WHITE_TERRACOTTA, Blocks.ORANGE_TERRACOTTA);
        Block tile = look % 2 == 0 ? Blocks.BRICKS : Blocks.RED_TERRACOTTA;
        // Las cuatro alas
        for (int[] wing : new int[][] {{0, 1, 15, 3}, {0, 13, 15, 15}, {0, 4, 2, 12}, {13, 4, 15, 12}}) {
            box(wing[0], 0, wing[1], wing[2], 5, wing[3], wall);
            box(wing[0], 6, wing[1], wing[2], 6, wing[3], tile);
        }
        for (int u = 1; u < 15; u += 3) {
            box(u, 2, 1, u, 3, 1, GLASS);
            box(u, 2, 15, u, 3, 15, GLASS);
        }
        for (int v = 3; v < 14; v += 3) {
            box(0, 2, v, 0, 3, v, GLASS);
            box(15, 2, v, 15, 3, v, GLASS);
        }
        // Los arcos del claustro
        path(3, 12, 4, 12, Blocks.GRASS_BLOCK);
        for (int i = 3; i <= 12; i++) {
            boolean post = i % 2 == 1;
            box(i, 3, 4, i, 5, 4, wall);
            box(i, 3, 12, i, 5, 12, wall);
            box(3, 3, i, 3, 5, i, wall);
            box(12, 3, i, 12, 5, i, wall);
            if (post) {
                box(i, 0, 4, i, 2, 4, wall);
                box(i, 0, 12, i, 2, 12, wall);
                box(3, 0, i, 3, 2, i, wall);
                box(12, 0, i, 12, 2, i, wall);
            }
        }
        rim(3, 6, 4, 12, 12, tile);
        path(7, 8, 5, 11, Blocks.STONE_BRICKS);
        rim(6, 0, 7, 9, 9, Blocks.STONE_BRICKS);
        box(7, -1, 8, 8, -1, 8, Blocks.LIGHT_BLUE_CONCRETE);
        flowers(4, 5, 5, 6);
        flowers(10, 10, 11, 11);
        tree(10, 6, 3);
        // La iglesia y su torre
        box(0, 6, 1, 5, 9, 7, wall);
        gableDeep(0, 1, 5, 7, 10, tile, wall);
        round(2.5, 8, 0.6, 1, 8, wall);
        box(2, 8, 1, 3, 9, 1, Blocks.PURPLE_STAINED_GLASS);
        box(6, 0, 1, 9, 17, 4, wall);
        box(7, 12, 1, 8, 15, 4, Blocks.AIR);
        box(6, 13, 2, 9, 15, 3, Blocks.AIR);
        box(7, 14, 2, 8, 15, 3, Blocks.GOLD_BLOCK);
        box(6, 18, 1, 9, 18, 4, tile);
        box(7, 19, 2, 8, 20, 3, tile);
        box(7, 0, 1, 8, 2, 1, Blocks.DARK_OAK_PLANKS);
    }

    // --- Nivel 2 ---

    /** Una opera: fachada de arcos, cupula verde y la caja del escenario detras. */
    private void opera() {
        Block stone = pick(Blocks.SMOOTH_SANDSTONE, Blocks.WHITE_TERRACOTTA, Blocks.QUARTZ_BLOCK, Blocks.PINK_TERRACOTTA);
        Block copper = look % 2 == 0 ? Blocks.OXIDIZED_COPPER : Blocks.OXIDIZED_CUT_COPPER;
        box(1, 0, 1, 14, 0, 2, Blocks.STONE_BRICKS);
        skin(0, 0, 3, 15, 15, 14, (along, y, last) -> along % 3 != 0 && (y > 0 && y < 5 || y > 7 && y < 13) ? Blocks.YELLOW_STAINED_GLASS : y == 6 || y == 15 ? Blocks.SMOOTH_QUARTZ : stone);
        for (int u = 0; u < 16; u += 3) {
            box(u, 7, 2, u, 13, 2, Blocks.QUARTZ_PILLAR);
        }
        box(0, 6, 2, 15, 6, 2, Blocks.SMOOTH_QUARTZ);
        box(0, 14, 2, 15, 15, 2, Blocks.SMOOTH_QUARTZ);
        box(0, 16, 2, 15, 16, 14, Blocks.LIGHT_GRAY_CONCRETE);
        for (int u : new int[] {0, 15}) {
            box(u, 16, 2, u, 18, 2, Blocks.GOLD_BLOCK);
        }
        // El escenario y la cupula
        skin(2, 17, 10, 13, 25, 15, (along, y, last) -> y == 8 ? Blocks.SMOOTH_QUARTZ : stone);
        gableWide(2, 10, 13, 15, 26, copper, stone);
        round(7.5, 17, 6.5, 4, 19, stone);
        for (int y = 0; y < 5; y++) {
            round(7.5, 20 + y, 6.5, Math.sqrt(4.4 * 4.4 - y * y * 0.9), 20 + y, copper);
        }
        box(7, 25, 6, 8, 27, 7, Blocks.GOLD_BLOCK);
        path(6, 9, 0, 0, Blocks.RED_WOOL);
        box(6, 0, 3, 9, 4, 3, Blocks.YELLOW_STAINED_GLASS);
        leaf(0, 0, 0, Blocks.AZALEA_LEAVES);
        leaf(15, 0, 0, Blocks.AZALEA_LEAVES);
    }

    /** Un museo de arte moderno: cajas blancas mal puestas a proposito. */
    private void stack() {
        path(0, 15, 0, 15, Blocks.SMOOTH_STONE);
        Block accent = pick(Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.LIME_CONCRETE);
        int[][] boxes = {{2, 3, 13, 14, 6}, {0, 4, 11, 13, 5}, {4, 1, 15, 12, 7}, {1, 5, 10, 15, 4}, {3, 3, 12, 11, 8}, {5, 6, 15, 14, 4}};
        int y = 0;
        for (int i = 0; i < boxes.length; i++) {
            int[] b = boxes[i];
            int tall = b[4];
            Block skin = i == 3 ? accent : Blocks.WHITE_CONCRETE;
            boolean glazed = i == 0 || i == 4;
            skin(b[0], y, b[1], b[2], y + tall - 1, b[3], (along, row, last) -> glazed && along > 0 && along < last ? Blocks.LIGHT_GRAY_STAINED_GLASS : row == tall / 2 && along > 1 && along < last - 1 && last < 12 ? GLASS : skin);
            box(b[0], y + tall, b[1], b[2], y + tall, b[3], Blocks.LIGHT_GRAY_CONCRETE);
            y += tall;
        }
        rim(5, y + 1, 6, 15, 14, Blocks.LIGHT_GRAY_STAINED_GLASS);
        // Una escultura delante: un lazo de acero
        for (int step = 0; step < 24; step++) {
            double turn = step * Math.PI / 12;
            set((int) Math.round(3 + 2.2 * Math.cos(turn)), (int) Math.round(3 + 2.6 * Math.sin(turn)), 1, accent);
        }
        box(3, 0, 1, 3, 0, 1, Blocks.SMOOTH_STONE);
    }

    /** Un museo de la ciencia: una esfera de cristal, un cohete y un atomo. */
    private void science() {
        path(0, 15, 0, 15, Blocks.LIGHT_GRAY_CONCRETE);
        path(0, 4, 0, 5, Blocks.LIGHT_BLUE_CONCRETE);
        skin(0, 0, 6, 15, 9, 15, (along, y, last) -> y % 5 == 4 ? Blocks.WHITE_CONCRETE : along % 4 == 0 ? Blocks.WHITE_CONCRETE : Blocks.CYAN_STAINED_GLASS);
        box(0, 10, 6, 15, 10, 15, Blocks.WHITE_CONCRETE);
        // La esfera
        for (int y = 0; y < 13; y++) {
            for (int u = 0; u < 13; u++) {
                for (int v = 3; v < 16; v++) {
                    double away = Math.sqrt((u - 5.5) * (u - 5.5) + (v - 9.5) * (v - 9.5) + (y - 6) * (y - 6));
                    if (away <= 5.9 && 8 + y > 10) {
                        boolean seam = (u + v + y) % 4 == 0;
                        set(u, 8 + y, v, away < 4.9 ? Blocks.LIGHT_BLUE_TERRACOTTA : seam ? Blocks.WHITE_CONCRETE : GLASS);
                    }
                }
            }
        }
        // El cohete
        Block tip = pick(Blocks.RED_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.MAGENTA_CONCRETE);
        for (int y = 0; y < 26; y++) {
            double r = y < 16 ? 1.6 : 1.6 * (26 - y) / 10.0;
            round(12.5, y + 2, 3, Math.max(0.6, r), y + 2, y > 18 ? tip : y % 8 == 6 ? tip : Blocks.WHITE_CONCRETE);
        }
        box(12, 14, 1, 13, 15, 1, Blocks.LIGHT_BLUE_STAINED_GLASS);
        box(10, 0, 3, 10, 5, 3, tip);
        box(15, 0, 3, 15, 5, 3, tip);
        box(12, 0, 1, 13, 4, 1, tip);
        box(12, 0, 5, 13, 4, 5, tip);
        box(12, 0, 2, 13, 1, 4, Blocks.GRAY_CONCRETE);
        box(6, 0, 6, 9, 3, 6, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(5, 4, 4, 10, 4, 5, Blocks.WHITE_CONCRETE);
    }

    /** Un auditorio con la fachada hecha de tubos de organo. */
    private void organ() {
        Block metal = pick(Blocks.IRON_BLOCK, Blocks.WAXED_COPPER_BLOCK, Blocks.GOLD_BLOCK, Blocks.IRON_BLOCK);
        Block wood = pick(Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.OAK_PLANKS);
        skin(0, 0, 5, 15, 17, 15, (along, y, last) -> along % 5 == 0 ? wood : y % 6 == 5 ? wood : y % 6 < 4 && last < 12 ? GLASS : wood);
        box(0, 18, 5, 15, 18, 15, Blocks.GRAY_CONCRETE);
        // Los tubos, mas altos cuanto mas al centro
        for (int i = 0; i < 8; i++) {
            int u = i * 2;
            int far = Math.abs(2 * i - 7);
            int top = 34 - far * 2 - (i % 2 == 0 ? 0 : 2);
            box(u, 5, 3, u, top, 4, metal);
            box(u + 1, 5, 4, u + 1, top - 3, 4, Blocks.POLISHED_DEEPSLATE);
            box(u, 8, 3, u, 8, 3, Blocks.BLACK_CONCRETE);
            set(u, 9, 3, Blocks.BLACK_CONCRETE);
        }
        box(0, 4, 2, 15, 4, 5, wood);
        for (int u = 0; u < 16; u += 5) {
            box(u, 0, 2, u, 3, 2, wood);
        }
        box(1, 0, 5, 14, 3, 5, Blocks.GLASS);
        // El tejado baja hacia el fondo
        for (int v = 6; v <= 15; v++) {
            box(0, 19, v, 15, 19 + (15 - v) * 2 / 3, v, v == 6 || v == 15 ? wood : Blocks.GRAY_CONCRETE);
        }
        planter(0, 0, 0, 3, 0);
        planter(12, 0, 0, 15, 0);
    }

    /** Una biblioteca alta: cuatro libros abiertos en las esquinas de un jardin. */
    private void readingTower() {
        path(0, 15, 0, 15, Blocks.SPRUCE_PLANKS);
        path(5, 10, 5, 10, Blocks.GRASS_BLOCK);
        Block frame = pick(Blocks.WHITE_CONCRETE, Blocks.SMOOTH_SANDSTONE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.QUARTZ_BLOCK);
        int[] height = {43, 39, 35, 43};
        for (int i = 0; i < 4; i++) {
            int u = i % 2 == 0 ? 0 : 15;
            int v = i / 2 == 0 ? 1 : 15;
            int top = height[(i + look) % 4];
            for (int y = 0; y <= top; y++) {
                boolean slab = y % 4 == 3 || y == top;
                for (int k = 0; k < 6; k++) {
                    int du = u == 0 ? k : 15 - k;
                    int dv = v == 1 ? 1 + k : 15 - k;
                    Block pane = slab || k == 5 ? frame : k % 2 == 1 ? Blocks.BIRCH_PLANKS : GLASS;
                    // Dos tapas en angulo recto, de dos de grueso
                    set(du, y, v, pane);
                    set(du, y, v == 1 ? 2 : 14, pane);
                    set(u, y, dv, pane);
                    set(u == 0 ? 1 : 14, y, dv, pane);
                }
            }
        }
        // El vestibulo, entre los cuatro
        skin(4, 0, 4, 11, 4, 12, (along, y, last) -> y == 4 || along % 3 == 0 ? frame : Blocks.GLASS);
        box(4, 5, 4, 11, 5, 12, Blocks.GRASS_BLOCK);
        planter(5, 6, 5, 10, 6);
        box(7, 6, 9, 7, 9, 9, Blocks.OAK_LOG);
        for (int du = -1; du <= 1; du++) {
            for (int dv = -1; dv <= 1; dv++) {
                leaf(7 + du, 10, 9 + dv, Blocks.OAK_LEAVES);
                leaf(7 + du, 9, 9 + dv, Blocks.OAK_LEAVES);
            }
        }
        leaf(7, 11, 9, Blocks.OAK_LEAVES);
    }

    // --- Nivel 3 ---

    /** Un museo en espiral: bandas blancas que se ensanchan segun suben. */
    private void spiral() {
        path(0, 15, 0, 15, Blocks.POLISHED_DIORITE);
        Block tone = look % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.SMOOTH_SANDSTONE;
        int top = 40;
        for (int y = 0; y <= top; y++) {
            for (int u = 0; u < 16; u++) {
                for (int v = 1; v < 16; v++) {
                    double du = u - 7.5;
                    double dv = v - 8.2;
                    double turn = Math.atan2(dv, du) / (Math.PI * 2) + 0.5;
                    // La banda sube seis bloques en cada vuelta
                    double climb = y - turn * 6;
                    double part = climb - Math.floor(climb / 6) * 6;
                    double wide = 4.4 + 3.1 * Math.max(0, climb) / top;
                    boolean window = part > 4;
                    double away = Math.hypot(du, dv);
                    double limit = window ? wide - 0.9 : wide;
                    if (away <= limit) {
                        set(u, y, v, away > limit - 1.2 ? window ? Blocks.LIGHT_GRAY_STAINED_GLASS : tone : y == top ? tone : Blocks.GRAY_TERRACOTTA);
                    }
                }
            }
        }
        // El lucernario
        round(7.5, top + 1, 8.2, 4.2, top + 1, GLASS);
        round(7.5, top + 2, 8.2, 3, top + 2, GLASS);
        round(7.5, top + 3, 8.2, 1.5, top + 3, GLASS);
        box(5, 0, 2, 10, 3, 5, Blocks.GLASS);
        box(4, 4, 1, 11, 4, 5, tone);
        planter(0, 0, 0, 2, 1);
        planter(13, 0, 0, 15, 1);
        box(1, 0, 14, 1, 3, 14, Blocks.RED_CONCRETE);
        box(0, 3, 14, 2, 3, 14, Blocks.RED_CONCRETE);
    }

    /** Un auditorio de conchas blancas junto al agua. */
    private void shells() {
        path(0, 15, 0, 15, Blocks.LIGHT_BLUE_CONCRETE);
        path(1, 14, 2, 14, Blocks.SMOOTH_SANDSTONE);
        path(6, 9, 0, 2, Blocks.SMOOTH_SANDSTONE);
        box(1, 0, 4, 14, 1, 14, Blocks.SMOOTH_SANDSTONE);
        box(4, 0, 3, 11, 0, 3, Blocks.SMOOTH_SANDSTONE);
        // Cada concha es media lamina que se cierra hacia arriba. Van de menor a mayor hacia el fondo
        int[][] shells = {{4, 14}, {7, 23}, {10, 32}, {13, 22}};
        for (int i = 0; i < shells.length; i++) {
            int v = shells[i][0];
            int top = shells[i][1];
            int lean = i == 3 ? 2 : -3;
            for (int y = 2; y <= top; y++) {
                double part = (y - 2) / (double) (top - 2);
                double half = 6.8 * Math.sqrt(1 - part * part * 0.98) * (i == 0 ? 0.8 : i == 3 ? 0.75 : 1);
                int at = v + (int) Math.round(lean * part * part);
                for (int u = 0; u < 16; u++) {
                    double away = Math.abs(u - 7.5);
                    if (away <= half) {
                        boolean edge = away > half - 1.6 || part > 0.93;
                        for (int back = 0; back < 3; back++) {
                            int deep = Math.min(15, Math.max(1, at + back));
                            if (back == 0 && !edge) {
                                set(u, y, deep, y % 5 == 0 ? Blocks.WHITE_CONCRETE : look % 2 == 0 ? Blocks.ORANGE_STAINED_GLASS : Blocks.CYAN_STAINED_GLASS);
                            } else if (back > 0 || edge) {
                                set(u, y, deep, Blocks.SMOOTH_QUARTZ);
                            }
                        }
                    }
                }
            }
        }
        box(6, 0, 3, 9, 1, 3, Blocks.AIR);
        box(6, 1, 4, 9, 4, 4, Blocks.GLASS);
    }

    /** Un museo bajo tierra: lo que se ve son sus piramides de cristal. */
    private void pyramids() {
        path(0, 15, 0, 15, Blocks.SMOOTH_SANDSTONE);
        path(1, 5, 1, 4, Blocks.LIGHT_BLUE_CONCRETE);
        path(10, 14, 1, 4, Blocks.LIGHT_BLUE_CONCRETE);
        Block rib = pick(Blocks.WHITE_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.GOLD_BLOCK, Blocks.LIGHT_GRAY_CONCRETE);
        // La grande: dos bloques de alto por cada uno que se mete
        for (int step = 0; step < 7; step++) {
            int y = step * 3;
            for (int h = 0; h < 3; h++) {
                int row = h;
                layer(1 + step, 2 + step, 14 - step, 15 - step, y + h, 0, (along, r, last) -> along == 0 || along == last || row == 2 && along % 2 == 0 ? rib : GLASS, h == 2, GLASS);
            }
        }
        box(7, 21, 8, 8, 23, 9, rib);
        box(6, 0, 1, 9, 3, 2, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(5, 4, 0, 10, 4, 2, rib);
        // Las pequenas
        for (int u : new int[] {0, 13}) {
            for (int step = 0; step < 2; step++) {
                box(u + step, step, 13 + step, u + 2 - step, step, 15 - step, GLASS);
            }
        }
        for (int u : new int[] {3, 12}) {
            box(u, 0, 2, u, 3, 2, Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
        planter(0, 0, 0, 4, 0);
        planter(11, 0, 0, 15, 0);
    }

    /** Una mediateca: losas que flotan sobre columnas trenzadas, con todo a la vista. */
    private void media() {
        path(0, 15, 0, 15, Blocks.POLISHED_ANDESITE);
        Block[] glow = {Blocks.LIME_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.CYAN_CONCRETE};
        int[] floors = {6, 5, 7, 5, 6, 8, 5};
        int y = 0;
        for (int i = 0; i < floors.length; i++) {
            int tall = floors[i];
            Block tone = glow[(i + look) % 6];
            // Dentro hay una pared de color, un paso por detras del cristal
            box(2, y, 4, 13, y + tall - 2, 13, tone);
            for (int h = y; h < y + tall - 1; h++) {
                rim(1, h, 2, 14, 15, i % 2 == 0 ? Blocks.GLASS : Blocks.LIGHT_GRAY_STAINED_GLASS);
            }
            box(1, y, 3, 14, y + tall - 2, 3, Blocks.AIR);
            box(2, y, 3, 13, y, 3, Blocks.SMOOTH_STONE);
            box(0, y + tall - 1, 1, 15, y + tall - 1, 15, Blocks.WHITE_CONCRETE);
            y += tall;
        }
        // Las columnas trenzadas asoman por la fachada
        for (int h = 0; h < y; h++) {
            for (int c = 0; c < 3; c++) {
                int u = 3 + c * 5;
                int off = Math.floorMod(h + c * 2, 6);
                set(u + Math.min(off, 6 - off) - 1, h, 2, Blocks.WHITE_CONCRETE);
                set(u + 2 - Math.min(off, 6 - off), h, 2, Blocks.WHITE_CONCRETE);
            }
        }
        box(0, y - 1, 1, 15, y - 1, 15, Blocks.WHITE_CONCRETE);
        box(3, y, 5, 6, y + 2, 8, Blocks.LIGHT_GRAY_CONCRETE);
        box(9, y, 9, 13, y, 13, Blocks.GRASS_BLOCK);
        planter(9, y + 1, 9, 13, 13);
        box(6, 0, 2, 9, 3, 2, Blocks.LIGHT_GRAY_STAINED_GLASS);
    }

    /** Un museo de cintas de titanio que se retuercen. */
    private void ribbons() {
        path(0, 15, 0, 15, Blocks.SMOOTH_STONE);
        path(0, 6, 0, 3, Blocks.LIGHT_BLUE_CONCRETE);
        Block metal = look % 2 == 0 ? Blocks.IRON_BLOCK : Blocks.LIGHT_GRAY_CONCRETE;
        Block other = pick(Blocks.WHITE_CONCRETE, Blocks.WAXED_CUT_COPPER, Blocks.LIGHT_GRAY_CONCRETE, Blocks.SMOOTH_QUARTZ);
        skin(2, 0, 4, 13, 15, 14, (along, y, last) -> along % 4 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : GLASS);
        box(2, 16, 4, 13, 16, 14, Blocks.LIGHT_GRAY_CONCRETE);
        for (int i = 0; i < 6; i++) {
            double centerU = 7.5 + 3.6 * Math.cos(i * 1.9 + look);
            double centerV = 8.8 + 3.0 * Math.sin(i * 1.9 + look);
            int from = i * 3 % 7;
            int top = 20 + (i * 11 + look * 5) % 17;
            for (int y = from; y <= top; y++) {
                double part = (y - from) / (double) (top - from);
                double r = 3.9 - 1.4 * Math.abs(part - 0.45);
                double u = centerU + 1.7 * Math.sin(part * 3.2 + i);
                double v = centerV + 1.5 * Math.cos(part * 2.7 + i * 2);
                for (int x = 0; x < 16; x++) {
                    for (int z = 2; z < 16; z++) {
                        double away = Math.hypot((x - u) * (i % 2 == 0 ? 1 : 0.75), (z - v) * (i % 2 == 0 ? 0.75 : 1));
                        if (away <= r && (away > r - 1.3 || y == top)) {
                            set(x, y, z, (y + i) % 7 == 0 ? other : i % 3 == 1 ? other : metal);
                        }
                    }
                }
            }
        }
        // La entrada queda a la sombra de una de ellas
        box(5, 0, 2, 10, 5, 5, Blocks.AIR);
        box(5, 0, 5, 10, 5, 5, Blocks.LIGHT_BLUE_STAINED_GLASS);
        box(4, 6, 1, 11, 6, 5, metal);
        // Una arana de acero, o eso dicen
        box(13, 4, 1, 14, 5, 2, Blocks.BLACK_CONCRETE);
        for (int[] leg : new int[][] {{12, 0}, {15, 0}, {12, 3}, {15, 3}}) {
            box(leg[0], 0, leg[1], leg[0], 4, leg[1], Blocks.POLISHED_BLACKSTONE_WALL);
        }
    }
}
