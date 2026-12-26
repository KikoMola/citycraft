package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** La pesca: muelles, viveros, frigorificos y fabricas de conserva y harina. Todo mide 24 por 16. */
final class Harbours extends Yard {
    private Harbours(Canvas canvas, Building building) {
        super(canvas, building);
    }

    static void paint(Canvas canvas, Building building, int design) {
        Harbours harbours = new Harbours(canvas, building);
        if (building.kind().extracts()) {
            if (design == 0) {
                harbours.dock();
            } else {
                harbours.ponds();
            }
        } else if (design == 0) {
            harbours.coldStore();
        } else {
            harbours.smokehouse();
        }
    }

    /** Un pesquero, con la proa hacia la calle o hacia el fondo. */
    private void boat(int u, int v, int length, Block hull, Block cabin) {
        box(u, -1, v + 1, u + 2, -1, v + length - 1, hull);
        box(u, 0, v + 1, u + 2, 0, v + length - 1, hull);
        box(u + 1, 0, v + 2, u + 1, 0, v + length - 2, Blocks.OAK_PLANKS);
        set(u + 1, 0, v, hull);
        box(u, 1, v + length - 4, u + 2, 2, v + length - 2, cabin);
        box(u, 2, v + length - 4, u + 2, 2, v + length - 4, Blocks.GRAY_STAINED_GLASS);
        box(u + 1, 1, v + 2, u + 1, 5, v + 2, Blocks.SPRUCE_LOG);
        box(u + 1, 5, v + 2, u + 1, 5, v + 4, Blocks.SPRUCE_LOG);
    }

    /** Un muelle con sus barcos, la caseta y las redes puestas a secar. */
    private void dock() {
        ground(Blocks.STONE_BRICKS);
        water(0, 5, 23, 15, Blocks.SAND);
        box(0, -1, 4, 23, -1, 4, Blocks.OAK_PLANKS);
        Block[] hulls = {Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.WHITE_CONCRETE};
        for (int i = 0; i < 1 + grade; i++) {
            int u = 1 + i * 6;
            boat(u, 5 + i % 2, 8 + (i + look) % 2, hulls[(i + look) % 4], Blocks.WHITE_CONCRETE);
            if (i < 3) {
                box(u + 4, -1, 5, u + 4, -1, 14, Blocks.OAK_PLANKS);
                set(u + 4, 0, 14, Blocks.SPRUCE_LOG);
                set(u + 4, 0, 9, Blocks.SPRUCE_LOG);
            }
        }
        Block roof = pick(Blocks.RED_TERRACOTTA, Blocks.BLUE_TERRACOTTA, Blocks.CUT_COPPER, Blocks.DARK_OAK_PLANKS);
        if (grade == 1) {
            // Una choza sobre pilotes
            for (int[] leg : new int[][] {{15, 8}, {21, 8}, {15, 13}, {21, 13}}) {
                box(leg[0], -2, leg[1], leg[0], 1, leg[1], Blocks.SPRUCE_LOG);
            }
            box(14, 1, 7, 22, 1, 14, Blocks.OAK_PLANKS);
            skin(15, 2, 8, 21, 4, 13, (along, y, last) -> y == 1 && along % 3 == 1 ? GLASS : pick(Blocks.RED_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.CYAN_CONCRETE));
            gableDeep(14, 7, 22, 14, 5, roof, Blocks.WHITE_CONCRETE);
            box(13, -1, 5, 13, -1, 12, Blocks.OAK_PLANKS);
        } else {
            hall(0, 0, 9, 3, 2 + grade, Blocks.WHITE_CONCRETE, Blocks.BLUE_CONCRETE, roof);
            gate(2, 4, 0, 3);
        }
        if (grade == 3) {
            // La grua que descarga
            lattice(21, 2, 1, 10, Blocks.YELLOW_CONCRETE);
            box(20, 11, 1, 22, 12, 3, Blocks.YELLOW_CONCRETE);
            box(21, 12, 4, 21, 12, 11, Blocks.YELLOW_CONCRETE);
            box(21, 7, 11, 21, 11, 11, Blocks.CHAIN);
            box(20, 5, 10, 22, 6, 12, Blocks.BLUE_WOOL);
        }
        // Las redes y las cajas
        for (int u = 12; u < 19; u += 3) {
            box(u, 0, 1, u, 2, 1, Blocks.SPRUCE_LOG);
            if (u < 18) {
                box(u + 1, 1, 1, u + 2, 2, 1, u == 12 ? Blocks.GREEN_WOOL : Blocks.CYAN_WOOL);
            }
        }
        box(12, 0, 3, 13, 1, 3, Blocks.BLUE_WOOL);
        box(15, 0, 3, 16, 0, 3, Blocks.BARREL);
    }

