package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Las oficinas: cinco por nivel, y cinco niveles, del despacho al rascacielos. Todas miden 16 por 16, con la calle en v = 0. */
final class Offices extends Plan {
    private Offices(Canvas canvas, Building building) {
        super(canvas, building);
    }

    /** @param form de 0 a 4 */
    static void paint(Canvas canvas, Building building, int form) {
        Offices offices = new Offices(canvas, building);
        offices.ground(Blocks.POLISHED_ANDESITE);
        switch (building.grade() * 10 + form) {
            case 10 -> offices.notary();
            case 11 -> offices.warehouse();
            case 12 -> offices.lodge();
            case 13 -> offices.studio();
            case 14 -> offices.agency();
            case 20 -> offices.louvres();
            case 21 -> offices.atrium();
            case 22 -> offices.drum();
            case 23 -> offices.stilts();
            case 24 -> offices.wedge();
            case 30 -> offices.linked();
            case 31 -> offices.chequered();
            case 32 -> offices.prow();
            case 33 -> offices.bank();
            case 34 -> offices.notch();
            case 40 -> offices.slope();
            case 41 -> offices.shear();
            case 42 -> offices.honeycomb();
            case 43 -> offices.hung();
            case 44 -> offices.pediment();
            case 50 -> offices.skyPark();
            case 51 -> offices.helix();
            case 52 -> offices.crystal();
            case 53 -> offices.slender();
            default -> offices.gateway();
        }
    }

    private Block glass() {
        return pick(DARK_GLASS, GLASS, Blocks.CYAN_STAINED_GLASS, Blocks.GREEN_STAINED_GLASS);
    }

    private void entrance(int v, Block canopy) {
        box(6, 0, v, 9, 2, v, Blocks.LIGHT_GRAY_STAINED_GLASS);
        if (v > 0) {
            box(5, 3, v - 1, 10, 3, v - 1, canopy);
        }
    }

    // --- Nivel 1 ---

    /** Una notaria en una casa de piedra, con mansarda y placa dorada. */
    private void notary() {
        lawn();
        path(6, 9, 0, 3, Blocks.STONE_BRICKS);
        Block wall = pick(Blocks.SMOOTH_SANDSTONE, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.STONE_BRICKS);
        skin(2, 0, 4, 13, 7, 13, holes(wall, GLASS, 4, 2));
        box(2, 3, 4, 13, 3, 4, Blocks.SMOOTH_QUARTZ);
        box(1, 8, 3, 14, 8, 14, Blocks.SMOOTH_QUARTZ);
        skin(2, 9, 4, 13, 11, 13, (along, y, last) -> along % 4 == 2 && y < 2 ? GLASS : Blocks.DEEPSLATE_TILES);
        box(3, 12, 5, 12, 12, 12, Blocks.DEEPSLATE_TILES);
        box(6, 0, 3, 6, 3, 3, Blocks.QUARTZ_PILLAR);
        box(9, 0, 3, 9, 3, 3, Blocks.QUARTZ_PILLAR);
        box(6, 4, 3, 9, 4, 3, Blocks.SMOOTH_QUARTZ);
        box(7, 0, 4, 8, 2, 4, Blocks.DARK_OAK_PLANKS);
        set(10, 1, 3, Blocks.GOLD_BLOCK);
        chimney(3, 12, 11, 15, Blocks.BRICKS);
        chimney(12, 12, 11, 15, Blocks.BRICKS);
        low(0, 0, 5, 0);
        low(10, 0, 15, 0);
        tree(1, 2, 3);
        tree(14, 2, 3);
    }

    /** Un taller viejo hecho oficina compartida: ladrillo, ventanales y bicis en la puerta. */
    private void warehouse() {
        Block brick = pick(Blocks.BRICKS, Blocks.RED_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.BROWN_TERRACOTTA);
        skin(0, 0, 3, 15, 7, 14, (along, y, last) -> along % 5 == 0 || y == 7 || y == 0 ? brick : y == 4 ? Blocks.GRAY_CONCRETE : GLASS);
        for (int half = 0; half < 2; half++) {
            gableDeep(half * 8, 3, half * 8 + 7, 14, 8, Blocks.GRAY_CONCRETE, brick);
            box(half * 8 + 1, 9, 6, half * 8 + 1, 9, 11, GLASS);
            box(half * 8 + 6, 9, 6, half * 8 + 6, 9, 11, GLASS);
            box(half * 8 + 3, 8, 3, half * 8 + 4, 9, 3, GLASS);
        }
        Block tone = pick(Blocks.YELLOW_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.LIME_CONCRETE);
        box(6, 0, 2, 9, 3, 3, tone);
        box(7, 0, 2, 8, 2, 2, Blocks.GLASS);
        for (int u : new int[] {1, 3, 12, 14}) {
            set(u, 0, 1, Blocks.IRON_BARS);
        }
        box(11, 0, 0, 14, 0, 0, Blocks.SPRUCE_PLANKS);
        planter(0, 0, 15, 15, 15);
    }

