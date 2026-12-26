package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Lo que sale de la tierra: minas, canteras, plantas de mineral, cementeras y vidrieras. Todo mide 24 por 16. */
final class Pits extends Yard {
    private Pits(Canvas canvas, Building building) {
        super(canvas, building);
    }

    static void paint(Canvas canvas, Building building, int design) {
        Pits pits = new Pits(canvas, building);
        boolean first = design == 0;
        switch (building.kind()) {
            case MINE -> {
                if (first) {
                    pits.shaft();
                } else {
                    pits.openPit();
                }
            }
            case ORE_PLANT -> {
                if (first) {
                    pits.crusher();
                } else {
                    pits.smelter();
                }
            }
            case QUARRY -> {
                if (first) {
                    pits.benches();
                } else {
                    pits.gravel();
                }
            }
            default -> {
                if (first) {
                    pits.cement();
                } else {
                    pits.glassworks();
                }
            }
        }
    }

    private Block machine() {
        return pick(Blocks.YELLOW_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE);
    }

    /** Un volquete. Mide 3 por 5. */
    private void dumper(int u, int v, Block tone, Block load) {
        box(u, 0, v, u + 2, 0, v + 4, Blocks.BLACK_CONCRETE);
        box(u, 1, v, u + 2, 2, v, tone);
        box(u, 2, v, u + 1, 2, v, Blocks.GRAY_STAINED_GLASS);
        box(u, 1, v + 1, u + 2, 2, v + 4, tone);
        box(u + 1, 3, v + 2, u + 1, 3, v + 3, load);
        box(u + 1, 2, v + 1, u + 1, 2, v + 4, load);
    }

    /** Una excavadora con el brazo hacia la derecha. */
    private void digger(int u, int v, Block tone) {
        box(u, 0, v, u + 3, 0, v + 2, Blocks.BLACK_CONCRETE);
        box(u, 1, v, u + 2, 2, v + 2, tone);
        box(u + 3, 1, v, u + 3, 2, v + 1, Blocks.GRAY_STAINED_GLASS);
        box(u + 3, 3, v + 2, u + 4, 3, v + 2, tone);
        box(u + 5, 4, v + 2, u + 6, 4, v + 2, tone);
        box(u + 7, 2, v + 2, u + 7, 4, v + 2, tone);
        box(u + 7, 1, v + 1, u + 7, 1, v + 2, Blocks.IRON_BLOCK);
    }

    /** Bancales de roca que suben hacia el fondo, con vetas. */
    private void terraces(int u0, int u1, int steps, int rise, int deep, Block rock, Block other, Block vein) {
        for (int step = 0; step < steps; step++) {
            for (int u = u0; u <= u1; u++) {
                for (int v = 16 - (steps - step) * deep; v < 16; v++) {
                    for (int y = step * rise; y < (step + 1) * rise; y++) {
                        int chance = Math.floorMod(u * 7 + v * 13 + y * 5 + u * v, 11);
                        set(u, y, v, chance == 0 ? vein : (y + u / 6) % 4 == 0 ? other : rock);
                    }
                }
            }
        }
    }

