package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** El campo y lo que se come: granjas, harineras, telares, panaderias, conserveras y cocinas. Todo mide 24 por 16. */
final class Fields extends Yard {
    private Fields(Canvas canvas, Building building) {
        super(canvas, building);
    }

    static void paint(Canvas canvas, Building building, int design) {
        Fields fields = new Fields(canvas, building);
        switch (building.kind()) {
            case FARM -> {
                if (design == 0) {
                    fields.grain();
                } else if (building.grade() == 1) {
                    fields.pasture();
                } else if (building.grade() == 2) {
                    fields.orchard();
                } else {
                    fields.greenhouses();
                }
            }
            case GRAIN_MILL -> {
                if (design == 0) {
                    fields.flourMill();
                } else {
                    fields.looms();
                }
            }
            default -> {
                switch (design) {
                    case 0 -> fields.bakery();
                    case 1 -> fields.cans();
                    default -> fields.kitchens();
                }
            }
        }
    }

    private Block paint() {
        return pick(Blocks.RED_TERRACOTTA, Blocks.RED_CONCRETE, Blocks.WHITE_TERRACOTTA, Blocks.BROWN_TERRACOTTA);
    }

    /** Surcos: tierra y, encima, lo que crece. */
    private void rows(int u0, int v0, int u1, int v1, Block crop, int tall) {
        for (int v = v0; v <= v1; v++) {
            path(u0, u1, v, v, v % 2 == 0 ? Blocks.COARSE_DIRT : Blocks.PODZOL);
            if (v % 2 == 0) {
                box(u0, 0, v, u1, tall - 1, v, crop);
            }
        }
    }

    /** El granero de siempre, con su silo y su trigal. */
    private void grain() {
        lawn();
        path(0, 23, 0, 1, Blocks.COARSE_DIRT);
        path(9, 11, 0, 15, Blocks.COARSE_DIRT);
        // El trigo, a medio segar
        for (int v = 2; v <= 15; v++) {
            boolean cut = v < 6 - grade;
            path(12, 23, v, v, v % 3 == 0 ? Blocks.COARSE_DIRT : Blocks.PODZOL);
            if (v % 3 != 0 && !cut) {
                box(12, 0, v, 23, 0, v, Blocks.HAY_BLOCK);
            }
        }
        Block wall = paint();
        int top = 4 + grade;
        skin(0, 0, 6, 8, top, 15, (along, y, last) -> along == 0 || along == last || y == top ? Blocks.WHITE_CONCRETE : wall);
        box(3, 0, 6, 5, 2, 6, Blocks.WHITE_CONCRETE);
        box(4, 0, 6, 4, 1, 6, wall);
        gableDeep(0, 5, 8, 15, top + 1, Blocks.DEEPSLATE_TILES, wall);
        box(4, top + 1, 6, 4, top + 2, 6, Blocks.DARK_OAK_PLANKS);
        for (int i = 0; i < grade; i++) {
            Block band = pick(Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.WHITE_CONCRETE);
            if (grade == 3) {
                tank(13.5 + i * 4, 13, 1.7, 0, 9, Blocks.IRON_BLOCK, band);
            } else {
                tank(11, 13.5 - i * 4.2, 1.6, 0, 10 + grade, grade == 1 ? Blocks.STONE_BRICKS : Blocks.IRON_BLOCK, band);
            }
        }
        // El tractor
        Block tone = pick(Blocks.GREEN_CONCRETE, Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.ORANGE_CONCRETE);
        box(15, 0, 3, 17, 0, 4, Blocks.BLACK_CONCRETE);
        box(15, 1, 3, 17, 1, 4, tone);
        box(15, 2, 3, 15, 3, 4, Blocks.GRAY_STAINED_GLASS);
        if (grade == 3) {
            // El riego, de punta a punta
            for (int u = 13; u < 24; u += 5) {
                box(u, 0, 8, u, 4, 8, Blocks.IRON_BLOCK);
            }
            box(12, 5, 8, 23, 5, 8, Blocks.LIGHT_BLUE_CONCRETE);
        }
        for (int i = 0; i < 2; i++) {
            box(1 + i * 4, 0, 2, 3 + i * 4, 1, 4, Blocks.HAY_BLOCK);
        }
    }

