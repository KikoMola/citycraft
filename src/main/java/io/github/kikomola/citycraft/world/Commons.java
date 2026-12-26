package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Lo que es de todos: parques, sitios para hacer deporte y monumentos. */
final class Commons extends Plan {
    private Commons(Canvas canvas, Building building) {
        super(canvas, building);
    }

    static void paint(Canvas canvas, Building building) {
        Commons commons = new Commons(canvas, building);
        commons.lawn();
        switch (building.kind()) {
            case SQUARE -> commons.square();
            case ROSE_GARDEN -> commons.roseGarden();
            case DOG_PARK -> commons.dogPark();
            case POND -> commons.pond();
            case BOTANIC -> commons.botanic();
            case ZEN_GARDEN -> commons.zenGarden();
            case BASKETBALL -> commons.basketball();
            case TENNIS -> commons.tennis();
            case SKATE_PARK -> commons.skatePark();
            case SWIMMING_POOL -> commons.swimmingPool();
            case GYMNASIUM -> commons.gymnasium();
            case CLIMBING -> commons.climbing();
            case STADIUM -> commons.stadium();
            case STATUE -> commons.statue();
            case OBELISK -> commons.obelisk();
            case CLOCK_TOWER -> commons.clockTower();
            case OLD_MILL -> commons.oldMill();
            case ARCH -> commons.arch();
            case LIGHTHOUSE -> commons.lighthouse();
            case CASTLE -> commons.castle();
            case COLOSSUS -> commons.colossus();
            default -> throw new IllegalArgumentException(building.kind().id());
        }
    }

    /** Agua de verdad, con su fondo. */
    private void water(int u, int v, Block bed) {
        set(u, -2, v, bed);
        set(u, -1, v, Blocks.WATER);
    }

    private void bench(int u0, int v0, int u1, int v1) {
        box(u0, 0, v0, u1, 0, v1, Blocks.OAK_SLAB);
    }

    private void lamp(int u, int v) {
        box(u, 0, v, u, 2, v, Blocks.POLISHED_BLACKSTONE_WALL);
        set(u, 3, v, Blocks.SEA_LANTERN);
    }

    /** Un pino. */
    private void pine(int u, int v, int height) {
        box(u, 0, v, u, height - 1, v, Blocks.SPRUCE_LOG);
        for (int y = 1; y <= height; y++) {
            int wide = y == height ? 0 : (height - y) % 2 == 0 ? 1 : 2;
            for (int du = -wide; du <= wide; du++) {
                for (int dv = -wide; dv <= wide; dv++) {
                    if (Math.abs(du) + Math.abs(dv) <= wide + (wide > 1 ? 1 : 0)) {
                        leaf(u + du, y, v + dv, Blocks.SPRUCE_LEAVES);
                    }
                }
            }
        }
    }

    // --- Parques ---

    /** Una plaza con soportales, cafe y una farola grande en medio. Mide 24 por 24. */
    private void square() {
        for (int u = 0; u < 24; u++) {
            for (int v = 0; v < 24; v++) {
                double away = Math.hypot(u - 11.5, v - 9.5);
                set(u, -1, v, (int) away % 4 == 0 ? Blocks.SMOOTH_SANDSTONE : (u + v) % 2 == 0 ? Blocks.POLISHED_ANDESITE : Blocks.POLISHED_DIORITE);
            }
        }
        // Los soportales, en U
        Block wall = pick(Blocks.ORANGE_TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.RED_TERRACOTTA, Blocks.YELLOW_TERRACOTTA);
        for (int[] wing : new int[][] {{0, 18, 23, 23}, {0, 6, 4, 23}, {19, 6, 23, 23}}) {
            skin(wing[0], 4, wing[1], wing[2], 8, wing[3], (along, y, last) -> y > 0 && y < 4 && along % 3 == 1 ? GLASS : y == 0 ? Blocks.SMOOTH_QUARTZ : wall);
            box(wing[0], 9, wing[1], wing[2], 9, wing[3], Blocks.BRICKS);
        }
        box(5, 4, 18, 18, 8, 18, wall);
        for (int u = 5; u < 19; u += 3) {
            box(u, 5, 18, u, 7, 18, GLASS);
        }
        for (int i = 0; i < 24; i += 4) {
            box(i, 0, 18, i, 3, 18, Blocks.SMOOTH_QUARTZ);
            if (i >= 6) {
                box(4, 0, i, 4, 3, i, Blocks.SMOOTH_QUARTZ);
                box(19, 0, i, 19, 3, i, Blocks.SMOOTH_QUARTZ);
            }
        }
        for (int u : new int[] {0, 4, 19, 23}) {
            box(u, 0, 6, u, 3, 6, Blocks.SMOOTH_QUARTZ);
        }
        box(0, 0, 22, 23, 3, 23, wall);
        box(0, 0, 7, 0, 3, 23, wall);
        box(23, 0, 7, 23, 3, 23, wall);
        // La torre del reloj del ayuntamiento viejo
        box(10, 9, 18, 13, 15, 21, wall);
        box(11, 12, 17, 12, 13, 17, Blocks.WHITE_CONCRETE);
        hip(9, 17, 14, 22, 16, Blocks.BRICKS, 3);
        // La farola y las mesas
        round(11.5, 0, 9.5, 2, 0, Blocks.STONE_BRICKS);
        box(11, 1, 9, 12, 7, 10, Blocks.POLISHED_BLACKSTONE);
        for (int[] at : new int[][] {{9, 9}, {14, 10}, {11, 7}, {12, 12}}) {
            box(Math.min(at[0], 11), 6, Math.min(at[1], 9), Math.max(at[0], 12), 6, Math.max(at[1], 10), Blocks.POLISHED_BLACKSTONE);
            set(at[0], 7, at[1], Blocks.SEA_LANTERN);
        }
        for (int[] at : new int[][] {{7, 14}, {16, 14}, {7, 4}, {16, 4}}) {
            box(at[0], 0, at[1], at[0], 1, at[1], Blocks.OAK_FENCE);
            box(at[0] - 1, 2, at[1] - 1, at[0] + 1, 2, at[1] + 1, at[0] < 10 ? Blocks.WHITE_WOOL : Blocks.ORANGE_WOOL);
        }
        for (int u : new int[] {2, 21}) {
            path(u - 1, u + 1, 1, 3, Blocks.GRASS_BLOCK);
            tree(u, 2, 4);
        }
    }

    /** Una rosaleda: arriates en cruz alrededor de una pergola. Mide 16 por 16. */
    private void roseGarden() {
        path(7, 8, 0, 15, Blocks.GRAVEL);
        path(0, 15, 7, 8, Blocks.GRAVEL);
        for (int[] corner : new int[][] {{1, 1}, {10, 1}, {1, 10}, {10, 10}}) {
            for (int i = 0; i < 5; i++) {
                for (int j = 0; j < 5; j++) {
                    boolean edge = i == 0 || i == 4 || j == 0 || j == 4;
                    if (edge) {
                        leaf(corner[0] + i, 0, corner[1] + j, Blocks.AZALEA_LEAVES);
                    } else if (i == 2 && j == 2) {
                        leaf(corner[0] + i, 0, corner[1] + j, Blocks.CHERRY_LEAVES);
                        leaf(corner[0] + i, 1, corner[1] + j, Blocks.CHERRY_LEAVES);
                    } else {
                        leaf(corner[0] + i, 0, corner[1] + j, (i + j) % 2 == 0 ? Blocks.CHERRY_LEAVES : Blocks.FLOWERING_AZALEA_LEAVES);
                    }
                }
            }
        }
        round(7.5, -1, 7.5, 3, -1, Blocks.SMOOTH_SANDSTONE);
        for (int[] at : new int[][] {{5, 5}, {10, 5}, {5, 10}, {10, 10}}) {
            box(at[0], 0, at[1], at[0], 4, at[1], Blocks.WHITE_CONCRETE);
        }
        for (int i = 5; i <= 10; i++) {
            box(i, 5, 5, i, 5, 10, i % 2 == 1 ? Blocks.WHITE_CONCRETE : Blocks.AIR);
            for (int v = 5; v <= 10; v++) {
                if ((i * 3 + v * 5) % 7 < 4) {
                    leaf(i, 6, v, (i + v) % 3 == 0 ? Blocks.CHERRY_LEAVES : Blocks.FLOWERING_AZALEA_LEAVES);
                }
            }
        }
        round(7.5, 0, 7.5, 0.8, 0, Blocks.SMOOTH_QUARTZ);
        set(7, 1, 7, Blocks.GOLD_BLOCK);
        bench(6, 2, 6, 3);
        bench(9, 12, 9, 13);
    }