    /** Un pozo: el castillete con su rueda, el lavadero y la escombrera. */
    private void shaft() {
        ground(Blocks.GRAVEL);
        path(0, 23, 0, 2, Blocks.COARSE_DIRT);
        Block frame = grade == 1 ? Blocks.STRIPPED_SPRUCE_WOOD : pick(Blocks.RED_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.RED_TERRACOTTA);
        int top = 10 + grade * 4;
        lattice(5, 10, 3, top, frame);
        for (int i = 0; i <= top; i++) {
            box(8 + (top - i) * 6 / top, i, 10, 8 + (top - i) * 6 / top, i, 10, frame); // el tirante
        }
        // La rueda, de canto
        double r = 1.6 + grade * 0.6;
        for (int du = -4; du <= 4; du++) {
            for (int dy = -4; dy <= 4; dy++) {
                double away = Math.hypot(du, dy);
                if (away < r + 0.5 && (away > r - 0.6 || du == 0 || dy == 0)) {
                    set(5 + du, top + 3 + dy, 10, Blocks.POLISHED_BLACKSTONE);
                }
            }
        }
        box(3, 0, 8, 7, 3, 12, grade == 1 ? Blocks.SPRUCE_PLANKS : Blocks.BRICKS);
        box(4, 0, 8, 6, 2, 8, Blocks.BLACK_CONCRETE);
        // Los railes y las vagonetas
        path(4, 4, 0, 7, Blocks.IRON_BLOCK);
        path(6, 6, 0, 7, Blocks.IRON_BLOCK);
        for (int i = 0; i < 2; i++) {
            box(4, 0, 1 + i * 3, 6, 1, 2 + i * 3, Blocks.GRAY_CONCRETE);
            box(5, 1, 1 + i * 3, 5, 1, 2 + i * 3, i == 0 ? Blocks.COAL_BLOCK : Blocks.RAW_IRON_BLOCK);
        }
        // La casa de maquinas y la escombrera
        skin(14, 0, 8, 22, 3 + grade, 15, holes(pick(Blocks.BRICKS, Blocks.BRICKS, Blocks.BROWN_TERRACOTTA, Blocks.RED_TERRACOTTA), GLASS, 5, 2));
        gableWide(13, 7, 23, 15, 4 + grade, Blocks.DEEPSLATE_TILES, Blocks.BRICKS);
        heap(12, 3.5, 3.2, 3 + grade, Blocks.TUFF);
        heap(18.5, 3, 3, 2 + grade, Blocks.COAL_BLOCK);
        if (grade > 1) {
            stack(20, 5, 12 + grade * 3, Blocks.BRICKS);
        }
        if (grade > 2) {
            belt(9, 6, 16, 4, 5, Blocks.YELLOW_CONCRETE);
            lattice(11, 13, 1, 9, frame);
            box(10, 10, 12, 12, 11, 14, Blocks.LIGHT_GRAY_CONCRETE);
        }
    }

    /** Una mina a cielo abierto: bancales rojizos, la excavadora y los volquetes. */
    private void openPit() {
        ground(Blocks.COARSE_DIRT);
        path(0, 23, 0, 4, Blocks.TERRACOTTA);
        terraces(0, 23, 2 + grade, 2, 3 - grade / 3, Blocks.BROWN_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, pick(Blocks.RAW_IRON_BLOCK, Blocks.RAW_COPPER_BLOCK, Blocks.COAL_BLOCK, Blocks.RAW_IRON_BLOCK));
        // La rampa por la que se sube
        for (int step = 0; step < 4 + grade * 2; step++) {
            box(20, step, 5 + step, 22, 20, 5 + step, Blocks.AIR);
            box(20, 0, 5 + step, 22, step - 1, 5 + step, Blocks.TERRACOTTA);
        }
        digger(1, 4, machine());
        dumper(10, 0, machine(), Blocks.RAW_IRON_BLOCK);
        if (grade > 1) {
            dumper(16, 0, machine(), Blocks.COAL_BLOCK);
        }
        heap(5, 1.6, 1.6, 2, Blocks.RAW_IRON_BLOCK);
        if (grade > 2) {
            // La grande: una dragalina
            box(9, 10, 12, 13, 12, 15, Blocks.WHITE_CONCRETE);
            box(9, 13, 12, 13, 13, 15, machine());
            for (int i = 0; i < 9; i++) {
                set(11, 12 + i, 11 - i, machine());
            }
            box(11, 9, 3, 11, 19, 3, Blocks.CHAIN);
            box(10, 7, 2, 12, 8, 4, Blocks.IRON_BLOCK);
        }
        office(20, 0, 23, 2, 3, Blocks.WHITE_CONCRETE, Blocks.ORANGE_CONCRETE);
    }