    /** Un pabellon de madera y cristal con el tejado verde. */
    private void lodge() {
        lawn();
        path(5, 10, 0, 4, Blocks.SMOOTH_STONE);
        Block wood = pick(Blocks.STRIPPED_OAK_WOOD, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.STRIPPED_BIRCH_WOOD, Blocks.STRIPPED_DARK_OAK_WOOD);
        skin(1, 0, 5, 14, 3, 14, (along, y, last) -> y == 3 || along % 3 == 0 ? wood : GLASS);
        box(0, 4, 3, 15, 4, 15, wood);
        box(1, 5, 4, 14, 5, 14, Blocks.MOSS_BLOCK);
        skin(4, 5, 7, 14, 8, 14, (along, y, last) -> y == 3 || along % 3 == 0 ? wood : GLASS);
        box(3, 9, 6, 15, 9, 15, wood);
        box(4, 10, 7, 14, 10, 14, Blocks.MOSS_BLOCK);
        planter(1, 6, 4, 2, 13);
        panels(6, 11, 9, 12, 13);
        for (int u : new int[] {0, 5, 10, 15}) {
            box(u, 0, 3, u, 3, 3, wood);
        }
        tree(2, 1, 4);
        tree(13, 1, 3);
        path(11, 14, 2, 3, Blocks.LIGHT_BLUE_CONCRETE);
    }

    /** Un estudio en dos cubos, uno blanco y uno negro. */
    private void studio() {
        lawn();
        path(7, 9, 0, 5, Blocks.SMOOTH_QUARTZ);
        Block accent = pick(Blocks.YELLOW_CONCRETE, Blocks.RED_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.LIME_CONCRETE);
        skin(0, 0, 5, 9, 7, 14, (along, y, last) -> along == 0 || along == last || y == 0 || y == 7 ? Blocks.WHITE_CONCRETE : y == 4 ? Blocks.LIGHT_GRAY_CONCRETE : GLASS);
        box(0, 8, 5, 9, 8, 14, Blocks.WHITE_CONCRETE);
        skin(7, 4, 2, 15, 11, 11, (along, y, last) -> along == 0 || along == last || y == 0 || y == 7 ? Blocks.BLACK_CONCRETE : along == 4 ? Blocks.BLACK_CONCRETE : GLASS);
        box(7, 4, 2, 15, 4, 11, Blocks.BLACK_CONCRETE);
        box(7, 12, 2, 15, 12, 11, Blocks.GRAY_CONCRETE);
        box(14, 0, 3, 14, 3, 3, accent);
        box(14, 0, 10, 14, 3, 10, accent);
        box(10, 0, 5, 12, 3, 10, accent);
        box(10, 0, 5, 10, 2, 5, Blocks.GLASS);
        planter(1, 9, 6, 5, 13);
        low(0, 0, 5, 0);
        tree(2, 2, 3);
    }

    /** Una agencia en esquina, con el letrero grande en el tejado. */
    private void agency() {
        Block tone = pick(Blocks.CYAN_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.GREEN_TERRACOTTA);
        Block sign = pick(Blocks.ORANGE_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE);
        skin(0, 0, 2, 15, 11, 13, (along, y, last) -> y < 3 ? along % 4 == 0 ? tone : Blocks.GLASS : y % 4 == 3 ? Blocks.WHITE_CONCRETE : along % 4 == 0 ? tone : GLASS);
        box(0, 12, 2, 15, 12, 13, Blocks.LIGHT_GRAY_CONCRETE);
        rim(0, 13, 2, 15, 13, tone);
        for (int u : new int[] {3, 7, 12}) {
            box(u, 13, 4, u, 14, 4, Blocks.IRON_BARS);
        }
        box(2, 15, 4, 13, 18, 4, sign);
        for (int u = 3; u <= 12; u += 3) {
            box(u, 16, 3, u + 1, 17, 3, Blocks.WHITE_CONCRETE);
        }
        plant(4, 13, 8);
        entrance(2, sign);
        planter(0, 0, 0, 3, 0);
        planter(12, 0, 0, 15, 0);
        path(0, 15, 14, 15, Blocks.GRASS_BLOCK);
    }

    // --- Nivel 2 ---

    /** Un bloque con lamas para el sol en toda la fachada. */
    private void louvres() {
        Block wall = pick(Blocks.WHITE_CONCRETE, Blocks.SMOOTH_SANDSTONE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.WHITE_CONCRETE);
        Block fin = pick(Blocks.WAXED_CUT_COPPER, Blocks.STRIPPED_OAK_WOOD, Blocks.CYAN_TERRACOTTA, Blocks.ORANGE_TERRACOTTA);
        skin(2, 0, 4, 13, 23, 13, (along, y, last) -> y % 4 == 3 ? wall : y < 3 ? Blocks.GLASS : GLASS);
        box(2, 24, 4, 13, 24, 13, Blocks.LIGHT_GRAY_CONCRETE);
        for (int y = 4; y < 24; y++) {
            for (int u = 1; u <= 14; u += 2) {
                if ((y / 4 + u / 2) % 3 != 0 || y % 4 == 3) {
                    set(u, y, 2, fin);
                    set(u, y, 15, fin);
                }
            }
            if (y % 4 == 3) {
                rim(1, y, 3, 14, 14, wall);
                box(1, y, 2, 14, y, 2, wall);
            }
        }
        for (int u : new int[] {1, 14}) {
            box(u, 0, 2, u, 3, 2, wall);
            box(u, 0, 14, u, 3, 14, wall);
        }
        plant(4, 25, 7);
        entrance(4, wall);
        planter(3, 0, 0, 5, 1);
        planter(10, 0, 0, 12, 1);
    }

