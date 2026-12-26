package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** La madera: talas, viveros, aserraderos, lenerias, papeleras y fabricas de muebles. Todo mide 24 por 16. */
final class Woods extends Yard {
    private Woods(Canvas canvas, Building building) {
        super(canvas, building);
    }

    static void paint(Canvas canvas, Building building, int design) {
        Woods woods = new Woods(canvas, building);
        switch (building.kind()) {
            case LOGGING_CAMP -> {
                if (design == 0) {
                    woods.camp();
                } else {
                    woods.nursery();
                }
            }
            case SAWMILL -> {
                if (design == 0) {
                    woods.sawmill();
                } else {
                    woods.woodyard();
                }
            }
            default -> {
                switch (design) {
                    case 0 -> woods.rolls();
                    case 1 -> woods.furniture();
                    default -> woods.pulp();
                }
            }
        }
    }

    private Block bark() {
        return pick(Blocks.RED_TERRACOTTA, Blocks.DARK_OAK_PLANKS, Blocks.GREEN_TERRACOTTA, Blocks.CUT_COPPER);
    }

    /** Una tala: cabanas de troncos, tocones y lo que se ha cortado, esperando al camion. */
    private void camp() {
        lawn();
        path(9, 14, 0, 15, Blocks.COARSE_DIRT);
        path(0, 23, 6, 8, Blocks.COARSE_DIRT);
        // La cabana crece con el nivel: de choza a casa larga
        int long1 = 6 + grade * 2;
        skin(1, 0, 10, long1, 3, 14, (along, y, last) -> y == 1 || y == 2 ? along % 4 == 2 ? GLASS : Blocks.SPRUCE_WOOD : Blocks.SPRUCE_WOOD);
        gableWide(0, 9, long1 + 1, 15, 4, bark(), Blocks.SPRUCE_PLANKS);
        box(3, 0, 10, 3, 1, 10, Blocks.DARK_OAK_PLANKS);
        chimney(long1 - 1, 4, 13, 8, Blocks.COBBLESTONE);
        // Los troncos
        logs(16, 1, 22, 6, 1 + grade);
        if (grade > 1) {
            logs(1, 1, 7, 5, grade);
        }
        // Tocones y los pinos que quedan
        for (int[] at : new int[][] {{17, 10}, {20, 12}, {22, 9}, {18, 14}}) {
            box(at[0], 0, at[1], at[0], 0, at[1], Blocks.STRIPPED_SPRUCE_WOOD);
        }
        pine(21, 14, 9);
        pine(16, 12, 7);
        if (grade == 1) {
            pine(2, 3, 8);
            pine(6, 2, 6);
            set(5, 0, 5, Blocks.STRIPPED_OAK_WOOD);
            set(12, -1, 11, Blocks.MAGMA_BLOCK);
            rim(11, 0, 10, 13, 12, Blocks.COBBLESTONE_WALL);
        } else {
            truck(11, 1, pick(TONES[0], TONES[3], TONES[5], TONES[2]), Blocks.OAK_WOOD);
        }
        if (grade > 2) {
            // La grua que carga los troncos
            lattice(14, 11, 1, 12, Blocks.YELLOW_CONCRETE);
            box(10, 13, 11, 22, 13, 11, Blocks.YELLOW_CONCRETE);
            box(20, 8, 11, 20, 12, 11, Blocks.CHAIN);
            box(18, 7, 10, 22, 7, 11, Blocks.OAK_WOOD);
            box(13, 13, 10, 15, 15, 12, Blocks.LIGHT_GRAY_CONCRETE);
            // Y la torre de vigilar el fuego
            lattice(21, 9, 1, 10, Blocks.STRIPPED_SPRUCE_WOOD);
            box(19, 11, 7, 23, 11, 11, Blocks.SPRUCE_PLANKS);
            skin(20, 12, 8, 22, 13, 10, (along, y, last) -> along % 2 == 1 ? GLASS : Blocks.SPRUCE_PLANKS);
            hip(19, 7, 23, 11, 14, bark(), 3);
        }
    }