    /** Un parque para perros, con valla, tunel, aros y una caseta. Mide 16 por 16. */
    private void dogPark() {
        for (int i = 0; i < 16; i++) {
            if (i < 6 || i > 9) {
                set(i, 0, 0, Blocks.OAK_PLANKS);
                set(i, 1, 0, i % 3 == 0 ? Blocks.OAK_PLANKS : Blocks.AIR);
            }
            set(i, 0, 15, Blocks.OAK_PLANKS);
            set(0, 0, i, Blocks.OAK_PLANKS);
            set(15, 0, i, Blocks.OAK_PLANKS);
        }
        path(6, 9, 0, 3, Blocks.GRAVEL);
        round(7.5, -1, 8, 4, -1, Blocks.SAND);
        // Rampa, tunel y aros
        for (int step = 0; step < 3; step++) {
            box(2, step, 3 + step, 3, step, 3 + step, Blocks.YELLOW_CONCRETE);
            box(2, step, 9 - step, 3, step, 9 - step, Blocks.YELLOW_CONCRETE);
        }
        box(2, 2, 6, 3, 2, 6, Blocks.BLUE_CONCRETE);
        box(11, 0, 4, 13, 2, 8, Blocks.RED_CONCRETE);
        box(12, 0, 4, 12, 1, 8, Blocks.AIR);
        for (int v : new int[] {7, 10}) {
            box(6, 0, v, 6, 3, v, Blocks.LIGHT_BLUE_CONCRETE);
            box(9, 0, v, 9, 3, v, Blocks.LIGHT_BLUE_CONCRETE);
            box(6, 4, v, 9, 4, v, Blocks.ORANGE_CONCRETE);
        }
        // La caseta, con su hueso
        box(10, 0, 11, 13, 2, 14, Blocks.SPRUCE_PLANKS);
        box(11, 0, 11, 12, 1, 12, Blocks.BLACK_CONCRETE);
        gableDeep(9, 10, 14, 14, 3, Blocks.RED_TERRACOTTA, Blocks.SPRUCE_PLANKS);
        box(3, 0, 12, 5, 0, 12, Blocks.BONE_BLOCK);
        for (int u : new int[] {2, 6}) {
            box(u, 0, 11, u, 0, 13, Blocks.BONE_BLOCK);
        }
        set(5, 0, 1, Blocks.RED_CONCRETE);
        tree(2, 1, 3);
        tree(13, 2, 3);
    }

    /** Un lago con barcas, embarcadero y un puente de madera. Mide 32 por 24. */
    private void pond() {
        for (int u = 0; u < 32; u++) {
            for (int v = 0; v < 24; v++) {
                double shore = Math.hypot((u - 15.5) / 13.5, (v - 12.5) / 8.8) + 0.07 * Math.sin(u * 0.9) + 0.06 * Math.cos(v * 1.1 + u * 0.3);
                if (shore < 0.92) {
                    water(u, v, shore < 0.7 ? Blocks.PRISMARINE : Blocks.SAND);
                } else if (shore < 1.04) {
                    set(u, -1, v, Blocks.SAND);
                } else if (shore < 1.2 && shore > 1.1) {
                    set(u, -1, v, Blocks.GRAVEL);
                }
            }
        }
        // El puente, que hace lomo
        for (int v = 1; v < 24; v++) {
            int y = (int) Math.round(3.2 * Math.sin((v - 1) * Math.PI / 22));
            box(20, y, v, 22, y, v, Blocks.SPRUCE_PLANKS);
            if (v % 3 == 0) {
                box(20, y + 1, v, 20, y + 1, v, Blocks.OAK_FENCE);
                box(22, y + 1, v, 22, y + 1, v, Blocks.OAK_FENCE);
            }
        }
        // El embarcadero y las barcas
        path(6, 8, 0, 4, Blocks.GRAVEL);
        box(6, 0, 3, 8, 0, 9, Blocks.OAK_PLANKS);
        boat(10, 7, Blocks.RED_CONCRETE);
        boat(12, 14, Blocks.YELLOW_CONCRETE);
        boat(26, 11, Blocks.BLUE_CONCRETE);
        // Una isla
        round(15, -1, 11, 1.6, 0, Blocks.GRASS_BLOCK);
        tree(15, 11, 5);
        for (int[] at : new int[][] {{2, 2}, {1, 12}, {3, 21}, {29, 3}, {30, 20}, {14, 1}, {12, 22}, {27, 22}}) {
            tree(at[0], at[1], 3 + (at[0] + at[1]) % 3);
        }
        bench(10, 1, 12, 1);
        flowers(24, 1, 27, 1);
        lamp(4, 1);
        lamp(18, 1);
    }

    private void boat(int u, int v, Block tone) {
        box(u, 0, v, u + 1, 0, v + 3, tone);
        set(u, 0, v + 1, Blocks.OAK_PLANKS);
        set(u + 1, 0, v + 1, Blocks.OAK_PLANKS);
        set(u, 0, v + 2, Blocks.OAK_PLANKS);
        set(u + 1, 0, v + 2, Blocks.OAK_PLANKS);
    }

    /** Un jardin botanico: un invernadero de tres naves con palmeras dentro. Mide 32 por 24. */
    private void botanic() {
        path(14, 17, 0, 7, Blocks.SMOOTH_SANDSTONE);
        path(0, 31, 5, 6, Blocks.SMOOTH_SANDSTONE);
        Block iron = Blocks.WHITE_CONCRETE;
        vault(1, 9, 11, 22, 4, iron);
        vault(20, 9, 30, 22, 4, iron);
        vault(10, 8, 21, 23, 9, iron);
        path(2, 29, 10, 21, Blocks.PODZOL);
        path(14, 17, 8, 22, Blocks.SMOOTH_SANDSTONE);
        // Lo de dentro
        for (int[] at : new int[][] {{12, 12, 9}, {19, 18, 10}, {12, 20, 7}, {19, 12, 8}}) {
            palm(at[0], at[1], at[2]);
        }
        for (int u = 3; u < 30; u += 3) {
            for (int v = 11; v < 21; v += 3) {
                if (u < 10 || u > 21) {
                    leaf(u, 0, v, (u + v) % 2 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.JUNGLE_LEAVES);
                    if ((u * v) % 4 == 0) {
                        leaf(u, 1, v, Blocks.JUNGLE_LEAVES);
                    }
                }
            }
        }
        box(14, 0, 8, 17, 3, 8, Blocks.LIGHT_GRAY_STAINED_GLASS);
        // Los parterres de fuera
        for (int side = 0; side < 2; side++) {
            int from = side == 0 ? 2 : 19;
            for (int u = from; u < from + 11; u++) {
                leaf(u, 0, 1, Blocks.AZALEA_LEAVES);
                leaf(u, 0, 4, Blocks.AZALEA_LEAVES);
                leaf(u, 0, 2, u % 4 < 2 ? Blocks.CHERRY_LEAVES : Blocks.FLOWERING_AZALEA_LEAVES);
                leaf(u, 0, 3, u % 4 < 2 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.CHERRY_LEAVES);
            }
        }
        lamp(13, 2);
        lamp(18, 2);
    }