    /** Cuatro cubos alrededor de un patio de cristal que sobresale. */
    private void atrium() {
        Block one = pick(Blocks.BROWN_TERRACOTTA, Blocks.LIGHT_GRAY_CONCRETE, Blocks.BLUE_TERRACOTTA, Blocks.SMOOTH_SANDSTONE);
        int[] height = {19, 23, 27, 15};
        for (int i = 0; i < 4; i++) {
            int u = i % 2 * 9;
            int v = 1 + i / 2 * 8;
            int top = height[(i + look) % 4];
            Block tone = i % 3 == 0 ? one : Blocks.WHITE_CONCRETE;
            skin(u, 0, v, u + 6, top, v + 6, (along, y, last) -> y % 4 == 3 || along % 3 == 0 ? tone : y < 3 ? Blocks.GLASS : GLASS);
            box(u, top + 1, v, u + 6, top + 1, v + 6, i == 1 ? Blocks.GRASS_BLOCK : Blocks.LIGHT_GRAY_CONCRETE);
            if (i == 1) {
                planter(u + 1, top + 2, v + 1, u + 5, v + 5);
            }
        }
        for (int y = 0; y < 30; y++) {
            rim(5, y, 5, 10, 11, y % 5 == 4 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
        box(5, 30, 5, 10, 30, 11, Blocks.WHITE_CONCRETE);
        box(6, 31, 6, 9, 31, 10, GLASS);
        box(7, 0, 1, 8, 3, 5, Blocks.GLASS);
        box(6, 4, 1, 9, 4, 5, one);
    }

    /** Un tambor con las plantas corridas y un anillo de jardin. */
    private void drum() {
        lawn();
        path(6, 9, 0, 3, Blocks.SMOOTH_STONE);
        Block slab = pick(Blocks.WHITE_CONCRETE, Blocks.SMOOTH_SANDSTONE, Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE);
        for (int floor = 0; floor < 7; floor++) {
            double shift = 0.7 * (floor % 2 == 0 ? 1 : -1);
            double r = floor == 3 ? 4.8 : 6.4;
            int y = floor * 4;
            round(7.5 + shift, y, 7.5, r, y + 2, floor == 0 ? Blocks.GLASS : glass());
            round(7.5 + shift, y, 7.5, r - 1, y + 2, Blocks.GRAY_TERRACOTTA);
            round(7.5, y + 3, 7.5, 7.4, y + 3, slab);
            if (floor == 2) {
                for (int step = 0; step < 40; step++) {
                    leaf((int) Math.round(7.5 + 6.4 * Math.cos(step * Math.PI / 20)), y + 4, (int) Math.round(7.5 + 6.4 * Math.sin(step * Math.PI / 20)), step % 3 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES);
                }
            }
        }
        round(7.5, 28, 7.5, 3, 30, slab);
        box(6, 0, 1, 9, 2, 1, Blocks.LIGHT_GRAY_STAINED_GLASS);
        for (int u : new int[] {0, 15}) {
            leaf(u, 0, 0, Blocks.AZALEA_LEAVES);
            leaf(u, 0, 15, Blocks.AZALEA_LEAVES);
        }
    }

    /** Hormigon visto sobre pilares, con las ventanas hundidas. */
    private void stilts() {
        Block raw = pick(Blocks.LIGHT_GRAY_CONCRETE, Blocks.STONE, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.SMOOTH_STONE);
        path(3, 12, 3, 12, Blocks.GRASS_BLOCK);
        for (int[] at : new int[][] {{1, 2}, {13, 2}, {1, 12}, {13, 12}, {7, 2}, {7, 12}}) {
            box(at[0], 0, at[1], at[0] + 1, 5, at[1] + 1, raw);
        }
        skin(5, 0, 5, 10, 5, 10, (along, y, last) -> Blocks.GLASS);
        box(0, 6, 1, 15, 7, 14, raw);
        for (int floor = 0; floor < 5; floor++) {
            int y = 8 + floor * 4;
            skin(1, y, 2, 14, y + 2, 13, (along, row, last) -> glass());
            for (int u = 0; u <= 15; u += 3) {
                box(u, y, 1, u, y + 2, 1, raw);
                box(u, y, 14, u, y + 2, 14, raw);
            }
            for (int v = 1; v <= 14; v += 3) {
                box(0, y, v, 0, y + 2, v, raw);
                box(15, y, v, 15, y + 2, v, raw);
            }
            box(0, y + 3, 1, 15, y + 3, 14, raw);
        }
        box(3, 28, 4, 7, 31, 8, raw);
        box(10, 28, 9, 12, 28, 11, Blocks.IRON_BLOCK);
        flowers(4, 4, 4, 11);
        flowers(11, 4, 11, 11);
        box(0, 6, 0, 15, 6, 0, pick(Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.CYAN_CONCRETE));
    }

    /** Un bloque en cuna: baja en escalones verdes hacia una esquina. */
    private void wedge() {
        Block frame = pick(Blocks.WHITE_CONCRETE, Blocks.QUARTZ_BLOCK, Blocks.SMOOTH_SANDSTONE, Blocks.WHITE_CONCRETE);
        for (int floor = 0; floor < 8; floor++) {
            int cut = floor * 2;
            int y = floor * 4;
            for (int u = 0; u < 16; u++) {
                for (int v = 1; v < 16; v++) {
                    // La esquina que falta es la de la calle, a la derecha
                    int into = 15 - u + v - 1;
                    if (into < cut) {
                        continue;
                    }
                    boolean edge = u == 0 || u == 15 || v == 1 || v == 15 || into < cut + 2;
                    for (int h = 0; h < 3; h++) {
                        set(u, y + h, v, !edge ? Blocks.GRAY_TERRACOTTA : (u + v) % 5 == 0 ? frame : floor == 0 ? Blocks.GLASS : GLASS);
                    }
                    set(u, y + 3, v, into < cut + 3 && floor < 7 ? Blocks.GRASS_BLOCK : frame);
                    if (into < cut + 2 && floor < 7) {
                        leaf(u, y + 4, v, (u + v) % 3 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES);
                    }
                }
            }
        }
        box(1, 32, 11, 3, 34, 14, Blocks.LIGHT_GRAY_CONCRETE);
        box(3, 0, 1, 6, 2, 1, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(2, 3, 0, 7, 3, 0, frame);
    }

    // --- Nivel 3 ---

    /** Dos bloques unidos por pasarelas de cristal. */
    private void linked() {
        Block one = pick(Blocks.WHITE_CONCRETE, Blocks.BRICKS, Blocks.LIGHT_GRAY_CONCRETE, Blocks.CYAN_TERRACOTTA);
        Skin skin = (along, y, last) -> y % 4 == 3 || along == 0 || along == last ? one : along % 3 == 0 ? Blocks.GRAY_CONCRETE : y < 3 ? Blocks.GLASS : GLASS;
        skin(0, 0, 1, 5, 43, 14, skin);
        skin(10, 0, 1, 15, 35, 14, skin);
        flat(0, 1, 5, 14, 44, Blocks.LIGHT_GRAY_CONCRETE, one);
        box(10, 36, 1, 15, 36, 14, Blocks.GRASS_BLOCK);
        rim(10, 37, 1, 15, 14, Blocks.LIGHT_GRAY_STAINED_GLASS);
        planter(11, 37, 3, 14, 12);
        for (int i = 0; i < 4; i++) {
            int y = 7 + i * 8;
            int v = i % 2 == 0 ? 3 : 9;
            box(6, y, v, 9, y, v + 3, one);
            box(6, y + 1, v, 9, y + 3, v, GLASS);
            box(6, y + 1, v + 3, 9, y + 3, v + 3, GLASS);
            box(6, y + 4, v, 9, y + 4, v + 3, one);
        }
        path(6, 9, 0, 15, Blocks.GRASS_BLOCK);
        path(7, 8, 0, 15, Blocks.POLISHED_DIORITE);
        flowers(6, 6, 6, 9);
        flowers(9, 6, 9, 9);
        box(1, 45, 5, 4, 47, 9, Blocks.LIGHT_GRAY_CONCRETE);
        box(4, 48, 5, 4, 52, 5, Blocks.IRON_BLOCK);
    }

    /** Un prisma a cuadros: cristal claro y oscuro alternados. */
    private void chequered() {
        Block frame = pick(Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.QUARTZ_BLOCK, Blocks.GRAY_CONCRETE);
        Block other = pick(Blocks.WHITE_CONCRETE, Blocks.ORANGE_TERRACOTTA, Blocks.GREEN_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA);
        skin(1, 0, 2, 14, 3, 13, (along, y, last) -> y == 3 ? frame : along % 13 == 0 ? frame : Blocks.GLASS);
        skin(1, 4, 2, 14, 43, 13, (along, y, last) -> {
            int cell = along / 3 + y / 4;
            return along == 0 || along == last ? frame : y % 4 == 3 ? frame : cell % 2 == 0 ? glass() : along % 3 == 1 ? GLASS : other;
        });
        box(1, 44, 2, 14, 44, 13, frame);
        rim(1, 45, 2, 14, 13, frame);
        box(4, 45, 5, 11, 46, 10, Blocks.LIGHT_GRAY_CONCRETE);
        box(3, 45, 4, 3, 45, 11, Blocks.IRON_BLOCK);
        entrance(2, frame);
        tree(1, 15, 3);
        planter(0, 0, 0, 3, 0);
        planter(12, 0, 0, 15, 0);
    }

    /** Una proa: el edificio se afila hacia la calle. */
    private void prow() {
        Block stone = pick(Blocks.SMOOTH_SANDSTONE, Blocks.BRICKS, Blocks.WHITE_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA);
        int top = 43;
        for (int y = 0; y <= top + 1; y++) {
            int grow = y > top - 1 ? 1 : 0;
            for (int v = 1; v < 16; v++) {
                double half = Math.min(7.5, 1.6 + (v - 1) * 0.5 + grow);
                for (int u = 0; u < 16; u++) {
                    double away = Math.abs(u - 7.5);
                    if (away > half) {
                        continue;
                    }
                    boolean edge = away > half - 1.1 || v == 1 || v == 15;
                    boolean slab = y % 4 == 3 || y > top - 1;
                    set(u, y, v, y > top ? Blocks.SMOOTH_QUARTZ : !edge ? Blocks.GRAY_TERRACOTTA : slab ? y % 12 == 11 || y > top - 1 ? Blocks.SMOOTH_QUARTZ : stone : v % 2 == 0 || v == 1 || v == 15 && u % 3 != 0 ? y < 3 ? Blocks.GLASS : GLASS : stone);
                }
            }
        }
        box(6, top + 2, 8, 9, top + 4, 12, stone);
        box(7, top + 2, 3, 7, top + 9, 3, Blocks.IRON_BARS);
        box(8, top + 7, 3, 10, top + 9, 3, pick(Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.GREEN_WOOL, Blocks.YELLOW_WOOL));
        box(7, 0, 1, 8, 2, 1, Blocks.DARK_OAK_PLANKS);
        for (int u : new int[] {1, 14}) {
            path(u - 1, u + 1, 1, 3, Blocks.GRASS_BLOCK);
            tree(u, 2, 4);
        }
    }

    /** Un banco: zocalo de templo y torre de piedra encima. */
    private void bank() {
        Block stone = pick(Blocks.SMOOTH_SANDSTONE, Blocks.QUARTZ_BLOCK, Blocks.STONE_BRICKS, Blocks.WHITE_CONCRETE);
        box(0, 0, 1, 15, 0, 3, Blocks.STONE_BRICKS);
        skin(0, 0, 4, 15, 11, 15, (along, y, last) -> along % 3 == 1 && y > 1 && y < 9 ? GLASS : stone);
        for (int u = 0; u < 16; u += 3) {
            box(u, 1, 2, u, 9, 2, Blocks.QUARTZ_PILLAR);
        }
        box(0, 10, 2, 15, 11, 4, Blocks.SMOOTH_QUARTZ);
        box(5, 10, 1, 10, 11, 1, Blocks.GOLD_BLOCK);
        box(0, 12, 2, 15, 12, 15, Blocks.SMOOTH_QUARTZ);
        box(6, 1, 4, 9, 6, 4, Blocks.DARK_OAK_PLANKS);
        skin(2, 13, 5, 13, 40, 14, (along, y, last) -> along % 2 == 0 || along == last || y % 9 == 8 ? stone : y % 4 == 3 ? Blocks.GRAY_CONCRETE : GLASS);
        box(1, 41, 4, 14, 41, 15, Blocks.SMOOTH_QUARTZ);
        box(4, 42, 7, 11, 44, 12, stone);
        hip(3, 6, 12, 13, 45, Blocks.OXIDIZED_CUT_COPPER, 4);
        box(7, 49, 9, 8, 53, 10, Blocks.GOLD_BLOCK);
        leaf(1, 13, 3, Blocks.AZALEA_LEAVES);
        planter(1, 13, 3, 14, 3);
    }

    /** Una torre a la que le falta un bocado, con un jardin en alto. */
    private void notch() {
        Block frame = pick(Blocks.GRAY_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.POLISHED_DEEPSLATE, Blocks.LIGHT_GRAY_CONCRETE);
        skin(1, 0, 2, 14, 47, 13, (along, y, last) -> y % 4 == 3 || along == 0 || along == last ? frame : y < 3 ? Blocks.GLASS : glass());
        box(1, 48, 2, 14, 48, 13, frame);
        box(7, 24, 2, 14, 34, 8, Blocks.AIR);
        for (int y = 24; y <= 34; y++) {
            box(7, y, 9, 14, y, 9, y % 4 == 3 ? frame : GLASS);
            box(6, y, 2, 6, y, 9, y % 4 == 3 ? frame : GLASS);
        }
        box(7, 23, 2, 14, 23, 8, Blocks.GRASS_BLOCK);
        rim(7, 24, 2, 14, 8, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(7, 24, 3, 7, 24, 8, Blocks.AIR);
        box(8, 24, 8, 13, 24, 8, Blocks.AIR);
        box(11, 24, 5, 11, 27, 5, Blocks.OAK_LOG);
        for (int du = -2; du <= 2; du++) {
            for (int dv = -1; dv <= 2; dv++) {
                leaf(11 + du, 28, 5 + dv, Blocks.OAK_LEAVES);
                if (Math.abs(du) < 2) {
                    leaf(11 + du, 29, 5 + dv, Blocks.OAK_LEAVES);
                }
            }
        }
        box(7, 35, 2, 14, 35, 8, frame);
        box(14, 24, 2, 14, 34, 2, frame);
        box(3, 49, 5, 9, 51, 10, Blocks.LIGHT_GRAY_CONCRETE);
        entrance(2, frame);
        planter(0, 0, 0, 3, 0);
        planter(12, 0, 0, 15, 0);
    }

    // --- Nivel 4 ---

    /** Una torre con la coronacion en pendiente, toda de cristal. */
    private void slope() {
        Block frame = pick(Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.QUARTZ_BLOCK, Blocks.WHITE_CONCRETE);
        for (int u = 1; u <= 14; u++) {
            int top = 48 + (u - 1) * 17 / 13;
            for (int v = 2; v <= 13; v++) {
                boolean side = u == 1 || u == 14;
                boolean face = v == 2 || v == 13;
                for (int y = 0; y <= top; y++) {
                    if (side || face) {
                        boolean rib = side && face || face && u % 4 == 1;
                        set(u, y, v, rib || y % 4 == 3 ? frame : y < 3 ? Blocks.GLASS : glass());
                    } else if (y > top - 2) {
                        set(u, y, v, v % 4 == 1 ? frame : Blocks.BLUE_STAINED_GLASS);
                    } else if (u == 2 || u == 13 || v == 3 || v == 12) {
                        set(u, y, v, Blocks.GRAY_TERRACOTTA);
                    }
                }
            }
        }
        skin(0, 0, 1, 15, 5, 14, (along, y, last) -> y == 5 ? frame : along % 3 == 0 ? frame : Blocks.GLASS);
        rim(0, 6, 1, 15, 14, Blocks.AZALEA_LEAVES);
        entrance(1, frame);
    }

    /** Tres prismas apilados que resbalan uno sobre otro. */
    private void shear() {
        Block frame = pick(Blocks.WHITE_CONCRETE, Blocks.BLACK_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.SMOOTH_SANDSTONE);
        int[][] at = {{2, 3}, {0, 1}, {4, 4}, {1, 2}};
        Block[] tones = {GLASS, glass(), DARK_GLASS, Blocks.CYAN_STAINED_GLASS};
        for (int i = 0; i < 4; i++) {
            int u = at[i][0];
            int v = at[i][1];
            int y = i * 15;
            Block pane = tones[i];
            skin(u, y, v, u + 11, y + 14, v + 11, (along, row, last) -> row > 12 || row == 0 && y > 0 ? frame : along == 0 || along == last ? frame : row % 4 == 3 ? Blocks.LIGHT_GRAY_CONCRETE : y + row < 3 ? Blocks.GLASS : pane);
            box(u, y, v, u + 11, y, v + 11, y == 0 ? Blocks.POLISHED_ANDESITE : frame);
            box(u, y + 15, v, u + 11, y + 15, v + 11, i < 3 ? Blocks.GRASS_BLOCK : frame);
            if (i < 3) {
                rim(u, y + 16, v, u + 11, v + 11, Blocks.AZALEA_LEAVES);
            }
        }
        plant(4, 61, 5);
        entrance(3, frame);
    }

    /** Una torre de seis lados con celdas trabadas, como un panal. */
    private void honeycomb() {
        Block frame = pick(Blocks.YELLOW_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.WHITE_CONCRETE);
        int top = 58;
        for (int y = 0; y <= top; y++) {
            for (int u = 0; u < 16; u++) {
                for (int v = 1; v < 15; v++) {
                    double du = Math.abs(u - 7.5);
                    double dv = Math.abs(v - 7.5);
                    // Lo que falta hasta el borde del hexagono
                    double left = Math.min(6.6 - dv, 7.6 - (du + dv * 0.55));
                    if (left < 0) {
                        continue;
                    }
                    if (left > 1.1) {
                        set(u, y, v, y == top ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.GRAY_TERRACOTTA);
                        continue;
                    }
                    int row = y / 5;
                    int along = (dv > 5.4 ? u : v + (u > 7 ? 1 : 0)) + row % 2 * 2;
                    boolean line = y % 5 == 4 || along % 4 == 3;
                    set(u, y, v, y == top || line ? frame : y < 4 ? Blocks.GLASS : glass());
                }
            }
        }
        round(7.5, top + 1, 7.5, 4, top + 1, Blocks.LIGHT_GRAY_CONCRETE);
        round(7.5, top + 2, 7.5, 2, top + 5, frame);
        for (int[] at : new int[][] {{0, 0}, {15, 0}, {0, 15}, {15, 15}}) {
            leaf(at[0], 0, at[1], Blocks.FLOWERING_AZALEA_LEAVES);
        }
        box(6, 0, 1, 9, 3, 1, Blocks.LIGHT_GRAY_STAINED_GLASS);
    }

    /** Un nucleo de hormigon del que cuelgan paquetes de plantas. */
    private void hung() {
        Block core = pick(Blocks.LIGHT_GRAY_CONCRETE, Blocks.RED_TERRACOTTA, Blocks.WHITE_CONCRETE, Blocks.GRAY_CONCRETE);
        box(5, 0, 5, 10, 62, 10, core);
        for (int pack = 0; pack < 4; pack++) {
            int y = 7 + pack * 14;
            for (int[] arm : new int[][] {{0, 1}, {15, 1}, {0, 14}, {15, 14}}) {
                box(arm[0], y, arm[1], arm[0], y + 11, arm[1], Blocks.IRON_BLOCK);
            }
            skin(1, y, 2, 14, y + 10, 13, (along, row, last) -> row % 4 == 3 ? Blocks.WHITE_CONCRETE : along == 0 || along == last ? Blocks.WHITE_CONCRETE : glass());
            box(1, y, 2, 14, y, 13, Blocks.WHITE_CONCRETE);
            box(0, y + 11, 1, 15, y + 11, 14, core);
        }
        box(4, 63, 4, 11, 63, 11, core);
        box(7, 64, 7, 7, 71, 7, Blocks.IRON_BLOCK);
        set(7, 72, 7, Blocks.REDSTONE_BLOCK);
        path(1, 14, 2, 13, Blocks.GRASS_BLOCK);
        path(6, 9, 0, 5, Blocks.POLISHED_DIORITE);
        box(6, 0, 5, 9, 2, 5, Blocks.GLASS);
        flowers(2, 4, 3, 11);
        flowers(12, 4, 13, 11);
    }

    /** Una torre de piedra rosa con el fronton partido. */
    private void pediment() {
        Block stone = pick(Blocks.PINK_TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.TERRACOTTA, Blocks.WHITE_TERRACOTTA);
        Block trim = look % 2 == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.BROWN_TERRACOTTA;
        skin(1, 0, 2, 14, 7, 13, (along, y, last) -> along % 4 < 1 || along == last || y > 5 ? stone : y > 4 && along % 4 != 2 ? stone : Blocks.GLASS);
        // Las tres rayas de la calle van de abajo arriba
        skin(1, 8, 2, 14, 55, 13, (along, y, last) -> along < 3 || along > last - 3 ? y % 4 < 2 && along == 1 || y % 4 < 2 && along == last - 1 ? GLASS : stone : along % 2 == 1 ? trim : y % 4 == 3 ? Blocks.GRAY_CONCRETE : DARK_GLASS);
        box(1, 56, 2, 14, 56, 13, trim);
        for (int u = 1; u <= 14; u++) {
            int y = 57 + (int) Math.min(7, 6.5 - Math.abs(u - 7.5) + 0.5);
            box(u, 57, 2, u, y, 13, stone);
            box(u, y, 2, u, y, 13, trim);
        }
        // La muesca redonda del centro
        for (int u = 5; u <= 10; u++) {
            for (int y = 60; y <= 66; y++) {
                if (Math.hypot(u - 7.5, y - 64) < 2.9) {
                    box(u, y, 2, u, y, 13, Blocks.AIR);
                }
            }
        }
        box(6, 0, 1, 9, 6, 2, trim);
        box(7, 0, 1, 8, 4, 1, Blocks.GLASS);
        planter(0, 0, 0, 3, 0);
        planter(12, 0, 0, 15, 0);
    }

    // --- Nivel 5 ---

    /** Tres torres que sostienen un parque en el cielo. */
    private void skyPark() {
        Block frame = pick(Blocks.WHITE_CONCRETE, Blocks.QUARTZ_BLOCK, Blocks.LIGHT_GRAY_CONCRETE, Blocks.SMOOTH_SANDSTONE);
        for (int i = 0; i < 3; i++) {
            int base = i * 6;
            for (int y = 0; y < 72; y++) {
                // Se abren un poco por abajo
                int flare = y < 24 ? (24 - y) / 9 : 0;
                for (int u = base; u <= base + 3; u++) {
                    for (int v = 3 - flare; v <= 12 + flare; v++) {
                        boolean edge = u == base || u == base + 3 || v == 3 - flare || v == 12 + flare;
                        set(u, y, v, y % 4 == 3 ? frame : !edge ? Blocks.GRAY_TERRACOTTA : (u == base || u == base + 3) && v % 5 == 0 ? frame : y < 3 ? Blocks.GLASS : glass());
                    }
                }
            }
        }
        // El barco de arriba
        for (int u = 0; u < 16; u++) {
            for (int v = 1; v <= 14; v++) {
                double away = Math.pow(Math.abs(u - 7.5) / 8.2, 3) + Math.pow(Math.abs(v - 7.5) / 6.8, 3);
                if (away <= 1) {
                    box(u, 72, v, u, 74, v, away > 0.7 ? Blocks.WHITE_CONCRETE : frame);
                    set(u, 75, v, v > 3 && v < 7 && u > 2 && u < 13 ? Blocks.LIGHT_BLUE_CONCRETE : Blocks.GRASS_BLOCK);
                    if (away > 0.7) {
                        set(u, 76, v, Blocks.LIGHT_GRAY_STAINED_GLASS);
                    }
                }
            }
        }
        planter(3, 76, 11, 12, 12);
        for (int u : new int[] {3, 8, 12}) {
            box(u, 76, 9, u, 78, 9, Blocks.STRIPPED_OAK_WOOD);
            for (int[] d : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                leaf(u + d[0], 79, 9 + d[1], Blocks.JUNGLE_LEAVES);
            }
        }
        box(4, 0, 4, 11, 4, 11, Blocks.GLASS);
        box(4, 5, 3, 11, 5, 12, frame);
    }

    /** Una torre con una rampa de jardines que le da la vuelta hasta arriba. */
    private void helix() {
        Block slab = pick(Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.SMOOTH_SANDSTONE);
        int top = 80;
        for (int y = 0; y <= top; y++) {
            double wide = 6.2 - 2.6 * y / top;
            for (int u = 0; u < 16; u++) {
                for (int v = 0; v < 16; v++) {
                    double du = u - 7.5;
                    double dv = v - 7.5;
                    double away = Math.max(Math.max(Math.abs(du), Math.abs(dv)), (Math.abs(du) + Math.abs(dv)) * 0.74);
                    double turn = Math.atan2(dv, du) / (Math.PI * 2) + 0.5;
                    double climb = y - turn * 20;
                    double part = climb - Math.floor(climb / 20) * 20;
                    // La rampa sobresale, con su tierra y sus plantas
                    if (away <= wide + 1.4 && away > wide && y > 6 && y < top - 4) {
                        if (part < 1) {
                            set(u, y, v, slab);
                        } else if (part < 2) {
                            set(u, y, v, Blocks.MOSS_BLOCK);
                        } else if (part < 3) {
                            leaf(u, y, v, (u + v) % 3 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES);
                        }
                    }
                    if (away <= wide) {
                        set(u, y, v, away <= wide - 1.1 ? y == top ? slab : Blocks.GRAY_TERRACOTTA : y % 4 == 3 || y == top ? slab : y < 4 ? Blocks.GLASS : glass());
                    }
                }
            }
        }
        box(6, top + 1, 6, 9, top + 3, 9, slab);
        box(7, top + 4, 7, 7, top + 11, 7, Blocks.IRON_BLOCK);
        path(0, 1, 0, 1, Blocks.GRASS_BLOCK);
        path(14, 15, 0, 1, Blocks.GRASS_BLOCK);
        box(6, 0, 1, 9, 2, 1, Blocks.LIGHT_GRAY_STAINED_GLASS);
    }

    /** Un cristal tallado: las esquinas se cortan segun sube. */
    private void crystal() {
        Block edge = pick(Blocks.WHITE_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.WHITE_CONCRETE);
        int top = 84;
        for (int y = 0; y <= top; y++) {
            // De cuadrado a cuadrado girado: ocho caras triangulares
            double part = y < 8 ? 0 : (y - 8) / (double) (top - 8);
            double flat = 7.4 - 0.6 * part;
            double tilted = 14.6 - 7.4 * part;
            for (int u = 0; u < 16; u++) {
                for (int v = 0; v < 16; v++) {
                    double du = Math.abs(u - 7.5);
                    double dv = Math.abs(v - 7.5);
                    double left = Math.min(flat - Math.max(du, dv), (tilted - du - dv) * 0.71);
                    if (left < 0) {
                        continue;
                    }
                    boolean cut = (tilted - du - dv) * 0.71 < flat - Math.max(du, dv);
                    boolean fold = Math.abs((tilted - du - dv) * 0.71 - (flat - Math.max(du, dv))) < 0.5;
                    set(u, y, v, left > 1.1 ? y == top ? edge : Blocks.GRAY_TERRACOTTA : fold && y > 8 || y == top ? edge : y < 7 ? Blocks.GLASS : y % 6 == 5 ? Blocks.LIGHT_GRAY_CONCRETE : cut ? GLASS : glass());
                }
            }
        }
        box(6, top + 1, 6, 9, top + 1, 9, edge);
        box(7, top + 2, 7, 8, top + 5, 8, Blocks.IRON_BLOCK);
        box(7, top + 6, 7, 7, top + 10, 7, Blocks.IRON_BLOCK);
        box(5, 0, 0, 10, 4, 0, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(4, 5, 0, 11, 5, 0, edge);
    }

    /** Una torre muy delgada, con huecos para que pase el viento, y la bola que la sujeta. */
    private void slender() {
        Block frame = pick(Blocks.WHITE_CONCRETE, Blocks.SMOOTH_SANDSTONE, Blocks.POLISHED_DEEPSLATE, Blocks.QUARTZ_BLOCK);
        skin(0, 0, 1, 15, 9, 14, (along, y, last) -> y % 5 == 4 ? frame : along % 5 == 0 ? frame : Blocks.GLASS);
        box(0, 10, 1, 15, 10, 14, Blocks.GRASS_BLOCK);
        rim(0, 11, 1, 15, 14, Blocks.AZALEA_LEAVES);
        for (int y = 10; y <= 84; y++) {
            boolean open = y > 14 && y % 18 < 3;
            for (int u = 4; u <= 11; u++) {
                for (int v = 4; v <= 11; v++) {
                    boolean side = u == 4 || u == 11;
                    boolean face = v == 4 || v == 11;
                    boolean post = (u == 4 || u == 11 || u == 7 || u == 8) && face || side && (v == 7 || v == 8);
                    if (open) {
                        if (side && face || u > 5 && u < 10 && v > 5 && v < 10) {
                            set(u, y, v, frame);
                        }
                    } else if (side || face) {
                        set(u, y, v, post || y % 4 == 3 ? frame : glass());
                    } else {
                        set(u, y, v, y % 18 == 17 || y % 18 == 3 ? frame : Blocks.GRAY_TERRACOTTA);
                    }
                }
            }
        }
        // La bola, a la vista entre cuatro pilares
        box(4, 78, 4, 11, 86, 11, Blocks.AIR);
        box(4, 77, 4, 11, 77, 11, frame);
        for (int[] post : new int[][] {{4, 4}, {11, 4}, {4, 11}, {11, 11}}) {
            box(post[0], 78, post[1], post[0], 86, post[1], frame);
        }
        for (int y = 0; y < 5; y++) {
            round(7.5, 80 + y, 7.5, Math.sqrt(2.9 * 2.9 - (y - 2) * (y - 2)), 80 + y, Blocks.GOLD_BLOCK);
        }
        box(4, 87, 4, 11, 87, 11, frame);
        box(6, 88, 6, 9, 88, 9, frame);
        box(7, 89, 7, 7, 94, 7, Blocks.IRON_BLOCK);
        entrance(1, frame);
    }

    /** Dos torres que se inclinan hasta tocarse, y una puerta enorme debajo. */
    private void gateway() {
        Block frame = pick(Blocks.WHITE_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.QUARTZ_BLOCK, Blocks.LIGHT_GRAY_CONCRETE);
        path(5, 10, 0, 15, Blocks.POLISHED_DIORITE);
        int top = 82;
        for (int y = 0; y <= top; y++) {
            // Entran despacio, y a partir de la mitad se funden
            double lean = 5.2 * Math.pow(Math.min(1, y / 70.0), 1.7);
            for (int side = 0; side < 2; side++) {
                int in = (int) Math.round(lean);
                int out = Math.min(in / 2, 2);
                int near = Math.min(in, 5);
                int from = side == 0 ? out : 11 - near;
                int to = side == 0 ? 4 + near : 15 - out;
                for (int u = from; u <= to; u++) {
                    for (int v = 2; v <= 13; v++) {
                        boolean edge = u == from || u == to || v == 2 || v == 13;
                        boolean corner = (u == from || u == to) && (v == 2 || v == 13);
                        set(u, y, v, y == top || corner ? frame : !edge ? Blocks.GRAY_TERRACOTTA : y % 4 == 3 ? frame : (u + v + y) % 7 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : y < 3 ? Blocks.GLASS : glass());
                    }
                }
            }
        }
        rim(2, top + 1, 2, 13, 13, frame);
        box(5, top + 1, 5, 10, top + 3, 10, Blocks.LIGHT_GRAY_CONCRETE);
        round(7.5, top + 4, 7.5, 2.6, top + 4, Blocks.LIME_CONCRETE);
        // El arbol de la plaza
        path(6, 9, 6, 9, Blocks.GRASS_BLOCK);
        tree(7, 7, 6);
        tree(8, 8, 5);
        box(1, 0, 2, 3, 2, 2, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(12, 0, 2, 14, 2, 2, Blocks.LIGHT_GRAY_STAINED_GLASS);
    }
}