    private void sheep(int u, int v, Block head) {
        box(u, 1, v, u + 1, 1, v, Blocks.WHITE_WOOL);
        set(u, 0, v, Blocks.BLACK_WOOL);
        set(u - 1, 1, v, head);
    }

    /** Un prado con ovejas, el establo y las pacas. */
    private void pasture() {
        lawn();
        path(0, 23, 0, 1, Blocks.COARSE_DIRT);
        fence(8, 2, 23, 15);
        box(12, 0, 2, 14, 0, 2, Blocks.AIR);
        for (int[] at : new int[][] {{11, 5}, {15, 7}, {20, 5}, {12, 10}, {18, 11}, {21, 9}, {15, 13}}) {
            sheep(at[0], at[1], (at[0] + look) % 3 == 0 ? Blocks.WHITE_WOOL : Blocks.BLACK_WOOL);
        }
        box(17, 0, 3, 20, 0, 3, Blocks.OAK_PLANKS);
        box(18, 0, 3, 19, 0, 3, Blocks.LIGHT_BLUE_CONCRETE);
        shed(0, 5, 7, 14, 4, Blocks.STRIPPED_SPRUCE_WOOD, paint(), true);
        box(1, 0, 13, 6, 3, 13, Blocks.SPRUCE_PLANKS);
        box(1, 0, 6, 1, 1, 13, Blocks.SPRUCE_PLANKS);
        box(3, 0, 9, 6, 1, 12, Blocks.HAY_BLOCK);
        box(1, 0, 2, 3, 1, 3, Blocks.WHITE_WOOL);
        tree(21, 13, 5);
    }

    /** Frutales en fila, cajas llenas y la casa. */
    private void orchard() {
        lawn();
        path(0, 23, 0, 1, Blocks.COARSE_DIRT);
        path(7, 8, 0, 15, Blocks.COARSE_DIRT);
        for (int u = 10; u < 23; u += 4) {
            path(u - 1, u + 1, 2, 15, Blocks.PODZOL);
            for (int v = 4; v < 16; v += 4) {
                box(u, 0, v, u, 1, v, Blocks.OAK_LOG);
                for (int du = -1; du <= 1; du++) {
                    for (int dv = -1; dv <= 1; dv++) {
                        for (int y = 2; y <= 4; y++) {
                            if (y < 4 || du == 0 && dv == 0) {
                                boolean fruit = Math.floorMod(u * 3 + v * 5 + du * 7 + dv * 11 + y * 13, 5) == 0 && (du != 0 || dv != 0);
                                if (fruit) {
                                    set(u + du, y, v + dv, u % 8 == 2 ? Blocks.RED_WOOL : Blocks.ORANGE_WOOL);
                                } else {
                                    leaf(u + du, y, v + dv, Blocks.OAK_LEAVES);
                                }
                            }
                        }
                    }
                }
            }
        }
        skin(0, 0, 8, 6, 4, 15, holes(pick(Blocks.WHITE_TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.BRICKS, Blocks.YELLOW_TERRACOTTA), GLASS, 5, 2));
        gableDeep(0, 7, 6, 15, 5, Blocks.BRICKS, Blocks.WHITE_TERRACOTTA);
        box(3, 0, 8, 3, 1, 8, Blocks.DARK_OAK_PLANKS);
        crates(0, 3, 2, Blocks.RED_WOOL, Blocks.ORANGE_WOOL);
        box(0, 0, 5, 1, 0, 6, Blocks.BARREL);
        truck(12, 0, pick(TONES[2], TONES[0], TONES[1], TONES[5]), Blocks.OAK_PLANKS);
    }