    /** Una nave de cristal con boveda. @param wall lo que sube recto */
    private void vault(int u0, int v0, int u1, int v1, int wall, Block iron) {
        double half = (u1 - u0) / 2.0;
        for (int u = u0; u <= u1; u++) {
            double part = (u - u0 - half) / (half + 0.4);
            int top = wall + (int) Math.round(half * 0.8 * Math.sqrt(1 - part * part));
            for (int v = v0; v <= v1; v++) {
                boolean end = v == v0 || v == v1;
                Block pane = (v - v0) % 4 == 0 || v == v1 ? iron : Blocks.GLASS;
                if (end) {
                    for (int y = 0; y < top; y++) {
                        set(u, y, v, (u - u0) % 4 == 0 || y == wall ? iron : Blocks.GLASS);
                    }
                } else if (u == u0 || u == u1) {
                    box(u, 0, v, u, top - 1, v, pane);
                }
                double next = (Math.min(u1, Math.max(u0, u + (part < 0 ? -1 : 1))) - u0 - half) / (half + 0.4);
                int low = Math.min(top, wall + (int) Math.round(half * 0.8 * Math.sqrt(1 - next * next)) + 1);
                box(u, low, v, u, top, v, pane);
            }
        }
    }

    private void palm(int u, int v, int height) {
        box(u, 0, v, u, height - 1, v, Blocks.STRIPPED_OAK_WOOD);
        for (int[] d : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            leaf(u + d[0], height, v + d[1], Blocks.JUNGLE_LEAVES);
            leaf(u + 2 * d[0], height - 1, v + 2 * d[1], Blocks.JUNGLE_LEAVES);
        }
    }

    /** Un jardin oriental: arena rastrillada, un arco rojo, una pagoda y cerezos. Mide 24 por 16. */
    private void zenGarden() {
        path(0, 23, 0, 15, Blocks.MOSS_BLOCK);
        // La arena, con ondas alrededor de las piedras
        for (int u = 2; u <= 12; u++) {
            for (int v = 5; v <= 13; v++) {
                double away = Math.min(Math.hypot(u - 5, v - 8), Math.hypot(u - 10, v - 11));
                set(u, -1, v, (int) Math.round(away) % 2 == 0 ? Blocks.SAND : Blocks.SMOOTH_SANDSTONE);
            }
        }
        box(5, 0, 8, 5, 1, 8, Blocks.MOSSY_COBBLESTONE);
        box(4, 0, 8, 5, 0, 9, Blocks.STONE);
        box(10, 0, 11, 11, 0, 11, Blocks.STONE);
        rim(1, 0, 4, 13, 14, Blocks.SPRUCE_PLANKS);
        box(6, 0, 4, 8, 0, 4, Blocks.AIR);
        // El arco
        for (int u : new int[] {5, 9}) {
            box(u, 0, 1, u, 5, 1, Blocks.RED_CONCRETE);
        }
        box(4, 4, 1, 10, 4, 1, Blocks.RED_CONCRETE);
        box(3, 6, 1, 11, 6, 1, Blocks.RED_CONCRETE);
        box(3, 7, 1, 11, 7, 1, Blocks.POLISHED_BLACKSTONE);
        path(6, 8, 0, 3, Blocks.STONE_BRICKS);
        // La pagoda
        for (int floor = 0; floor < 3; floor++) {
            int in = floor;
            int y = floor * 5;
            skin(15 + in, y, 6 + in, 21 - in, y + 3, 12 - in, (along, row, last) -> along == 0 || along == last ? Blocks.RED_CONCRETE : row == 1 || row == 2 ? Blocks.YELLOW_STAINED_GLASS : Blocks.SPRUCE_PLANKS);
            box(14 + in, y + 4, 5 + in, 22 - in, y + 4, 13 - in, Blocks.DEEPSLATE_TILES);
            for (int[] at : new int[][] {{14 + in, 5 + in}, {22 - in, 5 + in}, {14 + in, 13 - in}, {22 - in, 13 - in}}) {
                set(at[0], y + 5, at[1], Blocks.DEEPSLATE_TILES);
            }
        }
        box(17, 15, 8, 19, 15, 10, Blocks.DEEPSLATE_TILES);
        box(18, 16, 9, 18, 19, 9, Blocks.GOLD_BLOCK);
        box(18, 0, 6, 18, 1, 6, Blocks.BLACK_CONCRETE);
        // Un estanque con su puente, y los cerezos
        for (int u = 13; u <= 22; u++) {
            for (int v = 1; v <= 3; v++) {
                water(u, v, Blocks.SAND);
            }
        }
        box(18, 0, 0, 18, 0, 4, Blocks.RED_CONCRETE);
        box(17, 0, 0, 17, 0, 4, Blocks.RED_CONCRETE);
        cherry(2, 2, 4);
        cherry(12, 14, 4);
        cherry(22, 14, 3);
    }

    private void cherry(int u, int v, int height) {
        box(u, 0, v, u, height - 1, v, Blocks.CHERRY_LOG);
        for (int du = -2; du <= 2; du++) {
            for (int dv = -2; dv <= 2; dv++) {
                for (int y = height - 1; y <= height + 1; y++) {
                    if (Math.abs(du) + Math.abs(dv) < 4 - Math.abs(y - height)) {
                        leaf(u + du, y, v + dv, Blocks.CHERRY_LEAVES);
                    }
                }
            }
        }
    }

    // --- Deporte ---

    /** Una pista de baloncesto de colores, con verja y gradas pequenas. Mide 16 por 16. */
    private void basketball() {
        path(0, 15, 0, 15, Blocks.SMOOTH_STONE);
        Block court = pick(Blocks.BLUE_TERRACOTTA, Blocks.CYAN_TERRACOTTA, Blocks.PURPLE_TERRACOTTA, Blocks.GREEN_TERRACOTTA);
        Block area = pick(Blocks.ORANGE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.PINK_TERRACOTTA, Blocks.RED_TERRACOTTA);
        path(1, 14, 3, 13, court);
        rim(1, -1, 3, 14, 13, Blocks.WHITE_CONCRETE);
        path(1, 4, 6, 10, area);
        path(11, 14, 6, 10, area);
        path(7, 8, 3, 13, Blocks.WHITE_CONCRETE);
        round(7.5, -1, 8, 2.2, -1, area);
        for (int side = 0; side < 2; side++) {
            int u = side == 0 ? 1 : 14;
            int in = side == 0 ? 1 : -1;
            box(u, 0, 8, u, 4, 8, Blocks.IRON_BLOCK);
            box(u + in, 4, 7, u + in, 5, 9, Blocks.WHITE_CONCRETE);
            set(u + 2 * in, 4, 8, Blocks.ORANGE_CONCRETE);
        }
        // La verja del fondo y los lados
        for (int i = 0; i < 16; i++) {
            box(i, 0, 15, i, 3, 15, i % 5 == 0 ? Blocks.IRON_BLOCK : Blocks.IRON_BARS);
            if (i > 2) {
                box(0, 0, i, 0, i % 5 == 0 ? 3 : 2, i, i % 5 == 0 ? Blocks.IRON_BLOCK : Blocks.IRON_BARS);
                box(15, 0, i, 15, i % 5 == 0 ? 3 : 2, i, i % 5 == 0 ? Blocks.IRON_BLOCK : Blocks.IRON_BARS);
            }
        }
        box(2, 0, 1, 6, 0, 1, Blocks.OAK_PLANKS);
        box(2, 0, 0, 6, 1, 0, Blocks.OAK_PLANKS);
        for (int u : new int[] {0, 15}) {
            box(u, 0, 15, u, 6, 15, Blocks.IRON_BLOCK);
            set(u, 7, 15, Blocks.SEA_LANTERN);
        }
        tree(11, 1, 3);
    }

