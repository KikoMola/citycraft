package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Las maravillas: una de cada por ciudad, grandes y sin nada que se les parezca. */
final class Wonders extends Plan {
    private static final Block WHITE = Blocks.WHITE_CONCRETE;
    private static final Block STONE = Blocks.SMOOTH_SANDSTONE;
    private static final Block QUARTZ = Blocks.SMOOTH_QUARTZ;

    private Wonders(Canvas canvas, Building building) {
        super(canvas, building);
    }

    static void paint(Canvas canvas, Building building) {
        Wonders wonders = new Wonders(canvas, building);
        wonders.lawn();
        switch (building.kind()) {
            case LIFE_INSTITUTE -> wonders.lifeInstitute();
            case OLYMPIC_STADIUM -> wonders.olympicStadium();
            case GREAT_LIBRARY -> wonders.greatLibrary();
            case WATCHTOWER -> wonders.watchtower();
            case PALACE_OF_JUSTICE -> wonders.palaceOfJustice();
            default -> throw new IllegalArgumentException(building.kind().id());
        }
    }

    // --- Piezas ---

    private void water(int u, int v, Block bed) {
        set(u, -2, v, bed);
        set(u, -1, v, Blocks.WATER);
    }

    private void lamp(int u, int v) {
        box(u, 0, v, u, 2, v, Blocks.POLISHED_BLACKSTONE_WALL);
        set(u, 3, v, Blocks.SEA_LANTERN);
    }

    /** Un cipres. */
    private void cypress(int u, int v, int height) {
        set(u, 0, v, Blocks.SPRUCE_LOG);
        for (int y = 1; y <= height; y++) {
            leaf(u, y, v, Blocks.SPRUCE_LEAVES);
            for (int side = 0; side < 4 && y > 1 && y < height - 1; side++) {
                leaf(u + (side == 0 ? 1 : side == 1 ? -1 : 0), y, v + (side == 2 ? 1 : side == 3 ? -1 : 0), Blocks.SPRUCE_LEAVES);
            }
        }
    }

    /** Una media naranja. @param rib cada cuantos dieciseisavos de vuelta hay un nervio */
    private void dome(double centerU, int y0, double centerV, double radius, double rise, Block shell, Block rib) {
        for (int y = 0; y <= radius * rise; y++) {
            double r = radius * Math.sqrt(Math.max(0, 1 - Math.pow(y / (radius * rise), 2)));
            for (int u = (int) Math.floor(centerU - r); u <= centerU + r; u++) {
                for (int v = (int) Math.floor(centerV - r); v <= centerV + r; v++) {
                    if (Math.hypot(u - centerU, v - centerV) <= r) {
                        int part = Math.floorMod((int) Math.round(Math.atan2(v - centerV, u - centerU) * 16 / Math.PI), 4);
                        set(u, y0 + y, v, part == 0 ? rib : shell);
                    }
                }
            }
        }
    }

    /** Una escalinata que sube hacia el fondo. */
    private void steps(int u0, int u1, int v0, int count, Block block) {
        for (int step = 0; step < count; step++) {
            box(u0, 0, v0 + step, u1, step, v0 + step, block);
        }
    }

    /** Un fronton triangular que da a la calle. */
    private void pediment(int u0, int u1, int y, int v0, int v1, Block edge, Block inside) {
        for (int step = 0; u0 + 2 * step <= u1 - 2 * step; step++) {
            box(u0 + 2 * step, y + step, v0, u1 - 2 * step, y + step, v1, edge);
            if (u0 + 2 * step + 3 <= u1 - 2 * step - 3) {
                box(u0 + 2 * step + 3, y + step, v0, u1 - 2 * step - 3, y + step, v0, inside);
            }
        }
    }

    // --- Salud ---

