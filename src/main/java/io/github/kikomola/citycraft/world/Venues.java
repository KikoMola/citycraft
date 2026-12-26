package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** El ocio de baja densidad: cinco locales por nivel. Todos miden 8 por 16, con la calle en v = 0. */
final class Venues extends Plan {
    private Venues(Canvas canvas, Building building) {
        super(canvas, building);
    }

    /** @param form de 0 a 4 */
    static void paint(Canvas canvas, Building building, int form) {
        Venues venues = new Venues(canvas, building);
        venues.ground(Blocks.POLISHED_ANDESITE);
        switch (building.grade() * 10 + form) {
            case 10 -> venues.pub();
            case 11 -> venues.arcade();
            case 12 -> venues.foodTrucks();
            case 13 -> venues.saloon();
            case 14 -> venues.iceCream();
            case 20 -> venues.bowling();
            case 21 -> venues.cinema();
            case 22 -> venues.minigolf();
            case 23 -> venues.jazz();
            case 24 -> venues.pizzeria();
            case 30 -> venues.disco();
            case 31 -> venues.rooftop();
            case 32 -> venues.cards();
            case 33 -> venues.spa();
            default -> venues.haunted();
        }
    }

    /** Una mesa con su sombrilla. */
    private void table(int u, int v, Block cloth) {
        box(u, 0, v, u, 1, v, Blocks.OAK_FENCE);
        box(u - 1, 2, v - 1, u + 1, 2, v + 1, cloth);
    }

    // --- Nivel 1 ---

    /** Una taberna con barriles, vigas y un patio con mesas. */
    private void pub() {
        Block front = pick(Blocks.GREEN_CONCRETE, Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.BLACK_CONCRETE);
        skin(0, 0, 2, 7, 6, 9, (along, y, last) -> y < 3 ? along % 3 == 0 ? front : Blocks.YELLOW_STAINED_GLASS : y == 3 ? front : along % 3 == 0 || y == 6 ? Blocks.DARK_OAK_PLANKS : y == 5 && along % 3 == 1 ? GLASS : Blocks.WHITE_TERRACOTTA);
        door(4, 4, 2, Blocks.DARK_OAK_PLANKS);
        gableDeep(0, 1, 7, 10, 7, Blocks.DEEPSLATE_TILES, Blocks.WHITE_TERRACOTTA);
        box(0, 4, 0, 0, 5, 1, Blocks.GOLD_BLOCK);
        set(1, 0, 1, Blocks.BARREL);
        set(6, 0, 1, Blocks.BARREL);
        path(0, 7, 10, 15, Blocks.GRASS_BLOCK);
        table(2, 12, Blocks.GREEN_WOOL);
        table(5, 14, Blocks.GREEN_WOOL);
        low(0, 15, 3, 15);
    }

    /** Unos recreativos: caja negra con comecocos de luz en la fachada. */
    private void arcade() {
        Block neon = pick(Blocks.MAGENTA_CONCRETE, Blocks.LIME_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.ORANGE_CONCRETE);
        skin(0, 0, 2, 7, 8, 13, (along, y, last) -> y == 8 || y == 3 || along == 0 || along == last ? neon : along % 4 == 2 && y < 3 ? Blocks.YELLOW_STAINED_GLASS : Blocks.BLACK_CONCRETE);
        box(2, 0, 2, 5, 2, 2, Blocks.GLASS);
        // Un marcianito en la fachada
        String[] alien = {"#  #", "####", "# ##", "#  #"};
        for (int row = 0; row < 4; row++) {
            for (int u = 0; u < 4; u++) {
                if (alien[row].charAt(u) == '#') {
                    set(2 + u, 7 - row, 1, neon);
                }
            }
        }
        box(0, 9, 2, 7, 9, 13, Blocks.GRAY_CONCRETE);
        // Una maquina gigante en el tejado
        box(2, 10, 5, 5, 13, 8, neon);
        box(3, 11, 4, 4, 12, 4, Blocks.LIGHT_BLUE_STAINED_GLASS);
        box(2, 10, 4, 5, 10, 4, Blocks.BLACK_CONCRETE);
        set(3, 11, 3, Blocks.RED_CONCRETE);
        box(1, 0, 14, 2, 1, 15, Blocks.IRON_BLOCK);
    }

