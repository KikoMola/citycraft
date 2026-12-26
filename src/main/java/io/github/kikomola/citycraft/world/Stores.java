package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Los grandes comercios y oficinas de la 0.2: cinco por nivel. Todos miden 16 por 16, con la calle en v = 0. */
final class Stores extends Plan {
    private Stores(Canvas canvas, Building building) {
        super(canvas, building);
    }

    /** @param form de 0 a 4 */
    static void paint(Canvas canvas, Building building, int form) {
        Stores stores = new Stores(canvas, building);
        stores.ground(Blocks.POLISHED_ANDESITE);
        switch (building.grade() * 10 + form) {
            case 10 -> stores.departments();
            case 11 -> stores.offices();
            case 12 -> stores.marketHall();
            case 13 -> stores.mall();
            case 14 -> stores.corner();
            case 20 -> stores.ribs();
            case 21 -> stores.twins();
            case 22 -> stores.octagon();
            case 23 -> stores.stairs();
            case 24 -> stores.frame();
            case 30 -> stores.twist();
            case 31 -> stores.eye();
            case 32 -> stores.needle();
            case 33 -> stores.diagonals();
            default -> stores.tubes();
        }
    }

    /** La entrada: cristal claro y una marquesina. */
    private void lobby(int u0, int u1, int v, Block canopy) {
        box(u0, 0, v, u1, 2, v, Blocks.GLASS);
        box(u0 - 1, 3, v - 1, u1 + 1, 3, v - 1, canopy);
    }

    // --- Nivel 1 ---