    /** Una torre redonda trenzada como una cadena de vida, entre dos alas curvas y un jardin. Mide 48 por 40. */
    private void lifeInstitute() {
        double centerU = 23.5;
        double centerV = 21.5;
        // Los paseos y el estanque en cruz de la entrada
        for (int u = 0; u < 48; u++) {
            for (int v = 0; v < 40; v++) {
                double away = Math.hypot(u - centerU, v - centerV);
                if (away < 13 || Math.abs(u - centerU) < 5 && v < 12) {
                    set(u, -1, v, (int) away % 3 == 0 ? Blocks.POLISHED_DIORITE : QUARTZ);
                }
            }
        }
        for (int i = -4; i <= 4; i++) {
            for (int j = -1; j <= 1; j++) {
                water(23 + i, 5 + j, Blocks.LIGHT_BLUE_CONCRETE);
                water(23 + j, 5 + i, Blocks.LIGHT_BLUE_CONCRETE);
            }
        }
        // Las dos alas, en arco alrededor de la torre
        for (int u = 0; u < 48; u++) {
            for (int v = 0; v < 40; v++) {
                double r = Math.hypot((u - centerU) / 1.18, v - centerV);
                double turn = Math.toDegrees(Math.atan2(v - centerV, u - centerU));
                if (r < 13.5 || r > 19.5 || turn < -52 && turn > -128 || turn > 72 && turn < 108) {
                    continue;
                }
                boolean end = turn < -38 && turn > -142 && (turn > -56 || turn < -124) || turn > 104 && turn < 113 || turn > 67 && turn < 76;
                boolean edge = r < 14.4 || r > 18.6 || end;
                for (int y = 0; y < 13; y++) {
                    set(u, y, v, y % 4 == 3 ? WHITE : edge ? y % 4 == 0 || end ? WHITE : Blocks.LIGHT_BLUE_STAINED_GLASS : Blocks.GRAY_TERRACOTTA);
                }
                if (edge) {
                    set(u, 13, v, WHITE);
                } else {
                    set(u, 13, v, r > 15.4 && r < 17.6 ? Blocks.GRASS_BLOCK : Blocks.LIGHT_GRAY_CONCRETE);
                    if (r > 15.9 && r < 17.1) {
                        leaf(u, 14, v, (u + v) % 3 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES);
                    }
                }
            }
        }
        // La torre: cristal por dentro, y por fuera dos hebras blancas y dos verdes que se cruzan
        int tall = 66;
        for (int y = 0; y < tall; y++) {
            double radius = 8.4 + 1.4 * Math.cos(2 * Math.PI * y / tall);
            double twist = y * 0.095;
            for (int u = (int) (centerU - radius - 1); u <= centerU + radius + 1; u++) {
                for (int v = (int) (centerV - radius - 1); v <= centerV + radius + 1; v++) {
                    double r = Math.hypot(u - centerU, v - centerV);
                    if (r > radius) {
                        continue;
                    }
                    if (r < radius - 1.2) {
                        set(u, y, v, y % 5 == 4 || y == tall - 1 ? WHITE : r < radius - 2.4 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.LIGHT_BLUE_CONCRETE_POWDER);
                        continue;
                    }
                    double turn = Math.atan2(v - centerV, u - centerU);
                    boolean one = Math.abs(Math.IEEEremainder(turn - twist, Math.PI)) < 0.22;
                    boolean other = Math.abs(Math.IEEEremainder(turn + twist, Math.PI)) < 0.22;
                    set(u, y, v, one ? WHITE : other ? Blocks.LIME_CONCRETE : y % 5 == 4 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.LIGHT_BLUE_STAINED_GLASS);
                }
            }
        }
        // El helipuerto y la cruz
        round(centerU, tall, centerV, 8.6, tall, Blocks.LIGHT_GRAY_CONCRETE);
        round(centerU, tall, centerV, 6.4, tall, Blocks.GREEN_CONCRETE);
        box(20, tall, 21, 27, tall, 22, WHITE);
        box(23, tall, 18, 24, tall, 25, WHITE);
        // El recibidor
        box(17, 0, 10, 30, 4, 12, Blocks.GRAY_TERRACOTTA);
        box(17, 0, 9, 30, 4, 9, Blocks.LIGHT_BLUE_STAINED_GLASS);
        box(15, 5, 7, 32, 5, 13, WHITE);
        box(15, 0, 7, 15, 4, 7, WHITE);
        box(32, 0, 7, 32, 4, 7, WHITE);
        box(22, 6, 8, 25, 6, 8, Blocks.LIME_CONCRETE);
        box(23, 5, 7, 24, 8, 7, Blocks.LIME_CONCRETE);
        box(22, 6, 7, 25, 7, 7, Blocks.LIME_CONCRETE);
        for (int[] at : new int[][] {{3, 3}, {8, 7}, {44, 3}, {39, 7}, {2, 12}, {45, 12}}) {
            tree(at[0], at[1], 5);
        }
        flowers(11, 1, 14, 2);
        flowers(33, 1, 36, 2);
        lamp(17, 2);
        lamp(30, 2);
        lamp(17, 7);
        lamp(30, 7);
        for (int u = 19; u <= 28; u += 3) {
            low(u, 37, u + 1, 38);
        }
    }

