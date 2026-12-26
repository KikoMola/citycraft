package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** El ocio de alta densidad: cinco centros por nivel. Todos miden 16 por 16, con la calle en v = 0. */
final class Resorts extends Plan {
    private Resorts(Canvas canvas, Building building) {
        super(canvas, building);
    }

    /** @param form de 0 a 4 */
    static void paint(Canvas canvas, Building building, int form) {
        Resorts resorts = new Resorts(canvas, building);
        resorts.ground(Blocks.POLISHED_ANDESITE);
        switch (building.grade() * 10 + form) {
            case 10 -> resorts.multiplex();
            case 11 -> resorts.motel();
            case 12 -> resorts.slides();
            case 13 -> resorts.fair();
            case 14 -> resorts.brewery();
            case 20 -> resorts.casino();
            case 21 -> resorts.hotel();
            case 22 -> resorts.coaster();
            case 23 -> resorts.aquarium();
            case 24 -> resorts.arena();
            case 30 -> resorts.palace();
            case 31 -> resorts.sail();
            case 32 -> resorts.wheel();
            case 33 -> resorts.castle();
            default -> resorts.saucer();
        }
    }

    // --- Nivel 1 ---

    /** Un multicine: cajas de colores, una por sala, y el vestibulo de cristal. */
    private void multiplex() {
        Block[] tones = {Blocks.BLUE_CONCRETE, Blocks.PURPLE_CONCRETE, Blocks.RED_CONCRETE, Blocks.CYAN_CONCRETE};
        for (int i = 0; i < 4; i++) {
            int u = i * 4;
            int top = 11 + (i * 5 + look * 3) % 4 * 2;
            Block tone = tones[(i + look) % 4];
            skin(u, 0, 5, u + 3, top, 15, (along, y, last) -> tone);
            box(u, top + 1, 5, u + 3, top + 1, 15, Blocks.GRAY_CONCRETE);
            // Carteles
            box(u + 1, 7, 4, u + 2, 9, 4, tones[(i + look + 2) % 4]);
            set(u + 1, 8, 4, Blocks.YELLOW_CONCRETE);
        }
        skin(0, 0, 2, 15, 4, 5, (along, y, last) -> y == 4 ? Blocks.WHITE_CONCRETE : along % 5 == 0 ? Blocks.GRAY_CONCRETE : Blocks.GLASS);
        box(0, 5, 1, 15, 5, 5, Blocks.WHITE_CONCRETE);
        for (int u = 0; u < 16; u++) {
            set(u, 5, 1, u % 2 == 0 ? Blocks.SHROOMLIGHT : Blocks.YELLOW_CONCRETE);
        }
        // Un cubo de palomitas
        for (int y = 0; y < 5; y++) {
            for (int u = 12; u < 15; u++) {
                set(u, y, 0, u % 2 == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);
            }
        }
        box(12, 5, 0, 14, 6, 0, Blocks.YELLOW_WOOL);
        leaf(1, 0, 0, Blocks.AZALEA_LEAVES);
        leaf(3, 0, 0, Blocks.AZALEA_LEAVES);
    }

    /** Un motel en U alrededor de una piscina, con su rotulo en alto. */
    private void motel() {
        Block tone = pick(Blocks.LIGHT_BLUE_CONCRETE, Blocks.PINK_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.LIME_CONCRETE);
        Skin rooms = (along, y, last) -> y % 4 == 3 ? tone : along % 4 == 1 && y % 4 < 2 ? tone : along % 4 == 2 || along % 4 == 3 ? y % 4 == 1 ? GLASS : Blocks.WHITE_CONCRETE : Blocks.WHITE_CONCRETE;
        skin(0, 0, 1, 3, 7, 15, rooms);
        skin(12, 0, 5, 15, 7, 15, rooms);
        skin(4, 0, 12, 11, 7, 15, rooms);
        box(0, 8, 1, 4, 8, 15, Blocks.WHITE_CONCRETE);
        box(11, 8, 5, 15, 8, 15, Blocks.WHITE_CONCRETE);
        box(4, 8, 11, 11, 8, 15, Blocks.WHITE_CONCRETE);
        // La galeria de arriba
        box(4, 3, 1, 4, 3, 11, tone);
        box(11, 3, 5, 11, 3, 11, tone);
        box(4, 3, 11, 11, 3, 11, tone);
        box(4, 4, 1, 4, 4, 10, Blocks.IRON_BARS);
        box(11, 4, 5, 11, 4, 10, Blocks.IRON_BARS);
        pool(6, 4, 9, 9);
        for (int v = 4; v <= 8; v += 2) {
            box(10, 0, v, 10, 0, v, Blocks.YELLOW_WOOL);
        }
        // El rotulo
        box(13, 0, 1, 13, 11, 1, Blocks.IRON_BLOCK);
        box(11, 8, 1, 15, 14, 1, tone);
        box(12, 9, 1, 14, 9, 1, Blocks.SHROOMLIGHT);
        box(12, 11, 1, 14, 13, 1, Blocks.WHITE_CONCRETE);
        set(13, 15, 1, Blocks.YELLOW_CONCRETE);
        box(6, 0, 1, 8, 0, 2, Blocks.RED_CONCRETE);
        set(7, 1, 1, Blocks.GRAY_STAINED_GLASS);
    }