    /** Dos pistas de tenis de tierra batida, con sus redes y la silla del juez. Mide 24 por 16. */
    private void tennis() {
        path(9, 14, 0, 2, Blocks.SMOOTH_STONE);
        for (int court = 0; court < 2; court++) {
            int u = court * 12;
            Block floor = court == 0 ? Blocks.TERRACOTTA : pick(Blocks.TERRACOTTA, Blocks.BLUE_TERRACOTTA, Blocks.GREEN_TERRACOTTA, Blocks.TERRACOTTA);
            path(u, u + 11, 3, 15, floor);
            rim(u + 2, -1, 4, u + 9, 14, Blocks.WHITE_CONCRETE);
            box(u + 3, -1, 6, u + 8, -1, 6, Blocks.WHITE_CONCRETE);
            box(u + 3, -1, 12, u + 8, -1, 12, Blocks.WHITE_CONCRETE);
            box(u + 5, -1, 6, u + 5, -1, 12, Blocks.WHITE_CONCRETE);
            // La red
            box(u + 1, 0, 9, u + 10, 0, 9, Blocks.WHITE_WOOL);
            box(u + 1, 0, 9, u + 1, 1, 9, Blocks.IRON_BLOCK);
            box(u + 10, 0, 9, u + 10, 1, 9, Blocks.IRON_BLOCK);
        }
        // La silla, y las verjas
        box(11, 0, 9, 11, 2, 9, Blocks.OAK_FENCE);
        box(11, 3, 9, 12, 3, 9, Blocks.GREEN_WOOL);
        for (int u = 0; u < 24; u++) {
            box(u, 0, 15, u, 3, 15, u % 6 == 0 || u == 23 ? Blocks.IRON_BLOCK : Blocks.GREEN_STAINED_GLASS);
        }
        for (int v = 3; v < 15; v++) {
            box(0, 0, v, 0, 2, v, v % 6 == 3 ? Blocks.IRON_BLOCK : Blocks.IRON_BARS);
            box(23, 0, v, 23, 2, v, v % 6 == 3 ? Blocks.IRON_BLOCK : Blocks.IRON_BARS);
        }
        // La caseta
        skin(1, 0, 0, 7, 2, 2, (along, y, last) -> y == 1 && along % 2 == 1 && last > 3 ? GLASS : Blocks.WHITE_CONCRETE);
        box(1, 3, 0, 7, 3, 2, Blocks.GREEN_CONCRETE);
        low(16, 0, 23, 0);
        tree(20, 1, 3);
    }

    /** Una pista de patinaje: un cuenco, rampas y una barandilla, todo pintado. Mide 16 por 16. */
    private void skatePark() {
        path(0, 15, 0, 15, Blocks.LIGHT_GRAY_CONCRETE);
        Block paint = pick(Blocks.MAGENTA_CONCRETE, Blocks.LIME_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.CYAN_CONCRETE);
        // Medio tubo, de lado a lado
        for (int step = 0; step < 4; step++) {
            int top = new int[] {4, 2, 1, 0}[step];
            box(1 + step, 0, 8, 1 + step, top, 14, step == 0 ? Blocks.SMOOTH_STONE : Blocks.LIGHT_GRAY_CONCRETE);
            box(14 - step, 0, 8, 14 - step, top, 14, step == 0 ? Blocks.SMOOTH_STONE : Blocks.LIGHT_GRAY_CONCRETE);
        }
        box(1, 4, 8, 1, 4, 14, paint);
        box(14, 4, 8, 14, 4, 14, paint);
        box(2, 2, 10, 2, 2, 12, paint);
        box(13, 2, 9, 13, 2, 11, paint);
        for (int v = 8; v <= 14; v += 2) {
            set(1, 5, v, Blocks.IRON_BARS);
            set(14, 5, v, Blocks.IRON_BARS);
        }
        // El cuenco
        round(4, 0, 4, 3.4, 0, Blocks.SMOOTH_STONE);
        round(4, 0, 4, 2.4, 0, Blocks.AIR);
        round(4, -1, 4, 2.4, -1, paint);
        round(4, -1, 4, 1.2, -1, Blocks.WHITE_CONCRETE);
        // Una piramide y la barandilla
        box(9, 0, 2, 13, 0, 6, Blocks.SMOOTH_STONE);
        box(10, 1, 3, 12, 1, 5, Blocks.LIGHT_GRAY_CONCRETE);
        set(11, 2, 4, paint);
        box(6, 0, 7, 9, 0, 7, Blocks.IRON_BLOCK);
        // Un muro de grafitis
        Block[] spray = {Blocks.PINK_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.LIME_CONCRETE, Blocks.PURPLE_CONCRETE};
        for (int u = 5; u < 11; u++) {
            for (int y = 0; y < 4; y++) {
                set(u, y, 15, spray[Math.floorMod(u + (y + look) / 2 + y, 5)]);
            }
        }
        lamp(0, 0);
        lamp(15, 0);
    }

    /** Una piscina municipal: calles, trampolines, cesped y vestuarios. Mide 24 por 24. */
    private void swimmingPool() {
        path(2, 21, 7, 21, Blocks.SMOOTH_QUARTZ);
        for (int u = 4; u <= 15; u++) {
            for (int v = 9; v <= 19; v++) {
                water(u, v, u % 3 == 0 ? Blocks.BLUE_CONCRETE : Blocks.LIGHT_BLUE_CONCRETE);
            }
        }
        // Las corcheras
        for (int u = 6; u <= 14; u += 3) {
            for (int v = 9; v <= 19; v++) {
                if (v % 2 == 0) {
                    set(u, -1, v, v % 4 == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);
                }
            }
        }
        // La de los pequenos
        for (int u = 17; u <= 20; u++) {
            for (int v = 14; v <= 19; v++) {
                water(u, v, Blocks.CYAN_CONCRETE);
            }
        }
        for (int step = 0; step < 4; step++) {
            set(19, 3 - step, 10 + step, Blocks.YELLOW_CONCRETE);
        }
        box(19, 0, 9, 19, 2, 9, Blocks.IRON_BLOCK);
        // Los trampolines
        box(9, 0, 21, 10, 6, 21, Blocks.WHITE_CONCRETE);
        box(9, 7, 18, 10, 7, 21, Blocks.LIGHT_BLUE_CONCRETE);
        box(9, 3, 19, 10, 3, 21, Blocks.LIGHT_BLUE_CONCRETE);
        box(13, 1, 19, 13, 1, 21, Blocks.WHITE_CONCRETE);
        box(13, 0, 21, 13, 0, 21, Blocks.WHITE_CONCRETE);
        // Los vestuarios
        path(10, 13, 0, 6, Blocks.SMOOTH_QUARTZ);
        Block tone = pick(Blocks.CYAN_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA);
        skin(1, 0, 2, 9, 4, 5, (along, y, last) -> y == 4 ? tone : y == 2 && along % 2 == 1 ? GLASS : Blocks.WHITE_CONCRETE);
        skin(14, 0, 2, 22, 4, 5, (along, y, last) -> y == 4 ? tone : y == 2 && along % 2 == 1 ? GLASS : Blocks.WHITE_CONCRETE);
        box(1, 5, 1, 22, 5, 6, Blocks.WHITE_CONCRETE);
        box(10, 6, 2, 13, 7, 2, tone);
        // Tumbonas y sombrillas
        Block[] cloth = {Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.BLUE_WOOL, Blocks.GREEN_WOOL};
        for (int i = 0; i < 4; i++) {
            int v = 8 + i * 4;
            box(1, 0, v, 1, 1, v, Blocks.OAK_FENCE);
            box(0, 2, v - 1, 2, 2, v + 1, cloth[(i + look) % 4]);
            box(22, 0, v, 23, 0, v, Blocks.WHITE_WOOL);
        }
        low(0, 23, 23, 23);
        tree(3, 22, 3);
        tree(20, 22, 4);
    }