    // --- Deporte ---

    /** Dos anillos de gradas bajo una cubierta de velas, con su pista de atletismo y el pebetero encendido. Mide 72 por 56. */
    private void olympicStadium() {
        path(0, 71, 0, 55, Blocks.POLISHED_ANDESITE);
        double centerU = 35.5;
        double centerV = 29.5;
        Block[] seats = {Blocks.BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.RED_CONCRETE, Blocks.LIME_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.ORANGE_CONCRETE};
        for (int u = 0; u < 72; u++) {
            for (int v = 4; v < 56; v++) {
                double r = Math.pow(Math.pow(Math.abs(u - centerU) / 34.5, 2.6) + Math.pow(Math.abs(v - centerV) / 25.4, 2.6), 1 / 2.6);
                if (r > 1) {
                    continue;
                }
                double turn = Math.atan2((v - centerV) * 1.36, u - centerU);
                int part = Math.floorMod((int) Math.round(turn * 36 / Math.PI), 72);
                if (r < 0.56) {
                    set(u, -1, v, u / 4 % 2 == 0 ? Blocks.GREEN_CONCRETE : Blocks.LIME_TERRACOTTA);
                } else if (r < 0.7) {
                    // Las calles de la pista
                    set(u, -1, v, (int) ((r - 0.56) * 58) % 2 == 0 ? Blocks.RED_TERRACOTTA : Blocks.ORANGE_TERRACOTTA);
                } else if (r < 0.72) {
                    set(u, 0, v, WHITE);
                } else if (r < 0.96) {
                    // Las gradas, en dos pisos con un pasillo entre medias
                    boolean upper = r > 0.84;
                    int row = upper ? 8 + (int) ((r - 0.84) * 62) : 1 + (int) ((r - 0.72) * 42);
                    box(u, 0, v, u, row, v, upper && r < 0.852 ? WHITE : Blocks.LIGHT_GRAY_CONCRETE);
                    Block seat = seats[part / 12 % seats.length];
                    set(u, row, v, part % 6 == 0 ? Blocks.SMOOTH_STONE : (part / 3 + row / 2) % 3 == 0 ? WHITE : seat);
                } else {
                    // La fachada: costillas blancas y panos de colores
                    for (int y = 0; y < 18; y++) {
                        set(u, y, v, part % 3 == 0 ? WHITE : y < 5 ? Blocks.LIGHT_BLUE_STAINED_GLASS : y % 6 == 5 ? seats[part / 12 % seats.length] : Blocks.LIGHT_GRAY_STAINED_GLASS);
                    }
                }
                // La cubierta, un anillo de velas tensas sobre la grada de arriba
                if (r > 0.86) {
                    double wave = Math.abs(Math.sin(turn * 9));
                    int y = 19 + (int) Math.round((1 - r) * 14 + wave * 2.2);
                    set(u, y, v, r < 0.88 ? Blocks.SEA_LANTERN : wave < 0.25 ? Blocks.LIGHT_GRAY_CONCRETE : WHITE);
                }
            }
        }
        // El centro del campo y las porterias
        rim(21, -1, 20, 50, 39, WHITE);
        box(35, -1, 20, 36, -1, 39, WHITE);
        for (int step = 0; step < 48; step++) {
            set((int) Math.round(35.5 + 3.5 * Math.cos(step * Math.PI / 24)), -1, (int) Math.round(29.5 + 3.5 * Math.sin(step * Math.PI / 24)), WHITE);
        }
        for (int u : new int[] {21, 50}) {
            box(u, 0, 27, u, 2, 27, WHITE);
            box(u, 0, 32, u, 2, 32, WHITE);
            box(u, 2, 27, u, 2, 32, WHITE);
        }
        // Las cuatro torres de las que cuelga
        for (int[] at : new int[][] {{5, 8}, {65, 8}, {5, 50}, {65, 50}}) {
            box(at[0], 0, at[1], at[0] + 1, 31, at[1] + 1, WHITE);
            box(at[0] - 1, 29, at[1], at[0] + 2, 30, at[1] + 1, Blocks.SEA_LANTERN);
            set(at[0], 32, at[1], Blocks.RED_CONCRETE);
        }
        // El pebetero, delante de la puerta
        round(35.5, 0, 3.5, 3.4, 0, Blocks.POLISHED_DIORITE);
        round(35.5, 1, 3.5, 2.3, 2, Blocks.POLISHED_DIORITE);
        for (int y = 3; y < 24; y++) {
            double turn = y * 0.28;
            for (int side = 0; side < 3; side++) {
                double angle = turn + side * 2 * Math.PI / 3;
                set((int) Math.round(35.5 + 1.3 * Math.cos(angle)), y, (int) Math.round(3.5 + 1.3 * Math.sin(angle)), Blocks.GOLD_BLOCK);
            }
            box(35, y, 3, 36, y, 4, WHITE);
        }
        round(35.5, 24, 3.5, 2.4, 24, Blocks.GOLD_BLOCK);
        round(35.5, 25, 3.5, 3.4, 26, Blocks.GOLD_BLOCK);
        round(35.5, 26, 3.5, 2.4, 26, Blocks.MAGMA_BLOCK);
        round(35.5, 27, 3.5, 1.9, 28, Blocks.SHROOMLIGHT);
        box(35, 29, 3, 36, 30, 4, Blocks.SHROOMLIGHT);
        set(35, 31, 3, Blocks.ORANGE_STAINED_GLASS);
        // Las banderas de la avenida
        for (int i = 0; i < 5; i++) {
            for (int u : new int[] {5 + i * 5, 66 - i * 5}) {
                box(u, 0, 1, u, 9, 1, Blocks.IRON_BLOCK);
                box(u + 1, 7, 1, u + 2, 9, 1, seats[i]);
            }
        }
    }