    /** Un vivero: balsas redondas con su red y pasarelas para dar de comer. */
    private void ponds() {
        ground(Blocks.SAND);
        path(0, 23, 0, 2, Blocks.GRAVEL);
        water(0, 4, 23, 15, Blocks.SAND);
        int n = 2 + grade;
        for (int i = 0; i < n; i++) {
            double u = 3.5 + i % 3 * 7;
            double v = 6.7 + i / 3 * 5.8;
            double r = grade == 1 ? 3.2 : 2.7;
            for (int du = -4; du <= 4; du++) {
                for (int dv = -4; dv <= 4; dv++) {
                    double away = Math.hypot(du, dv);
                    int a = (int) Math.round(u + du);
                    int b = (int) Math.round(v + dv);
                    if (away <= r + 0.5 && away > r - 0.7 && a >= 0 && a < 24 && b < 16) {
                        set(a, -1, b, i % 2 == 0 ? Blocks.ORANGE_CONCRETE : Blocks.WHITE_CONCRETE);
                    }
                }
            }
            // El comedero, y algun pez que salta
            box((int) Math.round(u), -1, (int) Math.round(v), (int) Math.round(u), 1, (int) Math.round(v), Blocks.YELLOW_CONCRETE);
            set((int) Math.round(u) + 1, -1, (int) Math.round(v) - 1, Blocks.LIGHT_GRAY_CONCRETE);
        }
        // La pasarela
        box(0, -1, 3, 23, -1, 3, Blocks.OAK_PLANKS);
        box(7, -1, 4, 7, -1, 15, Blocks.OAK_PLANKS);
        if (grade > 1) {
            box(14, -1, 4, 14, -1, 15, Blocks.OAK_PLANKS);
        }
        Block tone = pick(Blocks.CYAN_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.RED_CONCRETE, Blocks.GREEN_CONCRETE);
        office(0, 0, 5, 2, 2 + grade, Blocks.WHITE_CONCRETE, tone);
        for (int i = 0; i < grade; i++) {
            hopper(21.5 - i * 4, 1.2, 1.2, 2, 5 + grade, Blocks.WHITE_CONCRETE, tone, Blocks.IRON_BLOCK);
        }
        if (grade == 3) {
            // La nave donde crian los pequenos
            skin(16, 0, 11, 23, 4, 15, (along, y, last) -> along % 4 == 0 || y == 0 ? Blocks.WHITE_CONCRETE : Blocks.GLASS);
            box(16, -1, 11, 23, -1, 15, Blocks.LIGHT_GRAY_CONCRETE);
            box(16, 5, 11, 23, 5, 15, Blocks.LIGHT_GRAY_CONCRETE);
            panels(17, 6, 11, 22, 15);
        }
        box(9, 0, 1, 11, 0, 1, Blocks.BARREL);
    }