    /** Invernaderos altos, con las plantas en bandejas. */
    private void greenhouses() {
        ground(Blocks.LIGHT_GRAY_CONCRETE);
        path(0, 23, 0, 2, Blocks.GRASS_BLOCK);
        for (int bay = 0; bay < 3; bay++) {
            int u = bay * 6;
            skin(u, 0, 4, u + 5, 5, 15, (along, y, last) -> along == 0 || along == last || y == 0 ? Blocks.WHITE_CONCRETE : Blocks.GLASS);
            box(u + 1, 0, 5, u + 4, 5, 14, Blocks.AIR);
            for (int y = 0; y < 5; y += 2) {
                box(u + 1, y, 5, u + 1, y, 14, bay == 1 ? Blocks.RED_WOOL : Blocks.GREEN_WOOL);
                box(u + 4, y, 5, u + 4, y, 14, bay == 1 ? Blocks.GREEN_WOOL : Blocks.LIME_WOOL);
            }
            for (int step = 0; step < 3; step++) {
                box(u + step, 6 + step, 4, u + step, 6 + step, 15, Blocks.GLASS);
                box(u + 5 - step, 6 + step, 4, u + 5 - step, 6 + step, 15, Blocks.GLASS);
                for (int v : new int[] {4, 15}) {
                    box(u + step, 6 + step, v, u + 5 - step, 6 + step, v, Blocks.GLASS);
                }
            }
            box(u + 2, 8, 4, u + 3, 8, 15, Blocks.WHITE_CONCRETE);
        }
        office(19, 5, 23, 10, 6, Blocks.WHITE_CONCRETE, pick(Blocks.LIME_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.YELLOW_CONCRETE));
        panels(19, 7, 5, 23, 10);
        tank(21, 13.3, 1.9, 0, 7, Blocks.LIGHT_BLUE_CONCRETE, Blocks.WHITE_CONCRETE);
        flowers(0, 1, 6, 1);
        flowers(16, 1, 18, 1);
        truck(12, 0, Blocks.GREEN_CONCRETE);
        lamp(8, 1);
    }