    // --- Estudios ---

    /** Un templo de los libros: columnata, dos naves de lectura y una sala redonda bajo una cupula de cobre. Mide 48 por 40. */
    private void greatLibrary() {
        path(8, 39, 0, 8, STONE);
        path(20, 27, 0, 8, Blocks.CHISELED_SANDSTONE);
        Skin tall = (along, y, last) -> along == 0 || along == last || along % 4 == 0 ? STONE : y < 2 || y > 12 ? Blocks.CUT_SANDSTONE : y == 7 ? Blocks.CHISELED_SANDSTONE : GLASS;
        // Las naves
        for (int u : new int[] {1, 32}) {
            skin(u, 0, 10, u + 14, 15, 36, tall);
            box(u - 1, 16, 9, u + 15, 16, 37, QUARTZ);
            gableDeep(u, 10, u + 14, 36, 17, Blocks.WAXED_OXIDIZED_COPPER, STONE);
            for (int v = 14; v < 36; v += 6) {
                box(u + 7, 25, v, u + 7, 25, v + 2, Blocks.LIGHT_BLUE_STAINED_GLASS);
            }
        }
        // El cuerpo central
        skin(15, 0, 12, 32, 19, 38, tall);
        box(14, 20, 11, 33, 21, 39, QUARTZ);
        // El portico
        steps(10, 37, 2, 4, Blocks.SMOOTH_STONE);
        box(10, 0, 6, 37, 3, 12, Blocks.SMOOTH_STONE);
        for (int u = 11; u <= 35; u += 4) {
            box(u, 4, 7, u + 1, 15, 8, QUARTZ);
            box(u, 4, 7, u + 1, 4, 8, Blocks.CHISELED_QUARTZ_BLOCK);
            box(u, 15, 7, u + 1, 15, 8, Blocks.CHISELED_QUARTZ_BLOCK);
        }
        box(10, 4, 11, 37, 15, 12, STONE);
        for (int u = 13; u <= 33; u += 5) {
            box(u, 4, 11, u + 2, u == 23 ? 11 : 9, 11, u == 23 ? Blocks.DARK_OAK_PLANKS : GLASS);
        }
        box(9, 16, 6, 38, 17, 12, QUARTZ);
        pediment(9, 38, 18, 6, 12, QUARTZ, Blocks.BLUE_TERRACOTTA);
        // Un libro abierto en el fronton
        box(21, 19, 5, 23, 21, 5, WHITE);
        box(24, 19, 5, 26, 21, 5, WHITE);
        set(23, 19, 5, Blocks.GOLD_BLOCK);
        set(24, 19, 5, Blocks.GOLD_BLOCK);
        // El tambor y la cupula
        round(23.5, 22, 25.5, 10.4, 22, QUARTZ);
        for (int u = 12; u <= 35; u++) {
            for (int v = 14; v <= 37; v++) {
                double r = Math.hypot(u - 23.5, v - 25.5);
                if (r > 9.6) {
                    continue;
                }
                int part = Math.floorMod((int) Math.round(Math.atan2(v - 25.5, u - 23.5) * 16 / Math.PI), 4);
                for (int y = 23; y < 31; y++) {
                    set(u, y, v, r < 8.5 ? Blocks.GRAY_TERRACOTTA : part == 0 || y == 30 ? QUARTZ : y == 23 ? STONE : Blocks.YELLOW_STAINED_GLASS);
                }
            }
        }
        round(23.5, 31, 25.5, 10.4, 31, QUARTZ);
        dome(23.5, 32, 25.5, 9.6, 0.95, Blocks.WAXED_OXIDIZED_COPPER, Blocks.WAXED_WEATHERED_COPPER);
        round(23.5, 41, 25.5, 2.4, 41, QUARTZ);
        round(23.5, 42, 25.5, 1.8, 44, Blocks.YELLOW_STAINED_GLASS);
        dome(23.5, 45, 25.5, 2.4, 1, Blocks.GOLD_BLOCK, Blocks.GOLD_BLOCK);
        box(23, 47, 25, 24, 50, 26, Blocks.GOLD_BLOCK);
        // Los jardines, con dos pilas de libros gigantes
        Block[] spines = {Blocks.RED_TERRACOTTA, Blocks.BLUE_TERRACOTTA, Blocks.GREEN_TERRACOTTA, Blocks.YELLOW_TERRACOTTA};
        for (int side = 0; side < 2; side++) {
            int u = side == 0 ? 1 : 41;
            for (int book = 0; book < 4; book++) {
                int shift = (book * 3 + side) % 2;
                box(u + shift, book * 2, 2, u + 4 + shift, book * 2 + 1, 5, spines[(book + side) % 4]);
                box(u + shift + 1, book * 2, 2, u + 4 + shift, book * 2, 2, WHITE);
            }
            low(side == 0 ? 0 : 40, 8, side == 0 ? 7 : 47, 8);
        }
        lamp(8, 1);
        lamp(39, 1);
        cypress(8, 6, 8);
        cypress(39, 6, 8);
    }

