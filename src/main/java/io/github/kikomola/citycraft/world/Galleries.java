package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** La cultura de baja densidad: cinco locales por nivel. Todos miden 8 por 16, con la calle en v = 0. */
final class Galleries extends Plan {
    private static final Block[] SPINES = {Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.PURPLE_CONCRETE};

    private Galleries(Canvas canvas, Building building) {
        super(canvas, building);
    }

    /** @param form de 0 a 4 */
    static void paint(Canvas canvas, Building building, int form) {
        Galleries galleries = new Galleries(canvas, building);
        galleries.ground(Blocks.POLISHED_DIORITE);
        switch (building.grade() * 10 + form) {
            case 10 -> galleries.bookshop();
            case 11 -> galleries.whiteCube();
            case 12 -> galleries.readingGarden();
            case 13 -> galleries.pottery();
            case 14 -> galleries.musicSchool();
            case 20 -> galleries.theatre();
            case 21 -> galleries.studios();
            case 22 -> galleries.observatory();
            case 23 -> galleries.puppets();
            case 24 -> galleries.athenaeum();
            case 30 -> galleries.folded();
            case 31 -> galleries.piano();
            case 32 -> galleries.planetarium();
            case 33 -> galleries.bookTower();
            default -> galleries.pavilion();
        }
    }

    // --- Nivel 1 ---