    /** Un vivero: hileras de pinos, cada una mas alta que la de delante, y la maquina que los corta. */
    private void nursery() {
        ground(Blocks.PODZOL);
        path(0, 23, 0, 3, Blocks.COARSE_DIRT);
        for (int row = 0; row < 4; row++) {
            path(0, 23, 4 + row * 3, 4 + row * 3, Blocks.COARSE_DIRT);
            for (int u = 1 + row % 2 * 2; u < (grade == 3 ? 15 : 23); u += 4) {
                int tall = 2 + row * (3 + grade) / 2 + (u * 7 + row) % 2;
                if (tall < 4) {
                    box(u, 0, 5 + row * 3, u, 0, 5 + row * 3, Blocks.SPRUCE_LOG);
                    leaf(u, 1, 5 + row * 3, Blocks.SPRUCE_LEAVES);
                    leaf(u, 2, 5 + row * 3, Blocks.SPRUCE_LEAVES);
                } else {
                    pine(u, 5 + row * 3, tall);
                }
            }
        }
        // La cosechadora: cabina, brazo y garra
        Block tone = pick(Blocks.YELLOW_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.RED_CONCRETE);
        box(4, 0, 0, 8, 0, 2, Blocks.BLACK_CONCRETE);
        box(4, 1, 0, 6, 2, 2, tone);
        box(7, 1, 0, 8, 3, 2, Blocks.GRAY_STAINED_GLASS);
        box(9, 4, 1, 12, 4, 1, tone);
        box(8, 4, 1, 8, 4, 1, tone);
        box(12, 1, 1, 12, 3, 1, Blocks.IRON_BLOCK);
        logs(17, 0, 21, 2, 1 + grade / 2);
        if (grade == 2) {
            office(18, 6, 23, 10, 3, Blocks.SPRUCE_PLANKS, bark());
        } else if (grade == 3) {
            // El invernadero donde nacen
            skin(16, 0, 5, 23, 4, 15, (along, y, last) -> along % 3 == 0 || y == 0 ? Blocks.WHITE_CONCRETE : Blocks.GLASS);
            box(17, 0, 6, 22, 4, 14, Blocks.AIR);
            for (int u = 17; u < 23; u += 2) {
                box(u, 0, 6, u, 0, 14, Blocks.COARSE_DIRT);
                planter(u, 1, 6, u, 14);
            }
            for (int step = 0; step < 4; step++) {
                box(16 + step, 5 + step, 5, 16 + step, 5 + step, 15, Blocks.GLASS);
                box(23 - step, 5 + step, 5, 23 - step, 5 + step, 15, Blocks.GLASS);
            }
            box(19, 8, 5, 20, 8, 15, Blocks.WHITE_CONCRETE);
            for (int v : new int[] {5, 15}) {
                for (int step = 0; step < 3; step++) {
                    box(17 + step, 5 + step, v, 22 - step, 5 + step, v, Blocks.GLASS);
                }
            }
        }
    }