    /** Un parque acuatico: toboganes de colores que caen a una piscina. */
    private void slides() {
        path(0, 15, 0, 15, Blocks.SMOOTH_SANDSTONE);
        pool(1, 2, 14, 7);
        path(5, 7, 3, 6, Blocks.CYAN_CONCRETE);
        // La torre
        for (int[] at : new int[][] {{6, 11}, {9, 11}, {6, 14}, {9, 14}}) {
            box(at[0], 0, at[1], at[0], 17, at[1], Blocks.STRIPPED_SPRUCE_WOOD);
        }
        for (int y : new int[] {6, 11, 14}) {
            box(6, y, 11, 9, y, 14, Blocks.SPRUCE_PLANKS);
        }
        box(5, 18, 10, 10, 18, 15, Blocks.HAY_BLOCK);
        box(6, 19, 11, 9, 19, 14, Blocks.HAY_BLOCK);
        Block[] tones = {Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE, Blocks.MAGENTA_CONCRETE};
        // Uno recto
        for (int v = 10; v >= 4; v--) {
            box(7, (v - 3) * 11 / 7, v, 8, (v - 3) * 11 / 7 + 1, v, tones[look]);
        }
        // Y dos que dan vueltas
        for (int i = 0; i <= 44; i++) {
            double turn = i / 44.0 * Math.PI * 2.2;
            int y = 14 - i * 14 / 44;
            int u = (int) Math.round(12.2 + 2.3 * Math.cos(turn + Math.PI));
            int v = (int) Math.round(10.2 + 2.6 * Math.sin(turn + Math.PI) - i * 2.0 / 44);
            box(u, y, v, u, y + 1, v, tones[(look + 1) % 4]);
            box(15 - u, Math.max(0, y - 3), v, 15 - u, Math.max(1, y - 2), v, tones[(look + 2) % 4]);
        }
        for (int[] at : new int[][] {{1, 1}, {14, 1}}) {
            box(at[0], 0, at[1], at[0], 1, at[1], Blocks.OAK_FENCE);
            box(Math.max(0, at[0] - 1), 2, 0, at[0] + 1, 2, 2, look % 2 == 0 ? Blocks.MAGENTA_WOOL : Blocks.ORANGE_WOOL);
        }
        box(4, 0, 0, 5, 0, 0, Blocks.WHITE_WOOL);
        box(10, 0, 0, 11, 0, 0, Blocks.WHITE_WOOL);
    }

