package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Los bloques de pisos de la 0.2: cinco por nivel. Todos miden 16 por 16, con la calle en v = 0. */
final class Flats extends Plan {
    private Flats(Canvas canvas, Building building) {
        super(canvas, building);
    }

    /** @param form de 0 a 4 */
    static void paint(Canvas canvas, Building building, int form) {
        Flats flats = new Flats(canvas, building);
        flats.lawn();
        switch (building.grade() * 10 + form) {
            case 10 -> flats.courtyard();
            case 11 -> flats.pair();
            case 12 -> flats.fireEscapes();
            case 13 -> flats.galleries();
            case 14 -> flats.dormers();
            case 20 -> flats.stacked();
            case 21 -> flats.cross();
            case 22 -> flats.waves();
            case 23 -> flats.corner();
            case 24 -> flats.steps();
            case 30 -> flats.forest();
            case 31 -> flats.bridge();
            case 32 -> flats.round();
            case 33 -> flats.voids();
            default -> flats.crown();
        }
    }

    // --- Nivel 1 ---

    /** Una corrala: cinco plantas en forma de U alrededor de un patio con corredores. */
    private void courtyard() {
        path(4, 11, 0, 9, Blocks.POLISHED_ANDESITE);
        Block wall = pick(Blocks.WHITE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.PINK_TERRACOTTA);
        Skin windows = holes(wall, GLASS, 4, 2);
        skin(0, 0, 1, 4, 19, 14, windows);
        skin(11, 0, 1, 15, 19, 14, windows);
        skin(5, 0, 10, 10, 19, 14, windows);
        for (int y = 3; y < 20; y += 4) {
            // Los corredores dan al patio
            box(5, y, 9, 10, y, 9, Blocks.SPRUCE_PLANKS);
            box(5, y, 3, 5, y, 9, Blocks.SPRUCE_PLANKS);
            box(10, y, 3, 10, y, 9, Blocks.SPRUCE_PLANKS);
            if (y < 19) {
                box(6, y + 1, 9, 9, y + 1, 9, Blocks.OAK_FENCE);
                box(5, y + 1, 3, 5, y + 1, 9, Blocks.OAK_FENCE);
                box(10, y + 1, 3, 10, y + 1, 9, Blocks.OAK_FENCE);
            }
        }
        for (int step = 0; step < 2; step++) {
            box(step, 20 + step, 1 + step, 4 - step, 20 + step, 14 - step, Blocks.BRICKS);
            box(11 + step, 20 + step, 1 + step, 15 - step, 20 + step, 14 - step, Blocks.BRICKS);
            box(4 - step, 20 + step, 10 + step, 11 + step, 20 + step, 14 - step, Blocks.BRICKS);
        }
        // La tapia de la calle, con su arco
        box(5, 0, 1, 10, 3, 1, wall);
        box(6, 0, 1, 9, 2, 1, Blocks.AIR);
        path(7, 8, 5, 6, Blocks.GRASS_BLOCK);
        tree(7, 5, 5);
    }

    /** Dos bloques bajos girados el uno respecto del otro, con un jardin en medio. */
    private void pair() {
        path(7, 8, 0, 15, Blocks.SMOOTH_STONE);
        Block color = pick(Blocks.ORANGE_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.LIME_CONCRETE, Blocks.YELLOW_CONCRETE);
        Skin skin = (along, y, last) -> y % 4 == 3 ? Blocks.LIGHT_GRAY_CONCRETE : along == 0 || along == last ? color : y % 4 > 0 && along % 3 != 0 ? GLASS : Blocks.WHITE_CONCRETE;
        skin(0, 0, 2, 6, 23, 8, skin);
        flat(0, 2, 6, 8, 24, Blocks.LIGHT_GRAY_CONCRETE, color);
        skin(9, 0, 6, 15, 19, 14, skin);
        flat(9, 6, 15, 14, 20, Blocks.LIGHT_GRAY_CONCRETE, color);
        plant(1, 25, 4);
        box(11, 21, 9, 13, 23, 11, Blocks.LIGHT_GRAY_CONCRETE);
        for (int y = 3; y < 23; y += 4) {
            balcony(2, 4, y, 1, 2, Blocks.LIGHT_GRAY_CONCRETE, color);
            if (y < 19) {
                balcony(11, 13, y, 5, 6, Blocks.LIGHT_GRAY_CONCRETE, color);
            }
        }
        tree(12, 2, 4);
        tree(3, 12, 4);
        low(9, 0, 15, 0);
        low(0, 15, 6, 15);
        flowers(9, 4, 10, 4);
    }