    /** Un solar con tres furgonetas de comida, mesas y guirnaldas. */
    private void foodTrucks() {
        path(0, 7, 0, 15, Blocks.GRAVEL);
        Block[] paint = {Blocks.RED_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE};
        for (int i = 0; i < 3; i++) {
            int u = i % 2 * 4;
            int v = 1 + i * 5;
            Block tone = paint[(look + i) % 4];
            box(u, 0, v, u + 3, 0, v + 2, Blocks.BLACK_CONCRETE);
            box(u, 1, v, u + 3, 3, v + 2, tone);
            box(u + 1, 2, v, u + 2, 2, v, Blocks.GLASS);
            box(i % 2 == 0 ? 3 : 4, 2, v, i % 2 == 0 ? 3 : 4, 2, v + 1, Blocks.GLASS);
            box(u, 4, v, u + 3, 4, v + 2, Blocks.WHITE_CONCRETE);
            awning(u, u + 3, 3, v - 1, v - 1, tone);
        }
        table(6, 3, Blocks.ORANGE_WOOL);
        table(1, 8, Blocks.PINK_WOOL);
        table(6, 13, Blocks.LIME_WOOL);
        for (int[] at : new int[][] {{0, 5}, {7, 5}, {0, 10}, {7, 10}}) {
            box(at[0], 0, at[1], at[0], 5, at[1], Blocks.STRIPPED_SPRUCE_WOOD);
        }
        for (int u = 1; u < 7; u++) {
            for (int v : new int[] {5, 10}) {
                set(u, 6, v, u % 2 == 0 ? Blocks.SHROOMLIGHT : Blocks.STRIPPED_SPRUCE_WOOD);
            }
        }
        for (int v : new int[] {5, 10}) {
            set(0, 6, v, Blocks.STRIPPED_SPRUCE_WOOD);
            set(7, 6, v, Blocks.STRIPPED_SPRUCE_WOOD);
        }
    }

    /** Un salon de billares con pinta de pelicula del oeste. */
    private void saloon() {
        Block wood = pick(Blocks.SPRUCE_PLANKS, Blocks.OAK_PLANKS, Blocks.ACACIA_PLANKS, Blocks.DARK_OAK_PLANKS);
        path(0, 7, 0, 2, Blocks.OAK_PLANKS);
        skin(0, 0, 3, 7, 7, 13, holes(wood, GLASS, 4, 2));
        box(0, 8, 3, 7, 8, 13, Blocks.GRAY_CONCRETE);
        box(0, 8, 3, 7, 9, 3, wood);
        box(1, 10, 3, 6, 10, 3, wood);
        box(2, 11, 3, 5, 11, 3, wood);
        box(1, 8, 2, 6, 9, 2, Blocks.RED_TERRACOTTA);
        box(2, 8, 2, 5, 8, 2, Blocks.YELLOW_CONCRETE);
        box(3, 0, 3, 4, 2, 3, Blocks.YELLOW_STAINED_GLASS);
        box(0, 3, 0, 7, 3, 2, Blocks.STRIPPED_SPRUCE_WOOD);
        for (int u : new int[] {0, 2, 5, 7}) {
            box(u, 0, 0, u, 2, 0, Blocks.STRIPPED_SPRUCE_WOOD);
            set(u, 4, 0, Blocks.OAK_FENCE);
        }
        box(1, 4, 0, 1, 4, 0, Blocks.OAK_FENCE);
        box(3, 4, 0, 4, 4, 0, Blocks.OAK_FENCE);
        set(6, 4, 0, Blocks.OAK_FENCE);
        box(1, 0, 14, 2, 1, 15, Blocks.HAY_BLOCK);
        box(5, 0, 14, 6, 0, 15, Blocks.BARREL);
    }