    /** Una feria: una noria pequena, un tiovivo y casetas. */
    private void fair() {
        path(0, 15, 0, 15, Blocks.GRAVEL);
        Block[] tones = {Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.LIME_CONCRETE, Blocks.PINK_CONCRETE, Blocks.ORANGE_CONCRETE};
        ferris(8, 8, 13, 6.4, tones, Blocks.WHITE_CONCRETE);
        // El tiovivo
        round(4, 0, 5, 3.3, 0, Blocks.SMOOTH_QUARTZ);
        box(4, 1, 5, 4, 5, 5, Blocks.GOLD_BLOCK);
        for (int i = 0; i < 6; i++) {
            int u = (int) Math.round(4 + 2.4 * Math.cos(i * Math.PI / 3));
            int v = (int) Math.round(5 + 2.4 * Math.sin(i * Math.PI / 3));
            box(u, 1, v, u, 3, v, Blocks.OAK_FENCE);
            set(u, 1, v, i % 2 == 0 ? Blocks.WHITE_WOOL : Blocks.BROWN_WOOL);
        }
        for (int step = 0; step < 3; step++) {
            for (int u = 0; u <= 8; u++) {
                for (int v = 1; v <= 9; v++) {
                    if (Math.hypot(u - 4, v - 5) <= 3.5 - step * 1.2) {
                        set(u, 4 + step, v, (int) Math.floorMod(Math.round(Math.atan2(v - 5, u - 4) * 8 / Math.PI), 2L) == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
                    }
                }
            }
        }
        set(4, 7, 5, Blocks.GOLD_BLOCK);
        // Casetas
        for (int i = 0; i < 2; i++) {
            int v = 1 + i * 5;
            box(11, 0, v, 14, 0, v + 2, Blocks.OAK_PLANKS);
            box(11, 1, v + 2, 14, 2, v + 2, Blocks.OAK_PLANKS);
            for (int u : new int[] {11, 14}) {
                box(u, 1, v, u, 2, v, Blocks.OAK_FENCE);
            }
            awning(11, 14, 3, v - 1, v + 2, i == 0 ? Blocks.BLUE_WOOL : Blocks.GREEN_WOOL);
        }
    }

    /** Una noria de perfil a la calle. @param v en que fondo esta */
    private void ferris(int centerU, int hub, int v, double radius, Block[] cabins, Block rim) {
        for (int y = 0; y <= hub + radius + 1; y++) {
            for (int u = 0; u < 16; u++) {
                double away = Math.hypot(u - centerU, y - hub);
                if (Math.abs(away - radius) < 0.5) {
                    set(u, y, v, rim);
                }
            }
        }
        for (int spoke = 0; spoke < 8; spoke++) {
            double turn = spoke * Math.PI / 4;
            for (double r = 1; r < radius; r += 0.5) {
                set((int) Math.round(centerU + r * Math.cos(turn)), (int) Math.round(hub + r * Math.sin(turn)), v, Blocks.LIGHT_GRAY_CONCRETE);
            }
            int u = (int) Math.round(centerU + radius * Math.cos(turn));
            int y = (int) Math.round(hub + radius * Math.sin(turn));
            box(u, Math.max(0, y - 1), v - 1, u, Math.max(0, y), v + 1, cabins[spoke % cabins.length]);
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int y = 0; y <= hub; y++) {
                int off = (hub - y) * 4 / hub;
                set(centerU - off, y, v + 2 * side, Blocks.IRON_BLOCK);
                set(centerU + off, y, v + 2 * side, Blocks.IRON_BLOCK);
            }
        }
        box(centerU, hub, v - 2, centerU, hub, v + 2, Blocks.REDSTONE_BLOCK);
    }

    /** Una cerveceria: ladrillo, tanques de cobre y un patio con mesas largas. */
    private void brewery() {
        Block wall = pick(Blocks.BRICKS, Blocks.RED_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.BRICKS);
        skin(0, 0, 6, 10, 11, 15, (along, y, last) -> along % 3 != 0 && y % 6 > 0 && y % 6 < 5 ? GLASS : wall);
        gableWide(0, 6, 10, 15, 12, Blocks.DEEPSLATE_TILES, wall);
        box(4, 0, 6, 6, 3, 6, Blocks.DARK_OAK_PLANKS);
        box(3, 5, 5, 7, 6, 5, Blocks.YELLOW_CONCRETE);
        for (int v : new int[] {7, 13}) {
            round(13, 0, v, 2.1, 1, Blocks.IRON_BLOCK);
            round(13, 2, v, 2.1, 9, Blocks.WAXED_COPPER_BLOCK);
            round(13, 10, v, 1.2, 10, Blocks.WAXED_CUT_COPPER);
            box(13, 11, v, 13, 12, v, Blocks.WAXED_COPPER_BLOCK);
        }
        box(11, 8, 10, 13, 8, 10, Blocks.WAXED_COPPER_BLOCK);
        box(13, 8, 8, 13, 8, 12, Blocks.WAXED_COPPER_BLOCK);
        box(1, 12, 13, 2, 22, 14, wall);
        // El patio
        path(0, 15, 0, 4, Blocks.GRAVEL);
        for (int u = 1; u < 15; u += 5) {
            box(u, 0, 2, u + 3, 0, 2, Blocks.SPRUCE_PLANKS);
            box(u, 0, 1, u + 3, 0, 1, Blocks.STRIPPED_OAK_WOOD);
            box(u, 0, 3, u + 3, 0, 3, Blocks.STRIPPED_OAK_WOOD);
        }
        for (int u : new int[] {0, 5, 10, 15}) {
            box(u, 0, 0, u, 3, 0, Blocks.OAK_FENCE);
        }
        for (int u = 0; u < 16; u++) {
            set(u, 4, 0, u % 3 == 1 ? Blocks.SHROOMLIGHT : Blocks.STRIPPED_SPRUCE_WOOD);
        }
        set(9, 0, 5, Blocks.BARREL);
        set(10, 0, 5, Blocks.BARREL);
        set(9, 1, 5, Blocks.BARREL);
    }

    // --- Nivel 2 ---

