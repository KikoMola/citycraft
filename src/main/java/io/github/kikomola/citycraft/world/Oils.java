package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** El petroleo y la quimica: pozos, refinerias, plastico y fertilizante. Todo mide 24 por 16. */
final class Oils extends Yard {
    private Oils(Canvas canvas, Building building) {
        super(canvas, building);
    }

    static void paint(Canvas canvas, Building building, int design) {
        Oils oils = new Oils(canvas, building);
        switch (building.kind()) {
            case OIL_FIELD -> {
                if (design == 0) {
                    oils.pumps();
                } else {
                    oils.derricks();
                }
            }
            case REFINERY -> {
                if (design == 0) {
                    oils.columns();
                } else {
                    oils.tankFarm();
                }
            }
            default -> {
                switch (design) {
                    case 0 -> oils.reactors();
                    case 1 -> oils.plastics();
                    default -> oils.fertilizer();
                }
            }
        }
    }

    private Block tone() {
        return pick(Blocks.ORANGE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE);
    }

    /** Un balancin. Mide 8 por 3, con la cabeza a la derecha. */
    private void pump(int u, int v, boolean down) {
        Block tone = tone();
        box(u, 0, v, u + 7, 0, v + 2, Blocks.STONE_BRICKS);
        for (int y = 1; y < 6; y++) {
            box(u + 3 - (5 - y) / 3, y, v + 1, u + 3 - (5 - y) / 3, y, v + 1, Blocks.POLISHED_BLACKSTONE);
            box(u + 4 + (5 - y) / 3, y, v + 1, u + 4 + (5 - y) / 3, y, v + 1, Blocks.POLISHED_BLACKSTONE);
        }
        for (int i = 0; i < 7; i++) {
            int tilt = down ? (3 - i) / 2 : (i - 3) / 2;
            set(u + i, 6 + tilt, v + 1, tone);
        }
        int head = down ? 5 : 7;
        box(u + 7, head - 2, v + 1, u + 7, head + 1, v + 1, tone);
        box(u + 7, 1, v + 1, u + 7, head - 3, v + 1, Blocks.CHAIN);
        box(u, 1, v, u + 1, 3 + (down ? 1 : 0), v + 2, Blocks.GRAY_CONCRETE);
    }

    /** Balancines, cada uno a su ritmo, y los depositos donde cae. */
    private void pumps() {
        ground(Blocks.COARSE_DIRT);
        path(0, 23, 0, 1, Blocks.GRAVEL);
        for (int i = 0; i < 1 + grade; i++) {
            pump(i % 2 * 9, 12 - i / 2 * 5, (i + look) % 2 == 0);
        }
        // Las tuberias a ras de suelo
        box(17, 0, 3, 17, 0, 14, Blocks.WAXED_COPPER_BLOCK);
        for (int v = 3; v < 14; v += 5) {
            box(8, 0, v == 3 ? 5 : v, 16, 0, v == 3 ? 5 : v, Blocks.WAXED_COPPER_BLOCK);
        }
        for (int i = 0; i < (grade == 1 ? 2 : 3); i++) {
            tank(20.8, 13 - i * 5, 2.1, 0, 3 + grade, i % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE, tone());
        }
        if (grade == 3) {
            // El gas que sobra, ardiendo
            pipe(1, 3, 14, Blocks.IRON_BLOCK);
            box(1, 14, 3, 1, 15, 3, Blocks.SHROOMLIGHT);
            truck(4, 0, tone(), Blocks.IRON_BLOCK);
        } else {
            office(1, 2, 5, 5, 3, Blocks.WHITE_CONCRETE, tone());
            box(8, 0, 2, 10, 1, 2, Blocks.BARREL);
        }
    }