    /** Un aserradero, de la nave abierta a la que lo hace todo sola. */
    private void sawmill() {
        ground(grade == 1 ? Blocks.COARSE_DIRT : Blocks.GRAY_CONCRETE);
        path(8, 13, 0, 5, Blocks.GRAVEL);
        Block roof = bark();
        int right = 13 + grade;
        int top = 4 + grade;
        if (grade == 1) {
            shed(0, 5, right, 15, top, Blocks.STRIPPED_SPRUCE_WOOD, roof, false);
            box(1, 0, 14, right - 1, top - 1, 14, Blocks.SPRUCE_PLANKS);
            box(3, 0, 9, 11, 0, 10, Blocks.OAK_PLANKS);
            round(7, 1, 9.5, 0.6, 2, Blocks.IRON_BLOCK);
            box(8, 1, 9, 11, 1, 10, Blocks.STRIPPED_OAK_WOOD);
        } else {
            Block wall = grade == 2 ? Blocks.SPRUCE_PLANKS : Blocks.WHITE_CONCRETE;
            skin(0, 0, 6, right, top, 15, (along, y, last) -> along % 5 == 0 ? Blocks.STRIPPED_SPRUCE_WOOD : y == top - 1 ? GLASS : wall);
            gableWide(0, 5, right, 15, top + 1, roof, wall);
            gate(2, 5, 6, 4);
            gate(8, 11, 6, 4);
            for (int u = 2; u < right - 1; u += 4) {
                box(u, top + 4, 7, u + 1, top + 4, 7, GLASS);
            }
        }
        // El silo de serrin y la cinta que lo llena
        int silo = 7 + grade * 3;
        tank(20.5, 11.5, 2.4, 0, silo, Blocks.LIGHT_GRAY_CONCRETE, pick(Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.RED_CONCRETE));
        belt(right - 1, top, 19, silo + 1, 11, Blocks.IRON_BLOCK);
        if (grade == 3) {
            tank(20.5, 6, 1.9, 0, 9, Blocks.LIGHT_GRAY_CONCRETE, Blocks.STRIPPED_OAK_WOOD);
            gantry(17, 6, 1, 4, 8, Blocks.YELLOW_CONCRETE);
        }
        logs(18, 0, 22, 4, 2 + (grade > 1 ? 1 : 0));
        // Los tablones, en pilas que se airean
        for (int i = 0; i < 1 + grade; i++) {
            Block wood = new Block[] {Blocks.OAK_PLANKS, Blocks.BIRCH_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.JUNGLE_PLANKS}[i];
            int u = i < 2 ? i * 4 : 12 + (i - 2) * 3;
            box(u, 0, 0, u + (i < 2 ? 2 : 1), 1 + (i + look) % 2, 3, wood);
        }
    }

    /** Una leneria: piramides de lena, la cinta que la parte y sacos de astillas. */
    private void woodyard() {
        ground(Blocks.COARSE_DIRT);
        path(0, 23, 0, 1, Blocks.GRAVEL);
        for (int i = 0; i < 1 + grade; i++) {
            int u = i % 2 * 7;
            int v = 3 + i / 2 * 7;
            for (int row = 0; row < 3 + grade / 2; row++) {
                box(u, row, v + row / 2, u + 5, row, v + 4 - row / 2, (row + i) % 2 == 0 ? Blocks.STRIPPED_OAK_WOOD : Blocks.OAK_WOOD);
            }
            box(u, 0, v, u, 2, v, Blocks.SPRUCE_LOG);
            box(u + 5, 0, v, u + 5, 2, v, Blocks.SPRUCE_LOG);
        }
        heap(18, 5, 3.4, 4, Blocks.STRIPPED_BIRCH_WOOD);
        belt(18, 3, 15, 7, 9, pick(Blocks.ORANGE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.RED_CONCRETE));
        box(14, 0, 8, 16, 8, 11, bark());
        box(13, 9, 7, 17, 9, 12, Blocks.DARK_OAK_PLANKS);
        if (grade > 1) {
            for (int i = 0; i < grade; i++) {
                hopper(19 + i % 2 * 3, 12 - i / 2 * 5, 1.5, 4, 8 + grade * 2, Blocks.BIRCH_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.IRON_BLOCK);
            }
        } else {
            shed(17, 9, 23, 15, 4, Blocks.STRIPPED_SPRUCE_WOOD, bark(), true);
            box(18, 0, 11, 22, 2, 14, Blocks.STRIPPED_OAK_WOOD);
        }
        if (grade == 3) {
            // Aqui la lena se vuelve pellets
            hall(8, 9, 13, 15, 8, Blocks.WHITE_CONCRETE, Blocks.STRIPPED_OAK_WOOD, Blocks.LIGHT_GRAY_CONCRETE);
            stack(9, 12, 16, Blocks.LIGHT_GRAY_CONCRETE);
        }
        truck(20, 0, pick(TONES[1], TONES[0], TONES[5], TONES[2]), Blocks.STRIPPED_OAK_WOOD);
    }