    /** Una heladeria con un cucurucho enorme en el tejado. */
    private void iceCream() {
        Block tone = pick(Blocks.PINK_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.LIME_CONCRETE, Blocks.YELLOW_CONCRETE);
        path(0, 7, 0, 15, Blocks.SMOOTH_QUARTZ);
        skin(0, 0, 4, 7, 4, 11, (along, y, last) -> y == 0 || y == 4 ? tone : along == 0 || along == last ? Blocks.WHITE_CONCRETE : y < 4 && along % 3 != 0 ? Blocks.GLASS : Blocks.WHITE_CONCRETE);
        door(4, 4, 4, Blocks.WHITE_CONCRETE);
        box(0, 5, 4, 7, 5, 11, Blocks.WHITE_CONCRETE);
        awning(0, 7, 4, 2, 3, pick(Blocks.PINK_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.LIME_WOOL, Blocks.YELLOW_WOOL));
        // El cucurucho
        box(3, 6, 7, 4, 7, 8, Blocks.ORANGE_TERRACOTTA);
        box(2, 8, 6, 5, 9, 9, Blocks.ORANGE_TERRACOTTA);
        round(3.5, 10, 7.5, 2.9, 12, Blocks.PINK_WOOL);
        round(3.5, 13, 7.5, 2.2, 14, Blocks.WHITE_WOOL);
        round(3.5, 15, 7.5, 1.2, 15, Blocks.BROWN_WOOL);
        set(4, 16, 7, Blocks.RED_CONCRETE);
        table(1, 1, Blocks.PINK_WOOL);
        table(6, 1, Blocks.LIGHT_BLUE_WOOL);
        table(3, 14, Blocks.YELLOW_WOOL);
    }

    // --- Nivel 2 ---

    /** Una bolera con un bolo gigante a la entrada. */
    private void bowling() {
        Block tone = pick(Blocks.CYAN_CONCRETE, Blocks.RED_CONCRETE, Blocks.PURPLE_CONCRETE, Blocks.BLUE_CONCRETE);
        skin(0, 0, 5, 7, 7, 15, (along, y, last) -> y == 6 ? Blocks.YELLOW_CONCRETE : y == 7 ? tone : y < 4 && along % 5 != 0 && last == 7 ? Blocks.GLASS : tone);
        for (int u = 0; u < 8; u++) {
            int rise = u == 0 || u == 7 ? 8 : u == 1 || u == 6 ? 9 : 10;
            box(u, 8, 5, u, rise, 15, Blocks.WHITE_CONCRETE);
        }
        box(3, 0, 5, 4, 2, 5, Blocks.LIGHT_GRAY_STAINED_GLASS);
        // El bolo
        box(1, 0, 1, 3, 1, 3, Blocks.WHITE_CONCRETE);
        box(0, 2, 1, 4, 6, 3, Blocks.WHITE_CONCRETE);
        box(1, 2, 0, 3, 6, 4, Blocks.WHITE_CONCRETE);
        box(1, 7, 1, 3, 9, 3, Blocks.WHITE_CONCRETE);
        box(1, 8, 1, 3, 8, 3, Blocks.RED_CONCRETE);
        box(1, 10, 1, 3, 12, 3, Blocks.WHITE_CONCRETE);
        box(1, 11, 1, 3, 11, 3, Blocks.RED_CONCRETE);
        set(2, 13, 2, Blocks.WHITE_CONCRETE);
        // Y la bola
        box(5, 0, 1, 7, 2, 3, Blocks.BLACK_CONCRETE);
        set(6, 2, 1, Blocks.LIGHT_GRAY_CONCRETE);
        set(5, 3, 2, Blocks.AIR);
    }