    /** Un bloque de ladrillo con la escalera de incendios en la fachada y un deposito de agua arriba. */
    private void fireEscapes() {
        path(0, 15, 0, 15, Blocks.SMOOTH_STONE);
        Block brick = pick(Blocks.BRICKS, Blocks.BROWN_TERRACOTTA, Blocks.BRICKS, Blocks.RED_TERRACOTTA);
        skin(1, 0, 2, 14, 23, 13, holes(brick, GLASS, 4, 2));
        box(1, 3, 1, 14, 3, 1, Blocks.SMOOTH_SANDSTONE);
        box(1, 0, 2, 14, 0, 2, Blocks.POLISHED_DEEPSLATE);
        door(7, 8, 2, Blocks.DARK_OAK_PLANKS);
        for (int y = 7, side = 0; y < 24; y += 4, side++) {
            box(9, y, 1, 13, y, 1, Blocks.IRON_BLOCK);
            for (int step = 0; step < 4 && y < 23; step++) {
                set(side % 2 == 0 ? 10 + step : 12 - step, y + step + 1, 1, Blocks.POLISHED_BLACKSTONE);
            }
        }
        box(0, 24, 1, 15, 24, 14, Blocks.SMOOTH_SANDSTONE);
        box(1, 25, 2, 14, 25, 13, Blocks.GRAY_CONCRETE);
        // El deposito
        for (int u : new int[] {3, 6}) {
            for (int v : new int[] {8, 11}) {
                box(u, 26, v, u, 27, v, Blocks.POLISHED_BLACKSTONE);
            }
        }
        round(4.5, 28, 9.5, 2.3, 31, Blocks.SPRUCE_PLANKS);
        round(4.5, 32, 9.5, 1.6, 32, Blocks.DEEPSLATE_TILES);
        round(4.5, 33, 9.5, 0.8, 33, Blocks.DEEPSLATE_TILES);
        box(10, 26, 5, 12, 27, 7, Blocks.LIGHT_GRAY_CONCRETE);
        box(1, 0, 15, 3, 0, 15, Blocks.GREEN_CONCRETE);
        low(9, 0, 14, 0);
        low(1, 0, 6, 0);
    }