    /** Un polideportivo: boveda de madera, costillas y una pista que se ve desde fuera. Mide 24 por 24. */
    private void gymnasium() {
        path(0, 23, 0, 23, Blocks.SMOOTH_STONE);
        path(0, 23, 0, 1, Blocks.GRASS_BLOCK);
        path(9, 14, 0, 3, Blocks.SMOOTH_STONE);
        Block tone = pick(Blocks.ORANGE_CONCRETE, Blocks.LIME_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.RED_CONCRETE);
        for (int u = 1; u <= 22; u++) {
            double part = (u - 11.5) / 11.4;
            int top = 6 + (int) Math.round(6 * Math.sqrt(1 - part * part));
            for (int v = 3; v <= 22; v++) {
                boolean rib = (v - 3) % 5 == 0 || v == 22;
                boolean end = v == 3 || v == 22;
                box(u, top, v, u, top + (rib ? 1 : 0), v, rib ? Blocks.STRIPPED_SPRUCE_WOOD : v % 5 == 0 && u > 5 && u < 18 ? GLASS : Blocks.WHITE_CONCRETE);
                if (u == 1 || u == 22) {
                    box(u, 0, v, u, top, v, rib ? Blocks.STRIPPED_SPRUCE_WOOD : tone);
                    box(u, 3, v, u, 4, v, rib ? Blocks.STRIPPED_SPRUCE_WOOD : GLASS);
                } else if (end) {
                    for (int y = 0; y < top; y++) {
                        set(u, y, v, (u - 1) % 4 == 0 ? Blocks.STRIPPED_SPRUCE_WOOD : y % 5 == 4 ? tone : GLASS);
                    }
                }
                double next = (u + (part < 0 ? -1 : 1) - 11.5) / 11.4;
                int low = 6 + (int) Math.round(6 * Math.sqrt(Math.max(0, 1 - next * next)));
                if (low < top - 1) {
                    box(u, low + 1, v, u, top, v, rib ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.WHITE_CONCRETE);
                }
            }
        }
        path(3, 20, 5, 20, Blocks.BIRCH_PLANKS);
        rim(4, -1, 6, 19, 19, Blocks.WHITE_CONCRETE);
        // La entrada
        box(8, 0, 2, 15, 3, 4, Blocks.WHITE_CONCRETE);
        box(9, 0, 2, 14, 2, 2, Blocks.GLASS);
        box(7, 4, 1, 16, 4, 4, tone);
        tree(3, 1, 3);
        tree(20, 1, 3);
        low(5, 0, 7, 0);
        low(16, 0, 18, 0);
    }

    /** Un rocodromo: dos rocas con presas de colores y un muro inclinado. Mide 16 por 16. */
    private void climbing() {
        path(0, 15, 0, 15, Blocks.SAND);
        path(6, 9, 0, 1, Blocks.GRAVEL);
        Block[] holds = {Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.MAGENTA_CONCRETE};
        // Dos rocas facetadas
        for (int[] rock : new int[][] {{4, 9, 14, 40}, {11, 11, 10, 33}}) {
            for (int y = 0; y < rock[2]; y++) {
                double r = rock[3] / 10.0 * (1 - 0.45 * y / rock[2]) + 0.6 * Math.sin(y * 0.9);
                for (int u = 0; u < 16; u++) {
                    for (int v = 2; v < 16; v++) {
                        double away = Math.max(Math.abs(u - rock[0] - y * 0.06), Math.abs(v - rock[1])) * 0.6 + Math.hypot(u - rock[0], v - rock[1]) * 0.4;
                        if (away <= r) {
                            int spot = Math.floorMod(u * 7 + v * 13 + y * 5, 11);
                            set(u, y, v, spot == 0 && y > 0 ? holds[Math.floorMod(u + y + v, 5)] : y % 6 == 5 ? Blocks.SMOOTH_STONE : Blocks.LIGHT_GRAY_CONCRETE);
                        }
                    }
                }
            }
        }
        // El muro
        for (int y = 0; y < 9; y++) {
            int v = 4 - y / 3;
            box(10, y, v, 14, y, v, Blocks.BLUE_TERRACOTTA);
            set(10 + (y * 3 + look) % 5, y, v, holds[y % 5]);
            box(10, y, 5, 10, y, 5, Blocks.STRIPPED_SPRUCE_WOOD);
            box(14, y, 5, 14, y, 5, Blocks.STRIPPED_SPRUCE_WOOD);
        }
        box(10, 9, 2, 14, 9, 5, Blocks.SPRUCE_PLANKS);
        path(9, 15, 0, 3, Blocks.RED_WOOL);
        box(1, 0, 2, 3, 0, 2, Blocks.OAK_PLANKS);
        low(0, 15, 1, 15);
    }

    /** Un estadio entero: gradas en ovalo, cubierta con costillas, focos y marcador. Mide 48 por 40. */
    private void stadium() {
        path(0, 47, 0, 39, Blocks.POLISHED_ANDESITE);
        Block home = pick(Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE);
        Block away = pick(Blocks.WHITE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.BLACK_CONCRETE);
        for (int u = 0; u < 48; u++) {
            for (int v = 0; v < 40; v++) {
                // Un ovalo algo cuadrado
                double r = Math.pow(Math.pow(Math.abs(u - 23.5) / 23.4, 2.8) + Math.pow(Math.abs(v - 19.5) / 19.4, 2.8), 1 / 2.8);
                if (r > 1) {
                    continue;
                }
                if (r < 0.62) {
                    set(u, -1, v, u / 3 % 2 == 0 ? Blocks.GREEN_CONCRETE : Blocks.LIME_TERRACOTTA);
                } else if (r < 0.67) {
                    set(u, -1, v, Blocks.RED_TERRACOTTA);
                } else {
                    int row = (int) ((r - 0.67) * 36);
                    double turn = Math.atan2(v - 19.5, u - 23.5);
                    int part = Math.floorMod((int) Math.round(turn * 24 / Math.PI), 48);
                    boolean stairs = part % 4 == 0;
                    boolean shell = r > 0.955;
                    if (shell) {
                        for (int y = 0; y < 15; y++) {
                            set(u, y, v, part % 2 == 0 ? Blocks.WHITE_CONCRETE : y % 5 == 4 ? home : y < 4 ? Blocks.GLASS : Blocks.LIGHT_GRAY_STAINED_GLASS);
                        }
                    } else {
                        box(u, 0, v, u, row, v, Blocks.LIGHT_GRAY_CONCRETE);
                        set(u, row, v, stairs ? Blocks.SMOOTH_STONE : (part / 4 + row / 5) % 2 == 0 ? home : away);
                    }
                    // La cubierta no llega al campo
                    if (r > 0.8) {
                        int y = 15 + (int) Math.round((1 - r) * 12);
                        set(u, y, v, part % 4 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : r < 0.83 ? home : Blocks.WHITE_CONCRETE);
                    }
                }
            }
        }
        // Las rayas del campo
        rim(12, -1, 10, 35, 29, Blocks.WHITE_CONCRETE);
        box(23, -1, 10, 24, -1, 29, Blocks.WHITE_CONCRETE);
        for (int step = 0; step < 48; step++) {
            set((int) Math.round(23.5 + 4 * Math.cos(step * Math.PI / 24)), -1, (int) Math.round(19.5 + 4 * Math.sin(step * Math.PI / 24)), Blocks.WHITE_CONCRETE);
        }
        for (int side = 0; side < 2; side++) {
            int u = side == 0 ? 12 : 35;
            box(side == 0 ? 12 : 31, -1, 15, side == 0 ? 16 : 35, -1, 15, Blocks.WHITE_CONCRETE);
            box(side == 0 ? 12 : 31, -1, 24, side == 0 ? 16 : 35, -1, 24, Blocks.WHITE_CONCRETE);
            box(side == 0 ? 16 : 31, -1, 15, side == 0 ? 16 : 31, -1, 24, Blocks.WHITE_CONCRETE);
            box(u, 0, 17, u, 2, 17, Blocks.WHITE_CONCRETE);
            box(u, 0, 22, u, 2, 22, Blocks.WHITE_CONCRETE);
            box(u, 2, 17, u, 2, 22, Blocks.WHITE_CONCRETE);
        }
        // Los focos y el marcador
        for (int[] at : new int[][] {{3, 3}, {43, 3}, {3, 35}, {43, 35}}) {
            box(at[0], 0, at[1], at[0] + 1, 25, at[1] + 1, Blocks.IRON_BLOCK);
            box(at[0] - 1, 26, at[1], at[0] + 2, 28, at[1] + 1, Blocks.SEA_LANTERN);
        }
        box(18, 18, 36, 29, 24, 37, Blocks.BLACK_CONCRETE);
        box(20, 20, 35, 21, 22, 35, home);
        box(26, 20, 35, 27, 22, 35, Blocks.WHITE_CONCRETE);
        // La puerta
        box(19, 0, 0, 28, 6, 2, home);
        box(21, 0, 0, 26, 4, 3, Blocks.GLASS);
        box(22, 0, 0, 25, 3, 4, Blocks.AIR);
        box(20, 7, 0, 27, 8, 1, Blocks.WHITE_CONCRETE);
        for (int u : new int[] {17, 30}) {
            box(u, 0, 0, u, 10, 0, Blocks.IRON_BLOCK);
            box(u + 1, 8, 0, u + 2, 10, 0, u == 17 ? Blocks.WHITE_WOOL : Blocks.YELLOW_WOOL);
        }
    }