    /** Un lavadero: un edificio en escalones, cintas y montones de cada cosa. */
    private void crusher() {
        ground(Blocks.GRAY_CONCRETE);
        Block wall = pick(Blocks.GREEN_TERRACOTTA, Blocks.CYAN_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA);
        for (int i = 0; i < 1 + grade; i++) {
            int top = 5 + i * 4;
            skin(16 - i * 4, 0, 9, 21 - i * 4 + (i == 0 ? 2 : 0), top, 15, (along, y, last) -> y == top ? Blocks.LIGHT_GRAY_CONCRETE : y % 4 == 2 && along % 3 == 1 ? GLASS : y % 2 == 0 ? wall : Blocks.GRAY_TERRACOTTA);
            box(16 - i * 4, top + 1, 9, 21 - i * 4, top + 1, 15, Blocks.GRAY_CONCRETE);
        }
        int left = 16 - grade * 4;
        if (left > 2) {
            belt(1, 1, left, 6 + grade * 4, 12, Blocks.YELLOW_CONCRETE);
        } else {
            box(left - 3, 0, 10, left - 1, 14, 14, Blocks.LIGHT_GRAY_CONCRETE);
        }
        heap(3.5, 4, 3.4, 3 + grade, Blocks.COAL_BLOCK);
        heap(11, 4.5, 3, 2 + grade, pick(Blocks.RAW_IRON_BLOCK, Blocks.RAW_COPPER_BLOCK, Blocks.RAW_IRON_BLOCK, Blocks.RAW_COPPER_BLOCK));
        belt(12, 3, 17, 5, 7, Blocks.YELLOW_CONCRETE);
        if (grade > 1) {
            stack(21, 6, 13 + grade * 3, Blocks.BRICKS);
        }
        if (grade > 2) {
            // El decantador
            round(17, 0, 3, 2.6, 1, Blocks.LIGHT_GRAY_CONCRETE);
            round(17, 1, 3, 1.6, 1, Blocks.CYAN_CONCRETE);
        } else {
            dumper(16, 1, machine(), Blocks.COAL_BLOCK);
        }
        dumper(20, 0, machine(), Blocks.RAW_IRON_BLOCK);
    }

    /** Una fundicion de cobre: tejados verdes, cubas y lingotes. */
    private void smelter() {
        ground(Blocks.GRAY_CONCRETE);
        int top = 4 + grade * 2;
        Block roof = pick(Blocks.WAXED_OXIDIZED_COPPER, Blocks.WAXED_WEATHERED_COPPER, Blocks.WAXED_OXIDIZED_COPPER, Blocks.WAXED_EXPOSED_COPPER);
        Block wall = grade == 3 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.BRICKS;
        skin(0, 0, 6, 15, top, 15, (along, y, last) -> along % 5 == 0 ? Blocks.POLISHED_BLACKSTONE : y > 1 && y < 4 ? Blocks.ORANGE_STAINED_GLASS : wall);
        gableWide(0, 5, 15, 15, top + 1, roof, wall);
        box(5, 0, 5, 10, 4, 6, Blocks.POLISHED_BLACKSTONE);
        box(6, 0, 5, 9, 3, 5, Blocks.BLACK_CONCRETE);
        box(7, 0, 5, 8, 1, 5, Blocks.SHROOMLIGHT);
        // Las cubas de electrolisis
        for (int i = 0; i < 1 + grade; i++) {
            int v = 1 + i * 4;
            box(17, 0, v, 20, 1, v + 2, Blocks.STONE_BRICKS);
            box(18, 1, v, 19, 1, v + 2, Blocks.LIGHT_BLUE_CONCRETE);
        }
        stack(21, 12, 16 + grade * 4, Blocks.BRICKS);
        if (grade > 1) {
            stack(21, 7, 13 + grade * 4, Blocks.BRICKS);
        }
        // Los lingotes, y el mineral
        for (int i = 0; i < 1 + grade; i++) {
            box(1 + i * 4, 0, 1, 3 + i * 4, i % 2, 2, Blocks.WAXED_COPPER_BLOCK);
        }
        heap(22, 2, 1.7, 2 + grade / 2, Blocks.RAW_COPPER_BLOCK);
        truck(12, grade == 3 ? 3 : 0, machine(), Blocks.WAXED_COPPER_BLOCK);
        if (grade == 3) {
            box(2, 16, 9, 6, 19, 12, roof);
        }
    }

