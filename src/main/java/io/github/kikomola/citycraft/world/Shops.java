package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Las tiendas de la 0.2: cinco por nivel. Todas miden 8 por 16, con la calle en v = 0. */
final class Shops extends Plan {
    private final Block color;

    private Shops(Canvas canvas, Building building) {
        super(canvas, building);
        this.color = pick(Blocks.RED_WOOL, Blocks.GREEN_WOOL, Blocks.BLUE_WOOL, Blocks.ORANGE_WOOL);
    }

    /** @param form de 0 a 4 */
    static void paint(Canvas canvas, Building building, int form) {
        Shops shops = new Shops(canvas, building);
        shops.ground(Blocks.SMOOTH_STONE);
        switch (building.grade() * 10 + form) {
            case 10 -> shops.grocer();
            case 11 -> shops.hardware();
            case 12 -> shops.bakery();
            case 13 -> shops.stalls();
            case 14 -> shops.workshop();
            case 20 -> shops.arches();
            case 21 -> shops.supermarket();
            case 22 -> shops.pharmacy();
            case 23 -> shops.clock();
            case 24 -> shops.arcade();
            case 30 -> shops.cube();
            case 31 -> shops.jeweller();
            case 32 -> shops.boxes();
            case 33 -> shops.greenhouse();
            default -> shops.screens();
        }
    }

    /** Un escaparate de lado a lado con la puerta donde se diga. */
    private void front(int u0, int u1, int v, int height, int door) {
        box(u0, 0, v, u1, height - 1, v, Blocks.GLASS);
        box(door, 0, v, door, 1, v, Blocks.DARK_OAK_PLANKS);
    }

    /** Las cajas del patio de atras. */
    private void crates() {
        box(1, 0, 13, 2, 0, 14, Blocks.BARREL);
        set(1, 1, 14, Blocks.BARREL);
        box(5, 0, 14, 6, 0, 14, Blocks.OAK_PLANKS);
    }

    // --- Nivel 1 ---

    /** Un colmado de madera con falsa fachada y la fruta en la acera. */
    private void grocer() {
        Block wood = pick(Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.BIRCH_PLANKS, Blocks.ACACIA_PLANKS);
        skin(0, 0, 3, 7, 3, 12, holes(wood, GLASS, 4, 3));
        gableDeep(0, 4, 7, 12, 4, Blocks.DARK_OAK_PLANKS, wood);
        box(0, 4, 3, 7, 7, 3, wood);
        box(1, 8, 3, 6, 8, 3, wood);
        box(1, 5, 2, 6, 6, 2, Blocks.WHITE_WOOL);
        box(2, 5, 2, 5, 5, 2, color);
        front(1, 6, 3, 3, 4);
        box(0, 3, 1, 7, 3, 2, Blocks.DARK_OAK_PLANKS);
        for (int u : new int[] {0, 7}) {
            box(u, 0, 1, u, 2, 1, Blocks.STRIPPED_SPRUCE_WOOD);
        }
        set(1, 0, 1, Blocks.MELON);
        set(2, 0, 1, Blocks.PUMPKIN);
        set(6, 0, 1, Blocks.HAY_BLOCK);
        set(1, 0, 2, Blocks.BARREL);
        set(2, 0, 2, Blocks.BARREL);
        crates();
    }

    /** Una ferreteria de ladrillo con vivienda encima y un cartel en bandera. */
    private void hardware() {
        Block wall = pick(Blocks.BRICKS, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.CYAN_TERRACOTTA, Blocks.BROWN_TERRACOTTA);
        skin(0, 0, 2, 7, 7, 11, holes(wall, GLASS, 4, 2));
        front(1, 6, 2, 3, 2);
        box(0, 3, 1, 7, 3, 2, Blocks.YELLOW_CONCRETE);
        for (int u = 1; u < 8; u += 2) {
            set(u, 3, 1, Blocks.BLACK_CONCRETE);
        }
        gableWide(0, 1, 7, 12, 8, Blocks.DEEPSLATE_TILES, wall);
        box(7, 4, 0, 7, 6, 1, color);
        set(7, 5, 0, Blocks.WHITE_WOOL);
        // Tablones y sacos en la acera
        box(5, 0, 1, 7, 0, 1, Blocks.OAK_PLANKS);
        box(5, 1, 1, 6, 1, 1, Blocks.SPRUCE_PLANKS);
        box(1, 0, 13, 3, 1, 14, Blocks.COBBLESTONE);
        box(5, 0, 13, 6, 1, 15, Blocks.STRIPPED_OAK_WOOD);
    }