    /** Una papelera: rollos como casas y una torre de vapor. */
    private void rolls() {
        ground(Blocks.GRAY_CONCRETE);
        Block tone = pick(Blocks.LIGHT_BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.CYAN_CONCRETE);
        int back = 5;
        hall(0, back, 15, 15, 6 + grade * 2, grade == 1 ? Blocks.BRICKS : Blocks.WHITE_CONCRETE, tone, Blocks.LIGHT_GRAY_CONCRETE);
        docks(1, 3, back, tone);
        if (grade == 1) {
            gableWide(0, back - 1, 15, 15, 9, Blocks.DEEPSLATE_TILES, Blocks.BRICKS);
        } else {
            plant(2, 7 + grade * 2, 9);
            panels(9, 7 + grade * 2, 7, 14, 13);
        }
        for (int i = 0; i < grade; i++) {
            // Cada rollo, de pie
            tank(19.5, 3 + i * 5, 2.2, 0, 5 + grade * 2 - i % 2 * 2, Blocks.WHITE_WOOL, Blocks.WHITE_WOOL);
            round(19.5, 6 + grade * 2 - i % 2 * 2, 3 + i * 5, 0.8, 6 + grade * 2 - i % 2 * 2, Blocks.STRIPPED_OAK_WOOD);
        }
        if (grade < 3) {
            stack(18, 12, 16 + grade * 3, grade == 1 ? Blocks.BRICKS : Blocks.LIGHT_GRAY_CONCRETE);
        } else {
            for (int y = 11; y < 24; y++) {
                round(4.5, y, 11, 3 - Math.min(1, (y - 11) / 6 * 0.6), y, Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        box(1, 0, 0, 4, 2, 2, Blocks.WHITE_WOOL);
        box(6, 0, 1, 9, 1, 3, Blocks.WHITE_WOOL);
        truck(12, 0, tone);
    }

    /** Una fabrica de muebles, con el que mejor se vende en el tejado. */
    private void furniture() {
        ground(Blocks.GRAY_CONCRETE);
        path(0, 23, 0, 1, Blocks.STONE_BRICKS);
        Block tone = pick(Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.YELLOW_WOOL, Blocks.GREEN_WOOL);
        int top = 3 + grade * 3;
        Block wall = grade == 1 ? Blocks.SPRUCE_PLANKS : grade == 2 ? Blocks.YELLOW_TERRACOTTA : Blocks.BLUE_CONCRETE;
        skin(1, 0, 4, 22, top, 15, (along, y, last) -> y < 3 && along % 6 != 0 ? GLASS : y == 3 || y == top ? Blocks.WHITE_CONCRETE : wall);
        flat(1, 4, 22, 15, top + 1, Blocks.LIGHT_GRAY_CONCRETE, Blocks.WHITE_CONCRETE);
        awning(3, 20, 3, 2, 3, tone);
        int y = top + 2;
        if (grade == 1) {
            // Una silla
            box(8, y, 7, 15, y + 5, 13, Blocks.AIR);
            for (int[] leg : new int[][] {{8, 7}, {13, 7}, {8, 12}, {13, 12}}) {
                box(leg[0], y, leg[1], leg[0] + 1, y + 3, leg[1] + 1, Blocks.STRIPPED_OAK_WOOD);
            }
            box(8, y + 4, 7, 14, y + 4, 13, tone);
            box(8, y + 5, 12, 14, y + 10, 13, Blocks.STRIPPED_OAK_WOOD);
            box(10, y + 6, 12, 12, y + 9, 13, tone);
        } else if (grade == 2) {
            // Un sofa
            box(5, y, 7, 18, y + 2, 13, tone);
            box(5, y + 3, 11, 18, y + 6, 13, tone);
            box(5, y + 3, 7, 6, y + 4, 13, tone);
            box(17, y + 3, 7, 18, y + 4, 13, tone);
            box(8, y + 3, 9, 10, y + 5, 10, Blocks.WHITE_WOOL);
            box(13, y + 3, 9, 15, y + 5, 10, Blocks.ORANGE_WOOL);
        } else {
            // Una lampara de pie y una mesa puesta
            box(5, y, 8, 8, y, 11, Blocks.POLISHED_BLACKSTONE);
            box(6, y + 1, 9, 7, y + 10, 10, Blocks.STRIPPED_OAK_WOOD);
            for (int i = 0; i < 5; i++) {
                round(6.5, y + 9 + i, 9.5, 4 - i * 0.6, y + 9 + i, i == 0 ? Blocks.SHROOMLIGHT : tone);
            }
            for (int[] leg : new int[][] {{12, 7}, {20, 7}, {12, 13}, {20, 13}}) {
                box(leg[0], y, leg[1], leg[0], y + 3, leg[1], Blocks.STRIPPED_OAK_WOOD);
            }
            box(12, y + 4, 7, 20, y + 4, 13, Blocks.OAK_PLANKS);
            round(16, y + 5, 10, 1.5, y + 7, Blocks.WHITE_CONCRETE);
            planter(15, y + 8, 9, 17, 11);
        }
        box(1, 0, 0, 2, 1, 2, Blocks.OAK_PLANKS);
        box(20, 0, 0, 22, 0, 1, tone);
        lamp(11, 0);
    }

    /** La pasta de papel: digestores, balsas y una montana de astillas. */
    private void pulp() {
        ground(Blocks.LIGHT_GRAY_CONCRETE);
        path(0, 9, 0, 8, Blocks.COARSE_DIRT);
        heap(4, 4.5, 4, 4 + grade, Blocks.STRIPPED_BIRCH_WOOD);
        belt(6, 4, 12, 9 + grade * 2, 11, pick(Blocks.GREEN_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE));
        for (int i = 0; i < 1 + grade; i++) {
            // Los digestores, unos junto a otros
            int tall = 13 + grade * 3 - i % 2 * 3;
            double u = 13.5 + i % 2 * 5.5;
            double v = 12.5 - i / 2 * 5.2;
            tank(u, v, 2.2, 0, tall, i % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE, Blocks.CYAN_CONCRETE);
            box((int) u, tall + 2, (int) v, (int) u, tall + 4, (int) v, Blocks.IRON_BLOCK);
        }
        box(13, 11 + grade * 2, 12, 19, 11 + grade * 2, 12, Blocks.WAXED_COPPER_BLOCK);
        // Las balsas donde se aclara el agua
        for (int i = 0; i < 2; i++) {
            int u = 12 + i * 6;
            box(u, 0, 0, u + 4, 0, grade > 2 ? 3 : 4, Blocks.STONE_BRICKS);
            box(u + 1, 0, 1, u + 3, 0, grade > 2 ? 2 : 3, i == 0 ? Blocks.CYAN_CONCRETE : Blocks.LIGHT_BLUE_CONCRETE);
        }
        office(0, 11, 5, 15, 3 + grade, pick(Blocks.BRICKS, Blocks.WHITE_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA), Blocks.GRAY_CONCRETE);
        if (grade > 1) {
            pipes(7, 22, 5, 5, Blocks.WAXED_COPPER_BLOCK, Blocks.CYAN_CONCRETE);
        }
        if (grade > 2) {
            stack(7, 13, 22, Blocks.WHITE_CONCRETE);
        }
        logs(9, 0, 11, 3, 2);
    }
}
