package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingKind;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** El metal y las maquinas: acerias, laminadoras, hornos, cadenas de montaje y pistas de pruebas. Todo mide 24 por 16. */
final class Metals extends Yard {
    private Metals(Canvas canvas, Building building) {
        super(canvas, building);
    }

    static void paint(Canvas canvas, Building building, int design) {
        Metals metals = new Metals(canvas, building);
        metals.ground(Blocks.GRAY_CONCRETE);
        boolean steel = building.kind() == BuildingKind.STEELWORKS;
        switch (design) {
            case 0 -> {
                if (steel) {
                    metals.blastFurnace();
                } else {
                    metals.assembly();
                }
            }
            case 1 -> {
                if (steel) {
                    metals.rollingMill();
                } else {
                    metals.engines();
                }
            }
            default -> {
                if (steel) {
                    metals.arcFurnace();
                } else {
                    metals.testTrack();
                }
            }
        }
    }

    private Block rust() {
        return pick(Blocks.BROWN_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.TERRACOTTA, Blocks.BROWN_TERRACOTTA);
    }

    /** Un alto horno: el cuerpo gordo, la rampa por la que se carga y las estufas. */
    private void blastFurnace() {
        Block rust = rust();
        int top = 14 + grade * 5;
        for (int y = 0; y < top; y++) {
            double r = y < 5 ? 3.4 : y < 9 ? 3.8 : Math.max(1.8, 3.8 - (y - 9) * 0.22);
            round(8, y, 10.5, r, y, y % 5 == 4 ? Blocks.POLISHED_BLACKSTONE : rust);
        }
        box(7, top, 10, 9, top + 3, 11, Blocks.LIGHT_GRAY_CONCRETE);
        box(7, 0, 6, 9, 1, 7, Blocks.SHROOMLIGHT);
        path(8, 8, 1, 6, Blocks.MAGMA_BLOCK);
        // La rampa
        for (int u = 9; u < 24; u++) {
            int y = top + 1 - (u - 9) * (top - 1) / 14;
            box(u, y, 10, u, y + 1, 11, u % 2 == 0 ? Blocks.RED_CONCRETE : Blocks.GRAY_CONCRETE);
            if (u % 5 == 1) {
                box(u, 0, 10, u, y - 1, 10, Blocks.IRON_BLOCK);
            }
        }
        for (int i = 0; i < 1 + grade; i++) {
            tank(1.8, 14 - i * 4, 1.6, 0, 10 + grade * 3, Blocks.LIGHT_GRAY_CONCRETE, rust);
        }
        box(1, 13 + grade * 3, 3 + (3 - grade) * 4, 1, 13 + grade * 3, 14, rust);
        box(1, 13 + grade * 3, 11, 6, 13 + grade * 3, 11, rust);
        skin(13, 0, 13, 23, 3 + grade, 15, holes(Blocks.BRICKS, Blocks.ORANGE_STAINED_GLASS, 4, 2));
        heap(20, 5, 3, 3 + grade / 2, Blocks.RAW_IRON_BLOCK);
        heap(14, 4, 2.6, 3, Blocks.COAL_BLOCK);
        if (grade > 1) {
            stack(13, 12, 17 + grade * 3, Blocks.BRICKS);
        }
        // El tren torpedo, con el arrabio
        path(0, 23, 1, 1, Blocks.IRON_BLOCK);
        box(3, 0, 0, 9, 0, 1, Blocks.BLACK_CONCRETE);
        box(4, 1, 0, 8, 2, 1, rust);
        box(6, 3, 0, 6, 3, 1, Blocks.SHROOMLIGHT);
    }

    /** Una laminadora: una nave largisima, bobinas y vigas. */
    private void rollingMill() {
        Block tone = pick(Blocks.BLUE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.RED_CONCRETE);
        int top = 5 + grade * 2;
        skin(0, 0, 7, 23, top, 15, (along, y, last) -> y == top ? tone : y == 2 ? Blocks.ORANGE_STAINED_GLASS : y == top - 2 ? GLASS : y % 2 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.LIGHT_GRAY_TERRACOTTA);
        gableWide(0, 6, 23, 15, top + 1, grade == 1 ? Blocks.LIGHT_GRAY_TERRACOTTA : tone, Blocks.LIGHT_GRAY_CONCRETE);
        box(2, top + 5, 9, 21, top + 7, 12, Blocks.LIGHT_GRAY_CONCRETE);
        box(1, top + 8, 8, 22, top + 8, 13, tone);
        gate(9, 13, 7, 5);
        // Lo que sale: una tira al rojo que se enfria
        box(10, 0, 3, 12, 0, 6, Blocks.IRON_BLOCK);
        box(11, 0, 3, 11, 0, 6, Blocks.SHROOMLIGHT);
        for (int i = 0; i < 2 + grade; i++) {
            // Las bobinas, tumbadas
            int u = i % 4 * 2;
            int v = i / 4 * 3;
            box(u, 0, 2 + v, u, 2, 4 + v, i % 2 == 0 ? Blocks.IRON_BLOCK : Blocks.LIGHT_GRAY_CONCRETE);
            set(u, 1, 3 + v, Blocks.BLACK_CONCRETE);
        }
        for (int i = 0; i < 1 + grade; i++) {
            box(15, i / 2, 2 + i % 2 * 2, 22, i / 2, 2 + i % 2 * 2, i % 2 == 0 ? Blocks.IRON_BLOCK : Blocks.RED_TERRACOTTA);
        }
        if (grade > 1) {
            gantry(14, 9, 1, 5, 7, Blocks.YELLOW_CONCRETE);
        }
        if (grade > 2) {
            stack(1, 11, 25, Blocks.LIGHT_GRAY_CONCRETE);
            stack(20, 11, 22, Blocks.LIGHT_GRAY_CONCRETE);
        }
        truck(10, 0, tone, Blocks.IRON_BLOCK);
    }