    /** Un casino con cupula dorada, fuentes y todas las luces puestas. */
    private void casino() {
        path(0, 15, 0, 3, Blocks.RED_WOOL);
        path(0, 5, 0, 3, Blocks.SMOOTH_QUARTZ);
        path(10, 15, 0, 3, Blocks.SMOOTH_QUARTZ);
        pool(0, 0, 4, 3);
        pool(11, 0, 15, 3);
        box(2, 0, 1, 2, 3, 1, Blocks.LIGHT_BLUE_STAINED_GLASS);
        box(13, 0, 1, 13, 3, 1, Blocks.LIGHT_BLUE_STAINED_GLASS);
        Block wall = pick(Blocks.RED_TERRACOTTA, Blocks.PURPLE_TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.BLUE_TERRACOTTA);
        skin(0, 0, 5, 15, 15, 15, (along, y, last) -> y % 8 == 7 ? Blocks.GOLD_BLOCK : along % 5 == 0 ? Blocks.SMOOTH_QUARTZ : y % 8 > 1 && y % 8 < 6 ? Blocks.YELLOW_STAINED_GLASS : wall);
        box(0, 16, 5, 15, 16, 15, Blocks.SMOOTH_QUARTZ);
        rim(0, 17, 5, 15, 15, Blocks.GOLD_BLOCK);
        // El portico
        box(5, 4, 3, 10, 5, 4, Blocks.GOLD_BLOCK);
        box(5, 0, 3, 5, 3, 3, Blocks.QUARTZ_PILLAR);
        box(10, 0, 3, 10, 3, 3, Blocks.QUARTZ_PILLAR);
        box(6, 0, 5, 9, 3, 5, Blocks.YELLOW_STAINED_GLASS);
        // La cupula
        round(7.5, 17, 10, 4.6, 20, Blocks.SMOOTH_QUARTZ);
        for (int y = 0; y < 5; y++) {
            round(7.5, 21 + y, 10, Math.sqrt(4.6 * 4.6 - y * y * 0.98), 21 + y, Blocks.GOLD_BLOCK);
        }
        box(7, 26, 10, 8, 29, 10, Blocks.GOLD_BLOCK);
        // El cartel
        box(0, 17, 4, 0, 27, 6, Blocks.RED_CONCRETE);
        for (int y = 18; y < 27; y += 2) {
            box(0, y, 4, 0, y, 6, Blocks.SHROOMLIGHT);
        }
        box(15, 17, 4, 15, 27, 6, Blocks.RED_CONCRETE);
        for (int y = 18; y < 27; y += 2) {
            box(15, y, 4, 15, y, 6, Blocks.SHROOMLIGHT);
        }
    }