    /** Una cantera: el frente cortado en escalones limpios, bloques marcados y la grua. */
    private void benches() {
        ground(Blocks.STONE);
        path(0, 23, 0, 4, Blocks.GRAVEL);
        Block rock = pick(Blocks.STONE, Blocks.CALCITE, Blocks.SMOOTH_SANDSTONE, Blocks.POLISHED_GRANITE);
        Block other = pick(Blocks.ANDESITE, Blocks.DIORITE, Blocks.SANDSTONE, Blocks.GRANITE);
        terraces(0, 15, 1 + grade, 3, 4 - grade / 2, rock, other, rock);
        // Los bloques ya cortados
        for (int i = 0; i < 2 + grade; i++) {
            int u = 1 + i % 3 * 5;
            box(u, 0, 1 + i / 3 * 3, u + 2 + i % 2, 1, 2 + i / 3 * 3, rock);
        }
        // La grua de siempre: un mastil y su pluma
        int mast = 9 + grade * 3;
        Block tone = machine();
        box(18, 0, 10, 18, mast, 10, tone);
        for (int i = 0; i < 11; i++) {
            box(18 - i, 3 + i * (mast - 4) / 10, 10, 18 - i, 3 + i * (mast - 4) / 10, 10, tone);
        }
        box(8, mast - 5, 10, 8, mast - 2, 10, Blocks.CHAIN);
        box(17, 0, 9, 19, 1, 11, Blocks.STONE_BRICKS);
        office(19, 1, 23, 5, 3, Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS);
        if (grade > 1) {
            digger(16, 6, tone);
        }
        if (grade > 2) {
            hall(19, 12, 23, 15, 6, Blocks.WHITE_CONCRETE, tone, Blocks.LIGHT_GRAY_CONCRETE);
        }
        pine(22, grade > 2 ? 8 : 13, 6);
    }

    /** Una gravera: la laguna, la cribadora y montones de cada tamano. */
    private void gravel() {
        ground(Blocks.SAND);
        path(0, 23, 0, 2, Blocks.GRAVEL);
        water(0, 9, 11, 15, Blocks.SAND);
        // La draga
        box(3, -1, 11, 7, 0, 13, Blocks.OAK_PLANKS);
        box(3, 1, 11, 5, 3, 13, machine());
        box(6, 1, 11, 7, 2, 12, Blocks.GRAY_STAINED_GLASS);
        for (int i = 0; i < 4; i++) {
            set(8 + i, 3 - i, 12, Blocks.IRON_BLOCK);
        }
        // La cribadora, en alto
        int top = 7 + grade * 2;
        for (int[] leg : new int[][] {{14, 9}, {19, 9}, {14, 13}, {19, 13}}) {
            box(leg[0], 0, leg[1], leg[0], top, leg[1], Blocks.IRON_BLOCK);
        }
        box(13, top - 2, 8, 20, top + 2, 14, pick(Blocks.GREEN_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.ORANGE_CONCRETE));
        box(13, top + 3, 8, 20, top + 3, 14, Blocks.LIGHT_GRAY_CONCRETE);
        belt(6, 2, 13, top, 10, Blocks.IRON_BLOCK);
        Block[] piles = {Blocks.GRAVEL, Blocks.SAND, Blocks.STONE, Blocks.RED_SAND};
        for (int i = 0; i < 1 + grade; i++) {
            heap(3 + i * 6, 5.2, 2.8, 3 + i % 2, piles[(i + look) % 4]);
        }
        if (grade > 1) {
            belt(17, top - 4, 21, 3, 6, Blocks.IRON_BLOCK);
        }
        if (grade > 2) {
            hopper(22, 13, 1.6, 4, 12, Blocks.WHITE_CONCRETE, machine(), Blocks.IRON_BLOCK);
        }
        dumper(1, 0, machine(), Blocks.GRAVEL);
        if (grade > 1) {
            dumper(8, 0, machine(), Blocks.SAND);
        }
    }