    /** Un horno de arco: una caja negra con luz dentro, y chatarra. */
    private void arcFurnace() {
        Block tone = pick(Blocks.ORANGE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.RED_CONCRETE, Blocks.ORANGE_CONCRETE);
        int top = 9 + grade * 4;
        skin(0, 0, 6, 11, top, 15, (along, y, last) -> y == top || along == 0 || along == last ? tone : y > 2 && y < 5 + grade ? Blocks.ORANGE_STAINED_GLASS : Blocks.BLACK_CONCRETE);
        box(0, top + 1, 6, 11, top + 1, 15, Blocks.GRAY_CONCRETE);
        for (int i = 0; i < 3; i++) {
            box(3 + i * 2, top + 2, 10, 3 + i * 2, top + 4 + i % 2, 10, Blocks.POLISHED_BLACKSTONE);
        }
        skin(12, 0, 8, 23, 4 + grade, 15, (along, y, last) -> y % 3 == 0 ? Blocks.GRAY_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
        if (grade == 2) {
            sawtooth(12, 8, 23, 15, 5 + grade, Blocks.GRAY_CONCRETE);
        } else {
            box(12, 5 + grade, 8, 23, 5 + grade, 15, Blocks.GRAY_CONCRETE);
            if (grade == 3) {
                for (int i = 0; i < 3; i++) {
                    tank(14 + i * 4, 12, 1.6, 6 + grade, 15, Blocks.LIGHT_GRAY_CONCRETE, tone);
                }
            }
        }
        // La chatarra, y el iman que la coge
        Block[] scrap = {Blocks.IRON_BLOCK, Blocks.RED_TERRACOTTA, Blocks.LIGHT_GRAY_CONCRETE, Blocks.BROWN_TERRACOTTA, Blocks.BLUE_TERRACOTTA};
        for (int u = 14; u < 23; u++) {
            for (int v = 1; v < 6; v++) {
                int high = 3 - (int) (Math.hypot(u - 18, (v - 3) * 1.4) / 1.6) + (u * 7 + v * 5) % 2;
                for (int y = 0; y < high; y++) {
                    set(u, y, v, scrap[Math.floorMod(u * 3 + v * 7 + y * 5 + look, 5)]);
                }
            }
        }
        gantry(16, 5, 1, 6, 7 + grade, tone);
        gate(4, 7, 6, 5);
        path(5, 6, 0, 5, Blocks.IRON_BLOCK);
        // Un muro de latas
        for (int i = 0; i < 3; i++) {
            box(i * 2, 0, 1, i * 2, grade - 1 + i % 2, 2, i % 2 == 0 ? Blocks.IRON_BLOCK : tone);
        }
        box(8, 0, 1, 10, 1, 3, Blocks.IRON_BLOCK);
    }

    /** Una cadena de montaje: boveda, puertas grandes y lo que acaba de salir, en fila. */
    private void assembly() {
        Block tone = pick(Blocks.BLUE_CONCRETE, Blocks.RED_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE);
        int top = 4 + grade * 2;
        skin(0, 0, 5, 23, top, 15, (along, y, last) -> y == top || y == 0 ? tone : along % 6 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : y > top - 4 && y < top ? GLASS : Blocks.WHITE_CONCRETE);
        if (grade == 1) {
            sawtooth(0, 5, 23, 15, top + 1, tone);
        } else {
            vault(0, 5, 23, 15, top + 1, grade == 2 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.WHITE_CONCRETE, tone);
            for (int u = 3; u < 22; u += 5) {
                box(u, top + 4, 9, u + 1, top + 4, 11, GLASS);
            }
        }
        for (int i = 0; i < 1 + grade; i++) {
            gate(1 + i * 6, 4 + i * 6, 5, 4);
        }
        Block[] paint = {Blocks.RED_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.GREEN_CONCRETE};
        if (grade == 1) {
            // Tractores
            for (int i = 0; i < 4; i++) {
                int u = 1 + i * 6;
                box(u, 0, 1, u + 2, 0, 3, Blocks.BLACK_CONCRETE);
                box(u, 1, 1, u + 2, 1, 3, Blocks.GREEN_CONCRETE);
                box(u, 2, 2, u + 2, 3, 3, Blocks.GRAY_STAINED_GLASS);
                box(u, 4, 2, u + 2, 4, 3, Blocks.GREEN_CONCRETE);
            }
        } else {
            for (int i = 0; i < 7; i++) {
                if (grade == 2 || i < 5) {
                    car(1 + i * 3, 0, paint[(i + look) % 6]);
                }
            }
            if (grade == 3) {
                truck(17, 0, paint[look], paint[(look + 2) % 6]);
                truck(21, 0, paint[look + 1], paint[(look + 3) % 6]);
            }
        }
    }

    /** Motores y maquinas: un engranaje en la fachada, puente grua y cajas. */
    private void engines() {
        Block tone = pick(Blocks.ORANGE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.RED_CONCRETE);
        int top = 5 + grade * 2;
        Block wall = grade == 1 ? Blocks.BRICKS : grade == 2 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.GRAY_CONCRETE;
        skin(0, 0, 6, 16, top, 15, (along, y, last) -> y == top ? tone : y > 0 && y < 4 && along % 4 != 0 ? GLASS : wall);
        if (grade < 3) {
            sawtooth(0, 6, 16, 15, top + 1, wall);
        } else {
            box(0, top + 1, 6, 16, top + 1, 15, Blocks.LIGHT_GRAY_CONCRETE);
            panels(1, top + 2, 10, 15, 15);
        }
        // El engranaje, de pie delante
        int y0 = top + 1;
        double r = 3 + grade * 0.5;
        for (int u = 1; u < 16; u++) {
            for (int dy = -6; dy <= 6; dy++) {
                double away = Math.hypot(u - 8, dy);
                double turn = Math.atan2(dy, u - 8);
                boolean tooth = Math.cos(turn * 8) > 0.2;
                if (away <= r || away <= r + 1.4 && tooth) {
                    if (away > 1.3 && y0 + dy > 4) {
                        set(u, y0 + dy, 5, away < 2.4 ? Blocks.POLISHED_BLACKSTONE : tone);
                    }
                }
            }
        }
        // El patio, con el puente grua
        gantry(18, 4, 4, 14, 7 + grade, Blocks.YELLOW_CONCRETE);
        for (int i = 0; i < 1 + grade; i++) {
            int v = 5 + i * 3 - (i > 2 ? 1 : 0);
            box(19, 0, v, 21, 1 + i % 2, v + 1, i % 2 == 0 ? Blocks.OAK_PLANKS : tone);
        }
        box(19, 4, 9, 21, 6, 10, Blocks.IRON_BLOCK);
        truck(12, 0, tone, Blocks.OAK_PLANKS);
        crates(1, 1, 1 + grade, Blocks.OAK_PLANKS, tone, Blocks.IRON_BLOCK);
        if (grade == 1) {
            stack(13, 12, 16, Blocks.BRICKS);
        }
    }

    /** Una pista de pruebas alrededor de los talleres. */
    private void testTrack() {
        lawn();
        // La pista: un ovalo
        for (int u = 0; u < 24; u++) {
            for (int v = 0; v < 16; v++) {
                double side = Math.max(0, Math.max(7.5 - u, u - 16.5));
                double away = Math.hypot(side, v - 7.5);
                if (away <= 7.7 && away > 4.6) {
                    set(u, -1, v, away > 7 && (u + v) % 4 < 2 ? Blocks.RED_CONCRETE : away > 7 ? Blocks.WHITE_CONCRETE : Blocks.GRAY_CONCRETE);
                }
            }
        }
        Block tone = pick(Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.ORANGE_CONCRETE);
        int top = 3 + grade * 2;
        if (grade < 3) {
            skin(6, 0, 4, 17, top, 11, ribs(tone, GLASS, Blocks.WHITE_CONCRETE, 4, 4));
            flat(6, 4, 17, 11, top + 1, Blocks.LIGHT_GRAY_CONCRETE, Blocks.WHITE_CONCRETE);
            if (grade == 1) {
                plant(7, top + 2, 6);
            } else {
                panels(7, top + 2, 5, 16, 10);
            }
        } else {
            // Un disco de cristal sobre otro
            drum(9.5, 7.5, 4, 0, 7, GLASS, Blocks.WHITE_CONCRETE, 4);
            drum(14.5, 7.5, 4, 0, 11, DARK_GLASS, Blocks.WHITE_CONCRETE, 4);
            round(14.5, 12, 7.5, 3, 12, tone);
        }
        Block[] paint = {Blocks.YELLOW_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.LIME_CONCRETE, Blocks.ORANGE_CONCRETE};
        for (int i = 0; i < 1 + grade; i++) {
            int u = 5 + i * 5;
            box(u, 0, i % 2 == 0 ? 1 : 13, u + 3, 0, i % 2 == 0 ? 2 : 14, paint[(i + look) % 4]);
            box(u + 1, 1, i % 2 == 0 ? 1 : 13, u + 2, 1, i % 2 == 0 ? 2 : 14, Blocks.GRAY_STAINED_GLASS);
        }
        // El puente con el nombre, sobre la recta
        box(11, 0, 0, 11, 4, 0, tone);
        box(11, 0, 3, 11, 4, 3, tone);
        box(11, 5, 0, 11, 6, 3, tone);
        tree(1, 14, 3);
        tree(22, 1, 3);
    }
}