    /** Unos grandes almacenes de ladrillo con pilastras y banderas. */
    private void departments() {
        Block wall = pick(Blocks.BRICKS, Blocks.SMOOTH_SANDSTONE, Blocks.RED_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA);
        Block flag = pick(Blocks.BLUE_WOOL, Blocks.RED_WOOL, Blocks.GREEN_WOOL, Blocks.ORANGE_WOOL);
        skin(0, 0, 2, 15, 19, 14, (along, y, last) -> along % 5 == 0 ? wall : y < 4 ? y == 3 ? Blocks.SMOOTH_QUARTZ : Blocks.GLASS : y % 4 == 3 ? wall : GLASS);
        box(0, 20, 1, 15, 20, 15, Blocks.SMOOTH_QUARTZ);
        rim(0, 21, 2, 15, 14, wall);
        box(1, 21, 3, 14, 21, 13, Blocks.LIGHT_GRAY_CONCRETE);
        for (int u = 0; u <= 15; u += 5) {
            box(u, 21, 2, u, 25, 2, Blocks.IRON_BARS);
            box(Math.min(u + 1, 15), 24, 2, Math.min(u + 2, 15), 25, 2, flag);
        }
        awning(1, 4, 3, 0, 1, flag);
        awning(11, 14, 3, 0, 1, flag);
        box(6, 0, 2, 9, 2, 2, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(5, 4, 1, 10, 5, 1, Blocks.BLACK_CONCRETE);
        for (int u = 6; u <= 9; u++) {
            set(u, 4 + u % 2, 1, Blocks.GOLD_BLOCK);
        }
        // El lucernario
        box(4, 22, 5, 11, 23, 11, GLASS);
        box(5, 24, 6, 10, 24, 10, GLASS);
    }

    /** Un bloque de oficinas sencillo: franjas de cristal y una entrada con jardineras. */
    private void offices() {
        Block wall = pick(Blocks.LIGHT_GRAY_CONCRETE, Blocks.WHITE_TERRACOTTA, Blocks.CYAN_TERRACOTTA, Blocks.BROWN_TERRACOTTA);
        for (int u : new int[] {1, 5, 10, 14}) {
            box(u, 0, 3, u, 3, 4, Blocks.SMOOTH_STONE);
        }
        skin(3, 0, 5, 12, 3, 12, (along, y, last) -> Blocks.GLASS);
        skin(1, 4, 3, 14, 27, 13, bands(wall, look % 2 == 0 ? DARK_GLASS : Blocks.CYAN_STAINED_GLASS, 4));
        box(1, 4, 3, 14, 4, 13, wall);
        box(1, 28, 3, 14, 28, 13, Blocks.GRAY_CONCRETE);
        rim(1, 29, 3, 14, 13, wall);
        plant(3, 29, 6);
        box(9, 29, 9, 12, 30, 11, Blocks.LIGHT_GRAY_CONCRETE);
        planter(0, 0, 0, 4, 1);
        planter(11, 0, 0, 15, 1);
        tree(2, 15, 3);
    }

    /** Un gran mercado de hierro y cristal con una cupula en el centro. */
    private void marketHall() {
        Block iron = pick(Blocks.GREEN_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.CYAN_TERRACOTTA, Blocks.BLUE_TERRACOTTA);
        Block wall = look % 2 == 0 ? Blocks.BRICKS : Blocks.SMOOTH_SANDSTONE;
        skin(0, 0, 1, 15, 7, 15, (along, y, last) -> along % 5 == 0 ? wall : y < 2 ? wall : y == 7 ? iron : y == 4 ? iron : Blocks.GLASS);
        for (int step = 0; step < 4; step++) {
            for (int v = 1; v <= 15; v++) {
                Block pane = v % 5 == 1 || v == 15 ? iron : GLASS;
                box(step, 8 + step, v, step, 8 + step, v, pane);
                box(15 - step, 8 + step, v, 15 - step, 8 + step, v, pane);
                if (v == 1 || v == 15) {
                    box(step + 1, 8 + step, v, 14 - step, 8 + step, v, Blocks.GLASS);
                }
            }
        }
        box(4, 12, 1, 11, 12, 15, iron);
        round(7.5, 12, 7.5, 4.6, 15, Blocks.GLASS);
        round(7.5, 13, 7.5, 4.6, 13, iron);
        round(7.5, 16, 7.5, 4.6, 16, iron);
        round(7.5, 17, 7.5, 3.6, 18, GLASS);
        round(7.5, 19, 7.5, 2.4, 19, GLASS);
        round(7.5, 20, 7.5, 1, 22, iron);
        box(6, 0, 1, 9, 5, 1, Blocks.GLASS);
        box(7, 0, 1, 8, 2, 1, Blocks.DARK_OAK_PLANKS);
        box(5, 6, 0, 10, 7, 0, Blocks.YELLOW_CONCRETE);
        set(1, 0, 0, Blocks.MELON);
        set(2, 0, 0, Blocks.PUMPKIN);
        set(3, 0, 0, Blocks.HAY_BLOCK);
        box(12, 0, 0, 14, 0, 0, Blocks.BARREL);
    }

    /** Un centro comercial bajo: cajas de colores alrededor de un atrio. */
    private void mall() {
        Block[] tones = {Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.LIME_CONCRETE};
        skin(0, 0, 2, 15, 11, 15, (along, y, last) -> y % 6 == 5 ? Blocks.WHITE_CONCRETE : y < 3 && along % 4 != 0 ? Blocks.GLASS : Blocks.LIGHT_GRAY_CONCRETE);
        box(0, 12, 2, 15, 12, 15, Blocks.WHITE_CONCRETE);
        skin(0, 4, 1, 4, 9, 5, (along, y, last) -> tones[look]);
        box(0, 10, 1, 4, 10, 1, tones[look]);
        skin(11, 5, 0, 15, 14, 5, (along, y, last) -> tones[(look + 1) % 4]);
        box(11, 15, 0, 15, 15, 5, tones[(look + 1) % 4]);
        box(12, 8, 0, 14, 11, 0, Blocks.WHITE_CONCRETE);
        // El atrio
        skin(5, 0, 1, 10, 15, 11, (along, y, last) -> along == 0 || along == last || y % 5 == 4 ? Blocks.WHITE_CONCRETE : GLASS);
        box(5, 16, 1, 10, 16, 11, GLASS);
        box(6, 0, 1, 9, 2, 1, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(1, 13, 8, 3, 14, 12, Blocks.LIGHT_GRAY_CONCRETE);
        box(12, 13, 9, 14, 13, 13, Blocks.IRON_BLOCK);
        leaf(1, 0, 0, Blocks.AZALEA_LEAVES);
        leaf(3, 0, 0, Blocks.AZALEA_LEAVES);
    }

    /** Un edificio en L con la esquina redonda y una plaza dentro. */
    private void corner() {
        Block wall = pick(Blocks.WHITE_CONCRETE, Blocks.ORANGE_TERRACOTTA, Blocks.LIGHT_GRAY_CONCRETE, Blocks.SMOOTH_SANDSTONE);
        Skin skin = (along, y, last) -> y < 3 ? along % 5 == 4 ? wall : Blocks.GLASS : y % 4 == 3 ? wall : along % 4 == 3 ? wall : GLASS;
        skin(0, 0, 3, 15, 19, 8, skin);
        skin(0, 0, 3, 6, 19, 15, skin);
        box(1, 0, 4, 14, 19, 7, Blocks.GRAY_TERRACOTTA);
        box(1, 0, 4, 5, 19, 14, Blocks.GRAY_TERRACOTTA);
        box(0, 20, 3, 15, 20, 8, wall);
        box(0, 20, 3, 6, 20, 15, wall);
        drum(4, 5, 4.2, 0, 27, look % 2 == 0 ? Blocks.CYAN_STAINED_GLASS : DARK_GLASS, wall, 4);
        round(4, 28, 5, 4.6, 28, wall);
        box(4, 29, 5, 4, 34, 5, Blocks.IRON_BLOCK);
        box(9, 21, 4, 12, 22, 6, Blocks.LIGHT_GRAY_CONCRETE);
        path(7, 15, 9, 15, Blocks.GRASS_BLOCK);
        path(10, 11, 9, 15, Blocks.POLISHED_ANDESITE);
        tree(13, 11, 4);
        tree(8, 13, 3);
        low(15, 9, 15, 15);
    }

    // --- Nivel 2 ---

    /** Una torre con nervios de arriba abajo que se cierran en la coronacion. */
    private void ribs() {
        Block rib = pick(Blocks.WHITE_CONCRETE, Blocks.SMOOTH_SANDSTONE, Blocks.QUARTZ_BLOCK, Blocks.LIGHT_GRAY_CONCRETE);
        int top = 47;
        skin(2, 0, 3, 13, top, 13, (along, y, last) -> y < 5 ? Blocks.GLASS : y % 4 == 3 ? Blocks.GRAY_CONCRETE : look < 2 ? DARK_GLASS : Blocks.CYAN_STAINED_GLASS);
        box(2, top + 1, 3, 13, top + 1, 13, Blocks.GRAY_CONCRETE);
        for (int i = 1; i <= 14; i += 2) {
            for (int v : new int[] {2, 14}) {
                box(i, i % 4 == 1 ? 0 : 5, v, i, top + 4, v, rib);
            }
        }
        for (int v = 2; v <= 14; v += 2) {
            box(1, v % 4 == 2 ? 0 : 5, v, 1, top + 4, v, rib);
            box(14, v % 4 == 2 ? 0 : 5, v, 14, top + 4, v, rib);
        }
        rim(1, 5, 2, 14, 14, rib);
        rim(1, top + 4, 2, 14, 14, rib);
        plant(4, top + 2, 6);
        planter(0, 0, 0, 3, 0);
        planter(12, 0, 0, 15, 0);
    }

    /** Dos laminas de cristal corridas la una respecto de la otra. */
    private void twins() {
        Block glass = look % 2 == 0 ? DARK_GLASS : Blocks.GREEN_STAINED_GLASS;
        Block frame = pick(Blocks.WHITE_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.QUARTZ_BLOCK, Blocks.BLACK_CONCRETE);
        skin(0, 0, 2, 11, 47, 7, (along, y, last) -> along == 0 || along == last || y == 47 ? frame : y % 4 == 3 ? Blocks.LIGHT_GRAY_CONCRETE : glass);
        box(0, 48, 2, 11, 48, 7, frame);
        skin(4, 0, 8, 15, 37, 13, (along, y, last) -> along == 0 || along == last || y == 37 ? frame : y % 4 == 3 ? Blocks.LIGHT_GRAY_CONCRETE : GLASS);
        box(4, 38, 8, 15, 38, 13, Blocks.GRASS_BLOCK);
        rim(4, 39, 8, 15, 13, Blocks.LIGHT_GRAY_STAINED_GLASS);
        planter(12, 39, 9, 14, 12);
        box(3, 49, 4, 8, 50, 5, Blocks.LIGHT_GRAY_CONCRETE);
        lobby(3, 8, 2, frame);
        path(12, 15, 0, 7, Blocks.GRASS_BLOCK);
        path(0, 3, 9, 15, Blocks.GRASS_BLOCK);
        tree(14, 4, 5);
        tree(1, 11, 4);
    }

    /** Una torre de ocho lados con un cinturon de luz. */
    private void octagon() {
        Block frame = pick(Blocks.POLISHED_DEEPSLATE, Blocks.WHITE_CONCRETE, Blocks.BROWN_TERRACOTTA, Blocks.LIGHT_GRAY_CONCRETE);
        int top = 45;
        for (int y = 0; y <= top; y++) {
            int in = y < 7 ? 0 : y < 32 ? 1 : 3;
            boolean belt = y == 6 || y == 31 || y == top;
            for (int u = in; u < 16 - in; u++) {
                for (int v = in; v < 16 - in; v++) {
                    int corner = Math.min(u, 15 - u) + Math.min(v, 15 - v) - 2 * in;
                    int least = 4 - in / 2;
                    if (corner < least) {
                        continue;
                    }
                    boolean edge = corner == least || u == in || v == in || u == 15 - in || v == 15 - in;
                    Block pane = y < 3 ? Blocks.GLASS : (u + v) % 3 == 0 ? frame : GLASS;
                    set(u, y, v, belt ? edge ? Blocks.YELLOW_STAINED_GLASS : frame : !edge ? y % 4 == 3 ? frame : Blocks.GRAY_TERRACOTTA : y % 4 == 3 ? frame : pane);
                }
            }
        }
        box(5, top + 1, 5, 10, top + 3, 10, frame);
        box(6, top + 4, 6, 9, top + 5, 9, Blocks.YELLOW_STAINED_GLASS);
        box(7, top + 6, 7, 8, top + 11, 8, Blocks.IRON_BLOCK);
        for (int u : new int[] {0, 15}) {
            for (int v : new int[] {0, 15}) {
                leaf(u, 0, v, Blocks.AZALEA_LEAVES);
            }
        }
    }

    /** Una torre que baja en escalones hacia un lado, con un jardin en cada uno. */
    private void stairs() {
        Block frame = pick(Blocks.QUARTZ_BLOCK, Blocks.LIGHT_GRAY_CONCRETE, Blocks.SMOOTH_SANDSTONE, Blocks.WHITE_CONCRETE);
        int[] height = {47, 35, 23, 11};
        for (int i = 3; i >= 0; i--) {
            int u1 = 3 + 4 * i;
            skin(0, 0, 2, u1, height[i], 14, (along, y, last) -> y % 4 == 3 || along == 0 || along == last ? frame : along % 4 == 2 ? Blocks.GRAY_CONCRETE : look % 2 == 0 ? GLASS : Blocks.CYAN_STAINED_GLASS);
        }
        for (int i = 0; i < 4; i++) {
            int u0 = i == 0 ? 0 : 4 * i;
            int u1 = 3 + 4 * i;
            box(u0, height[i] + 1, 2, u1, height[i] + 1, 14, i == 0 ? frame : Blocks.GRASS_BLOCK);
            if (i > 0) {
                planter(u1, height[i] + 2, 2, u1, 14);
                planter(u0, height[i] + 2, 13, u1, 14);
                box(u0 + 1, height[i] + 2, 5, u0 + 1, height[i] + 2, 9, Blocks.SPRUCE_PLANKS);
            }
        }
        box(1, 49, 6, 2, 52, 10, Blocks.LIGHT_GRAY_CONCRETE);
        lobby(5, 9, 2, frame);
    }

    /** Un marco gigante: dos patas, un puente arriba y la plaza que queda debajo. */
    private void frame() {
        Block tone = pick(Blocks.WHITE_CONCRETE, Blocks.QUARTZ_BLOCK, Blocks.RED_TERRACOTTA, Blocks.POLISHED_DEEPSLATE);
        Skin skin = (along, y, last) -> along == 0 || along == last || y % 4 == 3 ? tone : along % 2 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : DARK_GLASS;
        skin(0, 0, 3, 4, 43, 12, skin);
        skin(11, 0, 3, 15, 43, 12, skin);
        skin(0, 32, 3, 15, 43, 12, skin);
        box(1, 32, 4, 14, 32, 11, tone);
        box(0, 32, 3, 15, 32, 3, tone);
        box(0, 44, 3, 15, 44, 12, tone);
        rim(0, 45, 3, 15, 12, tone);
        box(5, 45, 6, 10, 46, 9, Blocks.LIGHT_GRAY_CONCRETE);
        // La plaza y su escultura
        path(5, 10, 0, 15, Blocks.POLISHED_DIORITE);
        path(6, 9, 6, 9, Blocks.GRASS_BLOCK);
        box(7, 0, 7, 8, 1, 8, Blocks.SMOOTH_STONE);
        box(7, 2, 7, 8, 5, 8, Blocks.WAXED_COPPER_BLOCK);
        box(6, 6, 7, 9, 7, 8, Blocks.WAXED_COPPER_BLOCK);
        flowers(6, 6, 9, 6);
        flowers(6, 9, 9, 9);
        box(1, 0, 3, 3, 2, 3, Blocks.GLASS);
        box(12, 0, 3, 14, 2, 3, Blocks.GLASS);
    }

    // --- Nivel 3 ---

    /** Una torre que gira segun sube. */
    private void twist() {
        Block tone = pick(Blocks.WHITE_CONCRETE, Blocks.QUARTZ_BLOCK, Blocks.LIGHT_GRAY_CONCRETE, Blocks.WHITE_CONCRETE);
        int top = 64;
        for (int y = 0; y <= top; y++) {
            double turn = y / (double) top * Math.PI / 2;
            double cos = Math.cos(turn);
            double sin = Math.sin(turn);
            for (int u = 0; u < 16; u++) {
                for (int v = 0; v < 16; v++) {
                    double a = (u - 7.5) * cos + (v - 7.5) * sin;
                    double b = (v - 7.5) * cos - (u - 7.5) * sin;
                    double away = Math.max(Math.abs(a), Math.abs(b));
                    if (away <= 5.4 && Math.hypot(a, b) < 7.2) {
                        boolean edge = away > 4.4 || Math.hypot(a, b) > 6.2;
                        boolean slab = y % 4 == 3 || y == top;
                        set(u, y, v, slab ? tone : !edge ? Blocks.GRAY_TERRACOTTA : y < 3 ? Blocks.GLASS : look % 2 == 0 ? GLASS : DARK_GLASS);
                    }
                }
            }
        }
        box(6, top + 1, 6, 9, top + 3, 9, Blocks.LIGHT_GRAY_CONCRETE);
        planter(0, 0, 0, 2, 1);
        planter(13, 0, 0, 15, 1);
        tree(1, 14, 4);
        tree(14, 14, 4);
    }

    /** Una torre que se afila hacia arriba y termina en un gran ojo. */
    private void eye() {
        Block glass = look % 2 == 0 ? DARK_GLASS : GLASS;
        Block frame = look < 2 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.WHITE_CONCRETE;
        int top = 72;
        for (int y = 0; y <= top; y++) {
            int in = Math.min(4, y / 16);
            for (int u = 1; u <= 14; u++) {
                for (int v = 2 + in; v <= 13 - in; v++) {
                    // El hueco de arriba
                    if (y >= 58 && y <= 67 && u >= 4 && u <= 11) {
                        continue;
                    }
                    boolean edge = u == 1 || u == 14 || v == 2 + in || v == 13 - in || y >= 56 && y <= 68 && (u == 3 || u == 12);
                    boolean corner = (u == 1 || u == 14) && (v == 2 + in || v == 13 - in);
                    boolean slab = y % 4 == 3 || y == top || y == 57 || y == 68;
                    set(u, y, v, corner ? frame : slab ? frame : !edge ? Blocks.GRAY_TERRACOTTA : y < 3 ? Blocks.GLASS : glass);
                }
            }
        }
        lobby(5, 10, 2, frame);
        planter(0, 0, 0, 3, 0);
        planter(12, 0, 0, 15, 0);
        low(0, 15, 15, 15);
    }

    /** Una aguja de cristal de cuatro caras. */
    private void needle() {
        int top = 78;
        Block edge = look % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE;
        for (int y = 0; y <= top; y++) {
            double half = 7.2 * (1 - y / 84.0);
            int from = (int) Math.ceil(7.5 - half);
            int to = 15 - from;
            layer(from, from, to, to, y, y, (along, row, last) -> row < 4 ? Blocks.GLASS : along == 0 || along == last ? edge : row % 6 == 5 ? Blocks.LIGHT_GRAY_CONCRETE : row % 12 < 6 ? GLASS : DARK_GLASS, true, edge);
        }
        box(7, top + 1, 7, 8, top + 8, 8, Blocks.IRON_BLOCK);
        set(7, top + 9, 7, Blocks.REDSTONE_BLOCK);
        box(5, 4, 0, 10, 4, 1, edge);
    }

    /** Una torre con la estructura fuera: diagonales blancas que se cruzan. */
    private void diagonals() {
        Block beam = pick(Blocks.WHITE_CONCRETE, Blocks.POLISHED_DEEPSLATE, Blocks.WHITE_CONCRETE, Blocks.RED_CONCRETE);
        int top = 62;
        skin(1, 0, 1, 14, top, 14, (along, y, last) -> {
            int turn = (y + along) % 13;
            int other = Math.floorMod(y - along, 13);
            return along == 0 || along == last || turn == 0 || other == 0 ? beam : y % 13 == 0 ? beam : y < 3 ? Blocks.GLASS : look % 2 == 0 ? DARK_GLASS : Blocks.CYAN_STAINED_GLASS;
        });
        box(1, top + 1, 1, 14, top + 1, 14, Blocks.GRAY_CONCRETE);
        rim(1, top + 2, 1, 14, 14, beam);
        round(7.5, top + 2, 7.5, 4.5, top + 2, Blocks.LIGHT_GRAY_CONCRETE);
        round(7.5, top + 3, 7.5, 3.2, top + 3, Blocks.YELLOW_CONCRETE);
        round(7.5, top + 3, 7.5, 2.2, top + 3, Blocks.LIGHT_GRAY_CONCRETE);
        box(11, top + 2, 11, 11, top + 9, 11, Blocks.IRON_BLOCK);
        box(5, 0, 1, 10, 3, 1, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(4, 4, 0, 11, 4, 0, beam);
        for (int u : new int[] {0, 2, 13, 15}) {
            leaf(u, 0, 0, Blocks.AZALEA_LEAVES);
        }
    }

    /** Un manojo de nueve tubos cuadrados, cada uno de una altura. */
    private void tubes() {
        Block frame = pick(Blocks.BLACK_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.POLISHED_DEEPSLATE, Blocks.BROWN_TERRACOTTA);
        Block glass = look < 2 ? Blocks.CYAN_STAINED_GLASS : DARK_GLASS;
        int[] height = {35, 59, 47, 47, 75, 59, 27, 59, 35};
        for (int i = 0; i < 9; i++) {
            int u = i % 3 * 5;
            int v = 1 + i / 3 * 5;
            int top = height[i];
            skin(u, 0, v, Math.min(u + 5, 15), top, Math.min(v + 5, 15), (along, y, last) -> along == 0 || along == last || y > top - 2 || y % 4 == 3 ? frame : y < 3 ? Blocks.GLASS : glass);
            box(u, top + 1, v, Math.min(u + 5, 15), top + 1, Math.min(v + 5, 15), frame);
        }
        // Los mas altos se pintan al final para que nadie les tape la fachada
        for (int i : new int[] {0, 2, 8, 3, 1, 5, 7, 4}) {
            int u = i % 3 * 5;
            int v = 1 + i / 3 * 5;
            int top = height[i];
            skin(u, 28, v, Math.min(u + 5, 15), top, Math.min(v + 5, 15), (along, y, last) -> along == 0 || along == last || y + 28 > top - 2 || y % 4 == 3 ? frame : glass);
            box(u, top + 1, v, Math.min(u + 5, 15), top + 1, Math.min(v + 5, 15), frame);
        }
        box(6, 77, 7, 6, 86, 7, Blocks.WHITE_CONCRETE);
        box(9, 77, 9, 9, 84, 9, Blocks.WHITE_CONCRETE);
        lobby(6, 9, 1, frame);
    }
}