    /** Una harinera: el molino de ladrillo, y luego una pared de silos. */
    private void flourMill() {
        ground(Blocks.STONE_BRICKS);
        Block tone = pick(Blocks.YELLOW_CONCRETE, Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.ORANGE_CONCRETE);
        if (grade == 1) {
            // Un molino de rio, con su rueda
            water(0, 3, 3, 15, Blocks.GRAVEL);
            skin(5, 0, 4, 14, 9, 14, holes(pick(Blocks.BRICKS, Blocks.SMOOTH_SANDSTONE, Blocks.RED_TERRACOTTA, Blocks.STONE_BRICKS), GLASS, 5, 2));
            box(5, 4, 4, 14, 4, 4, Blocks.OAK_WOOD);
            gableWide(4, 3, 15, 15, 10, Blocks.DARK_OAK_PLANKS, Blocks.OAK_PLANKS);
            for (int y = 0; y < 9; y++) {
                for (int v = 5; v < 14; v++) {
                    double away = Math.hypot(y - 3.5, v - 9);
                    if (away < 4.6 && (away > 3.4 || y == 3 || v == 9 || away < 1)) {
                        box(2, Math.max(-1, y - 1), v, 3, Math.max(-1, y - 1), v, Blocks.SPRUCE_PLANKS);
                    }
                }
            }
        } else {
            int n = grade == 2 ? 3 : 4;
            for (int i = 0; i < n; i++) {
                for (int back = 0; back < grade - 1; back++) {
                    round(2.5 + i * 4, 0, 13 - back * 4.3, 2.3, 14 + grade * 2, Blocks.WHITE_CONCRETE);
                    round(2.5 + i * 4, 12 + grade * 2, 13 - back * 4.3, 2.3, 12 + grade * 2, tone);
                }
            }
            // La galeria de arriba y la torre del ascensor
            int top = 15 + grade * 2;
            box(1, top, 12, n * 4 + 1, top + 2, 14, Blocks.WHITE_CONCRETE);
            for (int u = 2; u < n * 4; u += 2) {
                set(u, top + 1, 12, GLASS);
            }
            box(n * 4 + 1, 0, 9, n * 4 + 5, top + 6, 14, Blocks.LIGHT_GRAY_CONCRETE);
            box(n * 4 + 1, top + 4, 9, n * 4 + 5, top + 5, 14, tone);
            for (int y = 3; y < top; y += 4) {
                box(n * 4 + 2, y, 9, n * 4 + 4, y, 9, GLASS);
            }
            box(n * 4 + 1, top + 7, 9, n * 4 + 5, top + 7, 14, Blocks.GRAY_CONCRETE);
            if (grade == 2) {
                hall(1, 4, 12, 10, 5, Blocks.WHITE_CONCRETE, tone, Blocks.LIGHT_GRAY_CONCRETE);
                docks(2, 3, 4, tone);
            } else {
                shed(1, 1, 14, 6, 6, Blocks.IRON_BLOCK, tone, false);
            }
        }
        crates(16, 6 - grade / 3 * 2, 2, Blocks.WHITE_WOOL, Blocks.HAY_BLOCK);
        box(17, 0, 10 - grade / 2 * 9, 19, 1, 11 - grade / 2 * 9, Blocks.HAY_BLOCK);
        truck(20, 0, tone, grade == 1 ? Blocks.HAY_BLOCK : Blocks.WHITE_CONCRETE);
        if (grade == 1) {
            shed(16, 9, 23, 15, 4, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.DARK_OAK_PLANKS, true);
        }
    }

    /** Unos telares: dientes de sierra, tinas de tinte y telas secandose al sol. */
    private void looms() {
        ground(grade == 1 ? Blocks.STONE_BRICKS : Blocks.GRAY_CONCRETE);
        Block brick = grade == 1 ? pick(Blocks.BRICKS, Blocks.RED_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.BRICKS)
                : grade == 2 ? Blocks.SMOOTH_SANDSTONE : Blocks.WHITE_CONCRETE;
        int top = 2 + grade * 3;
        int right = grade == 1 ? 11 : 15;
        skin(0, 0, 6, right, top, 15, holes(brick, GLASS, 4, 2));
        sawtooth(0, 6, right, 15, top + 1, grade == 1 ? Blocks.DEEPSLATE_TILES : Blocks.LIGHT_GRAY_CONCRETE);
        gate(2, 4, 6, 4);
        Block[] cloth = {Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.BLUE_WOOL, Blocks.MAGENTA_WOOL, Blocks.LIME_WOOL, Blocks.ORANGE_WOOL};
        // Las telas tendidas
        for (int line = 0; line < 1 + grade; line++) {
            int v = 14 - line * 3;
            box(18, 0, v, 18, 4, v, Blocks.OAK_FENCE);
            box(23, 0, v, 23, 4, v, Blocks.OAK_FENCE);
            box(18, 5, v, 23, 5, v, Blocks.OAK_PLANKS);
            for (int u = 19; u < 23; u += 2) {
                box(u, 1 + (u + line) % 4 / 2, v, u, 4, v, cloth[(u / 2 + line + look) % 6]);
            }
        }
        // Las tinas
        for (int i = 0; i < 3; i++) {
            round(1.5 + i * 4.5, 0, 2, 1.5, 0, Blocks.STONE_BRICKS);
            round(1.5 + i * 4.5, 0, 2, 0.8, 0, cloth[(i * 2 + look) % 6]);
        }
        if (grade == 1) {
            stack(13, 11, 15, brick);
        } else if (grade == 3) {
            // Rollos de tela contra la fachada
            for (int i = 0; i < 4; i++) {
                box(7 + i * 2, 0, 5, 8 + i * 2, 5, 5, cloth[(i + look) % 6]);
            }
        }
        truck(15, 0, pick(TONES[4], TONES[1], TONES[0], TONES[5]), cloth[(look + 3) % 6]);
        box(20, 0, 1, 22, 1, 2, cloth[look]);
    }