    /** Una cementera: el horno tumbado, la torre de precalentar y los silos. */
    private void cement() {
        ground(Blocks.LIGHT_GRAY_CONCRETE);
        Block steel = pick(Blocks.GREEN_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.ORANGE_CONCRETE);
        // El horno, que baja un poco de izquierda a derecha
        double r = 1.5 + grade * 0.3;
        for (int u = 6; u < 18; u++) {
            double y = 6.5 - (u - 6) * 0.17;
            for (int dy = -3; dy <= 3; dy++) {
                for (int dv = -3; dv <= 3; dv++) {
                    if (Math.hypot(dy, dv) <= r) {
                        set(u, (int) Math.round(y) + dy, 8 + dv, u % 4 == 0 ? steel : Blocks.LIGHT_GRAY_CONCRETE);
                    }
                }
            }
            if (u % 4 == 0) {
                box(u, 0, 7, u, 3, 9, Blocks.STONE_BRICKS);
            }
        }
        // La torre
        int top = 11 + grade * 5;
        for (int[] leg : new int[][] {{0, 5}, {5, 5}, {0, 11}, {5, 11}}) {
            box(leg[0], 0, leg[1], leg[0], top, leg[1], steel);
        }
        for (int y = 4; y <= top; y += 5) {
            box(0, y, 5, 5, y, 11, Blocks.LIGHT_GRAY_CONCRETE);
            round(2.5, y + 1, 8, 1.7, Math.min(top - 1, y + 3), Blocks.WHITE_CONCRETE);
        }
        box(0, top, 5, 5, top, 11, steel);
        for (int i = 0; i < 1 + grade; i++) {
            tank(8.5 + i * 4.4, 13.4, 1.9, 0, 9 + grade * 2, Blocks.WHITE_CONCRETE, steel);
        }
        box(18, 0, 5, 23, 6, 10, Blocks.LIGHT_GRAY_CONCRETE);
        box(18, 7, 5, 23, 7, 10, steel);
        gate(19, 21, 5, 4);
        heap(3, 2, 2, 3, Blocks.CALCITE);
        // La hormigonera
        box(14, 0, 0, 16, 0, 5, Blocks.BLACK_CONCRETE);
        box(14, 1, 0, 16, 2, 1, steel);
        round(15, 1, 3.6, 1.6, 3, Blocks.WHITE_CONCRETE);
        round(15, 2, 3.6, 1.6, 2, steel);
        for (int i = 0; i < grade; i++) {
            box(7 + i * 2, 0, 1, 7 + i * 2, i % 2 + 1, 3, Blocks.SMOOTH_STONE);
        }
        if (grade > 1) {
            stack(20, 1, 12 + grade * 4, Blocks.LIGHT_GRAY_CONCRETE);
        }
    }

    /** Una vidriera: el horno, montones de arena y tejados de todos los colores. */
    private void glassworks() {
        ground(Blocks.STONE_BRICKS);
        Block brick = grade == 1 ? Blocks.BRICKS : grade == 2 ? Blocks.WHITE_TERRACOTTA : Blocks.WHITE_CONCRETE;
        int top = 4 + grade * 2;
        Block[] tones = {Blocks.CYAN_STAINED_GLASS, Blocks.GREEN_STAINED_GLASS, Blocks.PURPLE_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS, Blocks.RED_STAINED_GLASS};
        skin(4, 0, 6, 23, top, 15, (along, y, last) -> along % 4 == 0 || y == 0 || y == top ? brick : tones[(along / 4 + look) % 6]);
        // Los tejados, uno de cada color
        for (int i = 0; i < 5; i++) {
            int u = 4 + i * 4;
            for (int step = 0; step < 2; step++) {
                box(u + step, top + 1 + step, 6, u + 3 - step, top + 1 + step, 15, step == 0 && grade < 3 ? brick : tones[(i + look) % 6]);
            }
        }
        // El cono del horno
        for (int y = 0; y < 13 + grade * 2; y++) {
            round(3.4, y, 11, Math.max(1.2, 3.4 - y * 0.16), y, y % 5 == 4 ? Blocks.SMOOTH_SANDSTONE : Blocks.BRICKS);
        }
        box(3, 0, 7, 4, 1, 8, Blocks.SHROOMLIGHT);
        heap(3, 3, 2.8, 4, Blocks.SAND);
        heap(8.5, 2.5, 2, 3, Blocks.WHITE_CONCRETE);
        // Las lunas, en su caballete
        for (int i = 0; i < 1 + grade; i++) {
            box(12 + i * 2, 0, 1, 12 + i * 2, 3, 4, tones[(i * 2 + look) % 6]);
            box(12 + i * 2, 0, 1, 12 + i * 2, 0, 4, Blocks.OAK_PLANKS);
        }
        if (grade > 1) {
            stack(20, 1, 14 + grade * 3, brick);
        } else {
            crates(20, 2, 1, Blocks.GLASS);
        }
    }
}