    /** Un cine de barrio con marquesina de bombillas y cartel vertical. */
    private void cinema() {
        Block wall = pick(Blocks.RED_TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.CYAN_TERRACOTTA, Blocks.PURPLE_TERRACOTTA);
        skin(0, 0, 2, 7, 11, 15, (along, y, last) -> along % 3 == 2 && y > 5 && y < 9 && last == 7 ? Blocks.YELLOW_STAINED_GLASS : wall);
        box(0, 12, 2, 7, 12, 15, Blocks.GRAY_CONCRETE);
        // La fachada, en escalones
        box(0, 12, 2, 7, 13, 2, wall);
        box(1, 14, 2, 6, 14, 2, wall);
        box(2, 15, 2, 5, 15, 2, wall);
        box(1, 0, 2, 6, 2, 2, Blocks.GLASS);
        box(3, 0, 2, 4, 2, 2, Blocks.RED_CONCRETE);
        // La marquesina
        box(0, 3, 0, 7, 4, 1, Blocks.WHITE_CONCRETE);
        for (int u = 0; u < 8; u++) {
            set(u, 5, 0, u % 2 == 0 ? Blocks.SHROOMLIGHT : Blocks.RED_CONCRETE);
            set(u, 3, 0, u % 2 == 1 ? Blocks.BLACK_CONCRETE : Blocks.WHITE_CONCRETE);
        }
        // El cartel
        box(3, 6, 0, 4, 17, 1, Blocks.RED_CONCRETE);
        for (int y = 7; y < 17; y += 2) {
            box(3, y, 0, 4, y, 0, Blocks.SHROOMLIGHT);
        }
        box(2, 18, 0, 5, 18, 1, Blocks.YELLOW_CONCRETE);
        box(1, 0, 1, 1, 1, 1, Blocks.LIGHT_BLUE_CONCRETE);
        box(6, 0, 1, 6, 1, 1, Blocks.ORANGE_CONCRETE);
    }

    /** Un minigolf con molino, estanque y banderines. */
    private void minigolf() {
        path(0, 7, 0, 15, Blocks.GRASS_BLOCK);
        path(1, 2, 1, 14, Blocks.LIME_CONCRETE);
        path(1, 6, 6, 7, Blocks.LIME_CONCRETE);
        path(5, 6, 7, 14, Blocks.LIME_CONCRETE);
        path(3, 4, 9, 13, Blocks.LIGHT_BLUE_CONCRETE);
        box(4, 0, 10, 4, 0, 10, Blocks.STONE);
        // El molino, por el que pasa la bola
        Block wall = pick(Blocks.WHITE_CONCRETE, Blocks.YELLOW_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.PINK_TERRACOTTA);
        box(0, 0, 3, 3, 7, 6, wall);
        box(1, 0, 3, 2, 1, 6, Blocks.BLACK_CONCRETE);
        box(1, 4, 3, 2, 5, 3, GLASS);
        box(0, 8, 3, 3, 8, 6, Blocks.BRICKS);
        box(1, 9, 4, 2, 10, 5, Blocks.BRICKS);
        for (int i = 1; i <= 4; i++) {
            set(1 + i, 7 + i, 2, Blocks.WHITE_WOOL);
            set(1 + i, 8 - i, 2, Blocks.WHITE_WOOL);
            if (i < 3) {
                set(2 - i, 7 + i, 2, Blocks.WHITE_WOOL);
                set(2 - i, 8 - i, 2, Blocks.WHITE_WOOL);
            }
        }
        box(1, 7, 2, 2, 8, 2, Blocks.RED_CONCRETE);
        // Los hoyos
        for (int[] at : new int[][] {{1, 14}, {6, 14}, {6, 7}}) {
            box(at[0], 0, at[1], at[0], 2, at[1], Blocks.OAK_FENCE);
            set(at[0], 3, at[1], Blocks.RED_WOOL);
        }
        // La caseta
        box(5, 0, 1, 7, 2, 4, Blocks.OAK_PLANKS);
        box(5, 1, 1, 6, 1, 1, Blocks.GLASS);
        box(5, 1, 2, 5, 1, 3, Blocks.GLASS);
        awning(5, 7, 3, 0, 4, Blocks.GREEN_WOOL);
        low(0, 15, 7, 15);
        tree(3, 14, 3);
    }