    /** Una panificadora: hornos, chimeneas y una barra de pan en el tejado. */
    private void bakery() {
        ground(Blocks.GRAY_CONCRETE);
        Block wall = pick(Blocks.ORANGE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.WHITE_TERRACOTTA);
        Block tone = pick(Blocks.RED_CONCRETE, Blocks.BROWN_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.BLUE_CONCRETE);
        int top = 3 + grade * 2;
        skin(0, 0, 5, 17, top, 15, (along, y, last) -> y == top || y == 3 ? tone : y > 0 && y != 3 && along % 4 != 0 && along < last ? GLASS : wall);
        box(0, top + 1, 5, 17, top + 1, 15, Blocks.LIGHT_GRAY_CONCRETE);
        awning(1, 8, 3, 3, 4, grade == 1 ? Blocks.RED_WOOL : grade == 2 ? Blocks.ORANGE_WOOL : Blocks.BROWN_WOOL);
        docks(10, 2, 5, tone);
        int y = top + 2;
        if (grade < 3) {
            // La barra, con sus cortes
            for (int u = 2; u < 16; u++) {
                double r = 2.2 + grade * 0.4 - (u < 4 ? (4 - u) * 0.7 : u > 13 ? (u - 13) * 0.7 : 0);
                for (int v = 6; v < 15; v++) {
                    for (int up = 0; up < 4; up++) {
                        if (Math.hypot(v - 10, up * 1.2) <= r) {
                            set(u, y + up, v, up > 1 && u % 4 == 1 ? Blocks.SMOOTH_SANDSTONE : Blocks.TERRACOTTA);
                        }
                    }
                }
            }
        } else {
            // Una rosquilla glaseada, de pie
            for (int u = 2; u < 17; u++) {
                for (int up = 0; up < 13; up++) {
                    double away = Math.hypot(u - 9, up - 6);
                    if (away < 6.6 && away > 2.4) {
                        boolean icing = away < 5.6 && away > 3.2;
                        box(u, y + up, 9, u, y + up, 11, Blocks.TERRACOTTA);
                        set(u, y + up, 8, !icing ? Blocks.TERRACOTTA : Math.floorMod(u * 5 + up * 3, 7) == 0 ? Blocks.YELLOW_WOOL : Blocks.PINK_WOOL);
                    }
                }
            }
        }
        for (int i = 0; i < grade; i++) {
            hopper(20.5, 13 - i * 4.4, 1.8, 3, 9 + grade * 2, Blocks.WHITE_CONCRETE, tone, Blocks.IRON_BLOCK);
        }
        if (grade < 3) {
            pipe(15, 14, top + 8, Blocks.BRICKS);
            pipe(12, 14, top + 6, Blocks.BRICKS);
        }
        truck(20, 0, tone);
        crates(1, 0, 3, Blocks.TERRACOTTA, Blocks.BARREL, Blocks.SMOOTH_SANDSTONE);
    }