    /** Una panaderia encalada con vigas a la vista y el horno detras. */
    private void bakery() {
        skin(0, 0, 3, 7, 6, 10, (along, y, last) -> along == 0 || along == last || y == 3 || y == 6 ? Blocks.STRIPPED_DARK_OAK_WOOD
                : y > 3 && along % 3 != 0 ? GLASS : Blocks.WHITE_TERRACOTTA);
        gableDeep(0, 2, 7, 11, 7, pick(Blocks.BRICKS, Blocks.RED_TERRACOTTA, Blocks.DARK_OAK_PLANKS, Blocks.BRICKS), Blocks.WHITE_TERRACOTTA);
        box(3, 8, 3, 4, 8, 3, GLASS);
        front(1, 6, 3, 3, 5);
        awning(0, 7, 3, 1, 2, Blocks.ORANGE_WOOL);
        // El horno, con su chimenea
        box(2, 0, 11, 5, 2, 13, Blocks.BRICKS);
        box(3, 3, 12, 4, 12, 13, Blocks.BRICKS);
        box(3, 13, 12, 4, 13, 13, Blocks.SMOOTH_STONE);
        box(7, 0, 12, 7, 1, 14, Blocks.OAK_WOOD);
        set(0, 0, 1, Blocks.HAY_BLOCK);
        set(0, 0, 2, Blocks.HAY_BLOCK);
        leaf(7, 0, 1, Blocks.FLOWERING_AZALEA_LEAVES);
    }

    /** Un mercadillo: seis puestos con toldos de colores y una caseta al fondo. */
    private void stalls() {
        path(0, 7, 0, 15, Blocks.STONE_BRICKS);
        Block[] cloth = {Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.LIME_WOOL, Blocks.ORANGE_WOOL, Blocks.PINK_WOOL};
        Block[] goods = {Blocks.MELON, Blocks.PUMPKIN, Blocks.HAY_BLOCK, Blocks.BARREL, Blocks.HONEYCOMB_BLOCK, Blocks.MOSS_BLOCK};
        for (int i = 0; i < 6; i++) {
            int u = i % 2 * 5;
            int v = 1 + i / 2 * 4;
            box(u, 0, v, u + 2, 0, v + 2, Blocks.SPRUCE_PLANKS);
            box(u, 1, v, u + 2, 1, v, goods[(i + look) % 6]);
            for (int[] at : new int[][] {{u, v + 2}, {u + 2, v + 2}}) {
                box(at[0], 1, at[1], at[0], 2, at[1], Blocks.OAK_FENCE);
            }
            for (int du = 0; du < 3; du++) {
                box(u + du, 3, v, u + du, 3, v + 2, du % 2 == 0 ? cloth[(i + look) % 6] : Blocks.WHITE_WOOL);
            }
            box(u, 4, v + 1, u + 2, 4, v + 1, cloth[(i + look) % 6]);
        }
        skin(0, 0, 13, 7, 3, 15, holes(Blocks.BRICKS, GLASS, 4, 2));
        box(0, 4, 13, 7, 4, 15, Blocks.GRAY_CONCRETE);
    }

    /** Un taller con el tejado en diente de sierra y el porton abierto. */
    private void workshop() {
        Block wall = pick(Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.GREEN_TERRACOTTA);
        skin(0, 0, 3, 7, 4, 13, holes(wall, GLASS, 5, 2));
        for (int part = 0; part < 3; part++) {
            int v = 3 + part * 4;
            for (int row = 0; row < 3; row++) {
                box(0, 5 + 2 - row, v + row, 7, 5 + 2 - row, v + row, Blocks.LIGHT_GRAY_CONCRETE);
                box(0, 5, v + row, 0, 7 - row, v + row, wall);
                box(7, 5, v + row, 7, 7 - row, v + row, wall);
            }
            box(1, 5, v, 6, 6, v, GLASS);
        }
        box(0, 5, 14, 7, 5, 14, Blocks.LIGHT_GRAY_CONCRETE);
        box(1, 0, 3, 5, 3, 3, Blocks.BLACK_CONCRETE);
        box(1, 3, 3, 5, 3, 3, Blocks.IRON_BLOCK);
        box(1, 4, 2, 6, 4, 3, color);
        // Un coche a medio arreglar y unas ruedas
        box(2, 0, 1, 4, 0, 4, pick(Blocks.WHITE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.RED_CONCRETE));
        box(2, 1, 2, 4, 1, 3, Blocks.GRAY_STAINED_GLASS);
        box(7, 0, 1, 7, 1, 1, Blocks.BLACK_CONCRETE);
        set(0, 0, 1, Blocks.BLACK_CONCRETE);
    }