    /** Un frigorifico de pescado: blanco, sin ventanas y con los ventiladores en marcha. */
    private void coldStore() {
        ground(Blocks.GRAY_CONCRETE);
        Block tone = pick(Blocks.LIGHT_BLUE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE);
        int top = 3 + grade * 3;
        skin(0, 0, 5, 23, top, 15, (along, y, last) -> y == top || y == 1 ? tone : along % 3 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.WHITE_CONCRETE);
        box(0, top + 1, 5, 23, top + 1, 15, Blocks.WHITE_CONCRETE);
        docks(1, 2 + grade, 5, tone);
        // El pez de la fachada
        if (grade > 1) {
            int y = top - 3;
            box(13 + grade, y, 4, 18 + grade, y + 1, 4, tone);
            box(14 + grade, y + 2, 4, 16 + grade, y + 2, 4, tone);
            box(14 + grade, y - 1, 4, 16 + grade, y - 1, 4, tone);
            box(19 + grade, y - 1, 4, 19 + grade, y + 2, 4, tone);
            set(14 + grade, y + 1, 4, Blocks.BLACK_CONCRETE);
        }
        for (int i = 0; i < 2 + grade; i++) {
            box(1 + i * 4, top + 2, 8, 3 + i * 4, top + 3, 10, Blocks.IRON_BLOCK);
            set(2 + i * 4, top + 4, 9, Blocks.GRAY_CONCRETE);
        }
        if (grade == 3) {
            skin(2, top + 2, 12, 21, top + 7, 15, (along, y, last) -> y == 5 ? tone : Blocks.WHITE_CONCRETE);
            box(2, top + 8, 12, 21, top + 8, 15, Blocks.LIGHT_GRAY_CONCRETE);
        }
        // El silo del hielo
        hopper(21, 2.5, 1.7, 3, 7 + grade, Blocks.WHITE_CONCRETE, tone, Blocks.IRON_BLOCK);
        truck(1, 0, tone);
        if (grade > 1) {
            truck(9, 0, TONES[look]);
        }
        box(14, 0, 1, 16, 1, 2, Blocks.BLUE_ICE);
        box(14, 0, 3, 15, 0, 3, Blocks.PACKED_ICE);
    }

    /** Ahumaderos y harina de pescado: chimeneas, tendales y silos. */
    private void smokehouse() {
        ground(Blocks.STONE_BRICKS);
        Block wall = grade == 1 ? Blocks.SPRUCE_PLANKS : grade == 2 ? Blocks.BRICKS : Blocks.WHITE_CONCRETE;
        Block roof = pick(Blocks.RED_TERRACOTTA, Blocks.BLUE_TERRACOTTA, Blocks.CUT_COPPER, Blocks.DEEPSLATE_TILES);
        int top = 3 + grade;
        for (int i = 0; i < 1 + grade; i++) {
            // Cada nave, con el pinon a la calle y su respiradero
            int u = i * 5;
            skin(u, 0, 6, u + 4, top, 15, (along, y, last) -> y > 0 && y < 3 && along == 2 ? Blocks.DARK_OAK_PLANKS : wall);
            gableDeep(u, 6, u + 4, 15, top + 1, roof, wall);
            box(u + 2, top + 3, 8, u + 2, top + 5, 13, Blocks.POLISHED_BLACKSTONE);
        }
        // Los tendales, con el pescado al aire
        for (int row = 0; row < 2; row++) {
            for (int u = 0; u < 12; u += 4) {
                box(u, 0, 1 + row * 3, u, 3, 1 + row * 3, Blocks.SPRUCE_LOG);
            }
            box(0, 4, 1 + row * 3, 11, 4, 1 + row * 3, Blocks.STRIPPED_SPRUCE_WOOD);
            for (int u = 1; u < 12; u += 2) {
                box(u, 2, 1 + row * 3, u, 3, 1 + row * 3, (u + row) % 4 == 1 ? Blocks.LIGHT_GRAY_WOOL : Blocks.ORANGE_TERRACOTTA);
            }
        }
        if (grade == 1) {
            stack(15, 11, 17, Blocks.BRICKS);
            hopper(20.5, 12, 1.8, 3, 8, Blocks.SMOOTH_SANDSTONE, Blocks.BROWN_CONCRETE, Blocks.IRON_BLOCK);
        } else {
            for (int i = 0; i < grade; i++) {
                hopper(grade == 2 ? 18 + i * 4 - i / 2 : 22, grade == 2 ? 13 : 13.5 - i * 4, 1.4, 3, 9 + grade * 2, Blocks.SMOOTH_SANDSTONE, Blocks.BROWN_CONCRETE, Blocks.IRON_BLOCK);
            }
            if (grade == 2) {
                stack(20, 7, 20, Blocks.BRICKS);
            } else {
                pipe(20, 5, 22, Blocks.LIGHT_GRAY_CONCRETE);
                pipe(20, 3, 18, Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        truck(14, 0, pick(TONES[1], TONES[4], TONES[0], TONES[2]));
        box(18, 0, 1, 19, 1, 2, Blocks.BARREL);
    }
}
