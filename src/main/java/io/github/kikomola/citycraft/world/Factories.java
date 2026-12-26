package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** La industria de la 0.2: cinco por nivel, de los humos a los laboratorios. Todas miden 24 por 16, con la calle en v = 0. */
final class Factories extends Plan {
    private Factories(Canvas canvas, Building building) {
        super(canvas, building);
    }

    /** @param form de 0 a 4 */
    static void paint(Canvas canvas, Building building, int form) {
        Factories factories = new Factories(canvas, building);
        factories.ground(Blocks.GRAY_CONCRETE);
        switch (building.grade() * 10 + form) {
            case 10 -> factories.sawmill();
            case 11 -> factories.foundry();
            case 12 -> factories.cement();
            case 13 -> factories.mill();
            case 14 -> factories.kilns();
            case 20 -> factories.assembly();
            case 21 -> factories.dairy();
            case 22 -> factories.chemicals();
            case 23 -> factories.containers();
            case 24 -> factories.paper();
            case 30 -> factories.robots();
            case 31 -> factories.batteries();
            case 32 -> factories.biotech();
            case 33 -> factories.hangar();
            default -> factories.farm();
        }
    }

    /** Un camion aparcado hacia el fondo. */
    private void truck(int u, int v, Block tone) {
        box(u, 0, v, u + 2, 0, v + 5, Blocks.BLACK_CONCRETE);
        box(u, 1, v + 2, u + 2, 3, v + 5, Blocks.WHITE_CONCRETE);
        box(u, 1, v, u + 2, 2, v + 1, tone);
        box(u, 2, v, u + 2, 2, v, Blocks.GRAY_STAINED_GLASS);
    }

    /** Una chimenea con sus franjas. */
    private void stack(int u, int v, int height, Block block) {
        box(u, 0, v, u + 2, height, v + 2, block);
        box(u, height - 4, v, u + 2, height - 3, v + 2, Blocks.WHITE_CONCRETE);
        box(u, height - 2, v, u + 2, height - 1, v + 2, Blocks.RED_CONCRETE);
        set(u + 1, height, v + 1, Blocks.BLACK_CONCRETE);
    }

    private void gate(int u0, int u1, int v, int height) {
        box(u0, 0, v, u1, height - 1, v, Blocks.IRON_BLOCK);
        for (int y = 1; y < height; y += 2) {
            box(u0, y, v, u1, y, v, Blocks.LIGHT_GRAY_CONCRETE);
        }
    }

    // --- Nivel 1 ---

    /** Un aserradero: naves abiertas, troncos apilados y la cinta que los sube. */
    private void sawmill() {
        path(0, 23, 0, 15, Blocks.COARSE_DIRT);
        path(8, 15, 0, 4, Blocks.GRAVEL);
        Block roof = pick(Blocks.RED_TERRACOTTA, Blocks.DARK_OAK_PLANKS, Blocks.GREEN_TERRACOTTA, Blocks.CUT_COPPER);
        for (int u : new int[] {1, 6, 11, 15}) {
            box(u, 0, 6, u, 4, 6, Blocks.STRIPPED_SPRUCE_WOOD);
            box(u, 0, 14, u, 4, 14, Blocks.STRIPPED_SPRUCE_WOOD);
        }
        box(1, 0, 14, 15, 4, 14, Blocks.SPRUCE_PLANKS);
        gableWide(0, 5, 16, 15, 5, roof, Blocks.SPRUCE_PLANKS);
        // La mesa con la sierra
        box(4, 0, 9, 13, 0, 10, Blocks.OAK_PLANKS);
        round(8, 1, 9.5, 0.6, 2, Blocks.IRON_BLOCK);
        box(9, 1, 9, 12, 1, 10, Blocks.STRIPPED_OAK_WOOD);
        // Los troncos, en piramide
        for (int row = 0; row < 3; row++) {
            box(18 + row, row, 2, 22 - row, row, 7, row == 1 ? Blocks.SPRUCE_WOOD : Blocks.OAK_WOOD);
            box(18 + row, row, 2, 22 - row, row, 2, Blocks.STRIPPED_OAK_WOOD);
        }
        // El silo de serrin y la cinta
        round(20, 0, 12, 2.4, 9, Blocks.LIGHT_GRAY_CONCRETE);
        round(20, 10, 12, 1.4, 11, Blocks.IRON_BLOCK);
        for (int u = 14; u < 19; u++) {
            box(u, 4 + u - 14, 11, u, 4 + u - 14, 12, Blocks.IRON_BLOCK);
        }
        box(1, 0, 1, 4, 1, 3, Blocks.OAK_PLANKS);
        box(1, 2, 1, 4, 2, 3, Blocks.BIRCH_PLANKS);
        box(2, 0, 4, 5, 0, 4, Blocks.SPRUCE_PLANKS);
    }