    /** Un hotel alto con una franja de luz y la piscina sobre el zocalo. */
    private void hotel() {
        Block tone = pick(Blocks.PINK_TERRACOTTA, Blocks.WHITE_CONCRETE, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.SMOOTH_SANDSTONE);
        Block light = pick(Blocks.MAGENTA_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.RED_CONCRETE);
        skin(0, 0, 2, 15, 7, 15, (along, y, last) -> y == 7 || along % 5 == 0 ? Blocks.WHITE_CONCRETE : Blocks.GLASS);
        box(0, 8, 2, 15, 8, 15, Blocks.SMOOTH_SANDSTONE);
        rim(0, 9, 2, 15, 15, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(2, 8, 4, 8, 8, 6, Blocks.LIGHT_BLUE_CONCRETE);
        box(10, 9, 4, 10, 9, 5, Blocks.WHITE_WOOL);
        box(12, 9, 4, 12, 9, 5, Blocks.WHITE_WOOL);
        skin(1, 9, 9, 14, 44, 15, (along, y, last) -> y % 4 == 3 ? Blocks.WHITE_CONCRETE : along % 3 == 0 ? tone : GLASS);
        for (int y = 12; y < 44; y += 4) {
            box(1, y, 8, 5, y, 8, Blocks.WHITE_CONCRETE);
            box(10, y, 8, 14, y, 8, Blocks.WHITE_CONCRETE);
            box(1, y + 1, 8, 5, y + 1, 8, Blocks.LIGHT_GRAY_STAINED_GLASS);
            box(10, y + 1, 8, 14, y + 1, 8, Blocks.LIGHT_GRAY_STAINED_GLASS);
        }
        box(1, 45, 8, 14, 45, 15, Blocks.WHITE_CONCRETE);
        // La franja y la H de arriba
        box(7, 9, 7, 8, 51, 8, light);
        box(4, 46, 9, 5, 51, 9, light);
        box(10, 46, 9, 11, 51, 9, light);
        box(4, 48, 9, 11, 49, 9, light);
        box(3, 3, 0, 12, 3, 1, light);
        box(5, 0, 2, 10, 2, 2, Blocks.LIGHT_GRAY_STAINED_GLASS);
    }

    /** Una montana rusa que da la vuelta al solar, con un rizo. */
    private void coaster() {
        path(0, 15, 0, 15, Blocks.GRASS_BLOCK);
        path(5, 10, 0, 3, Blocks.SMOOTH_STONE);
        Block rail = pick(Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE);
        // El circuito, visto desde arriba, es un rectangulo de esquinas redondas
        int count = 52;
        for (int i = 0; i < count; i++) {
            int u;
            int v;
            if (i < 13) {
                u = 1 + i;
                v = 4;
            } else if (i < 24) {
                u = 14;
                v = 4 + i - 13;
            } else if (i < 38) {
                u = 14 - (i - 24);
                v = 14;
            } else {
                u = 1;
                v = Math.max(4, 14 - (i - 38));
            }
            int y = 4 + (int) Math.round(11 + 11 * Math.sin(i * Math.PI * 2 / count * 3 - 1.2) * (i < 26 ? 1 : 0.65)) - 2;
            if (i % 3 == 0) {
                box(u, 0, v, u, y - 1, v, Blocks.WHITE_CONCRETE);
            }
            box(u, y - 1, v, u, y, v, rail);
        }
        // El rizo
        for (int step = 0; step < 48; step++) {
            double turn = step * Math.PI / 24;
            int u = (int) Math.round(7.5 + 5 * Math.sin(turn));
            int y = (int) Math.round(8 - 6 * Math.cos(turn));
            box(u, y, 8, u, y, 9, rail);
        }
        box(7, 0, 8, 8, 1, 9, Blocks.WHITE_CONCRETE);
        // El tren y la estacion
        box(4, 0, 1, 11, 0, 2, Blocks.OAK_PLANKS);
        for (int u : new int[] {4, 11}) {
            box(u, 1, 1, u, 3, 2, Blocks.STRIPPED_OAK_WOOD);
        }
        awning(3, 12, 4, 0, 3, Blocks.RED_WOOL);
        tree(12, 11, 3);
        tree(4, 11, 4);
        low(0, 0, 3, 0);
        low(12, 0, 15, 0);
    }

    /** Un acuario: dos tanques enormes con peces y coral, y una entrada en ola. */
    private void aquarium() {
        path(0, 15, 0, 15, Blocks.SMOOTH_SANDSTONE);
        skin(0, 0, 3, 15, 9, 15, (along, y, last) -> y > 7 ? Blocks.WHITE_CONCRETE : along % 5 == 0 ? Blocks.WHITE_CONCRETE : Blocks.CYAN_STAINED_GLASS);
        box(0, 10, 3, 15, 10, 15, Blocks.WHITE_CONCRETE);
        Block[] coral = {Blocks.PINK_WOOL, Blocks.ORANGE_WOOL, Blocks.MAGENTA_WOOL, Blocks.YELLOW_WOOL};
        // Los tanques
        for (int i = 0; i < 2; i++) {
            double u = 4 + i * 7.5;
            int top = i == 0 ? 25 : 19;
            for (int y = 11; y <= top; y++) {
                round(u, y, 9.5, 3.6, y, y == 11 ? Blocks.SAND : y == top ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_BLUE_STAINED_GLASS);
                if (y > 12 && y < top) {
                    round(u, y, 9.5, 2.5, y, Blocks.BLUE_CONCRETE);
                }
            }
            for (int k = 0; k < 9; k++) {
                double turn = k * 2.4 + look;
                int y = 13 + (k * 5 + i) % (top - 14);
                int fu = (int) Math.round(u + 2.8 * Math.cos(turn));
                int fv = (int) Math.round(9.5 + 2.8 * Math.sin(turn));
                box(fu, y, fv, fu, y, fv, k % 3 == 0 ? Blocks.ORANGE_CONCRETE : k % 3 == 1 ? Blocks.YELLOW_CONCRETE : Blocks.WHITE_CONCRETE);
                set(fu, 12, fv, coral[(k + look) % 4]);
            }
        }
        // La ola de la entrada
        for (int u = 0; u < 16; u++) {
            int y = 6 + (int) Math.round(2.2 * Math.sin(u * 0.55));
            box(u, y, 1, u, y, 3, u % 3 == 0 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_BLUE_CONCRETE);
            box(u, y + 1, 1, u, y + 1, 2, Blocks.LIGHT_BLUE_CONCRETE);
        }
        box(6, 0, 3, 9, 3, 3, Blocks.GLASS);
        path(1, 4, 0, 1, Blocks.LIGHT_BLUE_CONCRETE);
        path(11, 14, 0, 1, Blocks.LIGHT_BLUE_CONCRETE);
    }

    /** Un pabellon de conciertos redondo, con costillas y focos. */
    private void arena() {
        Block tone = pick(Blocks.PURPLE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.RED_CONCRETE, Blocks.CYAN_CONCRETE);
        for (int y = 0; y < 14; y++) {
            for (int u = 0; u < 16; u++) {
                for (int v = 0; v < 16; v++) {
                    double away = Math.hypot(u - 7.5, v - 7.5);
                    double wide = 6.6 + y * 0.08;
                    if (away <= wide) {
                        long part = Math.floorMod(Math.round(Math.atan2(v - 7.5, u - 7.5) * 12 / Math.PI), 3L);
                        set(u, y, v, away <= wide - 1 ? Blocks.GRAY_TERRACOTTA : y > 10 ? tone : y < 3 ? Blocks.GLASS : part == 0 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_STAINED_GLASS);
                    }
                }
            }
        }
        for (int step = 0; step < 4; step++) {
            round(7.5, 14 + step, 7.5, 7.7 - step * 1.9, 14 + step, step % 2 == 0 ? Blocks.WHITE_CONCRETE : tone);
        }
        round(7.5, 18, 7.5, 1.2, 18, Blocks.SHROOMLIGHT);
        for (int[] at : new int[][] {{1, 1}, {14, 1}, {1, 14}, {14, 14}}) {
            box(at[0], 0, at[1], at[0], 21, at[1], Blocks.IRON_BLOCK);
            box(Math.max(0, at[0] - 1), 22, at[1], Math.min(15, at[0] + 1), 23, at[1], Blocks.SEA_LANTERN);
        }
        // La pantalla de fuera
        box(4, 5, 0, 11, 10, 0, Blocks.BLACK_CONCRETE);
        for (int u = 5; u <= 10; u++) {
            box(u, 6, 0, u, 6 + (u * 7 + look) % 4, 0, u % 2 == 0 ? Blocks.MAGENTA_CONCRETE : Blocks.YELLOW_CONCRETE);
        }
        box(4, 0, 0, 4, 4, 0, Blocks.IRON_BLOCK);
        box(11, 0, 0, 11, 4, 0, Blocks.IRON_BLOCK);
    }

    // --- Nivel 3 ---

    /** Un hotel casino de tres alas doradas con jardines y fuentes. */
    private void palace() {
        Block glass = look % 2 == 0 ? Blocks.ORANGE_STAINED_GLASS : Blocks.YELLOW_STAINED_GLASS;
        path(0, 15, 0, 15, Blocks.SMOOTH_QUARTZ);
        int top = 59;
        for (int y = 0; y <= top; y++) {
            boolean slab = y % 4 == 3 || y == top;
            for (int u = 0; u < 16; u++) {
                for (int v = 2; v < 16; v++) {
                    // Tres alas que salen del centro
                    double du = u - 7.5;
                    double dv = v - 9;
                    boolean in = false;
                    boolean deep = false;
                    for (int wing = 0; wing < 3; wing++) {
                        double turn = Math.PI / 2 + wing * Math.PI * 2 / 3;
                        double along = du * Math.cos(turn) + dv * Math.sin(turn);
                        double across = Math.abs(dv * Math.cos(turn) - du * Math.sin(turn));
                        double reach = wing == 0 ? 6.4 : 8.6;
                        in |= along >= -1 && along <= reach && across <= 2.6;
                        deep |= along >= -1 && along <= reach - 1.3 && across <= 1.4;
                    }
                    if (in) {
                        set(u, y, v, slab ? y % 12 == 11 || y == top ? Blocks.GOLD_BLOCK : Blocks.SMOOTH_SANDSTONE : deep ? Blocks.GRAY_TERRACOTTA : glass);
                    }
                }
            }
        }
        round(7.5, top + 1, 9, 2.6, top + 3, Blocks.GOLD_BLOCK);
        round(7.5, top + 4, 9, 1.5, top + 5, Blocks.GOLD_BLOCK);
        box(7, top + 6, 9, 8, top + 9, 9, Blocks.GOLD_BLOCK);
        // El zocalo y las fuentes
        skin(2, 0, 4, 13, 5, 14, (along, y, last) -> y == 5 ? Blocks.GOLD_BLOCK : along % 3 == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.YELLOW_STAINED_GLASS);
        box(2, 6, 4, 5, 6, 14, Blocks.SMOOTH_QUARTZ);
        box(10, 6, 4, 13, 6, 14, Blocks.SMOOTH_QUARTZ);
        path(1, 14, 1, 2, Blocks.LIGHT_BLUE_CONCRETE);
        path(6, 9, 0, 3, Blocks.RED_WOOL);
        for (int u : new int[] {2, 4, 11, 13}) {
            box(u, 0, 1, u, 2 + u % 2, 1, Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
        box(5, 3, 2, 10, 3, 4, Blocks.GOLD_BLOCK);
    }

    /** Un hotel de playa en forma de vela. */
    private void sail() {
        path(0, 15, 0, 15, Blocks.SMOOTH_SANDSTONE);
        path(0, 15, 0, 3, Blocks.LIGHT_BLUE_CONCRETE);
        path(6, 9, 0, 3, Blocks.SMOOTH_QUARTZ);
        int top = 62;
        for (int y = 0; y <= top; y++) {
            double part = y / (double) top;
            int reach = (int) Math.round(3 + 10 * Math.sqrt(Math.max(0, 1 - part * part)));
            boolean slab = y % 4 == 3 || y == top;
            for (int u = 1; u <= reach + 1; u++) {
                int half = u < 3 ? 2 : Math.max(1, 4 - (u - 3) / 4);
                for (int v = 9 - half; v <= 9 + half; v++) {
                    boolean edge = v == 9 - half || v == 9 + half || u == reach + 1 || u == 1;
                    set(u, y, v, u == 1 ? Blocks.WHITE_CONCRETE : u == reach + 1 ? Blocks.WHITE_CONCRETE : slab ? Blocks.WHITE_CONCRETE : edge ? look % 2 == 0 ? GLASS : Blocks.CYAN_STAINED_GLASS : Blocks.GRAY_TERRACOTTA);
                }
            }
        }
        // El mastil y el helipuerto
        box(0, 0, 9, 0, top + 10, 9, Blocks.WHITE_CONCRETE);
        box(1, top + 1, 9, 1, top + 6, 9, Blocks.WHITE_CONCRETE);
        round(5, top - 8, 3.5, 3.1, top - 8, Blocks.LIGHT_GRAY_CONCRETE);
        round(5, top - 7, 3.5, 2.2, top - 7, Blocks.LIME_CONCRETE);
        round(5, top - 7, 3.5, 1.1, top - 7, Blocks.WHITE_CONCRETE);
        box(5, top - 9, 4, 5, top - 9, 7, Blocks.WHITE_CONCRETE);
        // La playa
        for (int[] at : new int[][] {{14, 13}, {12, 4}, {2, 14}}) {
            box(at[0], 0, at[1], at[0], 4, at[1], Blocks.STRIPPED_OAK_WOOD);
            for (int[] d : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                leaf(at[0] + d[0], 5, at[1] + d[1], Blocks.JUNGLE_LEAVES);
                leaf(at[0] + 2 * d[0], 4, at[1] + 2 * d[1], Blocks.JUNGLE_LEAVES);
            }
        }
    }

    /** Una noria gigante sobre un edificio de cristal. */
    private void wheel() {
        Block[] tones = {Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.ORANGE_CONCRETE};
        Block tone = pick(Blocks.WHITE_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.MAGENTA_CONCRETE);
        skin(0, 0, 2, 15, 9, 14, (along, y, last) -> y % 5 == 4 ? Blocks.WHITE_CONCRETE : along % 5 == 0 ? Blocks.WHITE_CONCRETE : GLASS);
        box(0, 10, 1, 15, 10, 15, Blocks.WHITE_CONCRETE);
        int hub = 34;
        for (int step = 0; step < 720; step++) {
            double turn = step * Math.PI / 360;
            for (double r : new double[] {7.4, 6.4}) {
                // De frente seria demasiado ancha: es un ovalo alto
                int u = (int) Math.round(7.5 + r * Math.cos(turn));
                int y = (int) Math.round(hub + r * 2.75 * Math.sin(turn));
                box(Math.clamp(u, 0, 15), y, 7, Math.clamp(u, 0, 15), y, 9, r > 7 ? tone : Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        for (int cabin = 0; cabin < 14; cabin++) {
            double turn = cabin * Math.PI / 7 + 0.2;
            int u = Math.clamp((int) Math.round(7.5 + 7.4 * Math.cos(turn)), 1, 14);
            int y = (int) Math.round(hub + 20.3 * Math.sin(turn));
            box(u - 1, y - 1, 5, u + 1, y + 1, 5, tones[cabin % 6]);
            box(u - 1, y, 6, u + 1, y + 1, 6, tones[cabin % 6]);
            set(u, y, 5, Blocks.GLASS);
            box(u - 1, y - 1, 10, u + 1, y + 1, 10, tones[(cabin + 3) % 6]);
        }
        // Las patas y el eje
        for (int y = 11; y <= hub; y++) {
            int off = (hub - y) * 6 / 24;
            for (int v : new int[] {4, 12}) {
                set(7 - off, y, v, Blocks.WHITE_CONCRETE);
                set(8 + off, y, v, Blocks.WHITE_CONCRETE);
            }
        }
        box(7, hub - 1, 4, 8, hub, 12, Blocks.REDSTONE_BLOCK);
        box(5, 0, 2, 10, 3, 2, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(4, 4, 0, 11, 5, 1, tones[look]);
    }

    /** Un castillo de cuento con torres de tejado puntiagudo. */
    private void castle() {
        path(0, 15, 0, 15, Blocks.GRASS_BLOCK);
        path(6, 9, 0, 4, Blocks.STONE_BRICKS);
        path(0, 5, 0, 1, Blocks.LIGHT_BLUE_CONCRETE);
        path(10, 15, 0, 1, Blocks.LIGHT_BLUE_CONCRETE);
        Block wall = look % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.PINK_TERRACOTTA;
        Block roof = pick(Blocks.BLUE_CONCRETE, Blocks.PURPLE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.MAGENTA_CONCRETE);
        skin(2, 0, 4, 13, 9, 13, holes(wall, GLASS, 5, 2));
        box(2, 10, 4, 13, 10, 13, Blocks.LIGHT_GRAY_CONCRETE);
        for (int u = 2; u <= 13; u += 2) {
            set(u, 11, 4, wall);
        }
        skin(4, 10, 7, 11, 21, 13, holes(wall, GLASS, 4, 2));
        hip(4, 7, 11, 13, 22, roof, 4);
        spire(2, 4, 2.2, 17, wall, roof);
        spire(13, 4, 2.2, 17, wall, roof);
        spire(2, 13, 2.2, 22, wall, roof);
        spire(13, 13, 2.2, 22, wall, roof);
        spire(7.5, 10, 2.6, 40, wall, roof);
        // La puerta, con su rastrillo
        box(6, 0, 3, 9, 5, 4, wall);
        box(7, 0, 3, 8, 3, 3, Blocks.DARK_OAK_PLANKS);
        box(6, 6, 3, 9, 6, 3, Blocks.GOLD_BLOCK);
        flowers(1, 2, 4, 2);
        flowers(11, 2, 14, 2);
    }

    /** Una torre redonda con el tejado en punta y su bandera. */
    private void spire(double u, double v, double radius, int top, Block wall, Block roof) {
        round(u, 0, v, radius, top, wall);
        for (int y = 5; y < top; y += 5) {
            box((int) u, y, (int) Math.ceil(v - radius), (int) u, y + 1, (int) Math.ceil(v - radius), GLASS);
            box((int) Math.floor(u + radius), y, (int) v, (int) Math.floor(u + radius), y + 1, (int) v, GLASS);
        }
        round(u, top, v, radius, top, Blocks.LIGHT_GRAY_CONCRETE);
        int y = top + 1;
        for (double r = radius + 0.4; r > 0.3; r -= 0.45) {
            round(u, y, v, r, y + 1, roof);
            y += 2;
        }
        box((int) u, y, (int) v, (int) u, y + 2, (int) v, Blocks.GOLD_BLOCK);
    }

    /** Una torre con un platillo en lo alto: restaurante que da vueltas y mirador. */
    private void saucer() {
        Block tone = pick(Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.ORANGE_CONCRETE);
        path(0, 15, 0, 15, Blocks.POLISHED_DIORITE);
        // El pabellon de abajo
        round(7.5, 0, 7.5, 7.2, 3, Blocks.GLASS);
        round(7.5, 0, 7.5, 6.2, 3, Blocks.GRAY_TERRACOTTA);
        round(7.5, 4, 7.5, 7.7, 4, tone);
        round(7.5, 5, 7.5, 6, 5, Blocks.GRASS_BLOCK);
        // Tres patas que se juntan y se vuelven a abrir
        for (int y = 5; y <= 56; y++) {
            double r = 2.2 + 3.4 * Math.pow(Math.abs(y - 34) / 29.0, 2);
            for (int leg = 0; leg < 3; leg++) {
                double turn = leg * Math.PI * 2 / 3 - Math.PI / 2;
                int u = (int) Math.round(7 + r * Math.cos(turn));
                int v = (int) Math.round(7 + r * Math.sin(turn));
                box(u, y, v, u + 1, y, v + 1, tone);
            }
        }
        box(7, 5, 7, 8, 58, 8, Blocks.LIGHT_BLUE_STAINED_GLASS);
        // El platillo
        double[] radius = {3.2, 5.2, 7.7, 7.7, 7.7, 6.2, 4.2, 2.4};
        for (int i = 0; i < radius.length; i++) {
            Block block = i == 2 ? Blocks.YELLOW_CONCRETE : i == 3 ? Blocks.LIGHT_BLUE_STAINED_GLASS : tone;
            round(7.5, 57 + i, 7.5, radius[i], 57 + i, block);
            if (i == 3) {
                round(7.5, 57 + i, 7.5, radius[i] - 1.2, 57 + i, Blocks.GRAY_TERRACOTTA);
            }
        }
        box(7, 65, 7, 8, 70, 8, tone);
        box(7, 71, 7, 7, 80, 7, Blocks.IRON_BLOCK);
        set(7, 81, 7, Blocks.REDSTONE_BLOCK);
        planter(0, 0, 0, 1, 1);
        planter(14, 0, 0, 15, 1);
        planter(0, 0, 14, 1, 15);
        planter(14, 0, 14, 15, 15);
    }
}