    /** Una libreria con el escaparate lleno y un libro abierto en el tejado. */
    private void bookshop() {
        Block wall = pick(Blocks.GREEN_TERRACOTTA, Blocks.BLUE_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.RED_TERRACOTTA);
        skin(0, 0, 2, 7, 7, 12, holes(wall, GLASS, 4, 2));
        for (int u = 1; u < 7; u++) {
            box(u, 0, 2, u, 1, 2, u == 4 ? Blocks.DARK_OAK_PLANKS : Blocks.BOOKSHELF);
            set(u, 2, 2, Blocks.GLASS);
        }
        box(0, 3, 1, 7, 3, 2, Blocks.DARK_OAK_PLANKS);
        box(0, 8, 2, 7, 8, 12, Blocks.GRAY_CONCRETE);
        rim(0, 9, 2, 7, 12, wall);
        // El libro
        for (int u = 0; u < 8; u++) {
            int y = 9 + Math.min(3, Math.min(u, 7 - u) == 3 ? 1 : 2);
            box(u, y, 4, u, y, 8, Blocks.WHITE_CONCRETE);
            box(u, y - 1, 4, u, y - 1, 8, SPINES[look]);
            if (u != 3 && u != 4 && u > 0 && u < 7) {
                set(u, y + 1, 5, Blocks.AIR);
                set(u, y, 5, Blocks.LIGHT_GRAY_CONCRETE);
                set(u, y, 7, Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        // Un puesto de libros viejos en la acera
        box(1, 0, 0, 2, 0, 0, Blocks.BOOKSHELF);
        set(6, 0, 0, Blocks.BOOKSHELF);
        path(0, 7, 13, 15, Blocks.GRASS_BLOCK);
        tree(3, 14, 3);
    }

    /** Una galeria: un cubo blanco con un cuadro abstracto en la fachada. */
    private void whiteCube() {
        skin(0, 0, 3, 7, 8, 13, (along, y, last) -> Blocks.WHITE_CONCRETE);
        box(0, 9, 3, 7, 9, 13, Blocks.LIGHT_GRAY_CONCRETE);
        box(5, 0, 3, 6, 3, 3, Blocks.GLASS);
        box(1, 0, 3, 3, 2, 3, Blocks.GLASS);
        Block[] paint = {Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.BLACK_CONCRETE};
        for (int u = 1; u <= 6; u++) {
            for (int y = 5; y <= 8; y++) {
                set(u, y, 2, paint[Math.floorMod((u / 2) * 3 + (y / 2) * 2 + look, 5)]);
            }
        }
        for (int v = 5; v <= 11; v += 3) {
            box(1, 10, v, 6, 11, v, GLASS);
            box(1, 10, v + 1, 6, 10, v + 1, Blocks.WHITE_CONCRETE);
        }
        // Una escultura en la puerta
        set(1, 0, 1, Blocks.SMOOTH_STONE);
        set(1, 1, 1, SPINES[(look + 3) % 6]);
        set(2, 2, 1, SPINES[(look + 3) % 6]);
        set(1, 3, 1, SPINES[(look + 3) % 6]);
        path(0, 7, 14, 15, Blocks.GRASS_BLOCK);
        flowers(0, 15, 7, 15);
    }

    /** Un jardin de lectura con un quiosco de libros. */
    private void readingGarden() {
        path(0, 7, 0, 15, Blocks.GRASS_BLOCK);
        path(3, 4, 0, 15, Blocks.SMOOTH_SANDSTONE);
        path(1, 6, 6, 10, Blocks.SMOOTH_SANDSTONE);
        for (int[] at : new int[][] {{1, 6}, {6, 6}, {1, 10}, {6, 10}}) {
            box(at[0], 0, at[1], at[0], 3, at[1], Blocks.STRIPPED_DARK_OAK_WOOD);
        }
        box(2, 0, 10, 5, 2, 10, Blocks.BOOKSHELF);
        box(1, 0, 7, 1, 2, 9, Blocks.BOOKSHELF);
        Block roof = pick(Blocks.CUT_COPPER, Blocks.OXIDIZED_CUT_COPPER, Blocks.DEEPSLATE_TILES, Blocks.BRICKS);
        hip(0, 5, 7, 11, 4, roof, 3);
        box(3, 7, 8, 4, 8, 8, Blocks.GOLD_BLOCK);
        for (int v : new int[] {2, 13}) {
            box(1, 0, v, 1, 0, v + 1, Blocks.SPRUCE_PLANKS);
            box(6, 0, v, 6, 0, v + 1, Blocks.SPRUCE_PLANKS);
        }
        tree(1, 4, 4);
        tree(6, 12, 4);
        tree(1, 12, 3);
        low(0, 0, 2, 0);
        low(5, 0, 7, 0);
        flowers(6, 4, 7, 4);
        flowers(0, 15, 2, 15);
    }

    /** Un taller de ceramica: horno de botella y jarrones secandose. */
    private void pottery() {
        Block wall = pick(Blocks.TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.WHITE_TERRACOTTA, Blocks.ORANGE_TERRACOTTA);
        skin(0, 0, 2, 7, 4, 9, holes(wall, GLASS, 5, 2));
        door(4, 4, 2, Blocks.OAK_PLANKS);
        gableWide(0, 1, 7, 10, 5, Blocks.BRICKS, wall);
        box(1, 4, 1, 6, 4, 1, SPINES[(look + 4) % 6]);
        // El horno
        double[] radius = {2.6, 2.6, 2.6, 2.4, 2.1, 1.8, 1.4, 1.2, 1.2, 1.2};
        for (int y = 0; y < radius.length; y++) {
            round(3.5, y, 13, radius[y] - 0.2, y, Blocks.BRICKS);
        }
        box(3, 9, 13, 4, 9, 13, Blocks.BLACK_CONCRETE);
        box(3, 0, 11, 4, 1, 11, Blocks.BLACK_CONCRETE);
        Block[] glaze = {Blocks.CYAN_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.BLUE_TERRACOTTA};
        box(1, 0, 0, 2, 0, 0, Blocks.OAK_PLANKS);
        set(1, 1, 0, glaze[look % 3]);
        set(2, 1, 0, glaze[(look + 1) % 3]);
        set(6, 0, 0, glaze[(look + 2) % 3]);
        set(0, 0, 12, glaze[0]);
        set(7, 0, 14, glaze[1]);
        set(0, 0, 14, glaze[2]);
    }

    /** Una escuela de musica con el teclado por cornisa. */
    private void musicSchool() {
        Block wall = pick(Blocks.YELLOW_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.PINK_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA);
        skin(0, 0, 2, 7, 8, 13, holes(wall, GLASS, 4, 2));
        door(3, 4, 2, Blocks.DARK_OAK_PLANKS);
        // Las teclas dan la vuelta al tejado
        for (int v = 1; v <= 13; v++) {
            for (int u : new int[] {0, 7}) {
                set(u, 9, v, Blocks.WHITE_CONCRETE);
                set(u, 10, v, v % 2 == 0 ? Blocks.BLACK_CONCRETE : Blocks.WHITE_CONCRETE);
            }
        }
        for (int u = 0; u < 8; u++) {
            box(u, 8, 1, u, 9, 1, Blocks.WHITE_CONCRETE);
            set(u, 10, 1, u % 2 == 1 ? Blocks.BLACK_CONCRETE : Blocks.WHITE_CONCRETE);
        }
        box(1, 9, 2, 6, 9, 13, Blocks.GRAY_CONCRETE);
        // Una nota en el tejado
        box(3, 10, 7, 4, 11, 7, Blocks.BLACK_CONCRETE);
        box(4, 12, 7, 4, 16, 7, Blocks.BLACK_CONCRETE);
        box(5, 15, 7, 6, 16, 7, Blocks.BLACK_CONCRETE);
        set(6, 14, 7, Blocks.BLACK_CONCRETE);
        path(0, 7, 14, 15, Blocks.GRASS_BLOCK);
        low(0, 15, 7, 15);
        flowers(0, 0, 1, 0);
        flowers(6, 0, 7, 0);
    }

    // --- Nivel 2 ---

    /** Un teatro de barrio: fachada curva, telon y mascaras. */
    private void theatre() {
        Block wall = pick(Blocks.SMOOTH_SANDSTONE, Blocks.PINK_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA);
        skin(0, 0, 3, 7, 11, 9, holes(wall, GLASS, 4, 2));
        skin(0, 0, 9, 7, 17, 15, (along, y, last) -> y % 6 == 5 ? Blocks.SMOOTH_QUARTZ : wall);
        box(0, 18, 9, 7, 18, 15, Blocks.GRAY_CONCRETE);
        box(0, 12, 3, 7, 12, 8, Blocks.SMOOTH_QUARTZ);
        box(1, 13, 3, 6, 13, 3, wall);
        box(2, 14, 3, 5, 14, 3, wall);
        for (int u : new int[] {0, 2, 5, 7}) {
            box(u, 0, 2, u, 10, 2, Blocks.QUARTZ_PILLAR);
        }
        box(0, 11, 2, 7, 11, 2, Blocks.SMOOTH_QUARTZ);
        box(3, 0, 3, 4, 3, 3, Blocks.RED_WOOL);
        box(1, 5, 3, 6, 9, 3, Blocks.RED_WOOL);
        box(3, 5, 3, 4, 8, 3, Blocks.YELLOW_STAINED_GLASS);
        // Las mascaras, una rie y otra llora
        box(1, 14, 2, 2, 15, 2, Blocks.WHITE_CONCRETE);
        box(5, 14, 2, 6, 15, 2, Blocks.BLACK_CONCRETE);
        set(3, 15, 3, Blocks.GOLD_BLOCK);
        set(4, 15, 3, Blocks.GOLD_BLOCK);
        path(3, 4, 0, 2, Blocks.RED_WOOL);
        leaf(1, 0, 0, Blocks.AZALEA_LEAVES);
        leaf(6, 0, 0, Blocks.AZALEA_LEAVES);
    }

    /** Estudios de artistas en una nave: dientes de sierra y un mural de lado a lado. */
    private void studios() {
        Block brick = pick(Blocks.BRICKS, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.WHITE_TERRACOTTA);
        Block[] paint = {Blocks.PINK_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.MAGENTA_CONCRETE};
        skin(0, 0, 2, 7, 9, 14, (along, y, last) -> {
            if (last > 7) {
                // El mural: ondas de color
                int wave = (int) Math.round(y - 2 * Math.sin((along + look * 2) * 0.7));
                return paint[Math.floorMod(wave / 2 + look, 6)];
            }
            return along % 3 != 0 && y % 5 > 0 && y % 5 < 4 ? GLASS : brick;
        });
        for (int part = 0; part < 3; part++) {
            int v = 2 + part * 4;
            for (int row = 0; row < 4; row++) {
                box(0, 10 + 3 - row, v + row, 7, 10 + 3 - row, v + row, Blocks.CUT_COPPER);
                box(0, 10, v + row, 0, 12 - row, v + row, brick);
                box(7, 10, v + row, 7, 12 - row, v + row, brick);
            }
            box(1, 10, v, 6, 12, v, GLASS);
        }
        box(0, 10, 14, 7, 10, 14, Blocks.CUT_COPPER);
        box(1, 0, 2, 3, 3, 2, Blocks.LIGHT_BLUE_CONCRETE);
        // Botes de pintura
        set(5, 0, 1, paint[look]);
        set(6, 0, 1, paint[look + 1]);
        set(6, 1, 1, paint[look + 2]);
        set(7, 0, 0, paint[(look + 3) % 6]);
    }

    /** Un observatorio de barrio, con la cupula abierta y el telescopio fuera. */
    private void observatory() {
        path(0, 7, 0, 15, Blocks.GRASS_BLOCK);
        path(3, 4, 0, 4, Blocks.STONE_BRICKS);
        Block wall = pick(Blocks.STONE_BRICKS, Blocks.SMOOTH_SANDSTONE, Blocks.WHITE_CONCRETE, Blocks.BRICKS);
        skin(1, 0, 4, 6, 4, 14, holes(wall, GLASS, 5, 2));
        box(0, 5, 3, 7, 5, 15, Blocks.SMOOTH_STONE);
        round(3.5, 0, 7.5, 3.9, 11, wall);
        for (int y = 2; y < 11; y += 4) {
            box(3, y, 4, 4, y + 1, 4, GLASS);
            box(7, y, 7, 7, y + 1, 8, GLASS);
            box(0, y, 7, 0, y + 1, 8, GLASS);
        }
        round(3.5, 12, 7.5, 4.3, 12, Blocks.SMOOTH_STONE);
        for (int y = 0; y < 5; y++) {
            round(3.5, 13 + y, 7.5, Math.sqrt(4.2 * 4.2 - y * y * 0.95), 13 + y, look % 2 == 0 ? Blocks.OXIDIZED_COPPER : Blocks.LIGHT_GRAY_CONCRETE);
        }
        // La rendija y el telescopio
        box(3, 14, 3, 4, 17, 7, Blocks.BLACK_CONCRETE);
        for (int i = 0; i < 5; i++) {
            box(3, 15 + i, 6 - i, 4, 15 + i, 6 - i, i == 4 ? Blocks.LIGHT_BLUE_STAINED_GLASS : Blocks.WHITE_CONCRETE);
        }
        door(3, 4, 4, Blocks.DARK_OAK_PLANKS);
        tree(1, 1, 3);
        low(6, 0, 7, 0);
        flowers(6, 1, 7, 2);
    }

    /** Un teatro de titeres: un escenario enorme con su telon a rayas. */
    private void puppets() {
        Block tone = pick(Blocks.PURPLE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.GREEN_CONCRETE);
        skin(0, 0, 4, 7, 9, 14, (along, y, last) -> last > 7 && along % 3 == 1 && y % 5 == 2 ? Blocks.YELLOW_STAINED_GLASS : tone);
        gableDeep(0, 4, 7, 14, 10, Blocks.RED_CONCRETE, tone);
        for (int step = 0; step < 4; step++) {
            for (int v = 5; v <= 14; v += 2) {
                set(step, 10 + step, v, Blocks.WHITE_CONCRETE);
                set(7 - step, 10 + step, v, Blocks.WHITE_CONCRETE);
            }
        }
        // El escenario
        box(0, 0, 2, 7, 1, 3, Blocks.OAK_PLANKS);
        box(0, 2, 3, 7, 7, 3, Blocks.BLUE_CONCRETE);
        for (int y = 2; y < 8; y++) {
            int open = y > 5 ? 2 : 1;
            for (int u = 0; u <= open; u++) {
                set(u, y, 2, u % 2 == 0 ? Blocks.RED_WOOL : Blocks.YELLOW_WOOL);
                set(7 - u, y, 2, u % 2 == 0 ? Blocks.RED_WOOL : Blocks.YELLOW_WOOL);
            }
        }
        box(0, 8, 1, 7, 9, 3, Blocks.GOLD_BLOCK);
        box(1, 8, 1, 6, 8, 1, Blocks.RED_WOOL);
        // Los titeres, con sus hilos
        for (int u : new int[] {3, 5}) {
            box(u, 2, 2, u, 3, 2, u == 3 ? Blocks.GREEN_WOOL : Blocks.PINK_WOOL);
            set(u, 4, 2, Blocks.BIRCH_PLANKS);
            box(u, 5, 2, u, 7, 2, Blocks.CHAIN);
        }
        box(1, 0, 0, 2, 0, 0, Blocks.SPRUCE_PLANKS);
        box(5, 0, 0, 6, 0, 0, Blocks.SPRUCE_PLANKS);
        path(0, 7, 15, 15, Blocks.GRASS_BLOCK);
        low(0, 15, 7, 15);
    }

    /** Un ateneo de piedra con columnas, escalinata y la sala de lectura encima. */
    private void athenaeum() {
        Block wall = pick(Blocks.SMOOTH_SANDSTONE, Blocks.STONE_BRICKS, Blocks.QUARTZ_BLOCK, Blocks.LIGHT_GRAY_TERRACOTTA);
        box(0, 0, 1, 7, 0, 2, Blocks.STONE_BRICKS);
        box(0, 1, 2, 7, 1, 2, Blocks.STONE_BRICKS);
        box(0, 0, 3, 7, 1, 14, Blocks.STONE_BRICKS);
        skin(0, 2, 4, 7, 13, 14, (along, y, last) -> along % 3 != 0 && along != last && (y > 1 && y < 5 || y > 6 && y < 10) ? GLASS : y == 5 ? Blocks.SMOOTH_QUARTZ : wall);
        for (int u : new int[] {0, 2, 5, 7}) {
            box(u, 2, 3, u, 11, 3, Blocks.QUARTZ_PILLAR);
        }
        box(3, 2, 4, 4, 5, 4, Blocks.DARK_OAK_PLANKS);
        box(0, 12, 3, 7, 13, 3, Blocks.SMOOTH_QUARTZ);
        box(0, 14, 3, 7, 14, 14, Blocks.SMOOTH_QUARTZ);
        // El lucernario
        for (int step = 0; step < 3; step++) {
            box(1 + step, 15 + step, 5, 1 + step, 15 + step, 13, GLASS);
            box(6 - step, 15 + step, 5, 6 - step, 15 + step, 13, GLASS);
            box(1 + step, 15 + step, 5, 6 - step, 15 + step, 5, wall);
            box(1 + step, 15 + step, 13, 6 - step, 15 + step, 13, wall);
        }
        // Dos leones, o casi
        for (int u : new int[] {0, 7}) {
            box(u, 0, 0, u, 0, 1, Blocks.SMOOTH_STONE);
            set(u, 1, 0, Blocks.SMOOTH_STONE);
        }
        path(0, 7, 15, 15, Blocks.GRASS_BLOCK);
        low(0, 15, 7, 15);
    }

    // --- Nivel 3 ---

    /** Un centro de arte plegado en acero oxidado. */
    private void folded() {
        path(0, 7, 0, 15, Blocks.GRAVEL);
        Block steel = look % 2 == 0 ? Blocks.WAXED_EXPOSED_COPPER : Blocks.TERRACOTTA;
        Block dark = look % 2 == 0 ? Blocks.TERRACOTTA : Blocks.BROWN_TERRACOTTA;
        for (int v = 2; v <= 15; v++) {
            // La altura sube y baja en pliegues, distinta a cada lado
            int left = 7 + (int) Math.round(Math.abs((v + look) % 10 - 5) * 2.0);
            int right = 17 - (int) Math.round(Math.abs((v + look + 3) % 12 - 6) * 1.6);
            for (int u = 0; u < 8; u++) {
                int top = left + (right - left) * u / 7;
                boolean shell = u == 0 || u == 7 || v == 2 || v == 15;
                for (int y = 0; y <= top; y++) {
                    if (shell || y >= top - 1) {
                        boolean slit = shell && y > 2 && y < top - 2 && (y * 2 + v * 3 + u) % 17 < 2;
                        set(u, y, v, slit ? Blocks.YELLOW_STAINED_GLASS : y >= top - 1 ? dark : steel);
                    } else if (u == 1 || u == 6 || v == 3 || v == 14) {
                        set(u, y, v, Blocks.GRAY_TERRACOTTA);
                    }
                }
            }
        }
        // La entrada es una grieta de luz
        for (int y = 0; y < 8; y++) {
            box(2 + y / 4, y, 2, 4 - y / 5, y, 2, Blocks.LIGHT_GRAY_STAINED_GLASS);
        }
        box(6, 0, 0, 6, 3, 0, SPINES[look]);
        box(7, 3, 0, 7, 3, 0, SPINES[look]);
        box(5, 1, 0, 5, 1, 0, SPINES[look]);
    }

    /** Un auditorio de camara con forma de piano de cola. */
    private void piano() {
        path(0, 7, 0, 15, Blocks.SMOOTH_QUARTZ);
        Block lacquer = look % 2 == 0 ? Blocks.BLACK_CONCRETE : Blocks.POLISHED_BLACKSTONE;
        for (int v = 5; v <= 15; v++) {
            int wide = v < 9 ? 7 : v < 12 ? 6 - (v - 9) / 2 : 4 - (v - 12) / 2;
            for (int u = 0; u <= wide; u++) {
                boolean edge = u == 0 || u == wide || v == 5 || v == 15 || v >= 9 && u >= wide - 1;
                for (int y = 0; y < 13; y++) {
                    set(u, y, v, y < 4 ? edge ? Blocks.GLASS : Blocks.GRAY_TERRACOTTA : y == 12 ? Blocks.GOLD_BLOCK : lacquer);
                }
                // La tapa, abierta
                set(u, 13 + (wide - u) * 9 / 7, v, lacquer);
                if (u == 0) {
                    box(0, 13, v, 0, 13 + wide * 9 / 7, v, lacquer);
                }
            }
            box(2, 13, v, 2, 13, v, Blocks.ORANGE_TERRACOTTA);
        }
        box(6, 13, 8, 6, 14, 8, Blocks.GOLD_BLOCK);
        // El teclado, sobre la puerta
        box(0, 4, 2, 7, 5, 4, lacquer);
        for (int u = 0; u < 8; u++) {
            box(u, 6, 2, u, 6, 4, Blocks.WHITE_CONCRETE);
            if (u % 4 != 3) {
                box(u, 7, 3, u, 7, 4, Blocks.BLACK_CONCRETE);
            }
        }
        box(0, 0, 2, 0, 3, 2, Blocks.GOLD_BLOCK);
        box(7, 0, 2, 7, 3, 2, Blocks.GOLD_BLOCK);
        box(3, 0, 5, 4, 2, 5, Blocks.RED_CONCRETE);
        // La banqueta
        box(2, 0, 0, 5, 1, 0, lacquer);
        tree(6, 14, 4);
    }

    /** Un planetario: una esfera enorme con sus anillos sobre un estanque. */
    private void planetarium() {
        path(0, 7, 0, 15, Blocks.POLISHED_DEEPSLATE);
        path(1, 6, 4, 13, Blocks.LIGHT_BLUE_CONCRETE);
        path(3, 4, 0, 6, Blocks.SMOOTH_QUARTZ);
        Block[] sphere = {Blocks.BLUE_CONCRETE, Blocks.PURPLE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.ORANGE_CONCRETE};
        box(3, 0, 8, 4, 5, 9, Blocks.WHITE_CONCRETE);
        box(2, 0, 7, 5, 1, 10, Blocks.WHITE_CONCRETE);
        for (int y = 0; y < 8; y++) {
            for (int u = 0; u < 8; u++) {
                for (int v = 5; v < 13; v++) {
                    double away = Math.sqrt((u - 3.5) * (u - 3.5) + (v - 8.5) * (v - 8.5) + (y - 3.5) * (y - 3.5));
                    if (away <= 4.05) {
                        boolean star = Math.floorMod(u * 5 + v * 11 + y * 7 + look, 9) == 0;
                        set(u, 5 + y, v, star ? Blocks.WHITE_CONCRETE : Math.floorMod(y + (v + u) / 3, 5) == 0 ? Blocks.LIGHT_BLUE_CONCRETE : sphere[look]);
                    }
                }
            }
        }
        // El anillo: un ovalo inclinado a lo largo del solar
        for (int step = 0; step < 96; step++) {
            double turn = step * Math.PI / 48;
            int v = (int) Math.round(8.5 + 6.5 * Math.cos(turn));
            int u = (int) Math.round(3.5 + 3.5 * Math.sin(turn));
            if (Math.abs(v - 8.5) > 3.6) {
                set(u, 9 + (int) Math.round(2.5 * Math.cos(turn)), v, Blocks.GOLD_BLOCK);
            }
        }
        // Un planeta con su luna
        box(1, 0, 2, 1, 3, 2, Blocks.IRON_BLOCK);
        box(0, 4, 1, 1, 5, 2, Blocks.RED_TERRACOTTA);
        box(6, 0, 2, 6, 1, 2, Blocks.IRON_BLOCK);
        set(6, 2, 2, Blocks.YELLOW_CONCRETE);
        skin(1, 0, 13, 6, 3, 15, (along, y, last) -> y == 3 || along == 0 || along == last ? Blocks.WHITE_CONCRETE : GLASS);
        box(1, 4, 13, 6, 4, 15, Blocks.WHITE_CONCRETE);
    }

    /** Una biblioteca que es una pila de libros. */
    private void bookTower() {
        path(0, 7, 0, 1, Blocks.SMOOTH_STONE);
        int y = 0;
        for (int i = 0; i < 6; i++) {
            Block cover = SPINES[(i * 5 + look) % 6];
            int thick = 3 + (i * 7 + look) % 3;
            int u0 = i % 3 == 1 ? 1 : 0;
            int u1 = i % 3 == 2 ? 6 : 7;
            int v0 = 2 + (i * 3 + look) % 3;
            int v1 = 12 + (i * 5 + look) % 4;
            box(u0, y, v0, u1, y, v1, cover);
            box(u0, y + thick, v0, u1, y + thick, v1, cover);
            // El lomo da a la calle; por los otros lados se ven las hojas, que son ventanas
            box(u0, y, v0, u1, y + thick, v0, cover);
            for (int h = y + 1; h < y + thick; h++) {
                for (int v = v0 + 1; v < v1; v++) {
                    Block page = v % 3 == 0 ? Blocks.WHITE_CONCRETE : GLASS;
                    set(u0, h, v, page);
                    set(u1, h, v, page);
                    box(u0 + 1, h, v, u1 - 1, h, v, Blocks.GRAY_TERRACOTTA);
                }
                for (int u = u0; u <= u1; u++) {
                    set(u, h, v1, u % 3 == 0 ? Blocks.WHITE_CONCRETE : GLASS);
                }
            }
            box(u0 + 1, y + 1, v0 - 1, u0 + 1, y + thick - 1, v0 - 1, Blocks.GOLD_BLOCK);
            box(u1 - 1, y + 1, v0 - 1, u1 - 1, y + thick - 1, v0 - 1, Blocks.GOLD_BLOCK);
            y += thick + 1;
        }
        // Unas gafas encima
        rim(1, y, 6, 3, 8, Blocks.BLACK_CONCRETE);
        rim(4, y, 6, 6, 8, Blocks.BLACK_CONCRETE);
        set(2, y, 7, Blocks.LIGHT_BLUE_STAINED_GLASS);
        set(5, y, 7, Blocks.LIGHT_BLUE_STAINED_GLASS);
        int door = 2 + look % 3;
        box(3, 0, door - 1, 4, 2, door, Blocks.LIGHT_GRAY_STAINED_GLASS);
    }

    /** Un pabellon de cristal bajo una cubierta blanca que ondula, con esculturas. */
    private void pavilion() {
        path(0, 7, 0, 15, Blocks.SMOOTH_QUARTZ);
        path(0, 2, 0, 3, Blocks.LIGHT_BLUE_CONCRETE);
        skin(1, 0, 5, 6, 11, 13, (along, y, last) -> along == 0 || along == last ? Blocks.WHITE_CONCRETE : y == 5 ? Blocks.WHITE_CONCRETE : Blocks.GLASS);
        // Lo que se ve dentro
        box(2, 0, 6, 5, 11, 12, Blocks.AIR);
        box(2, 5, 9, 5, 5, 12, Blocks.WHITE_CONCRETE);
        box(3, 0, 8, 3, 3, 8, SPINES[look]);
        box(4, 3, 8, 4, 4, 8, SPINES[look]);
        box(4, 6, 10, 4, 9, 10, SPINES[(look + 2) % 6]);
        box(2, 0, 11, 2, 2, 11, SPINES[(look + 4) % 6]);
        for (int u = 0; u < 8; u++) {
            for (int v = 1; v < 16; v++) {
                int y = 12 + (int) Math.round(1.7 * Math.sin(v * 0.6 + look) + 1.2 * Math.cos(u * 0.8));
                box(u, y, v, u, y + (v % 2 == 0 ? 1 : 0), v, Blocks.WHITE_CONCRETE);
                if (v == 5 || v == 13 || u == 1 || u == 6) {
                    if (v >= 5 && v <= 13 && u >= 1 && u <= 6) {
                        box(u, 11, v, u, y - 1, v, Blocks.GLASS);
                    }
                }
            }
        }
        for (int[] at : new int[][] {{0, 2}, {7, 2}, {0, 15}, {7, 15}}) {
            box(at[0], 0, at[1], at[0], 11, at[1], Blocks.WHITE_CONCRETE);
        }
        box(3, 0, 5, 4, 2, 5, Blocks.LIGHT_GRAY_STAINED_GLASS);
        // La escultura del estanque
        box(1, 0, 1, 1, 1, 1, Blocks.GOLD_BLOCK);
        set(1, 2, 1, Blocks.GOLD_BLOCK);
        flowers(5, 0, 7, 0);
    }
}