    /** Una fundicion: ladrillo negro de hollin, dos chimeneas y el metal al rojo. */
    private void foundry() {
        Block brick = look % 2 == 0 ? Blocks.BRICKS : Blocks.BROWN_TERRACOTTA;
        skin(1, 0, 3, 15, 9, 14, (along, y, last) -> along % 4 == 0 || y > 7 || y < 1 ? (along + y) % 5 == 0 ? Blocks.POLISHED_BLACKSTONE : brick : y > 4 ? Blocks.ORANGE_STAINED_GLASS : brick);
        gableDeep(1, 2, 15, 15, 10, Blocks.DEEPSLATE_TILES, brick);
        box(6, 16, 4, 10, 18, 13, Blocks.POLISHED_BLACKSTONE);
        box(5, 19, 3, 11, 19, 14, Blocks.DEEPSLATE_TILES);
        // El horno, abierto a la calle
        box(5, 0, 2, 11, 6, 3, Blocks.POLISHED_BLACKSTONE);
        box(6, 0, 2, 10, 4, 2, Blocks.BLACK_CONCRETE);
        box(7, 0, 2, 9, 2, 2, Blocks.SHROOMLIGHT);
        path(7, 9, 0, 1, Blocks.MAGMA_BLOCK);
        stack(17, 11, 25, brick);
        stack(21, 11, 21, brick);
        box(16, 0, 3, 22, 3, 9, brick);
        box(16, 4, 3, 22, 4, 9, Blocks.GRAY_CONCRETE);
        gate(18, 20, 3, 3);
        // Lingotes y carbon
        box(1, 0, 0, 3, 1, 1, Blocks.IRON_BLOCK);
        box(13, 0, 0, 16, 0, 1, Blocks.COAL_BLOCK);
        box(14, 1, 0, 15, 1, 1, Blocks.COAL_BLOCK);
    }

    /** Una cementera: tolvas en alto, cintas inclinadas y montones de arena y grava. */
    private void cement() {
        path(0, 23, 0, 15, Blocks.LIGHT_GRAY_CONCRETE);
        Block steel = pick(Blocks.GREEN_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.ORANGE_CONCRETE);
        for (int i = 0; i < 3; i++) {
            int u = 12 + i * 4;
            for (int du = -1; du <= 1; du += 2) {
                box(u + du, 0, 9, u + du, 5, 9, steel);
                box(u + du, 0, 12, u + du, 5, 12, steel);
            }
            round(u, 5, 10.5, 1.2, 6, Blocks.IRON_BLOCK);
            round(u, 7, 10.5, 2, 17, Blocks.WHITE_CONCRETE);
            round(u, 14, 10.5, 2, 14, steel);
            round(u, 18, 10.5, 1.2, 18, Blocks.LIGHT_GRAY_CONCRETE);
        }
        box(11, 19, 10, 21, 19, 11, steel);
        // La cinta sube desde los montones
        for (int u = 2; u <= 12; u++) {
            int y = 2 + (u - 2) * 17 / 10;
            box(u, y, 10, u, y + 1, 11, u % 2 == 0 ? steel : Blocks.LIGHT_GRAY_CONCRETE);
            if (u % 4 == 1) {
                box(u, 0, 10, u, y - 1, 10, Blocks.IRON_BLOCK);
            }
        }
        heap(3.5, 5, 3.4, 5, Blocks.SAND);
        heap(8.5, 3.5, 2.8, 4, Blocks.GRAVEL);
        // La hormigonera, cargando
        box(14, 0, 1, 16, 0, 6, Blocks.BLACK_CONCRETE);
        box(14, 1, 1, 16, 2, 2, steel);
        round(15, 1, 4.6, 1.6, 3, Blocks.WHITE_CONCRETE);
        round(15, 2, 4.6, 1.6, 2, steel);
        skin(19, 0, 1, 23, 3, 5, holes(Blocks.WHITE_CONCRETE, GLASS, 4, 1));
        box(19, 4, 1, 23, 4, 5, steel);
    }