    /** Torres de perforar, con los tubos preparados y la balsa de lodo. */
    private void derricks() {
        ground(Blocks.SAND);
        path(0, 23, 0, 2, Blocks.GRAVEL);
        Block steel = pick(Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.ORANGE_CONCRETE);
        int[][] at = grade == 1 ? new int[][] {{7, 10}} : grade == 2 ? new int[][] {{5, 11}, {15, 10}} : new int[][] {{8, 9}};
        for (int[] well : at) {
            int half = grade == 3 ? 5 : 3;
            int top = grade == 3 ? 34 : 18 + grade * 2;
            box(well[0] - half, 0, well[1] - half, well[0] + half, 1, well[1] + half, Blocks.STONE_BRICKS);
            box(well[0] - half, 2, well[1] - half, well[0] + half, 2, well[1] + half, Blocks.POLISHED_BLACKSTONE);
            for (int y = 3; y <= top; y++) {
                int in = Math.max(1, half - half * (y - 3) / (top - 2));
                for (int du = -1; du <= 1; du += 2) {
                    for (int dv = -1; dv <= 1; dv += 2) {
                        set(well[0] + du * in, y, well[1] + dv * in, y / 4 % 2 == 0 ? steel : Blocks.WHITE_CONCRETE);
                    }
                }
                if (y % 4 == 3) {
                    rim(well[0] - in, y, well[1] - in, well[0] + in, well[1] + in, Blocks.IRON_BARS);
                }
            }
            box(well[0], 3, well[1], well[0], top, well[1], Blocks.POLISHED_BLACKSTONE);
            box(well[0] - 1, top + 1, well[1] - 1, well[0] + 1, top + 2, well[1] + 1, steel);
            set(well[0], top + 3, well[1], Blocks.SHROOMLIGHT);
            box(well[0] - half, 3, well[1] - half, well[0] - half + 2, 5, well[1] - half + 1, Blocks.WHITE_CONCRETE);
        }
        // Los tubos, y la balsa
        for (int row = 0; row < 2; row++) {
            box(12 + (grade == 2 ? 7 : 0), row, 1 + row, 17 + (grade == 2 ? 4 : 0), row, 3 - row, Blocks.LIGHT_GRAY_CONCRETE);
        }
        if (grade != 2) {
            box(15, 0, 9, 22, 0, 14, Blocks.COARSE_DIRT);
            box(16, 0, 10, 21, 0, 13, Blocks.BROWN_CONCRETE);
        }
        tank(21.3, 6, 1.7, 0, 5 + grade, Blocks.WHITE_CONCRETE, steel);
        if (grade > 1) {
            tank(17.5, 5, 1.4, 0, 4 + grade, Blocks.LIGHT_GRAY_CONCRETE, steel);
        }
        truck(1, 0, steel);
    }

    /** Una columna de destilar, con sus plataformas. */
    private void column(int u, int v, int height, Block block) {
        box(u, 0, v, u + 1, height, v + 1, block);
        for (int y = 5; y < height; y += 5) {
            rim(Math.max(0, u - 1), y, Math.max(0, v - 1), Math.min(23, u + 2), Math.min(15, v + 2), Blocks.IRON_BARS);
            box(u, y, v, u + 1, y, v + 1, Blocks.YELLOW_CONCRETE);
        }
        box(u, height + 1, v, u, height + 2, v, Blocks.LIGHT_GRAY_CONCRETE);
    }

    /** Una refineria: columnas de destilar y un bosque de tuberias. */
    private void columns() {
        ground(Blocks.LIGHT_GRAY_CONCRETE);
        int[][] at = {{2, 12}, {7, 11}, {12, 12}, {16, 11}, {20, 12}, {4, 8}, {10, 8}};
        for (int i = 0; i < 1 + grade * 2; i++) {
            column(at[i][0], at[i][1], 10 + grade * 5 + (i * 7 + look) % 9 - i / 5 * 6, i % 3 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : i % 3 == 1 ? Blocks.WHITE_CONCRETE : Blocks.WAXED_COPPER_BLOCK);
        }
        pipes(0, 23, 5, 5, Blocks.WAXED_COPPER_BLOCK, tone(), Blocks.LIGHT_GRAY_CONCRETE);
        if (grade > 1) {
            pipes(0, 23, 8, 5, Blocks.BLUE_CONCRETE, Blocks.WAXED_COPPER_BLOCK, Blocks.YELLOW_CONCRETE);
        }
        // Los hornos
        for (int i = 0; i < grade; i++) {
            int u = 15 + i * 3;
            box(u, 0, 8, u + 1, 5, 9, Blocks.BRICKS);
            set(u, 0, 7, Blocks.SHROOMLIGHT);
        }
        for (int i = 0; i < 2; i++) {
            tank(2.2 + i * 5.3, 2.2, 2.1, 0, 3 + grade, Blocks.WHITE_CONCRETE, tone());
        }
        // La antorcha
        pipe(22, 2, 14 + grade * 5, Blocks.IRON_BLOCK);
        box(22, 14 + grade * 5, 2, 22, 16 + grade * 5, 2, Blocks.SHROOMLIGHT);
        truck(12, 0, tone(), Blocks.IRON_BLOCK);
        if (grade == 3) {
            office(16, 0, 20, 3, 4, Blocks.WHITE_CONCRETE, tone());
        } else {
            box(17, 0, 1, 19, 1, 2, Blocks.BARREL);
        }
    }