    // --- Nivel 2 ---

    /** Una tienda de telas en una casa antigua: arcos altos y balaustrada. */
    private void arches() {
        Block wall = pick(Blocks.SMOOTH_SANDSTONE, Blocks.WHITE_TERRACOTTA, Blocks.PINK_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA);
        skin(0, 0, 2, 7, 11, 12, holes(wall, GLASS, 4, 2));
        for (int u : new int[] {0, 3, 4, 7}) {
            box(u, 0, 1, u, 8, 1, Blocks.SMOOTH_QUARTZ);
        }
        for (int u : new int[] {1, 5}) {
            box(u, 0, 2, u + 1, 6, 2, Blocks.GLASS);
            box(u, 3, 2, u + 1, 3, 2, color);
            box(u, 7, 1, u + 1, 8, 2, Blocks.SMOOTH_QUARTZ);
        }
        box(3, 0, 2, 4, 1, 2, Blocks.DARK_OAK_PLANKS);
        box(3, 2, 2, 4, 6, 2, Blocks.GLASS);
        box(0, 12, 1, 7, 12, 12, Blocks.SMOOTH_QUARTZ);
        for (int u = 0; u < 8; u += 2) {
            set(u, 13, 1, Blocks.SMOOTH_QUARTZ);
        }
        box(1, 13, 5, 6, 14, 10, Blocks.DEEPSLATE_TILES);
        box(2, 15, 6, 5, 15, 9, Blocks.DEEPSLATE_TILES);
        crates();
    }