    /** Un club de musica en un sotano: ladrillo oscuro, neon y un saxofon. */
    private void jazz() {
        Block wall = pick(Blocks.POLISHED_DEEPSLATE, Blocks.BROWN_TERRACOTTA, Blocks.BRICKS, Blocks.BLUE_TERRACOTTA);
        skin(0, 0, 2, 7, 11, 13, (along, y, last) -> along > 0 && along < last && y % 4 > 0 && y % 4 < 3 && along % 3 != 0 ? y > 4 ? Blocks.YELLOW_STAINED_GLASS : Blocks.PURPLE_STAINED_GLASS : wall);
        box(0, 12, 2, 7, 12, 13, Blocks.GRAY_CONCRETE);
        rim(0, 13, 2, 7, 13, wall);
        box(0, 3, 1, 7, 3, 1, Blocks.PURPLE_CONCRETE);
        box(5, 0, 2, 6, 2, 2, Blocks.BLACK_CONCRETE);
        // El saxofon, sobre la fachada
        for (int[] at : new int[][] {{5, 12}, {4, 13}, {4, 12}, {4, 11}, {4, 10}, {4, 9}, {4, 8}, {3, 7}, {2, 7}, {1, 8}, {1, 9}, {1, 10}, {2, 10}, {0, 10}}) {
            set(at[0] + 1, at[1], 1, Blocks.GOLD_BLOCK);
        }
        // La terraza de arriba
        box(1, 13, 8, 3, 15, 11, Blocks.WHITE_CONCRETE);
        table(5, 6, Blocks.PURPLE_WOOL);
        box(4, 12, 4, 6, 12, 7, Blocks.SPRUCE_PLANKS);
        box(5, 13, 6, 5, 14, 6, Blocks.OAK_FENCE);
        box(4, 15, 5, 6, 15, 7, Blocks.PURPLE_WOOL);
        box(1, 0, 14, 2, 0, 15, Blocks.BARREL);
        path(0, 7, 14, 15, Blocks.SMOOTH_STONE);
    }

    /** Una trattoria con horno redondo, pergola y una porcion enorme. */
    private void pizzeria() {
        Block wall = pick(Blocks.ORANGE_TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.WHITE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA);
        skin(0, 0, 5, 7, 7, 12, holes(wall, GLASS, 4, 2));
        hip(0, 4, 7, 13, 8, Blocks.BRICKS, 3);
        box(1, 0, 5, 6, 2, 5, Blocks.GLASS);
        door(4, 4, 5, Blocks.DARK_OAK_PLANKS);
        box(0, 3, 4, 2, 3, 4, Blocks.GREEN_CONCRETE);
        box(3, 3, 4, 4, 3, 4, Blocks.WHITE_CONCRETE);
        box(5, 3, 4, 7, 3, 4, Blocks.RED_CONCRETE);
        // La porcion, en el tejado
        for (int row = 0; row < 5; row++) {
            box(1 + row / 2 + row % 2, 15 - row, 5, 6 - row / 2, 15 - row, 5, row == 0 ? Blocks.ORANGE_TERRACOTTA : Blocks.YELLOW_CONCRETE);
        }
        set(3, 14, 4, Blocks.RED_CONCRETE);
        set(5, 14, 4, Blocks.RED_CONCRETE);
        set(3, 12, 4, Blocks.RED_CONCRETE);
        // La pergola con parra
        for (int[] at : new int[][] {{0, 0}, {7, 0}}) {
            box(at[0], 0, at[1], at[0], 2, at[1], Blocks.STRIPPED_OAK_WOOD);
        }
        for (int u = 0; u < 8; u += 2) {
            box(u, 3, 0, u, 3, 3, Blocks.STRIPPED_OAK_WOOD);
            leaf(u + 1, 3, 1, Blocks.OAK_LEAVES);
            leaf(u + 1, 3, 2, Blocks.OAK_LEAVES);
        }
        box(2, 0, 1, 2, 0, 2, Blocks.RED_WOOL);
        box(5, 0, 1, 5, 0, 2, Blocks.RED_WOOL);
        // El horno
        round(3.5, 0, 14, 1.6, 2, Blocks.BRICKS);
        box(3, 3, 14, 3, 11, 14, Blocks.BRICKS);
    }