    /** Un parque de depositos: tanques bajos y anchos dentro de su cubeto, y esferas. */
    private void tankFarm() {
        ground(Blocks.LIGHT_GRAY_CONCRETE);
        rim(0, 0, 4, 23, 15, Blocks.STONE_BRICKS);
        Block tone = tone();
        if (grade == 1) {
            tank(6, 10, 4.4, 0, 6, Blocks.WHITE_CONCRETE, tone);
            tank(17, 10, 4.4, 0, 6, Blocks.WHITE_CONCRETE, tone);
        } else if (grade == 2) {
            ball(5, 3, 10, 3.8, Blocks.WHITE_CONCRETE, tone);
            ball(14, 3, 10, 3.8, Blocks.WHITE_CONCRETE, tone);
            tank(20.5, 8, 2.1, 0, 11, Blocks.LIGHT_GRAY_CONCRETE, tone);
            tank(20.5, 13, 2.1, 0, 14, Blocks.WHITE_CONCRETE, tone);
        } else {
            tank(5, 10, 4.6, 0, 10, Blocks.WHITE_CONCRETE, tone);
            round(5, 6, 10, 4.6, 7, tone);
            ball(14, 4, 11, 3.6, Blocks.WHITE_CONCRETE, tone);
            for (int i = 0; i < 2; i++) {
                column(20, 7 + i * 5, 20 + i * 6, i == 0 ? Blocks.WAXED_COPPER_BLOCK : Blocks.LIGHT_GRAY_CONCRETE);
            }
            pipe(12, 6, 24, Blocks.IRON_BLOCK);
            box(12, 24, 6, 12, 26, 6, Blocks.SHROOMLIGHT);
        }
        // Las escaleras que rodean los tanques, y las tuberias
        pipes(0, 23, 3, 3, Blocks.WAXED_COPPER_BLOCK, tone);
        for (int i = 0; i < 2; i++) {
            truck(2 + i * 6, 0, i == 0 ? tone : Blocks.WHITE_CONCRETE, Blocks.IRON_BLOCK);
        }
        office(15, 0, 21, 2, 3 + grade / 2, Blocks.WHITE_CONCRETE, tone);
    }

    /** Quimica fina: esferas, reactores y tuberias de colores. */
    private void reactors() {
        ground(Blocks.LIGHT_GRAY_CONCRETE);
        Block tone = pick(Blocks.LIME_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.YELLOW_CONCRETE);
        int top = 5 + grade * 3;
        // El armazon con los reactores dentro
        for (int u = 0; u < 13; u += 4) {
            for (int v = 7; v < 16; v += 4) {
                box(u, 0, v, u, top, v, Blocks.IRON_BLOCK);
            }
        }
        for (int y = 4; y <= top; y += 5) {
            box(0, y, 7, 12, y, 15, Blocks.LIGHT_GRAY_CONCRETE);
            rim(0, y + 1, 7, 12, 15, Blocks.IRON_BARS);
        }
        for (int i = 0; i < 6; i++) {
            tank(2 + i % 3 * 4, 9 + i / 3 * 4, 1.2, 0, top + 1 + (i * 5 + look) % 4, i % 2 == 0 ? Blocks.WHITE_CONCRETE : tone, i % 2 == 0 ? tone : Blocks.WHITE_CONCRETE);
        }
        for (int i = 0; i < Math.min(2, grade); i++) {
            ball(18.5, 2 + i, 12 - i * 6.2, 2.8, Blocks.WHITE_CONCRETE, tone);
        }
        pipes(0, 15, 4, 4, tone, Blocks.WAXED_COPPER_BLOCK, Blocks.BLUE_CONCRETE);
        if (grade > 1) {
            stack(13, 12, 14 + grade * 4, Blocks.WHITE_CONCRETE);
        }
        office(0, 0, 6, 2, 3, Blocks.WHITE_CONCRETE, tone);
        for (int i = 0; i < 3; i++) {
            box(8 + i * 2, 0, 0, 8 + i * 2, 1, 1, i % 2 == 0 ? tone : Blocks.BLUE_CONCRETE);
        }
        if (grade < 3) {
            truck(16, 0, tone, Blocks.IRON_BLOCK);
        } else {
            tank(22, 1.6, 1.4, 0, 12, Blocks.WHITE_CONCRETE, tone);
        }
    }