    /** Un supermercado de barrio con boveda y carros en la puerta. */
    private void supermarket() {
        Block tone = pick(Blocks.LIME_CONCRETE, Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.ORANGE_CONCRETE);
        skin(0, 0, 3, 7, 4, 15, (along, y, last) -> y == 4 ? tone : along % 4 == 0 ? Blocks.WHITE_CONCRETE : y > 1 && y < 4 ? GLASS : Blocks.LIGHT_GRAY_CONCRETE);
        int[] rise = {5, 7, 8, 8, 8, 8, 7, 5};
        for (int u = 0; u < 8; u++) {
            box(u, 5, 3, u, rise[u], 3, u > 0 && u < 7 ? Blocks.GLASS : tone);
            box(u, 5, 15, u, rise[u], 15, Blocks.WHITE_CONCRETE);
            box(u, rise[u], 4, u, rise[u], 14, Blocks.WHITE_CONCRETE);
            if (u == 1 || u == 6) {
                box(u, 5, 4, u, 6, 14, Blocks.WHITE_CONCRETE);
            }
            set(u, rise[u], 3, tone);
        }
        box(3, 9, 5, 4, 9, 13, GLASS);
        front(1, 6, 3, 3, 3);
        box(3, 0, 3, 4, 1, 3, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(0, 3, 1, 7, 3, 2, tone);
        box(0, 0, 1, 0, 2, 1, Blocks.WHITE_CONCRETE);
        box(7, 0, 1, 7, 2, 1, Blocks.WHITE_CONCRETE);
        box(1, 0, 1, 1, 0, 2, Blocks.IRON_BARS);
        box(6, 5, 2, 7, 9, 2, tone);
        box(6, 7, 2, 7, 7, 2, Blocks.WHITE_CONCRETE);
    }

    /** Una farmacia: fachada blanca y una cruz verde que se ve desde lejos. */
    private void pharmacy() {
        skin(0, 0, 2, 7, 8, 12, (along, y, last) -> y % 4 == 3 || y == 8 || along == 0 || along == last ? Blocks.WHITE_CONCRETE : y > 3 && along % 2 == 1 ? Blocks.LIGHT_GRAY_CONCRETE : GLASS);
        front(1, 6, 2, 3, 4);
        box(0, 3, 1, 7, 3, 2, Blocks.GREEN_CONCRETE);
        box(0, 9, 2, 7, 9, 12, Blocks.LIGHT_GRAY_CONCRETE);
        rim(0, 10, 2, 7, 12, Blocks.WHITE_CONCRETE);
        // La cruz
        box(2, 10, 2, 5, 15, 2, Blocks.WHITE_CONCRETE);
        box(3, 9, 1, 4, 14, 1, Blocks.LIME_CONCRETE);
        box(1, 11, 1, 6, 12, 1, Blocks.LIME_CONCRETE);
        box(1, 11, 2, 6, 12, 2, Blocks.WHITE_CONCRETE);
        skin(1, 10, 7, 6, 12, 11, (along, y, last) -> y == 1 && along % 2 == 1 ? GLASS : Blocks.WHITE_CONCRETE);
        box(1, 13, 7, 6, 13, 11, Blocks.GREEN_CONCRETE);
        leaf(0, 0, 1, Blocks.AZALEA_LEAVES);
        leaf(7, 0, 1, Blocks.AZALEA_LEAVES);
        crates();
    }

    /** Una relojeria con su torre en la esquina. */
    private void clock() {
        Block wall = pick(Blocks.BRICKS, Blocks.STONE_BRICKS, Blocks.YELLOW_TERRACOTTA, Blocks.CYAN_TERRACOTTA);
        skin(0, 0, 3, 7, 7, 13, holes(wall, GLASS, 4, 2));
        gableWide(0, 3, 7, 13, 8, Blocks.DEEPSLATE_TILES, wall);
        front(5, 7, 3, 3, 6);
        awning(4, 7, 3, 1, 2, color);
        // La torre
        box(0, 0, 1, 4, 15, 5, wall);
        for (int y : new int[] {3, 7, 15}) {
            box(0, y, 1, 4, y, 5, Blocks.SMOOTH_SANDSTONE);
        }
        box(1, 0, 1, 3, 2, 1, Blocks.GLASS);
        box(2, 5, 1, 2, 6, 1, GLASS);
        for (int y = 10; y <= 13; y++) {
            boolean wide = y == 11 || y == 12;
            box(wide ? 1 : 2, y, 1, wide ? 3 : 2, y, 1, Blocks.WHITE_CONCRETE);
            box(0, y, wide ? 2 : 3, 0, y, wide ? 4 : 3, Blocks.WHITE_CONCRETE);
            box(4, y, wide ? 2 : 3, 4, y, wide ? 4 : 3, Blocks.WHITE_CONCRETE);
        }
        box(2, 11, 1, 2, 12, 1, Blocks.BLACK_CONCRETE);
        set(4, 12, 3, Blocks.BLACK_CONCRETE);
        set(0, 12, 3, Blocks.BLACK_CONCRETE);
        for (int step = 0; step < 3; step++) {
            box(step, 16 + 2 * step, 1 + step, 4 - step, 17 + 2 * step, 5 - step, Blocks.CUT_COPPER);
        }
        set(2, 22, 3, Blocks.GOLD_BLOCK);
        box(1, 0, 14, 2, 1, 15, Blocks.BARREL);
    }

    /** Un pasaje cubierto: tiendas a los dos lados y boveda de cristal. */
    private void arcade() {
        Block wall = pick(Blocks.WHITE_TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.PINK_TERRACOTTA);
        path(2, 5, 0, 15, look % 2 == 0 ? Blocks.POLISHED_DIORITE : Blocks.POLISHED_ANDESITE);
        for (int u : new int[] {0, 6}) {
            box(u, 0, 1, u + 1, 8, 15, wall);
            for (int v = 2; v < 15; v += 3) {
                int in = u == 0 ? 1 : 6;
                int out = u == 0 ? 0 : 7;
                box(in, 0, v, in, 2, v + 1, Blocks.GLASS);
                box(in, 5, v, in, 6, v + 1, GLASS);
                box(out, 1, v, out, 2, v + 1, GLASS);
                box(out, 5, v, out, 6, v + 1, GLASS);
            }
            box(u, 9, 1, u + 1, 9, 15, Blocks.SMOOTH_QUARTZ);
        }
        for (int v = 1; v < 16; v++) {
            Block rib = v % 3 == 1 ? Blocks.WHITE_CONCRETE : GLASS;
            box(2, 9, v, 2, 10, v, rib);
            box(5, 9, v, 5, 10, v, rib);
            box(3, 11, v, 4, 11, v, rib);
        }
        // La portada
        box(0, 9, 1, 7, 10, 1, wall);
        box(1, 11, 1, 6, 12, 1, wall);
        box(2, 13, 1, 5, 13, 1, Blocks.SMOOTH_QUARTZ);
        box(2, 7, 1, 5, 8, 1, color);
        box(3, 10, 1, 4, 11, 1, Blocks.YELLOW_STAINED_GLASS);
        for (int v = 3; v < 15; v += 5) {
            set(3, 0, v, Blocks.OAK_PLANKS);
            set(4, 0, v, Blocks.OAK_PLANKS);
        }
    }

    // --- Nivel 3 ---

    /** Un cubo de cristal que ocupa todo el frente, con lo que se vende flotando dentro. */
    private void cube() {
        path(0, 7, 0, 15, Blocks.SMOOTH_QUARTZ);
        Block tone = pick(Blocks.ORANGE_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.LIME_CONCRETE);
        rim(0, 0, 2, 7, 9, Blocks.WHITE_CONCRETE);
        for (int y = 0; y < 14; y++) {
            rim(0, y, 2, 7, 9, Blocks.GLASS);
        }
        for (int[] post : new int[][] {{0, 2}, {7, 2}, {0, 9}, {7, 9}}) {
            box(post[0], 0, post[1], post[0], 14, post[1], Blocks.WHITE_CONCRETE);
        }
        box(0, 14, 2, 7, 14, 9, Blocks.WHITE_CONCRETE);
        box(2, 15, 4, 5, 15, 7, GLASS);
        box(2, 2, 4, 3, 3, 5, tone);
        box(4, 6, 5, 5, 7, 6, tone);
        box(2, 10, 6, 3, 11, 7, tone);
        box(2, 4, 4, 5, 4, 7, Blocks.WHITE_CONCRETE);
        box(1, 9, 5, 6, 9, 8, Blocks.WHITE_CONCRETE);
        box(3, 0, 2, 4, 2, 2, Blocks.LIGHT_GRAY_STAINED_GLASS);
        // El almacen, detras
        skin(0, 0, 10, 7, 17, 14, (along, y, last) -> y % 6 == 5 ? tone : Blocks.WHITE_CONCRETE);
        box(0, 18, 10, 7, 18, 14, Blocks.LIGHT_GRAY_CONCRETE);
        box(2, 19, 11, 4, 19, 13, Blocks.IRON_BLOCK);
        leaf(0, 0, 0, Blocks.FLOWERING_AZALEA_LEAVES);
        leaf(7, 0, 0, Blocks.FLOWERING_AZALEA_LEAVES);
    }

    /** Una joyeria en piedra negra con perfiles dorados. */
    private void jeweller() {
        path(0, 7, 0, 2, Blocks.POLISHED_BLACKSTONE);
        Block stone = look % 2 == 0 ? Blocks.POLISHED_BLACKSTONE : Blocks.POLISHED_DEEPSLATE;
        skin(0, 0, 2, 7, 16, 13, (along, y, last) -> y == 4 || y == 12 || y == 16 ? Blocks.GOLD_BLOCK : along == 0 || along == last || along == 3 || along == 4 || y < 1 || y > 12 ? stone : y == 8 ? stone : GLASS);
        box(3, 0, 2, 4, 3, 2, Blocks.YELLOW_STAINED_GLASS);
        box(2, 0, 1, 2, 3, 1, Blocks.GOLD_BLOCK);
        box(5, 0, 1, 5, 3, 1, Blocks.GOLD_BLOCK);
        box(1, 4, 0, 6, 4, 1, stone);
        box(0, 17, 2, 7, 17, 13, stone);
        skin(1, 18, 4, 6, 20, 11, (along, y, last) -> y == 1 && along % 2 == 1 ? Blocks.YELLOW_STAINED_GLASS : stone);
        box(1, 21, 4, 6, 21, 11, Blocks.GOLD_BLOCK);
        // El diamante del tejado
        box(3, 22, 7, 4, 22, 8, Blocks.DIAMOND_BLOCK);
        box(2, 23, 6, 5, 24, 9, Blocks.DIAMOND_BLOCK);
        box(3, 25, 7, 4, 25, 8, Blocks.DIAMOND_BLOCK);
        leaf(0, 0, 0, Blocks.AZALEA_LEAVES);
        leaf(7, 0, 0, Blocks.AZALEA_LEAVES);
    }

    /** Cuatro cajas de escaparate, cada una mirando un poco a otro lado. */
    private void boxes() {
        path(0, 7, 0, 15, Blocks.POLISHED_ANDESITE);
        Block[] tones = {Blocks.WHITE_CONCRETE, Blocks.BLACK_CONCRETE, pick(Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.PINK_CONCRETE), Blocks.WHITE_CONCRETE};
        int[][] at = {{1, 4, 7, 13}, {0, 2, 6, 11}, {1, 3, 7, 14}, {0, 1, 5, 9}};
        for (int i = 0; i < 4; i++) {
            Block tone = tones[i];
            int[] b = at[i];
            int y = 5 * i;
            skin(b[0], y, b[1], b[2], y + 4, b[3], (along, row, last) -> along == 0 || along == last || row == 0 || row == 4 ? tone : last > 7 && along % 4 == 0 ? tone : Blocks.GLASS);
            box(b[0], y + 5, b[1], b[2], y + 5, b[3], i == 3 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.SPRUCE_PLANKS);
        }
        rim(0, 21, 1, 5, 9, Blocks.LIGHT_GRAY_STAINED_GLASS);
        planter(1, 16, 12, 6, 14);
        planter(1, 6, 13, 7, 13);
        box(3, 0, 4, 4, 2, 4, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(1, 21, 6, 3, 22, 8, Blocks.LIGHT_GRAY_CONCRETE);
    }

    /** Una floristeria con invernadero en lo alto y plantas por toda la fachada. */
    private void greenhouse() {
        Block wood = pick(Blocks.STRIPPED_OAK_WOOD, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.STRIPPED_BIRCH_WOOD, Blocks.STRIPPED_DARK_OAK_WOOD);
        skin(0, 0, 3, 7, 11, 12, (along, y, last) -> along == 0 || along == last || y % 4 == 3 ? wood : along % 3 == 2 ? Blocks.MOSS_BLOCK : GLASS);
        front(1, 6, 3, 3, 3);
        for (int y = 4; y < 12; y += 4) {
            box(0, y - 1, 2, 7, y - 1, 2, wood);
            planter(0, y, 2, 7, 2);
        }
        box(0, 12, 2, 7, 12, 13, wood);
        // El invernadero
        for (int step = 0; step < 4; step++) {
            for (int v = 3; v <= 12; v++) {
                Block pane = v % 3 == 0 ? Blocks.WHITE_CONCRETE : GLASS;
                int from = step == 0 ? 13 : 15 + step;
                box(step, from, v, step, 16 + step, v, pane);
                box(7 - step, from, v, 7 - step, 16 + step, v, pane);
                if (v == 3 || v == 12) {
                    box(step, 13, v, 7 - step, 16 + step, v, step == 0 ? Blocks.GLASS : GLASS);
                }
            }
        }
        planter(1, 13, 4, 6, 11);
        for (int u = 0; u < 8; u++) {
            if (u != 3 && u != 4) {
                leaf(u, 0, u % 2, u % 3 == 0 ? Blocks.CHERRY_LEAVES : Blocks.FLOWERING_AZALEA_LEAVES);
            }
        }
        path(1, 6, 13, 15, Blocks.GRASS_BLOCK);
        tree(3, 14, 3);
    }

    /** Un edificio estrecho con pantallas de colores de arriba abajo. */
    private void screens() {
        path(0, 7, 0, 2, Blocks.POLISHED_DEEPSLATE);
        Block[] shine = {Blocks.MAGENTA_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE, Blocks.RED_CONCRETE};
        skin(0, 0, 2, 7, 27, 13, (along, y, last) -> y % 4 == 3 || along == 0 || along == last ? Blocks.GRAY_CONCRETE : GLASS);
        front(1, 6, 2, 3, 4);
        box(0, 3, 1, 7, 3, 1, Blocks.SEA_LANTERN);
        for (int i = 0; i < 4; i++) {
            Block tone = shine[(i + look) % 5];
            int y = 5 + i * 5;
            box(1, y, 1, 6, y + 3, 1, tone);
            box(i % 2 == 0 ? 2 : 4, y + 1, 1, i % 2 == 0 ? 3 : 5, y + 2, 1, Blocks.WHITE_CONCRETE);
        }
        box(7, 4, 0, 7, 24, 1, shine[(look + 4) % 5]);
        for (int y = 6; y < 24; y += 4) {
            box(7, y, 0, 7, y + 1, 0, Blocks.WHITE_CONCRETE);
        }
        box(0, 28, 2, 7, 28, 13, Blocks.LIGHT_GRAY_CONCRETE);
        rim(0, 29, 2, 7, 13, Blocks.GRAY_CONCRETE);
        box(1, 29, 8, 3, 31, 10, Blocks.LIGHT_GRAY_CONCRETE);
        box(5, 29, 10, 5, 35, 10, Blocks.IRON_BLOCK);
        set(5, 36, 10, Blocks.REDSTONE_BLOCK);
        crates();
    }
}