    // --- Bomberos ---

    /** Una torre de vigia: cuatro patas que se juntan, un fuste rojo y blanco y un mirador con su faro. Mide 32 por 32. */
    private void watchtower() {
        for (int u = 0; u < 32; u++) {
            for (int v = 0; v < 32; v++) {
                double away = Math.hypot(u - 15.5, v - 15.5);
                if (away < 15.5) {
                    set(u, -1, v, away > 14 ? Blocks.RED_CONCRETE : (int) away % 4 == 0 ? Blocks.SMOOTH_STONE : Blocks.POLISHED_ANDESITE);
                }
            }
        }
        // El parque de bomberos, redondo, a los pies
        for (int u = 5; u <= 26; u++) {
            for (int v = 5; v <= 26; v++) {
                double r = Math.hypot(u - 15.5, v - 15.5);
                if (r > 10.6) {
                    continue;
                }
                int part = Math.floorMod((int) Math.round(Math.atan2(v - 15.5, u - 15.5) * 20 / Math.PI), 40);
                for (int y = 0; y < 6; y++) {
                    set(u, y, v, r < 9.5 ? Blocks.GRAY_TERRACOTTA : part % 5 == 0 ? WHITE : y == 5 ? Blocks.RED_CONCRETE : y < 4 && v < 12 ? Blocks.RED_TERRACOTTA : GLASS);
                }
                set(u, 6, v, r > 9.5 ? WHITE : Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        // Las patas, que se van juntando
        for (int y = 0; y < 44; y++) {
            double spread = 3.4 + 10.4 * Math.pow(1 - y / 44.0, 2.1);
            int wide = y < 14 ? 2 : 1;
            for (int[] side : new int[][] {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
                int u = (int) Math.round(15.5 + side[0] * spread - (side[0] > 0 ? wide - 0.5 : 0.5));
                int v = (int) Math.round(15.5 + side[1] * spread - (side[1] > 0 ? wide - 0.5 : 0.5));
                box(u, y, v, u + wide, y, v + wide, y / 11 % 2 == 0 ? Blocks.RED_CONCRETE : WHITE);
            }
            if (y > 8 && y % 9 == 0) {
                // Los tirantes
                int from = (int) Math.round(15.5 - spread);
                int to = (int) Math.round(15.5 + spread);
                rim(from, y, from, to, to, Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        // El fuste, con el ascensor de cristal
        for (int y = 7; y < 72; y++) {
            boolean red = y / 11 % 2 == 0;
            box(13, y, 13, 18, y, 18, y < 44 ? WHITE : red ? Blocks.RED_CONCRETE : WHITE);
            box(15, y, 12, 16, y, 12, y % 6 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.LIGHT_BLUE_STAINED_GLASS);
            box(15, y, 19, 16, y, 19, y % 6 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
        // El mirador, en tres platos
        double[] plates = {5, 7, 9, 10.4, 10.4, 10.4, 9.4, 8, 6};
        for (int i = 0; i < plates.length; i++) {
            boolean glass = i >= 3 && i <= 5;
            round(15.5, 68 + i, 15.5, plates[i], 68 + i, glass ? Blocks.LIGHT_BLUE_STAINED_GLASS : i == 2 || i == 6 ? Blocks.RED_CONCRETE : WHITE);
            if (glass) {
                round(15.5, 68 + i, 15.5, plates[i] - 1.1, 68 + i, Blocks.GRAY_TERRACOTTA);
            }
        }
        for (int step = 0; step < 16; step++) {
            int u = (int) Math.round(15.5 + 10 * Math.cos(step * Math.PI / 8));
            int v = (int) Math.round(15.5 + 10 * Math.sin(step * Math.PI / 8));
            box(u, 71, v, u, 73, v, WHITE);
        }
        // El faro y la antena
        round(15.5, 77, 15.5, 3.4, 77, WHITE);
        round(15.5, 78, 15.5, 2.4, 81, Blocks.SHROOMLIGHT);
        for (int[] at : new int[][] {{13, 13}, {18, 13}, {13, 18}, {18, 18}}) {
            box(at[0], 78, at[1], at[0], 81, at[1], Blocks.RED_CONCRETE);
        }
        round(15.5, 82, 15.5, 3.4, 82, Blocks.RED_CONCRETE);
        round(15.5, 83, 15.5, 1.8, 83, WHITE);
        box(15, 84, 15, 16, 88, 16, Blocks.IRON_BLOCK);
        box(15, 89, 15, 15, 92, 15, Blocks.IRON_BLOCK);
        set(15, 93, 15, Blocks.REDSTONE_BLOCK);
        for (int[] at : new int[][] {{1, 1}, {30, 1}, {1, 30}, {30, 30}}) {
            tree(at[0] == 1 ? 2 : 29, at[1] == 1 ? 2 : 29, 5);
        }
    }

    // --- Policia ---

    /** Un palacio de piedra blanca con escalinata, dos alas y una torre con la balanza. Mide 56 por 40. */
    private void palaceOfJustice() {
        path(0, 55, 0, 12, Blocks.POLISHED_DIORITE);
        for (int i = 0; i < 56; i += 4) {
            path(i, i, 0, 12, Blocks.POLISHED_ANDESITE);
        }
        Skin wall = (along, y, last) -> along == 0 || along == last || along % 5 == 0 ? QUARTZ : y == 0 ? Blocks.SMOOTH_STONE : y == 8 || y == 16 ? Blocks.CHISELED_QUARTZ_BLOCK
                : along % 5 == 1 || along % 5 == 4 ? Blocks.QUARTZ_BLOCK : y % 8 > 1 && y % 8 < 7 ? Blocks.LIGHT_GRAY_STAINED_GLASS : Blocks.QUARTZ_BLOCK;
        // Las alas
        for (int u : new int[] {1, 39}) {
            skin(u, 0, 12, u + 15, 16, 37, wall);
            box(u - 1, 17, 11, u + 16, 17, 38, QUARTZ);
            hip(u, 12, u + 15, 37, 18, Blocks.POLISHED_DEEPSLATE, 6);
        }
        // El cuerpo central, sobre su escalinata
        box(13, 0, 8, 42, 4, 38, Blocks.SMOOTH_STONE);
        steps(15, 40, 3, 5, QUARTZ);
        for (int u : new int[] {12, 41}) {
            box(u, 0, 3, u + 2, 4, 7, QUARTZ);
            // Un leon a cada lado
            box(u, 5, 4, u + 2, 6, 6, Blocks.GOLD_BLOCK);
            box(u, 7, 4, u + 2, 8, 4, Blocks.GOLD_BLOCK);
            set(u + 1, 9, 4, Blocks.GOLD_BLOCK);
        }
        skin(14, 5, 14, 41, 21, 38, wall);
        for (int u = 14; u <= 40; u += 4) {
            round(u + 0.5, 5, 9.5, 1.3, 19, QUARTZ);
            box(u, 5, 9, u + 1, 5, 10, Blocks.CHISELED_QUARTZ_BLOCK);
            box(u, 19, 9, u + 1, 19, 10, Blocks.CHISELED_QUARTZ_BLOCK);
        }
        box(26, 5, 13, 29, 12, 13, Blocks.DARK_OAK_PLANKS);
        box(25, 5, 13, 25, 13, 13, Blocks.GOLD_BLOCK);
        box(30, 5, 13, 30, 13, 13, Blocks.GOLD_BLOCK);
        box(25, 13, 13, 30, 13, 13, Blocks.GOLD_BLOCK);
        box(12, 20, 8, 43, 22, 13, QUARTZ);
        box(12, 22, 13, 43, 22, 39, QUARTZ);
        pediment(12, 43, 23, 8, 13, QUARTZ, Blocks.LIGHT_BLUE_TERRACOTTA);
        box(27, 25, 7, 28, 27, 7, Blocks.GOLD_BLOCK);
        box(24, 27, 7, 31, 27, 7, Blocks.GOLD_BLOCK);
        box(24, 25, 7, 25, 25, 7, Blocks.GOLD_BLOCK);
        box(30, 25, 7, 31, 25, 7, Blocks.GOLD_BLOCK);
        hip(15, 15, 40, 38, 23, Blocks.POLISHED_DEEPSLATE, 4);
        // La torre
        skin(21, 23, 19, 34, 42, 32, (along, y, last) -> along == 0 || along == last || y == 19 || y == 0 ? QUARTZ : along == 1 || along == last - 1 ? Blocks.QUARTZ_BLOCK : (along - 2) % 3 != 2 && y > 3 && y < 16 ? Blocks.LIGHT_GRAY_STAINED_GLASS : Blocks.QUARTZ_BLOCK);
        box(20, 43, 18, 35, 44, 33, QUARTZ);
        for (int[] at : new int[][] {{20, 18}, {34, 18}, {20, 32}, {34, 32}}) {
            box(at[0], 45, at[1], at[0] + 1, 48, at[1] + 1, QUARTZ);
            box(at[0], 49, at[1], at[0] + 1, 49, at[1] + 1, Blocks.GOLD_BLOCK);
        }
        round(27.5, 45, 25.5, 6.4, 50, QUARTZ);
        dome(27.5, 51, 25.5, 6.4, 0.9, Blocks.POLISHED_DEEPSLATE, Blocks.GOLD_BLOCK);
        // La justicia, con su balanza y su espada
        box(27, 57, 25, 28, 58, 26, QUARTZ);
        box(27, 59, 25, 28, 64, 26, Blocks.GOLD_BLOCK);
        box(27, 65, 25, 28, 66, 26, Blocks.GOLD_BLOCK);
        set(27, 66, 25, WHITE);
        set(28, 66, 25, WHITE);
        box(23, 64, 25, 32, 64, 25, Blocks.GOLD_BLOCK);
        box(23, 65, 25, 23, 67, 25, Blocks.GOLD_BLOCK);
        box(21, 67, 25, 25, 67, 25, Blocks.GOLD_BLOCK);
        box(21, 65, 25, 21, 66, 25, Blocks.IRON_BARS);
        box(25, 65, 25, 25, 66, 25, Blocks.IRON_BARS);
        box(20, 64, 25, 22, 64, 25, Blocks.GOLD_BLOCK);
        box(24, 64, 24, 26, 64, 24, Blocks.GOLD_BLOCK);
        box(32, 58, 25, 32, 64, 25, Blocks.IRON_BLOCK);
        for (int u : new int[] {4, 10, 45, 51}) {
            path(u - 1, u + 1, 5, 7, Blocks.GRASS_BLOCK);
            cypress(u, 6, 9);
        }
        for (int u : new int[] {2, 18, 37, 53}) {
            lamp(u, 1);
        }
    }
}