    /** Plastico: silos de granza de cada color y la nave que la moldea. */
    private void plastics() {
        ground(Blocks.GRAY_CONCRETE);
        Block[] colors = {Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.ORANGE_CONCRETE};
        int top = 4 + grade * 2;
        skin(0, 0, 5, 14, top, 15, (along, y, last) -> y == 0 || y == top ? Blocks.WHITE_CONCRETE : colors[(along / 3 + look) % 6]);
        box(0, top + 1, 5, 14, top + 1, 15, Blocks.LIGHT_GRAY_CONCRETE);
        docks(1, 3, 5, Blocks.WHITE_CONCRETE);
        for (int i = 0; i < 2 + grade * 2; i++) {
            int u = 17 + i % 2 * 4;
            double v = 13.6 - i / 2 * 3.5;
            hopper(u, v, 1.4, 3, 9 + grade * 2 + i % 2, Blocks.WHITE_CONCRETE, colors[(i + look) % 6], Blocks.IRON_BLOCK);
        }
        box(15, 11 + grade * 2, 13, 21, 11 + grade * 2, 13, Blocks.IRON_BLOCK);
        // Lo que sale: tubos, cajas y un pato de goma en el tejado
        for (int i = 0; i < 3; i++) {
            box(1 + i * 3, 0, 1, 2 + i * 3, (i + look) % 2, 2, colors[(i * 2 + look) % 6]);
        }
        if (grade == 1) {
            sawtooth(0, 5, 14, 15, top + 1, Blocks.LIGHT_GRAY_CONCRETE);
        } else if (grade == 2) {
            plant(2, top + 2, 7);
            panels(8, top + 2, 7, 13, 13);
        } else {
            int y = top + 2;
            box(4, y, 8, 11, y + 2, 12, Blocks.YELLOW_CONCRETE);
            box(3, y + 1, 9, 12, y + 2, 11, Blocks.YELLOW_CONCRETE);
            box(3, y + 3, 9, 4, y + 3, 11, Blocks.YELLOW_CONCRETE);
            box(8, y + 3, 8, 11, y + 6, 12, Blocks.YELLOW_CONCRETE);
            box(12, y + 4, 9, 13, y + 4, 11, Blocks.ORANGE_CONCRETE);
            set(10, y + 5, 8, Blocks.BLACK_CONCRETE);
        }
        truck(11, 0, colors[(look + 1) % 6]);
    }

    /** Fertilizante: la torre de granular, la nave en A y los sacos. */
    private void fertilizer() {
        ground(Blocks.LIGHT_GRAY_CONCRETE);
        path(0, 23, 0, 1, Blocks.GRASS_BLOCK);
        Block tone = pick(Blocks.GREEN_CONCRETE, Blocks.LIME_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.CYAN_CONCRETE);
        int top = 14 + grade * 6;
        round(19, 0, 11.3, 3.6, top, Blocks.WHITE_CONCRETE);
        for (int y = 5; y < top; y += 6) {
            round(19, y, 11.3, 3.6, y, tone);
        }
        round(19, top + 1, 11.3, 2.6, top + 3, Blocks.LIGHT_GRAY_CONCRETE);
        // La nave: todo tejado
        int half = 5;
        for (int step = 0; step <= half; step++) {
            for (int lift = 0; lift < 2; lift++) {
                int y = step * 2 + lift;
                box(0, y, 5 + step, 13, y, 5 + step, tone);
                box(0, y, 15 - step, 13, y, 15 - step, tone);
                if (step < half) {
                    box(1, y, 6 + step, 1, y, 14 - step, Blocks.WHITE_CONCRETE);
                    box(12, y, 6 + step, 12, y, 14 - step, Blocks.WHITE_CONCRETE);
                }
            }
        }
        belt(12, 8, 17, 12, 9, Blocks.YELLOW_CONCRETE);
        for (int u = 2; u < 12; u += 4) {
            gate(u, u + 1, 5, 2);
        }
        if (grade > 1) {
            ball(20, 2, 4, 2.2, Blocks.WHITE_CONCRETE, tone);
        }
        if (grade > 2) {
            tank(15.5, 5, 1.8, 0, 13, Blocks.WHITE_CONCRETE, tone);
        }
        for (int i = 0; i < 2 + grade; i++) {
            box(i * 3, 0, 2, i * 3 + 1, 1 + (i + look) % 2, 3, (i + look) % 2 == 0 ? Blocks.WHITE_WOOL : Blocks.LIME_WOOL);
        }
        if (grade == 1) {
            truck(18, 1, tone, Blocks.WHITE_WOOL);
        }
    }
}