    private void heap(double u, double v, double radius, int height, Block block) {
        for (int y = 0; y < height; y++) {
            round(u, y, v, radius * (1 - y / (double) height), y, block);
        }
    }

    /** Una hilatura antigua: cuatro plantas de ladrillo, torre de escalera y deposito. */
    private void mill() {
        Block brick = pick(Blocks.BRICKS, Blocks.RED_TERRACOTTA, Blocks.BRICKS, Blocks.YELLOW_TERRACOTTA);
        skin(1, 0, 4, 22, 15, 13, holes(brick, GLASS, 4, 2));
        for (int y = 3; y < 15; y += 4) {
            box(1, y, 4, 22, y, 4, Blocks.SMOOTH_SANDSTONE);
            box(1, y, 13, 22, y, 13, Blocks.SMOOTH_SANDSTONE);
        }
        gableWide(0, 3, 23, 14, 16, Blocks.DEEPSLATE_TILES, brick);
        // La torre, con su nombre pintado
        box(9, 0, 2, 14, 24, 7, brick);
        box(9, 16, 2, 14, 16, 7, Blocks.SMOOTH_SANDSTONE);
        for (int y = 5; y < 16; y += 4) {
            box(11, y, 2, 12, y + 1, 2, GLASS);
        }
        box(10, 18, 2, 13, 21, 2, Blocks.WHITE_CONCRETE);
        box(11, 19, 2, 12, 20, 2, Blocks.BLACK_CONCRETE);
        box(8, 25, 1, 15, 25, 8, Blocks.SMOOTH_SANDSTONE);
        hip(9, 2, 14, 7, 26, Blocks.CUT_COPPER, 3);
        gate(10, 13, 2, 4);
        stack(20, 1, 28, brick);
        // Balas de algodon
        box(2, 0, 1, 5, 1, 2, Blocks.WHITE_WOOL);
        box(3, 2, 1, 4, 2, 2, Blocks.WHITE_WOOL);
        box(16, 0, 1, 18, 0, 2, pick(Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.YELLOW_WOOL, Blocks.GREEN_WOOL));
    }

    /** Un tejar: hornos de botella y pilas de ladrillos secandose. */
    private void kilns() {
        path(0, 23, 0, 15, Blocks.TERRACOTTA);
        for (int i = 0; i < 3; i++) {
            double u = 4 + i * 7.5;
            for (int y = 0; y < 15; y++) {
                double r = y < 6 ? 3.4 - y * 0.05 : Math.max(1.3, 3.2 - (y - 5) * 0.32);
                round(u, y, 11, r, y, y == 5 ? Blocks.SMOOTH_SANDSTONE : (y + i) % 4 == 3 ? Blocks.BROWN_TERRACOTTA : Blocks.BRICKS);
            }
            round(u, 14, 11, 0.6, 14, Blocks.BLACK_CONCRETE);
            box((int) u, 0, 7, (int) u, 1, 8, i == look % 3 ? Blocks.SHROOMLIGHT : Blocks.BLACK_CONCRETE);
        }
        // El secadero, un tejado sobre postes
        for (int u : new int[] {1, 6, 11}) {
            box(u, 0, 1, u, 3, 1, Blocks.STRIPPED_SPRUCE_WOOD);
            box(u, 0, 5, u, 3, 5, Blocks.STRIPPED_SPRUCE_WOOD);
        }
        gableWide(0, 0, 12, 6, 4, pick(Blocks.HAY_BLOCK, Blocks.SPRUCE_PLANKS, Blocks.CUT_COPPER, Blocks.DARK_OAK_PLANKS), Blocks.SPRUCE_PLANKS);
        box(2, 0, 2, 5, 1, 4, Blocks.BRICKS);
        box(7, 0, 2, 10, 1, 4, Blocks.TERRACOTTA);
        for (int u = 14; u < 23; u += 3) {
            box(u, 0, 2, u + 1, 1 + u % 2, 4, u % 2 == 0 ? Blocks.BRICKS : Blocks.RED_TERRACOTTA);
        }
    }

    // --- Nivel 2 ---