    // --- Monumentos ---

    /** Una estatua a caballo en un parterre. Mide 8 por 8. */
    private void statue() {
        path(0, 7, 0, 7, Blocks.POLISHED_ANDESITE);
        rim(0, 0, 0, 7, 7, Blocks.AZALEA_LEAVES);
        box(3, 0, 0, 4, 0, 0, Blocks.AIR);
        box(2, 0, 2, 5, 1, 5, Blocks.SMOOTH_STONE);
        box(2, 2, 3, 5, 2, 4, Blocks.POLISHED_DIORITE);
        Block bronze = pick(Blocks.WAXED_COPPER_BLOCK, Blocks.OXIDIZED_COPPER, Blocks.GOLD_BLOCK, Blocks.WAXED_EXPOSED_COPPER);
        // El caballo, que levanta las manos
        box(2, 3, 3, 2, 4, 3, bronze);
        box(2, 3, 4, 2, 4, 4, bronze);
        box(2, 5, 3, 4, 6, 4, bronze);
        box(5, 6, 3, 5, 6, 3, bronze);
        box(5, 7, 3, 5, 8, 4, bronze);
        set(6, 8, 3, bronze);
        set(6, 6, 4, bronze);
        // Y quien lo monta
        box(3, 7, 3, 3, 9, 4, bronze);
        set(3, 10, 3, bronze);
        box(4, 9, 3, 4, 9, 3, bronze);
        box(5, 10, 3, 5, 12, 3, bronze);
    }

    /** Un obelisco con una lamina de agua. Mide 16 por 16. */
    private void obelisk() {
        path(0, 15, 0, 15, Blocks.POLISHED_DIORITE);
        for (int u = 6; u <= 9; u++) {
            for (int v = 1; v <= 5; v++) {
                water(u, v, Blocks.PRISMARINE_BRICKS);
            }
        }
        Block stone = pick(Blocks.SMOOTH_SANDSTONE, Blocks.QUARTZ_BLOCK, Blocks.SMOOTH_RED_SANDSTONE, Blocks.POLISHED_DEEPSLATE);
        box(4, 0, 7, 11, 0, 14, Blocks.SMOOTH_STONE);
        box(5, 1, 8, 10, 1, 13, Blocks.SMOOTH_STONE);
        box(6, 2, 9, 9, 4, 12, Blocks.STONE_BRICKS);
        box(6, 5, 9, 9, 16, 12, stone);
        box(7, 17, 9, 8, 30, 12, stone);
        box(6, 17, 10, 9, 30, 11, stone);
        for (int y = 7; y < 30; y += 3) {
            box(7, y, 9, 8, y, 9, Blocks.GOLD_BLOCK);
        }
        box(7, 31, 10, 8, 33, 11, Blocks.GOLD_BLOCK);
        for (int[] at : new int[][] {{1, 1}, {14, 1}, {1, 14}, {14, 14}}) {
            path(at[0] - 1, at[0] + 1, at[1] - 1, at[1] + 1, Blocks.GRASS_BLOCK);
            pine(at[0], at[1], 5);
        }
        lamp(3, 5);
        lamp(12, 5);
    }

    /** Una torre con cuatro relojes en medio de un jardin. Mide 16 por 16. */
    private void clockTower() {
        path(6, 9, 0, 15, Blocks.STONE_BRICKS);
        path(0, 15, 6, 9, Blocks.STONE_BRICKS);
        Block wall = pick(Blocks.BRICKS, Blocks.SMOOTH_SANDSTONE, Blocks.STONE_BRICKS, Blocks.LIGHT_GRAY_TERRACOTTA);
        box(4, 0, 4, 11, 2, 11, Blocks.STONE_BRICKS);
        skin(5, 3, 5, 10, 26, 10, (along, y, last) -> along == 0 || along == last ? wall : y % 6 == 5 ? Blocks.SMOOTH_QUARTZ : y % 6 > 1 && y < 22 && (along == 2 || along == 3) ? GLASS : wall);
        box(4, 27, 4, 11, 27, 11, Blocks.SMOOTH_QUARTZ);
        skin(4, 28, 4, 11, 35, 11, (along, y, last) -> {
            double away = Math.hypot(along - 3.5, y - 3.5);
            return away > 3.4 ? wall : along == 3 && y > 2 && y < 6 || y == 3 && (along == 4 || along == 5) ? Blocks.BLACK_CONCRETE : away > 2.6 ? Blocks.GOLD_BLOCK : Blocks.WHITE_CONCRETE;
        });
        box(3, 36, 3, 12, 36, 12, Blocks.SMOOTH_QUARTZ);
        // El campanario y la aguja
        for (int u : new int[] {5, 10}) {
            box(u, 37, 5, u, 40, 5, wall);
            box(u, 37, 10, u, 40, 10, wall);
        }
        box(7, 38, 7, 8, 39, 8, Blocks.GOLD_BLOCK);
        for (int step = 0; step < 4; step++) {
            box(4 + step, 41 + 2 * step, 4 + step, 11 - step, 42 + 2 * step, 11 - step, Blocks.OXIDIZED_CUT_COPPER);
        }
        box(7, 49, 7, 7, 52, 7, Blocks.GOLD_BLOCK);
        box(7, 0, 4, 8, 3, 4, Blocks.DARK_OAK_PLANKS);
        for (int[] at : new int[][] {{2, 2}, {13, 2}, {2, 13}, {13, 13}}) {
            tree(at[0], at[1], 3);
        }
        flowers(4, 1, 5, 2);
        flowers(10, 1, 11, 2);
    }