    /** Un bloque al que se entra por galerias abiertas, con cada puerta de un color. */
    private void galleries() {
        path(0, 15, 0, 3, Blocks.SMOOTH_STONE);
        Block[] doors = {Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE};
        Block wall = look % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE;
        skin(1, 0, 5, 14, 23, 13, holes(wall, GLASS, 4, 2));
        for (int floor = 0; floor < 6; floor++) {
            int y = floor * 4;
            for (int flat = 0; flat < 4; flat++) {
                int u = 2 + flat * 3 + (flat > 1 ? 1 : 0);
                box(u, y, 5, u, y + 1, 5, doors[(flat + floor * 2 + look) % 5]);
                set(u, y + 2, 5, wall);
            }
            box(1, y + 3, 3, 14, y + 3, 4, Blocks.SMOOTH_STONE);
            if (floor < 5) {
                box(1, y + 4, 3, 14, y + 4, 3, doors[look]);
            }
        }
        for (int u : new int[] {1, 5, 10, 14}) {
            box(u, 0, 3, u, 23, 3, wall);
        }
        // La escalera, en su torre
        skin(6, 0, 1, 9, 25, 4, (along, y, last) -> along == 0 || along == last ? doors[look] : y % 4 == 3 ? wall : Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(6, 26, 1, 9, 26, 4, doors[look]);
        box(1, 24, 5, 14, 24, 13, Blocks.LIGHT_GRAY_CONCRETE);
        rim(1, 25, 5, 14, 13, wall);
        panels(3, 25, 7, 12, 11);
        tree(2, 14, 3);
        tree(13, 1, 3);
        tree(2, 1, 3);
        low(5, 15, 15, 15);
    }

    /** Una manzana de cuatro plantas con tejado alto y buhardillas. */
    private void dormers() {
        path(7, 8, 0, 2, Blocks.STONE_BRICKS);
        Block wall = pick(Blocks.WHITE_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.GREEN_TERRACOTTA);
        Block roof = pick(Blocks.BRICKS, Blocks.DEEPSLATE_TILES, Blocks.RED_TERRACOTTA, Blocks.DEEPSLATE_TILES);
        skin(0, 0, 2, 15, 15, 13, holes(wall, GLASS, 4, 2));
        box(0, 0, 2, 15, 0, 2, Blocks.STONE_BRICKS);
        box(0, 3, 2, 15, 3, 2, Blocks.SMOOTH_QUARTZ);
        box(7, 0, 2, 8, 2, 2, Blocks.DARK_OAK_PLANKS);
        box(0, 16, 1, 15, 16, 14, Blocks.SMOOTH_QUARTZ);
        gableWide(0, 2, 15, 13, 17, roof, wall);
        box(1, 17, 3, 14, 19, 12, roof);
        for (int u : new int[] {2, 7, 12}) {
            box(u - 1, 17, 2, u + 1, 19, 4, wall);
            box(u, 18, 2, u, 18, 2, GLASS);
            box(u - 1, 20, 2, u + 1, 20, 5, roof);
            box(u - 1, 17, 11, u + 1, 19, 13, wall);
            box(u, 18, 13, u, 18, 13, GLASS);
            box(u - 1, 20, 10, u + 1, 20, 13, roof);
        }
        chimney(0, 17, 8, 25, Blocks.STONE_BRICKS);
        chimney(15, 17, 8, 25, Blocks.STONE_BRICKS);
        low(0, 0, 5, 0);
        low(10, 0, 15, 0);
        flowers(1, 1, 5, 1);
        flowers(10, 1, 14, 1);
    }

    // --- Nivel 2 ---

    /** Cajas apiladas, cada una corrida hacia un lado. */
    private void stacked() {
        path(3, 12, 0, 4, Blocks.POLISHED_DIORITE);
        Block[] tones = {Blocks.WHITE_CONCRETE, pick(Blocks.TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.GREEN_TERRACOTTA)};
        int[][] at = {{2, 3}, {0, 1}, {3, 4}, {1, 2}, {3, 1}};
        for (int i = 0; i < 5; i++) {
            Block tone = tones[i % 2];
            int u = at[i][0];
            int v = at[i][1];
            int y = i * 8;
            skin(u, y, v, u + 12, y + 7, v + 10, (along, row, last) -> along == 0 || along == last || row == 0 || row == 7 ? tone : row == 4 || along % 4 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : GLASS);
            box(u, y + 8, v, u + 12, y + 8, v + 10, i == 4 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.GRASS_BLOCK);
            if (i < 4) {
                planter(u, y + 9, v, u + 12, v + 10);
            }
        }
        rim(3, 41, 1, 15, 11, tones[0]);
        plant(6, 41, 5);
        door(6, 9, 3, Blocks.LIGHT_GRAY_STAINED_GLASS);
    }

    /** Una torre en cruz: todos los pisos hacen esquina. */
    private void cross() {
        path(6, 9, 0, 1, Blocks.SMOOTH_STONE);
        Block wall = pick(Blocks.WHITE_CONCRETE, Blocks.SMOOTH_SANDSTONE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.WHITE_TERRACOTTA);
        Block accent = pick(Blocks.CYAN_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.BLUE_TERRACOTTA, Blocks.RED_TERRACOTTA);
        int top = 36;
        skin(4, 0, 1, 11, top - 1, 14, holes(wall, GLASS, 4, 2));
        skin(1, 0, 4, 14, top - 1, 11, holes(wall, GLASS, 4, 2));
        box(5, 0, 5, 10, top - 1, 10, Blocks.GRAY_TERRACOTTA);
        for (int y = 3; y < top; y += 4) {
            // Los balcones van en los rincones de la cruz
            for (int[] at : new int[][] {{2, 2}, {12, 2}, {2, 12}, {12, 12}}) {
                box(at[0], y, at[1], at[0] + 1, y, at[1] + 1, accent);
                set(at[0] == 2 ? 2 : 13, y + 1, at[1] == 2 ? 2 : 13, Blocks.LIGHT_GRAY_STAINED_GLASS);
            }
            box(4, y, 1, 11, y, 1, accent);
            box(1, y, 4, 1, y, 11, accent);
            box(14, y, 4, 14, y, 11, accent);
            box(4, y, 14, 11, y, 14, accent);
        }
        box(4, top, 1, 11, top, 14, Blocks.LIGHT_GRAY_CONCRETE);
        box(1, top, 4, 14, top, 11, Blocks.LIGHT_GRAY_CONCRETE);
        box(5, top + 1, 5, 10, top + 4, 10, accent);
        box(4, top + 5, 4, 11, top + 5, 11, wall);
        box(6, 0, 1, 9, 2, 1, Blocks.LIGHT_GRAY_STAINED_GLASS);
        tree(1, 1, 4);
        tree(14, 14, 4);
        tree(1, 14, 3);
        flowers(12, 0, 15, 1);
    }

    /** Balcones blancos que ondulan de una planta a otra. */
    private void waves() {
        path(4, 11, 0, 2, Blocks.POLISHED_DIORITE);
        int top = 36;
        Block glass = look % 2 == 0 ? Blocks.CYAN_STAINED_GLASS : DARK_GLASS;
        skin(2, 0, 4, 13, top - 1, 12, (along, y, last) -> y % 4 == 3 ? Blocks.WHITE_CONCRETE : along == 0 || along == last ? Blocks.LIGHT_GRAY_CONCRETE : glass);
        for (int floor = 1; floor <= 9; floor++) {
            int y = floor * 4 - 1;
            for (int u = 0; u < 16; u++) {
                int reach = (int) Math.round(1.5 + 1.5 * Math.sin((u + floor * 2.5) * 0.65));
                box(u, y, 4 - reach, u, y, 12, Blocks.WHITE_CONCRETE);
                box(u, y, 12, u, y, 12 + (int) Math.round(1 + Math.sin((u - floor * 2) * 0.65)), Blocks.WHITE_CONCRETE);
                if (floor < 9 && reach > 0) {
                    set(u, y + 1, 4 - reach, Blocks.LIGHT_GRAY_STAINED_GLASS);
                }
            }
        }
        box(5, top, 6, 10, top + 2, 10, Blocks.WHITE_CONCRETE);
        planter(3, top, 11, 12, 12);
        low(0, 0, 3, 0);
        low(12, 0, 15, 0);
        tree(14, 14, 4);
        tree(1, 14, 4);
    }

    /** Una esquina de ensanche: chaflanes, balcones de hierro, tiendas abajo y atico. */
    private void corner() {
        path(0, 15, 0, 15, Blocks.POLISHED_ANDESITE);
        Block wall = pick(Blocks.SMOOTH_SANDSTONE, Blocks.ORANGE_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA);
        int top = 28;
        for (int y = 0; y <= top; y++) {
            boolean floor = y % 4 == 3 || y == top;
            for (int u = 0; u < 16; u++) {
                for (int v = 1; v < 16; v++) {
                    int cut = Math.min(Math.min(u + v - 1, 15 - u + v - 1), Math.min(u + 15 - v, 30 - u - v));
                    if (cut < 3) {
                        continue;
                    }
                    boolean edge = cut == 3 || u == 0 || u == 15 || v == 1 || v == 15;
                    int along = u == 0 || u == 15 ? v : u;
                    boolean window = y % 4 > 0 && y % 4 < 3 && (cut == 3 ? (u + v) % 2 == 0 : along % 3 != 2);
                    set(u, y, v, y == top ? Blocks.TERRACOTTA : !edge ? floor ? Blocks.SMOOTH_STONE : Blocks.GRAY_TERRACOTTA : floor ? Blocks.SMOOTH_QUARTZ : window ? GLASS : wall);
                }
            }
        }
        for (int y = 7; y < top; y += 4) {
            for (int u : new int[] {4, 7, 10}) {
                box(u, y, 0, u + 1, y, 0, Blocks.SMOOTH_QUARTZ);
                box(u, y + 1, 0, u + 1, y + 1, 0, Blocks.IRON_BARS);
            }
        }
        awning(4, 11, 3, 0, 1, pick(Blocks.GREEN_WOOL, Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.ORANGE_WOOL));
        box(5, 0, 1, 10, 2, 1, Blocks.GLASS);
        skin(4, top + 1, 5, 11, top + 4, 11, holes(Blocks.WHITE_CONCRETE, GLASS, 4, 2));
        box(4, top + 5, 5, 11, top + 5, 11, Blocks.SMOOTH_QUARTZ);
        planter(4, top + 1, 2, 11, 2);
        tree(1, 1, 4);
        tree(14, 1, 4);
    }

    /** Un graderio: cada dos plantas, una terraza ajardinada que mira a la calle. */
    private void steps() {
        path(6, 9, 0, 1, Blocks.SMOOTH_STONE);
        Block wall = pick(Blocks.WHITE_CONCRETE, Blocks.QUARTZ_BLOCK, Blocks.WHITE_TERRACOTTA, Blocks.SMOOTH_SANDSTONE);
        for (int i = 0; i < 6; i++) {
            int v = 1 + 2 * i;
            int y = i * 6;
            skin(0, y, v, 15, y + 5, 15, (along, row, last) -> row % 3 == 0 || along % 5 == 0 ? wall : GLASS);
            box(0, y + 6, v, 15, y + 6, 15, i == 5 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.SPRUCE_PLANKS);
            box(0, y + 6, v, 15, y + 6, v, wall);
            planter(1, y + 7, v, 14, v);
            for (int u = 0; u < 16; u += 5) {
                box(u, y + 7, v, u, y + 7, v + 1, wall);
            }
        }
        box(4, 37, 13, 11, 39, 15, wall);
        box(6, 0, 1, 9, 1, 1, Blocks.LIGHT_GRAY_STAINED_GLASS);
        low(0, 0, 4, 0);
        low(11, 0, 15, 0);
    }

    // --- Nivel 3 ---

    /** Un bosque en vertical: balcones salteados con arboles en cada planta. */
    private void forest() {
        path(5, 10, 0, 2, Blocks.POLISHED_DIORITE);
        int top = 48;
        Block wall = look % 2 == 0 ? Blocks.GRAY_CONCRETE : Blocks.BROWN_TERRACOTTA;
        skin(3, 0, 3, 12, top - 1, 12, (along, y, last) -> y % 4 == 3 ? Blocks.WHITE_CONCRETE : along % 3 == 0 ? wall : GLASS);
        for (int floor = 1; floor < 12; floor++) {
            int y = floor * 4 - 1;
            int shift = floor % 3 * 3;
            for (int side = 0; side < 4; side++) {
                int from = (shift + side * 4) % 7 + 1;
                for (int i = from; i < from + 7; i++) {
                    for (int out = 1; out <= 2; out++) {
                        int u = side == 0 || side == 2 ? i : side == 1 ? 12 + out : 3 - out;
                        int v = side == 0 ? 3 - out : side == 2 ? 12 + out : i;
                        set(u, y, v, Blocks.WHITE_CONCRETE);
                        if (out == 2 && i % 2 == from % 2) {
                            leaf(u, y + 1, v, i % 3 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.OAK_LEAVES);
                            if (i % 4 == from % 4) {
                                leaf(u, y + 2, v, Blocks.OAK_LEAVES);
                            }
                        }
                    }
                }
            }
        }
        box(2, top, 2, 13, top, 13, Blocks.WHITE_CONCRETE);
        box(3, top, 3, 12, top, 12, Blocks.GRASS_BLOCK);
        box(5, top + 1, 6, 8, top + 3, 9, Blocks.WHITE_CONCRETE);
        planter(3, top + 1, 3, 12, 4);
        for (int u : new int[] {4, 11}) {
            box(u, top + 1, 11, u, top + 2, 11, Blocks.OAK_LOG);
            for (int du = -1; du <= 1; du++) {
                for (int dv = -1; dv <= 1; dv++) {
                    leaf(u + du, top + 3, 11 + dv, Blocks.OAK_LEAVES);
                }
            }
            leaf(u, top + 4, 11, Blocks.OAK_LEAVES);
        }
        tree(1, 14, 4);
        tree(14, 0, 3);
    }

    /** Dos torres finas unidas en lo alto por un puente con piscina. */
    private void bridge() {
        path(0, 15, 0, 15, Blocks.POLISHED_DIORITE);
        path(6, 9, 2, 13, Blocks.GRASS_BLOCK);
        Block frame = pick(Blocks.WHITE_CONCRETE, Blocks.SMOOTH_SANDSTONE, Blocks.QUARTZ_BLOCK, Blocks.LIGHT_GRAY_CONCRETE);
        Skin skin = (along, y, last) -> y % 4 == 3 || along == 0 || along == last ? frame : along == last / 2 ? Blocks.GRAY_CONCRETE : GLASS;
        skin(0, 0, 2, 5, 51, 13, skin);
        skin(10, 0, 2, 15, 43, 13, skin);
        box(0, 52, 2, 5, 52, 13, frame);
        box(10, 44, 2, 15, 44, 13, frame);
        for (int y = 7; y < 48; y += 8) {
            box(1, y, 1, 4, y, 1, frame);
            box(11, Math.min(y, 39), 1, 14, Math.min(y, 39), 1, frame);
        }
        // El puente
        box(4, 34, 4, 11, 34, 11, frame);
        skin(6, 35, 4, 9, 38, 11, (along, y, last) -> y == 3 ? frame : GLASS);
        box(6, 38, 4, 9, 38, 11, frame);
        box(6, 38, 5, 9, 38, 10, Blocks.LIGHT_BLUE_CONCRETE);
        rim(10, 45, 2, 15, 13, Blocks.LIGHT_GRAY_STAINED_GLASS);
        planter(11, 45, 10, 14, 12);
        box(1, 53, 5, 4, 55, 9, Blocks.LIGHT_GRAY_CONCRETE);
        door(2, 3, 2, Blocks.DARK_OAK_PLANKS);
        door(12, 13, 2, Blocks.DARK_OAK_PLANKS);
        tree(7, 5, 4);
        tree(8, 10, 5);
    }

    /** Una torre redonda con petalos por balcones. */
    private void round() {
        path(6, 9, 0, 2, Blocks.POLISHED_DIORITE);
        Block tone = pick(Blocks.WHITE_CONCRETE, Blocks.SMOOTH_SANDSTONE, Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE);
        int top = 50;
        for (int y = 0; y <= top; y++) {
            int row = y % 3;
            for (int u = 0; u < 16; u++) {
                for (int v = 0; v < 16; v++) {
                    double du = u - 7.5;
                    double dv = v - 7.5;
                    double away = Math.hypot(du, dv);
                    double petal = 6.2 + 1.1 * Math.cos(8 * Math.atan2(dv, du) + (y / 3 % 2) * Math.PI);
                    if (y > 5 && row == 0 && away <= petal) {
                        set(u, y, v, tone);
                    } else if (y > 5 && row == 1 && away <= petal && away > petal - 1) {
                        set(u, y, v, Blocks.LIGHT_GRAY_STAINED_GLASS);
                    } else if (away <= 5) {
                        set(u, y, v, away > 4 ? y < 6 ? Blocks.GLASS : GLASS : Blocks.GRAY_TERRACOTTA);
                    }
                }
            }
        }
        round(7.5, top + 1, 7.5, 5, top + 1, tone);
        round(7.5, top + 2, 7.5, 3, top + 4, Blocks.LIGHT_GRAY_CONCRETE);
        round(7.5, top + 5, 7.5, 3.6, top + 5, tone);
        for (int u : new int[] {1, 14}) {
            tree(u, 1, 4);
            tree(u, 14, 4);
        }
    }

    /** Un prisma con grandes huecos: jardines colgantes a varias alturas. */
    private void voids() {
        path(0, 15, 0, 1, Blocks.POLISHED_DIORITE);
        Block frame = pick(Blocks.QUARTZ_BLOCK, Blocks.GRAY_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.CYAN_TERRACOTTA);
        int top = 48;
        skin(1, 0, 2, 14, top - 1, 13, (along, y, last) -> y % 4 == 3 || along % 13 == 0 ? frame : along % 3 == 1 ? Blocks.WHITE_CONCRETE : GLASS);
        for (int[] hole : new int[][] {{8, 11, 2, 7}, {1, 23, 2, 6}, {9, 31, 8, 13}, {8, 35, 2, 7}, {1, 11, 9, 13}}) {
            int u1 = hole[0] == 1 ? 6 : 14;
            box(hole[0], hole[1], hole[2], u1, hole[1] + 8, hole[3], Blocks.AIR);
            // El fondo del hueco, que tambien tiene ventanas
            int back = hole[2] == 2 ? hole[3] + 1 : hole[2] - 1;
            for (int y = hole[1]; y <= hole[1] + 8; y++) {
                for (int u = hole[0]; u <= u1; u++) {
                    set(u, y, back, (y - hole[1]) % 4 == 0 ? frame : GLASS);
                }
                int inner = hole[0] == 1 ? 7 : hole[0] - 1;
                box(inner, y, hole[2], inner, y, hole[3], (y - hole[1]) % 4 == 0 ? frame : GLASS);
            }
            box(hole[0], hole[1], hole[2], u1, hole[1], hole[3], Blocks.GRASS_BLOCK);
            planter(hole[0], hole[1] + 1, hole[2] == 2 ? 2 : 13, u1, hole[2] == 2 ? 2 : 13);
            int u = hole[0] + 3;
            int v = hole[2] == 2 ? 4 : 11;
            box(u, hole[1] + 1, v, u, hole[1] + 3, v, Blocks.OAK_LOG);
            for (int du = -1; du <= 1; du++) {
                for (int dv = -1; dv <= 1; dv++) {
                    leaf(u + du, hole[1] + 4, v + dv, Blocks.OAK_LEAVES);
                }
            }
            box(hole[0], hole[1] + 9, hole[2], u1, hole[1] + 9, hole[3], frame);
        }
        box(1, top, 2, 14, top, 13, frame);
        rim(1, top + 1, 2, 14, 13, Blocks.LIGHT_GRAY_STAINED_GLASS);
        plant(3, top + 1, 8);
        door(6, 9, 2, Blocks.LIGHT_GRAY_STAINED_GLASS);
        low(0, 15, 15, 15);
    }

    /** Un rascacielos clasico: tres cuerpos de piedra, aristas marcadas y una corona dorada. */
    private void crown() {
        path(0, 15, 0, 15, Blocks.POLISHED_ANDESITE);
        Block stone = pick(Blocks.SMOOTH_SANDSTONE, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.STONE_BRICKS);
        Skin skin = (along, y, last) -> along % 2 == 0 || along == last || y % 4 == 3 && along % 4 != 1 ? stone : y % 4 == 3 ? Blocks.CUT_COPPER : GLASS;
        skin(0, 0, 1, 15, 15, 15, skin);
        box(0, 16, 1, 15, 16, 15, stone);
        planter(0, 17, 1, 15, 15);
        skin(2, 16, 3, 13, 39, 13, skin);
        box(2, 40, 3, 13, 40, 13, stone);
        skin(4, 41, 5, 11, 51, 11, skin);
        for (int i = 0; i < 4; i++) {
            box(4 + i, 52 + 2 * i, 5 + Math.min(i, 3), 11 - i, 53 + 2 * i, 11 - Math.min(i, 3), i % 2 == 0 ? Blocks.GOLD_BLOCK : stone);
        }
        box(7, 60, 8, 8, 64, 8, Blocks.GOLD_BLOCK);
        box(5, 0, 1, 10, 4, 1, Blocks.GOLD_BLOCK);
        box(6, 0, 1, 9, 3, 1, Blocks.GLASS);
        box(5, 4, 0, 10, 4, 0, stone);
    }
}