    // --- Nivel 3 ---

    /** Una discoteca: caja negra con franjas de luz y una bola de espejos. */
    private void disco() {
        path(0, 7, 0, 1, Blocks.BLACK_CONCRETE);
        path(3, 4, 0, 1, Blocks.RED_WOOL);
        Block[] lights = {Blocks.MAGENTA_CONCRETE, Blocks.PURPLE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.LIME_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.RED_CONCRETE};
        skin(0, 0, 2, 7, 15, 14, (along, y, last) -> last == 7 && y > 3 && y < 4 + 3 + (along * 5 + look * 3) % 9 ? lights[(along + look) % 8]
                : last > 7 && (y + along) % 6 == 0 ? lights[(along / 2 + look) % 8] : Blocks.BLACK_CONCRETE);
        box(2, 0, 2, 5, 2, 2, Blocks.PURPLE_STAINED_GLASS);
        box(1, 3, 1, 6, 3, 1, Blocks.WHITE_CONCRETE);
        box(0, 16, 2, 7, 16, 14, Blocks.GRAY_CONCRETE);
        // La bola de espejos
        box(3, 17, 8, 4, 18, 9, Blocks.IRON_BLOCK);
        for (int y = 0; y < 7; y++) {
            double half = Math.sqrt(3.6 * 3.6 - (y - 3) * (y - 3));
            for (int u = 0; u < 8; u++) {
                for (int v = 5; v < 13; v++) {
                    if (Math.hypot(u - 3.5, v - 8.5) <= half) {
                        set(u, 19 + y, v, (u + v + y) % 2 == 0 ? Blocks.WHITE_CONCRETE : (u + y) % 3 == 0 ? Blocks.LIGHT_BLUE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
                    }
                }
            }
        }
        for (int u : new int[] {1, 6}) {
            box(u, 0, 0, u, 1, 0, Blocks.GOLD_BLOCK);
        }
    }

    /** Una torre estrecha de copas con el bar en la azotea, bajo palmeras. */
    private void rooftop() {
        Block frame = pick(Blocks.WHITE_CONCRETE, Blocks.POLISHED_DEEPSLATE, Blocks.SMOOTH_SANDSTONE, Blocks.GRAY_CONCRETE);
        skin(0, 0, 2, 7, 23, 13, (along, y, last) -> y % 4 == 3 || along == 0 || along == last ? frame : look % 2 == 0 ? Blocks.PURPLE_STAINED_GLASS : DARK_GLASS);
        for (int y = 3; y < 23; y += 4) {
            box(0, y, 1, 7, y, 1, Blocks.PINK_CONCRETE);
        }
        box(2, 0, 2, 5, 2, 2, Blocks.GLASS);
        box(0, 24, 1, 7, 24, 14, Blocks.SPRUCE_PLANKS);
        rim(0, 25, 1, 7, 14, Blocks.LIGHT_GRAY_STAINED_GLASS);
        // La piscina y la barra
        box(1, 24, 3, 3, 24, 7, Blocks.LIGHT_BLUE_CONCRETE);
        box(5, 25, 10, 6, 25, 12, Blocks.DARK_OAK_PLANKS);
        box(4, 25, 12, 4, 27, 12, Blocks.STRIPPED_OAK_WOOD);
        box(3, 28, 9, 7, 28, 13, Blocks.HAY_BLOCK);
        box(4, 29, 10, 6, 29, 12, Blocks.HAY_BLOCK);
        for (int[] at : new int[][] {{6, 4}, {2, 11}}) {
            box(at[0], 25, at[1], at[0], 29, at[1], Blocks.STRIPPED_OAK_WOOD);
            for (int[] d : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                leaf(at[0] + d[0], 30, at[1] + d[1], Blocks.JUNGLE_LEAVES);
                leaf(at[0] + 2 * d[0], 29, at[1] + 2 * d[1], Blocks.JUNGLE_LEAVES);
            }
        }
        box(1, 0, 15, 2, 1, 15, Blocks.IRON_BLOCK);
    }

    /** Una sala de juegos con los cuatro palos de la baraja. */
    private void cards() {
        path(0, 7, 0, 2, Blocks.RED_WOOL);
        Block wall = look % 2 == 0 ? Blocks.GREEN_CONCRETE : Blocks.RED_TERRACOTTA;
        skin(0, 0, 3, 7, 15, 14, (along, y, last) -> along == 0 || along == last || y % 8 == 7 ? Blocks.GOLD_BLOCK : last > 7 && y % 8 > 1 && y % 8 < 6 && along % 3 != 0 ? Blocks.YELLOW_STAINED_GLASS : wall);
        box(2, 0, 3, 5, 3, 3, Blocks.YELLOW_STAINED_GLASS);
        box(1, 4, 1, 6, 4, 2, Blocks.GOLD_BLOCK);
        for (int u : new int[] {1, 6}) {
            box(u, 0, 1, u, 3, 1, Blocks.GOLD_BLOCK);
        }
        // Dos naipes en la fachada
        box(1, 8, 2, 3, 13, 2, Blocks.WHITE_CONCRETE);
        box(4, 6, 2, 6, 11, 2, Blocks.WHITE_CONCRETE);
        set(2, 12, 2, Blocks.RED_CONCRETE);
        box(1, 11, 2, 3, 11, 2, Blocks.RED_CONCRETE);
        set(2, 10, 2, Blocks.RED_CONCRETE);
        set(5, 10, 2, Blocks.BLACK_CONCRETE);
        box(4, 9, 2, 6, 9, 2, Blocks.BLACK_CONCRETE);
        set(5, 8, 2, Blocks.BLACK_CONCRETE);
        box(0, 16, 3, 7, 16, 14, Blocks.GRAY_CONCRETE);
        // Un dado en el tejado
        box(1, 17, 6, 6, 22, 11, Blocks.WHITE_CONCRETE);
        for (int[] at : new int[][] {{2, 18}, {2, 21}, {5, 18}, {5, 21}}) {
            set(at[0], at[1], 6, Blocks.BLACK_CONCRETE);
        }
        for (int[] at : new int[][] {{2, 7}, {5, 10}, {2, 10}, {5, 7}, {2, 8}, {5, 8}}) {
            set(at[0], 22, at[1], Blocks.BLACK_CONCRETE);
        }
        for (int[] at : new int[][] {{7, 18}, {8, 20}, {10, 21}}) {
            set(6, at[1], at[0], Blocks.BLACK_CONCRETE);
            set(1, at[1], at[0], Blocks.BLACK_CONCRETE);
        }
    }

    /** Unos banos termales: piedra clara, madera y agua a dos alturas. */
    private void spa() {
        path(0, 7, 0, 15, Blocks.SMOOTH_SANDSTONE);
        Block wood = pick(Blocks.STRIPPED_OAK_WOOD, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.STRIPPED_BIRCH_WOOD, Blocks.STRIPPED_DARK_OAK_WOOD);
        skin(0, 0, 7, 7, 11, 15, (along, y, last) -> y % 4 == 3 ? Blocks.SMOOTH_SANDSTONE : along % 2 == 0 ? wood : GLASS);
        box(0, 12, 7, 7, 12, 15, Blocks.SMOOTH_SANDSTONE);
        skin(0, 0, 3, 7, 3, 6, (along, y, last) -> y == 3 || along % 7 == 0 ? Blocks.SMOOTH_SANDSTONE : GLASS);
        // La piscina de arriba y su cascada
        box(0, 4, 3, 7, 4, 6, Blocks.SMOOTH_SANDSTONE);
        box(1, 4, 4, 6, 4, 6, Blocks.LIGHT_BLUE_CONCRETE);
        box(3, 0, 2, 4, 4, 3, Blocks.LIGHT_BLUE_CONCRETE);
        path(1, 6, 1, 2, Blocks.LIGHT_BLUE_CONCRETE);
        box(1, 13, 9, 6, 13, 14, Blocks.SMOOTH_SANDSTONE);
        box(2, 13, 10, 5, 13, 13, Blocks.CYAN_CONCRETE);
        for (int u : new int[] {1, 6}) {
            box(u, 14, 14, u, 16, 14, wood);
        }
        box(1, 17, 12, 6, 17, 15, wood);
        for (int u : new int[] {0, 7}) {
            leaf(u, 0, 1, Blocks.JUNGLE_LEAVES);
            leaf(u, 0, 2, Blocks.JUNGLE_LEAVES);
            leaf(u, 1, 2, Blocks.JUNGLE_LEAVES);
            leaf(u, 5, 3, Blocks.FLOWERING_AZALEA_LEAVES);
        }
    }

    /** Una casa encantada: torcida, morada y con ojos en las ventanas. */
    private void haunted() {
        path(0, 7, 0, 15, Blocks.PODZOL);
        path(3, 4, 0, 3, Blocks.SOUL_SAND);
        Block wood = look % 2 == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.WARPED_PLANKS;
        Skin skin = (along, y, last) -> along > 0 && along < last && y % 4 > 0 && y % 4 < 3 && along % 3 != 0 ? (along + y / 4) % 2 == 0 ? Blocks.PURPLE_STAINED_GLASS : Blocks.ORANGE_STAINED_GLASS : wood;
        skin(1, 0, 4, 7, 7, 12, skin);
        // Los pisos de arriba se van de lado
        skin(0, 8, 5, 6, 13, 12, skin);
        gableDeep(0, 4, 6, 13, 14, Blocks.POLISHED_DEEPSLATE, wood);
        box(4, 8, 4, 7, 19, 7, wood);
        for (int y = 9; y < 19; y += 4) {
            box(5, y, 4, 6, y + 1, 4, Blocks.ORANGE_STAINED_GLASS);
            box(7, y, 5, 7, y + 1, 6, Blocks.ORANGE_STAINED_GLASS);
        }
        for (int step = 0; step < 2; step++) {
            box(4 + step, 20 + 3 * step, 4 + step, 7 - step, 22 + 3 * step, 7 - step, Blocks.PURPLE_TERRACOTTA);
        }
        box(3, 0, 4, 4, 2, 4, Blocks.BLACK_CONCRETE);
        box(0, 8, 4, 3, 8, 4, wood);
        // Calabazas, lapidas y un arbol seco
        set(1, 0, 1, Blocks.PUMPKIN);
        set(6, 0, 1, Blocks.PUMPKIN);
        set(6, 0, 2, Blocks.PUMPKIN);
        set(6, 1, 2, Blocks.PUMPKIN);
        box(1, 0, 14, 1, 1, 14, Blocks.STONE_BRICKS);
        box(3, 0, 14, 3, 1, 14, Blocks.STONE_BRICKS);
        box(6, 0, 14, 6, 5, 14, Blocks.DARK_OAK_WOOD);
        set(5, 4, 14, Blocks.DARK_OAK_WOOD);
        set(7, 5, 14, Blocks.DARK_OAK_WOOD);
        set(5, 5, 14, Blocks.DARK_OAK_WOOD);
        for (int u : new int[] {0, 2, 5, 7}) {
            box(u, 0, 0, u, 1, 0, Blocks.POLISHED_BLACKSTONE_WALL);
        }
    }
}