    /** Un molino de viento viejo, encalado, con sus aspas y trigo alrededor. Mide 16 por 16. */
    private void oldMill() {
        path(0, 15, 0, 15, Blocks.COARSE_DIRT);
        for (int u = 0; u < 16; u++) {
            for (int v = 0; v < 16; v++) {
                if ((u < 3 || u > 12 || v > 13) && u % 2 == 0) {
                    set(u, 0, v, Blocks.HAY_BLOCK);
                }
            }
        }
        path(6, 9, 0, 3, Blocks.DIRT_PATH);
        for (int y = 0; y < 16; y++) {
            double r = 4.6 - y * 0.09;
            round(7.5, y, 8.5, r, y, y == 0 ? Blocks.COBBLESTONE : Blocks.WHITE_CONCRETE);
        }
        for (int y = 5; y < 14; y += 5) {
            box(7, y, 4, 8, y + 1, 5, GLASS);
            box(11, y, 8, 11, y + 1, 9, GLASS);
        }
        box(7, 0, 4, 8, 2, 4, Blocks.SPRUCE_PLANKS);
        Block roof = pick(Blocks.DARK_OAK_PLANKS, Blocks.DEEPSLATE_TILES, Blocks.SPRUCE_PLANKS, Blocks.RED_TERRACOTTA);
        for (int step = 0; step < 6; step++) {
            round(7.5, 16 + step, 8.5, 4.2 - step * 0.75, 16 + step, roof);
        }
        // Las aspas: cuatro brazos con su lona
        box(7, 15, 2, 8, 16, 4, Blocks.STRIPPED_SPRUCE_WOOD);
        for (int i = 1; i <= 7; i++) {
            set(8 + i, 16 + i, 2, Blocks.STRIPPED_SPRUCE_WOOD);
            set(7 - i, 15 - i, 2, Blocks.STRIPPED_SPRUCE_WOOD);
            set(7 - i, 16 + i, 2, Blocks.STRIPPED_SPRUCE_WOOD);
            set(8 + i, 15 - i, 2, Blocks.STRIPPED_SPRUCE_WOOD);
            if (i > 1) {
                set(7 + i, 16 + i, 2, Blocks.WHITE_WOOL);
                set(8 - i, 15 - i, 2, Blocks.WHITE_WOOL);
                set(7 - i, 15 + i, 2, Blocks.WHITE_WOOL);
                set(8 + i, 16 - i, 2, Blocks.WHITE_WOOL);
            }
        }
        box(3, 0, 1, 4, 0, 2, Blocks.BARREL);
    }

    /** Un arco de triunfo con relieves dorados y una cuadriga arriba. Mide 24 por 16. */
    private void arch() {
        path(0, 23, 0, 15, Blocks.POLISHED_DIORITE);
        path(9, 14, 0, 15, Blocks.POLISHED_ANDESITE);
        Block stone = pick(Blocks.SMOOTH_SANDSTONE, Blocks.QUARTZ_BLOCK, Blocks.SMOOTH_SANDSTONE, Blocks.WHITE_CONCRETE);
        box(2, 0, 4, 21, 22, 11, stone);
        // El vano grande y los dos de los lados, con medio punto
        for (int u = 0; u < 24; u++) {
            double big = Math.abs(u - 11.5);
            double small = Math.min(Math.abs(u - 5.5), Math.abs(u - 17.5));
            if (big <= 3.5) {
                box(u, 0, 4, u, 10 + (int) Math.round(Math.sqrt(3.6 * 3.6 - big * big)), 11, Blocks.AIR);
            } else if (small <= 1.5) {
                box(u, 0, 4, u, 6 + (int) Math.round(Math.sqrt(1.7 * 1.7 - small * small)), 11, Blocks.AIR);
            }
        }
        for (int v : new int[] {3, 12}) {
            for (int u : new int[] {2, 7, 16, 21}) {
                box(u, 0, v, u, 1, v, Blocks.STONE_BRICKS);
                box(u, 2, v, u, 15, v, Blocks.QUARTZ_PILLAR);
            }
            box(1, 16, v, 22, 17, v, Blocks.SMOOTH_QUARTZ);
            box(4, 19, v, 19, 20, v, Blocks.GOLD_BLOCK);
            box(4, 10, v == 3 ? 4 : 11, 6, 13, v == 3 ? 4 : 11, Blocks.GOLD_BLOCK);
            box(17, 10, v == 3 ? 4 : 11, 19, 13, v == 3 ? 4 : 11, Blocks.GOLD_BLOCK);
        }
        box(1, 16, 3, 1, 17, 12, Blocks.SMOOTH_QUARTZ);
        box(22, 16, 3, 22, 17, 12, Blocks.SMOOTH_QUARTZ);
        box(1, 23, 3, 22, 23, 12, Blocks.SMOOTH_QUARTZ);
        // La cuadriga
        Block bronze = look % 2 == 0 ? Blocks.OXIDIZED_COPPER : Blocks.WAXED_COPPER_BLOCK;
        box(8, 24, 5, 15, 24, 10, Blocks.STONE_BRICKS);
        for (int u = 8; u <= 14; u += 2) {
            box(u, 25, 5, u, 26, 5, bronze);
            box(u, 27, 5, u, 27, 7, bronze);
            box(u, 25, 7, u, 26, 7, bronze);
            box(u, 28, 4, u, 29, 5, bronze);
        }
        box(10, 25, 9, 13, 26, 10, bronze);
        box(11, 27, 9, 12, 30, 9, bronze);
        box(10, 29, 9, 13, 29, 9, bronze);
        box(11, 31, 9, 12, 31, 9, Blocks.GOLD_BLOCK);
        lamp(0, 1);
        lamp(23, 1);
        planter(0, 0, 14, 0, 15);
        planter(23, 0, 14, 23, 15);
    }

    /** Un faro a rayas sobre rocas. Mide 16 por 16. */
    private void lighthouse() {
        path(0, 15, 0, 15, Blocks.SAND);
        for (int u = 0; u < 16; u++) {
            for (int v = 2; v < 16; v++) {
                double away = Math.hypot(u - 7.5, v - 8.5);
                int rock = (int) Math.round(3.2 - away * 0.42 + 0.8 * Math.sin(u * 1.7 + v * 2.3));
                for (int y = 0; y < rock; y++) {
                    set(u, y, v, (u * 3 + v * 5 + y) % 4 == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE);
                }
            }
        }
        Block tone = pick(Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.RED_CONCRETE, Blocks.BLACK_CONCRETE);
        for (int y = 1; y < 32; y++) {
            round(7.5, y, 8.5, 3.9 - y * 0.05, y, (y - 1) / 5 % 2 == 0 ? Blocks.WHITE_CONCRETE : tone);
        }
        for (int y = 7; y < 30; y += 6) {
            box(7, y, (int) Math.ceil(8.5 - (3.9 - y * 0.05)), 8, y + 1, (int) Math.ceil(8.5 - (3.9 - y * 0.05)), GLASS);
        }
        round(7.5, 32, 8.5, 3.6, 32, Blocks.POLISHED_BLACKSTONE);
        for (int step = 0; step < 24; step++) {
            set((int) Math.round(7.5 + 3.1 * Math.cos(step * Math.PI / 12)), 33, (int) Math.round(8.5 + 3.1 * Math.sin(step * Math.PI / 12)), Blocks.IRON_BARS);
        }
        round(7.5, 33, 8.5, 2.2, 35, Blocks.YELLOW_STAINED_GLASS);
        round(7.5, 33, 8.5, 0.8, 35, Blocks.SEA_LANTERN);
        round(7.5, 36, 8.5, 2.6, 36, tone);
        round(7.5, 37, 8.5, 1.6, 37, tone);
        box(7, 38, 8, 7, 40, 8, Blocks.IRON_BLOCK);
        // La casa del farero, y la escalera
        skin(11, 0, 1, 15, 3, 5, holes(Blocks.WHITE_CONCRETE, GLASS, 4, 1));
        hip(10, 0, 15, 6, 4, Blocks.RED_TERRACOTTA, 3);
        for (int step = 0; step < 4; step++) {
            box(7, 0, 1 + step, 8, step, 1 + step, Blocks.STONE_BRICKS);
        }
        box(7, 4, 5, 8, 6, 5, Blocks.DARK_OAK_PLANKS);
        box(1, 0, 1, 2, 0, 3, Blocks.BLUE_CONCRETE);
    }