    /** Una cadena de montaje: boveda larga, lucernarios y coches recien hechos en fila. */
    private void assembly() {
        Block tone = pick(Blocks.BLUE_CONCRETE, Blocks.RED_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE);
        skin(0, 0, 5, 23, 7, 15, (along, y, last) -> y == 7 || y == 0 ? tone : along % 6 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : y > 3 ? GLASS : Blocks.WHITE_CONCRETE);
        int[] rise = {8, 9, 10, 11, 11, 11, 11, 11, 10, 9, 8};
        for (int v = 5; v <= 15; v++) {
            for (int u = 0; u < 24; u++) {
                boolean end = u == 0 || u == 23;
                box(u, end ? 8 : rise[v - 5], v, u, rise[v - 5], v, end ? Blocks.WHITE_CONCRETE : u % 6 == 3 && v > 7 && v < 13 ? GLASS : Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        gate(2, 6, 5, 5);
        gate(9, 13, 5, 5);
        box(16, 0, 5, 21, 3, 5, Blocks.GLASS);
        box(15, 4, 3, 22, 4, 5, tone);
        Block[] cars = {Blocks.RED_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE};
        for (int i = 0; i < 5; i++) {
            int u = i * 3 + 1;
            box(u, 0, 0, u + 1, 0, 3, cars[(i + look) % 5]);
            box(u, 1, 1, u + 1, 1, 2, Blocks.GRAY_STAINED_GLASS);
        }
    }

    /** Una central lechera: tanques blancos, azulejo azul y una botella gigante. */
    private void dairy() {
        path(0, 23, 0, 15, Blocks.LIGHT_GRAY_CONCRETE);
        path(17, 23, 0, 3, Blocks.GRASS_BLOCK);
        skin(1, 0, 4, 14, 8, 14, (along, y, last) -> y == 8 || y == 4 ? Blocks.LIGHT_BLUE_CONCRETE : y > 4 && along % 3 != 0 ? GLASS : Blocks.WHITE_CONCRETE);
        box(1, 9, 4, 14, 9, 14, Blocks.LIGHT_GRAY_CONCRETE);
        gate(2, 5, 4, 4);
        gate(8, 11, 4, 4);
        plant(3, 10, 9);
        for (int i = 0; i < 4; i++) {
            double u = 17.5 + i % 2 * 4;
            double v = 7 + i / 2 * 5;
            round(u, 0, v, 1.9, 11, Blocks.SMOOTH_QUARTZ);
            round(u, 8, v, 1.9, 8, Blocks.LIGHT_BLUE_CONCRETE);
            round(u, 12, v, 1, 12, Blocks.IRON_BLOCK);
        }
        box(15, 5, 9, 21, 5, 10, Blocks.IRON_BLOCK);
        // La botella
        round(19.5, 0, 1.6, 1.5, 5, Blocks.WHITE_CONCRETE);
        box(19, 6, 1, 20, 7, 2, Blocks.WHITE_CONCRETE);
        box(19, 8, 1, 20, 8, 2, pick(Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.YELLOW_CONCRETE));
        box(8, 0, 0, 13, 0, 2, Blocks.BLACK_CONCRETE);
        box(8, 1, 0, 11, 2, 2, Blocks.IRON_BLOCK);
        box(12, 1, 0, 13, 2, 2, Blocks.LIGHT_BLUE_CONCRETE);
    }

    /** Una planta quimica: esferas, columnas y un bosque de tuberias. */
    private void chemicals() {
        path(0, 23, 0, 15, Blocks.LIGHT_GRAY_CONCRETE);
        for (int[] at : new int[][] {{4, 11}, {12, 11}}) {
            for (int y = 0; y < 8; y++) {
                round(at[0], 3 + y, at[1], Math.sqrt(3.9 * 3.9 - (y - 3.5) * (y - 3.5)), 3 + y, y == 3 ? Blocks.YELLOW_CONCRETE : Blocks.WHITE_CONCRETE);
            }
            for (int[] leg : new int[][] {{-3, -2}, {3, -2}, {-3, 2}, {3, 2}}) {
                box(at[0] + leg[0], 0, at[1] + leg[1], at[0] + leg[0], 5, at[1] + leg[1], Blocks.IRON_BLOCK);
            }
        }
        // Las columnas de destilar, con sus plataformas
        int[] tall = {24, 18, 21};
        for (int i = 0; i < 3; i++) {
            int u = 18 + i * 2;
            int v = i == 1 ? 13 : 9;
            box(u, 0, v, u + 1, tall[i], v + 1, i == 1 ? Blocks.WAXED_COPPER_BLOCK : Blocks.LIGHT_GRAY_CONCRETE);
            for (int y = 6; y < tall[i]; y += 6) {
                box(u - 1, y, v - 1, Math.min(23, u + 2), y, Math.min(15, v + 2), Blocks.IRON_BARS);
                box(u, y, v, u + 1, y, v + 1, Blocks.YELLOW_CONCRETE);
            }
        }
        // Los puentes de tuberias
        for (int i = 0; i < 3; i++) {
            Block pipe = new Block[] {Blocks.WAXED_COPPER_BLOCK, Blocks.GREEN_CONCRETE, Blocks.BLUE_CONCRETE}[i];
            box(1, 5, 4 + i, 22, 5, 4 + i, pipe);
            box(20 + i, 5, 4 + i, 20 + i, 5, 9, pipe);
        }
        for (int u = 2; u < 23; u += 5) {
            box(u, 0, 4, u, 4, 4, Blocks.IRON_BLOCK);
            box(u, 0, 6, u, 4, 6, Blocks.IRON_BLOCK);
        }
        skin(1, 0, 0, 8, 3, 2, (along, y, last) -> y == 2 && along % 2 == 1 ? GLASS : Blocks.WHITE_CONCRETE);
        box(1, 4, 0, 8, 4, 2, pick(Blocks.ORANGE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.LIME_CONCRETE, Blocks.RED_CONCRETE));
        box(11, 0, 0, 13, 1, 1, Blocks.BARREL);
    }

    /** Una terminal de contenedores bajo una grua portico. */
    private void containers() {
        Block[] tones = {Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.WHITE_CONCRETE};
        for (int row = 0; row < 3; row++) {
            for (int bay = 0; bay < 3; bay++) {
                int high = 1 + Math.floorMod(row * 5 + bay * 7 + look, 4);
                for (int level = 0; level < high; level++) {
                    Block tone = tones[Math.floorMod(row * 3 + bay * 5 + level * 2 + look, 7)];
                    int u = 1 + bay * 7;
                    int v = 5 + row * 3;
                    box(u, level * 2, v, u + 5, level * 2 + 1, v + 1, tone);
                    set(u + 2, level * 2 + 1, v, Blocks.LIGHT_GRAY_CONCRETE);
                }
            }
        }
        // La grua
        Block crane = pick(Blocks.YELLOW_CONCRETE, Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.ORANGE_CONCRETE);
        int at = 8;
        for (int v : new int[] {3, 14}) {
            box(at, 0, v, at, 12, v, crane);
            box(at + 5, 0, v, at + 5, 12, v, crane);
            box(at - 1, 0, v, at + 6, 0, v, Blocks.BLACK_CONCRETE);
        }
        box(at, 13, 1, at, 14, 15, crane);
        box(at + 5, 13, 1, at + 5, 14, 15, crane);
        box(at + 1, 13, 7, at + 4, 14, 9, Blocks.GRAY_CONCRETE);
        box(at + 2, 10, 8, at + 2, 12, 8, Blocks.CHAIN);
        box(at + 1, 8, 8, at + 5, 9, 9, tones[(look + 4) % 7]);
        truck(1, 0, crane == Blocks.BLUE_CONCRETE ? Blocks.RED_CONCRETE : Blocks.BLUE_CONCRETE);
        skin(17, 0, 0, 22, 5, 3, holes(Blocks.WHITE_CONCRETE, GLASS, 3, 2));
        box(17, 6, 0, 22, 6, 3, crane);
    }

    /** Una papelera: rollos enormes, nave larga y una torre de vapor. */
    private void paper() {
        Block tone = pick(Blocks.CYAN_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.GREEN_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA);
        skin(0, 0, 6, 17, 9, 15, (along, y, last) -> y == 9 || along % 6 == 0 ? Blocks.WHITE_CONCRETE : y == 6 || y == 7 ? GLASS : tone);
        for (int u = 0; u < 18; u += 6) {
            for (int step = 0; step < 3; step++) {
                box(u + step * 2, 10, 6, u + step * 2 + 1, 12 - step, 15, step == 0 ? GLASS : Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        gate(2, 5, 6, 5);
        gate(12, 15, 6, 5);
        // La torre de refrigeracion
        for (int y = 0; y < 17; y++) {
            double r = 2.1 + 0.8 * Math.pow((y - 11) / 11.0, 2) * 1.6;
            round(20.4, y, 12, Math.min(r, 3), y, y > 14 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
        }
        round(20.4, 16, 12, 1.3, 16, Blocks.BLACK_CONCRETE);
        // Los rollos: discos tumbados a lo largo de la calle
        for (int i = 0; i < 3; i++) {
            int u = 2 + i * 7;
            for (int y = 0; y < 5; y++) {
                for (int v = 0; v < 5; v++) {
                    double away = Math.hypot(y - 2, v - 2);
                    if (away <= 2.3) {
                        box(u, y, v, u + 3, y, v, away < 0.8 ? Blocks.BROWN_TERRACOTTA : (int) (away * 2) % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.SMOOTH_QUARTZ);
                    }
                }
            }
        }
        box(19, 0, 5, 22, 2, 8, Blocks.STRIPPED_BIRCH_WOOD);
    }

    // --- Nivel 3 ---

    /** Una fabrica de robots: nave blanca, galeria de cristal y brazos articulados a la vista. */
    private void robots() {
        path(0, 23, 0, 15, Blocks.LIGHT_GRAY_CONCRETE);
        path(0, 23, 0, 1, Blocks.GRASS_BLOCK);
        path(9, 14, 0, 2, Blocks.SMOOTH_QUARTZ);
        Block accent = pick(Blocks.ORANGE_CONCRETE, Blocks.LIME_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.MAGENTA_CONCRETE);
        skin(0, 0, 6, 23, 11, 15, (along, y, last) -> y == 9 ? accent : Blocks.WHITE_CONCRETE);
        box(0, 12, 6, 23, 12, 15, Blocks.LIGHT_GRAY_CONCRETE);
        panels(2, 13, 8, 21, 14);
        // La galeria
        for (int y = 0; y < 8; y++) {
            rim(1, y, 3, 22, 7, y == 7 ? Blocks.WHITE_CONCRETE : Blocks.GLASS);
        }
        box(1, 8, 3, 22, 8, 7, Blocks.WHITE_CONCRETE);
        box(2, 0, 4, 21, 0, 6, Blocks.GRAY_CONCRETE);
        for (int u = 4; u < 22; u += 6) {
            box(u, 1, 5, u, 3, 5, accent);
            box(u, 4, 5, u + 2, 4, 5, accent);
            box(u + 2, 2, 5, u + 2, 3, 5, Blocks.IRON_BLOCK);
            box(u + 2, 1, 4, u + 2, 1, 5, Blocks.LIGHT_BLUE_CONCRETE);
        }
        // Un robot en la puerta
        box(19, 0, 1, 19, 1, 1, Blocks.IRON_BLOCK);
        box(21, 0, 1, 21, 1, 1, Blocks.IRON_BLOCK);
        box(19, 2, 1, 21, 4, 1, accent);
        box(19, 5, 1, 21, 6, 1, Blocks.IRON_BLOCK);
        set(20, 7, 1, Blocks.REDSTONE_BLOCK);
        set(19, 6, 0, Blocks.BLACK_CONCRETE);
        set(21, 6, 0, Blocks.BLACK_CONCRETE);
        box(10, 0, 3, 13, 3, 3, Blocks.LIGHT_GRAY_STAINED_GLASS);
        low(1, 0, 6, 0);
    }

    /** Una planta de baterias: bloques en fila, un campo de placas y dos aerogeneradores pequenos. */
    private void batteries() {
        path(0, 23, 0, 15, Blocks.GRASS_BLOCK);
        path(0, 12, 0, 15, Blocks.SMOOTH_STONE);
        Block light = pick(Blocks.LIME_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.CYAN_CONCRETE);
        // Las baterias, cada una con lo que le queda
        for (int i = 0; i < 6; i++) {
            int u = 1 + i % 3 * 4;
            int v = 3 + i / 3 * 7;
            box(u, 0, v, u + 2, 7, v + 4, Blocks.WHITE_CONCRETE);
            box(u, 8, v + 1, u + 2, 8, v + 3, Blocks.IRON_BLOCK);
            for (int y = 1; y < 7; y++) {
                set(u + 1, y, v, y <= 2 + (i * 5 + look) % 5 ? light : Blocks.GRAY_CONCRETE);
            }
            box(u + 1, 9, v + 2, u + 1, 9, v + 2, Blocks.REDSTONE_BLOCK);
        }
        // Las placas, inclinadas
        for (int v = 2; v <= 14; v += 4) {
            for (int row = 0; row < 3; row++) {
                box(14, 1 + row, v + row - 1, 22, 1 + row, v + row - 1, Blocks.BLUE_STAINED_GLASS);
                box(14, row, v + row - 1, 22, row, v + row - 1, Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        for (int[] at : new int[][] {{13, 0}, {23, 15}}) {
            box(at[0], 0, at[1], at[0], 15, at[1], Blocks.WHITE_CONCRETE);
        }
        for (int i = 0; i < 8; i++) {
            // Dos helices de eje vertical
            set(13 + (i % 4 < 2 ? 1 : -1), 9 + i, 0, Blocks.WHITE_CONCRETE);
            set(23 - 1, 9 + i, i % 4 < 2 ? 15 : 14, Blocks.WHITE_CONCRETE);
        }
        low(14, 0, 22, 0);
    }

    /** Un laboratorio de biotecnologia: cupulas de cristal verdes por dentro y un bloque en curva. */
    private void biotech() {
        path(0, 23, 0, 15, Blocks.GRASS_BLOCK);
        path(8, 15, 0, 5, Blocks.SMOOTH_QUARTZ);
        Block accent = pick(Blocks.LIME_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE);
        for (int u = 0; u < 24; u++) {
            int front = 8 - (int) Math.round(3 * Math.sin(u * Math.PI / 23));
            for (int y = 0; y < 16; y++) {
                boolean slab = y % 4 == 3;
                for (int v = front; v <= 15; v++) {
                    boolean edge = v == front || v == 15 || u == 0 || u == 23 || v == front + 1 && (u < 8 || u > 15);
                    set(u, y, v, slab ? Blocks.WHITE_CONCRETE : edge ? (u + y / 4) % 5 == 0 ? Blocks.WHITE_CONCRETE : GLASS : Blocks.GRAY_TERRACOTTA);
                }
            }
            box(u, 16, front, u, 16, 15, Blocks.WHITE_CONCRETE);
            box(u, 15, front, u, 15, front, accent);
        }
        planter(3, 17, 10, 20, 14);
        // Las cupulas
        for (int[] dome : new int[][] {{4, 3}, {19, 3}}) {
            for (int y = 0; y < 4; y++) {
                double r = Math.sqrt(3.4 * 3.4 - y * y * 0.8);
                for (int u = dome[0] - 3; u <= dome[0] + 3; u++) {
                    for (int v = dome[1] - 3; v <= dome[1] + 3; v++) {
                        double away = Math.hypot(u - dome[0], v - dome[1]);
                        if (away <= r && (away > r - 1.1 || y == 3)) {
                            set(u, y, v, (u + v) % 3 == 0 ? Blocks.WHITE_CONCRETE : Blocks.GLASS);
                        } else if (away <= r && y == 0) {
                            leaf(u, 0, v, (u + v) % 2 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.JUNGLE_LEAVES);
                        }
                    }
                }
            }
        }
        // Una helice de ADN junto a la entrada
        for (int y = 0; y < 12; y++) {
            int off = (int) Math.round(1.5 * Math.cos(y * 0.8));
            set(12 + off, y, 1, accent);
            set(12 - off, y, 1, Blocks.WHITE_CONCRETE);
        }
        box(10, 0, 5, 13, 2, 5, Blocks.LIGHT_GRAY_STAINED_GLASS);
    }

    /** Un hangar del que asoma un avion. */
    private void hangar() {
        path(0, 23, 0, 15, Blocks.LIGHT_GRAY_CONCRETE);
        path(11, 12, 0, 15, Blocks.YELLOW_CONCRETE);
        Block tone = pick(Blocks.BLUE_CONCRETE, Blocks.RED_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.ORANGE_CONCRETE);
        for (int u = 0; u < 24; u++) {
            double part = (u - 11.5) / 12;
            int top = 5 + (int) Math.round(10 * Math.sqrt(1 - part * part));
            for (int v = 6; v < 16; v++) {
                boolean rib = v % 3 == 0;
                if (v == 15) {
                    box(u, 0, v, u, top, v, Blocks.WHITE_CONCRETE);
                } else {
                    double next = (u + (part < 0 ? -1 : 1) - 11.5) / 12;
                    int low = Math.min(top, 6 + (int) Math.round(10 * Math.sqrt(Math.max(0, 1 - next * next))));
                    box(u, u == 0 || u == 23 ? 0 : low, v, u, top, v, rib ? Blocks.WHITE_CONCRETE : u > 8 && u < 15 ? GLASS : Blocks.LIGHT_GRAY_CONCRETE);
                }
            }
            box(u, top, 6, u, top, 6, tone);
        }
        // El avion, con el morro hacia la calle
        box(10, 2, 2, 13, 5, 14, Blocks.WHITE_CONCRETE);
        box(11, 2, 0, 12, 4, 1, Blocks.WHITE_CONCRETE);
        box(10, 5, 2, 13, 5, 2, Blocks.BLUE_STAINED_GLASS);
        for (int v = 4; v < 13; v += 2) {
            set(10, 4, v, Blocks.BLUE_STAINED_GLASS);
            set(13, 4, v, Blocks.BLUE_STAINED_GLASS);
        }
        for (int i = 0; i < 8; i++) {
            box(9 - i, 3, 5 + i / 2, 9 - i, 3, 7 + i / 2, Blocks.LIGHT_GRAY_CONCRETE);
            box(14 + i, 3, 5 + i / 2, 14 + i, 3, 7 + i / 2, Blocks.LIGHT_GRAY_CONCRETE);
        }
        box(6, 1, 5, 7, 2, 7, tone);
        box(16, 1, 5, 17, 2, 7, tone);
        box(11, 6, 11, 12, 10, 14, tone);
        for (int[] wheel : new int[][] {{11, 3}, {9, 9}, {14, 9}}) {
            box(wheel[0], 0, wheel[1], wheel[0], 1, wheel[1], Blocks.BLACK_CONCRETE);
        }
        box(1, 0, 1, 4, 1, 3, Blocks.WHITE_CONCRETE);
        box(1, 2, 1, 4, 2, 3, tone);
        box(20, 0, 1, 22, 1, 2, Blocks.YELLOW_CONCRETE);
    }

    /** Una granja vertical: torres de cristal con un cultivo distinto en cada planta. */
    private void farm() {
        path(0, 23, 0, 15, Blocks.GRASS_BLOCK);
        path(0, 23, 0, 3, Blocks.SMOOTH_STONE);
        Block[] crops = {Blocks.MOSS_BLOCK, Blocks.HAY_BLOCK, Blocks.MELON, Blocks.PUMPKIN, Blocks.LIME_CONCRETE};
        int[] floors = {6, 4, 5};
        for (int tower = 0; tower < 3; tower++) {
            int u = 1 + tower * 8;
            int high = floors[(tower + look) % 3];
            for (int floor = 0; floor < high; floor++) {
                int y = floor * 4;
                for (int h = 0; h < 3; h++) {
                    rim(u, y + h, 5, u + 5, 14, Blocks.GLASS);
                }
                box(u, y + 3, 5, u + 5, y + 3, 14, Blocks.WHITE_CONCRETE);
                for (int v = 6; v < 14; v += 2) {
                    box(u + 1, y, v, u + 4, y, v, crops[(floor + tower + look) % 5]);
                }
                box(u + 1, y + 2, 9, u + 4, y + 2, 10, Blocks.MAGENTA_CONCRETE); // las lamparas de crecer
            }
            for (int[] post : new int[][] {{u, 5}, {u + 5, 5}, {u, 14}, {u + 5, 14}}) {
                box(post[0], 0, post[1], post[0], high * 4 - 1, post[1], Blocks.WHITE_CONCRETE);
            }
            gableWide(u, 5, u + 5, 14, high * 4, GLASS, Blocks.GLASS);
            if (tower < 2) {
                box(u + 6, 11, 9, u + 7, 11, 10, Blocks.WHITE_CONCRETE);
                box(u + 6, 12, 9, u + 7, 13, 10, Blocks.GLASS);
            }
            box(u + 2, 0, 5, u + 3, 2, 5, Blocks.LIGHT_GRAY_STAINED_GLASS);
        }
        box(1, 0, 1, 3, 0, 1, Blocks.PUMPKIN);
        box(5, 0, 1, 6, 0, 1, Blocks.MELON);
        truck(16, 0, Blocks.GREEN_CONCRETE);
        box(16, 0, 5, 18, 3, 5, Blocks.WHITE_CONCRETE);
    }
}