    /** Una conservera, con una lata gigante de lo que envasa. */
    private void cans() {
        ground(Blocks.GRAY_CONCRETE);
        Block tone = pick(Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE);
        int top = 4 + grade * 2;
        hall(0, 5, 14, 15, top, grade == 1 ? Blocks.BRICKS : grade == 2 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE, tone, Blocks.LIGHT_GRAY_CONCRETE);
        docks(1, 3, 5, tone);
        // Las latas
        int[][] at = {{19, 11}, {19, 4}, {6, 10}};
        for (int i = 0; i < grade; i++) {
            double r = i == 0 ? 3.6 : 2.7;
            int from = i == 2 ? top + 1 : 0;
            int tall = from + (i == 0 ? 9 + grade * 2 : 7);
            round(at[i][0], from, at[i][1], r, tall, i == 0 ? tone : TONES[(look + i * 2) % 6]);
            round(at[i][0], from + 3, at[i][1], r, tall - 3, Blocks.WHITE_CONCRETE);
            round(at[i][0], from + 4, at[i][1], r, from + 5, i == 0 ? Blocks.ORANGE_CONCRETE : tone);
            round(at[i][0], from, at[i][1], r, from, Blocks.IRON_BLOCK);
            round(at[i][0], tall + 1, at[i][1], r, tall + 1, Blocks.IRON_BLOCK);
            round(at[i][0], tall + 1, at[i][1], r - 1, tall + 1, Blocks.LIGHT_GRAY_CONCRETE);
        }
        if (grade == 1) {
            stack(11, 12, 16, Blocks.BRICKS);
        } else {
            plant(1, top + 1, 7);
            panels(9, top + 1, 7, 13, 13);
        }
        truck(9, 0, tone);
        crates(0, 1, 2, Blocks.IRON_BLOCK, Blocks.BARREL);
    }

    /** Cocinas industriales: todo blanco, extractores y camiones frigorificos. */
    private void kitchens() {
        ground(Blocks.LIGHT_GRAY_CONCRETE);
        path(0, 23, 0, 0, Blocks.GRASS_BLOCK);
        Block tone = pick(Blocks.LIME_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.MAGENTA_CONCRETE);
        int top = 5 + grade;
        skin(0, 0, 6, 23, top, 15, (along, y, last) -> y == top || y == 0 ? tone : along % 8 == 0 ? tone : y == top - 2 ? GLASS : Blocks.WHITE_CONCRETE);
        box(0, top + 1, 6, 23, top + 1, 15, Blocks.SMOOTH_QUARTZ);
        docks(1, 2 + grade, 6, tone);
        // Los extractores
        for (int i = 0; i < 2 + grade * 2; i++) {
            int u = 1 + i % 4 * 3;
            int v = 7 + i / 4 * 4;
            box(u, top + 2, v, u + 1, top + 3, v + 1, Blocks.IRON_BLOCK);
            set(u, top + 4, v, Blocks.LIGHT_GRAY_CONCRETE);
        }
        if (grade > 1) {
            // Un plato con su guarnicion
            round(18, top + 2, 10.5, 4.4, top + 2, Blocks.WHITE_CONCRETE);
            round(18, top + 3, 10.5, 4.4, top + 3, Blocks.WHITE_CONCRETE);
            round(18, top + 3, 10.5, 3.4, top + 3, grade == 2 ? Blocks.ORANGE_CONCRETE : Blocks.SMOOTH_SANDSTONE);
            box(16, top + 4, 9, 17, top + 4, 10, Blocks.GREEN_WOOL);
            box(19, top + 4, 10, 20, top + 5, 12, Blocks.BROWN_TERRACOTTA);
            set(18, top + 4, 8, Blocks.RED_WOOL);
            set(17, top + 4, 12, Blocks.YELLOW_WOOL);
        } else {
            office(17, 2, 22, 5, 3, Blocks.WHITE_CONCRETE, tone);
        }
        if (grade == 3) {
            skin(0, top + 2, 13, 13, top + 6, 15, bands(Blocks.WHITE_CONCRETE, GLASS, 3));
            box(0, top + 7, 13, 13, top + 7, 15, tone);
            tank(22, 3, 1.6, 0, 8, Blocks.SMOOTH_QUARTZ, tone);
        }
        truck(1, 0, tone);
        truck(9, 0, tone);
        low(16, 1, 20, 1);
    }
}