    /** Las ruinas de un castillo: una torre entera, murallas rotas y hiedra. Mide 32 por 24. */
    private void castle() {
        Block stone = look % 2 == 0 ? Blocks.STONE_BRICKS : Blocks.COBBLESTONE;
        path(14, 17, 0, 12, Blocks.GRAVEL);
        // El foso, con su puente
        for (int u = 0; u < 32; u++) {
            for (int v = 2; v <= 3; v++) {
                if (u < 14 || u > 17) {
                    water(u, v, Blocks.MOSSY_COBBLESTONE);
                }
            }
        }
        box(14, 0, 1, 17, 0, 4, Blocks.SPRUCE_PLANKS);
        // Las murallas: cuanto mas a la derecha, mas caidas
        for (int u = 1; u <= 30; u++) {
            ruin(u, 5, stone);
            ruin(u, 22, stone);
        }
        for (int v = 5; v <= 22; v++) {
            ruin(1, v, stone);
            ruin(2, v, stone);
            ruin(30, v, stone);
        }
        box(14, 0, 5, 17, 4, 5, Blocks.AIR);
        // Las torres
        turret(3, 7, 3.4, 17, stone, true);
        turret(3, 20, 3.4, 13, stone, true);
        turret(28, 7, 3.2, 9, stone, false);
        turret(28, 20, 3.2, 5, stone, false);
        turret(13, 5, 1.6, 9, stone, true);
        turret(18.4, 5, 1.6, 9, stone, true);
        // La del homenaje
        skin(9, 0, 13, 16, 23, 20, (along, y, last) -> y % 7 == 4 && (along == 2 || along == 5) ? Blocks.BLACK_CONCRETE : (along * 7 + y * 3) % 11 == 0 ? Blocks.MOSSY_COBBLESTONE : stone);
        box(8, 24, 12, 17, 24, 21, stone);
        for (int i = 8; i <= 17; i += 2) {
            box(i, 25, 12, i, 26, 12, stone);
            box(i, 25, 21, i, 26, 21, stone);
            box(8, 25, i + 4, 8, 26, i + 4, stone);
            box(17, 25, i + 4, 17, 26, i + 4, stone);
        }
        box(12, 25, 16, 12, 33, 16, Blocks.STRIPPED_SPRUCE_WOOD);
        box(13, 30, 16, 16, 32, 16, pick(Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.PURPLE_WOOL, Blocks.GREEN_WOOL));
        box(12, 0, 13, 13, 2, 13, Blocks.DARK_OAK_PLANKS);
        // Piedras por el suelo y arboles que han crecido dentro
        for (int[] at : new int[][] {{22, 9}, {25, 13}, {20, 18}, {24, 17}, {27, 14}}) {
            box(at[0], 0, at[1], at[0] + 1, (at[0] + at[1]) % 2, at[1], Blocks.MOSSY_COBBLESTONE);
        }
        tree(23, 14, 5);
        tree(26, 10, 4);
        tree(6, 12, 3);
        for (int v = 7; v < 20; v += 2) {
            leaf(0, 2 + v % 3, v, Blocks.OAK_LEAVES);
            leaf(0, 1 + v % 3, v, Blocks.OAK_LEAVES);
        }
    }

    private void ruin(int u, int v, Block stone) {
        int broken = Math.floorMod(u * 5 + v * 3, 7) / 2;
        int top = Math.max(0, 8 - (u > 16 ? (u - 16) / 3 + broken : 0));
        for (int y = 0; y < top; y++) {
            set(u, y, v, (u * 7 + v * 5 + y * 3) % 6 == 0 ? Blocks.MOSSY_COBBLESTONE : stone);
        }
        if (top == 8 && (u + v) % 2 == 0) {
            set(u, 8, v, stone);
        }
    }

    private void turret(double u, double v, double radius, int height, Block stone, boolean whole) {
        for (int y = 0; y < height; y++) {
            round(u, y, v, radius - (whole || y < height - 3 ? 0 : 0.9), y, y % 5 == 3 ? Blocks.MOSSY_COBBLESTONE : stone);
        }
        if (whole) {
            for (int step = 0; step < 8; step++) {
                int du = (int) Math.round(u + (radius - 0.4) * Math.cos(step * Math.PI / 4));
                int dv = (int) Math.round(v + (radius - 0.4) * Math.sin(step * Math.PI / 4));
                set(Math.clamp(du, 0, width - 1), height, Math.clamp(dv, 0, depth - 1), stone);
            }
        }
    }

    /** Un coloso de cobre: quien levanto la ciudad, con casco, pala y el plano bajo el brazo. Mide 24 por 24. */
    private void colossus() {
        path(0, 23, 0, 23, Blocks.POLISHED_DIORITE);
        for (int u = 0; u < 24; u++) {
            for (int v = 0; v < 24; v++) {
                double away = Math.hypot(u - 11.5, v - 11.5);
                if (away < 11 && away > 9) {
                    water(u, v, Blocks.PRISMARINE_BRICKS);
                }
            }
        }
        path(9, 14, 0, 3, Blocks.POLISHED_DIORITE);
        round(11.5, 0, 11.5, 8, 1, Blocks.SMOOTH_STONE);
        box(5, 2, 6, 18, 9, 17, Blocks.STONE_BRICKS);
        box(4, 10, 5, 19, 10, 18, Blocks.SMOOTH_STONE);
        box(8, 4, 5, 15, 7, 5, Blocks.GOLD_BLOCK);
        box(10, 2, 5, 13, 3, 5, Blocks.DARK_OAK_PLANKS);
        Block skin = look % 2 == 0 ? Blocks.OXIDIZED_COPPER : Blocks.WAXED_COPPER_BLOCK;
        Block cloth = look % 2 == 0 ? Blocks.OXIDIZED_CUT_COPPER : Blocks.WAXED_CUT_COPPER;
        // Las piernas, el cuerpo y la cabeza
        box(8, 11, 9, 10, 23, 13, cloth);
        box(13, 11, 9, 15, 23, 13, cloth);
        box(8, 11, 7, 10, 12, 8, Blocks.POLISHED_BLACKSTONE);
        box(13, 11, 7, 15, 12, 8, Blocks.POLISHED_BLACKSTONE);
        box(8, 24, 9, 15, 37, 13, skin);
        box(8, 24, 8, 15, 25, 14, Blocks.GOLD_BLOCK);
        box(9, 26, 8, 9, 37, 8, cloth);
        box(14, 26, 8, 14, 37, 8, cloth);
        box(9, 38, 8, 14, 43, 13, skin);
        set(10, 41, 8, Blocks.WHITE_CONCRETE);
        set(13, 41, 8, Blocks.WHITE_CONCRETE);
        box(11, 39, 7, 12, 39, 8, cloth);
        // El casco
        box(8, 43, 6, 15, 43, 14, Blocks.GOLD_BLOCK);
        box(9, 44, 8, 14, 45, 13, Blocks.GOLD_BLOCK);
        box(11, 46, 8, 12, 46, 13, Blocks.GOLD_BLOCK);
        // El brazo que levanta la pala
        box(16, 33, 9, 18, 37, 12, skin);
        box(17, 38, 9, 19, 46, 11, skin);
        box(18, 24, 8, 18, 54, 8, Blocks.STRIPPED_SPRUCE_WOOD);
        box(17, 45, 8, 19, 46, 8, skin);
        box(17, 55, 8, 19, 60, 8, Blocks.IRON_BLOCK);
        set(18, 61, 8, Blocks.IRON_BLOCK);
        // Y el otro, con el plano enrollado
        box(5, 27, 9, 7, 37, 12, skin);
        box(5, 27, 5, 7, 28, 12, skin);
        box(6, 26, 3, 7, 27, 15, Blocks.WHITE_CONCRETE);
        box(6, 26, 3, 7, 27, 3, Blocks.LIGHT_BLUE_CONCRETE);
        for (int[] at : new int[][] {{1, 1}, {22, 1}, {1, 22}, {22, 22}}) {
            path(Math.max(0, at[0] - 1), at[0] + 1, Math.max(0, at[1] - 1), at[1] + 1, Blocks.GRASS_BLOCK);
            pine(at[0], at[1], 5);
        }
        lamp(8, 2);
        lamp(15, 2);
    }
}
