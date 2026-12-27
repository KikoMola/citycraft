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
            case TRANSIT_HUB -> wonders.transitHub();
            case EXPO_PALACE -> wonders.expoPalace();
            case ANCIENT_TREE -> wonders.ancientTree();
            case SOLAR_CROWN -> wonders.solarCrown();
            case GREAT_WHEEL -> wonders.greatWheel();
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

    // --- Transporte ---

    /** Una nave de cristal y acero sobre los andenes, con las darsenas de los autobuses a los lados y su reloj. Mide 64 por 48. */
    private void transitHub() {
        path(0, 63, 0, 47, Blocks.LIGHT_GRAY_CONCRETE);
        Block[] lines = {Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.PURPLE_CONCRETE};
        // Las lineas pintadas en el suelo, que llevan a la puerta
        for (int i = 0; i < lines.length; i++) {
            int side = i % 2 == 0 ? 29 - i : 34 + i - 1;
            box(side, -1, 0, side, -1, 9, lines[i]);
            box(Math.min(side, i % 2 == 0 ? 4 : 59), -1, 2 + i, Math.max(side, i % 2 == 0 ? 4 : 59), -1, 2 + i, lines[i]);
        }
        // Los andenes, con dos trenes parados
        box(15, 0, 10, 48, 0, 46, Blocks.SMOOTH_STONE);
        for (int u : new int[] {20, 37}) {
            box(u, 0, 18, u + 6, 0, 46, Blocks.GRAVEL);
            for (int v = 18; v < 46; v += 3) {
                box(u, 0, v, u + 6, 0, v, Blocks.SPRUCE_PLANKS);
            }
            box(u - 1, 0, 18, u - 1, 0, 46, Blocks.YELLOW_CONCRETE);
            box(u + 7, 0, 18, u + 7, 0, 46, Blocks.YELLOW_CONCRETE);
            Block paint = u == 20 ? Blocks.RED_CONCRETE : Blocks.BLUE_CONCRETE;
            for (int car = 0; car < 2; car++) {
                int from = 20 + car * 13;
                box(u + 1, 1, from, u + 5, 5, from + 11, WHITE);
                box(u + 1, 2, from, u + 5, 2, from + 11, paint);
                box(u + 1, 3, from + 1, u + 5, 4, from + 10, Blocks.BLACK_STAINED_GLASS);
                box(u + 2, 6, from + 2, u + 4, 6, from + 9, Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        // La boveda: arcos blancos cada cuatro bloques y cristal entre ellos
        double centerU = 31.5;
        for (int v = 9; v < 47; v++) {
            boolean rib = (v - 9) % 6 == 0 || v == 46;
            for (int u = 11; u <= 52; u++) {
                double away = Math.abs(u - centerU) / 20.5;
                double high = 27 * Math.sqrt(Math.max(0, 1 - away * away));
                double inner = 27 * Math.sqrt(Math.max(0, 1 - Math.pow(Math.min(1, (Math.abs(u - centerU) + 1) / 20.5), 2)));
                int top = (int) Math.round(high);
                int low = Math.min(top, (int) Math.round(inner));
                box(u, low, v, u, top, v, rib ? WHITE : (u - 11) % 6 == 5 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.LIGHT_BLUE_STAINED_GLASS);
                if (v == 9 || v == 46) {
                    // Los dos frentes, en abanico
                    int turn = (int) Math.round(Math.toDegrees(Math.atan2(top, u - centerU)));
                    for (int y = 0; y < low; y++) {
                        int part = (int) Math.round(Math.toDegrees(Math.atan2(y, u - centerU)) / 15);
                        boolean ray = Math.abs(Math.toDegrees(Math.atan2(y, u - centerU)) - part * 15) < 2.2;
                        double far = Math.hypot((u - centerU) / 20.5, y / 27.0);
                        set(u, y, v, ray || far > 0.55 && far < 0.6 || turn == 90 && y > 24 ? WHITE : Blocks.LIGHT_BLUE_STAINED_GLASS);
                    }
                }
            }
        }
        box(30, 28, 9, 33, 28, 46, WHITE);
        // La puerta, bajo una marquesina
        box(24, 0, 9, 39, 6, 9, Blocks.AIR);
        for (int u = 24; u <= 39; u += 5) {
            box(u, 0, 9, u, 6, 9, WHITE);
        }
        box(21, 7, 5, 42, 7, 10, WHITE);
        box(21, 7, 5, 42, 7, 5, Blocks.ORANGE_CONCRETE);
        for (int u : new int[] {21, 42}) {
            box(u, 0, 5, u, 6, 5, WHITE);
        }
        // El reloj del frente
        for (int u = 27; u <= 36; u++) {
            for (int y = 14; y <= 23; y++) {
                double away = Math.hypot(u - 31.5, y - 18.5);
                if (away < 5) {
                    set(u, y, 8, away > 4 ? Blocks.ORANGE_CONCRETE : u == 31 && y >= 18 && y < 22 || y == 18 && u >= 31 && u < 34 ? Blocks.BLACK_CONCRETE : WHITE);
                }
            }
        }
        // Las darsenas: marquesinas de colores a los dos lados, con sus autobuses
        for (int side = 0; side < 2; side++) {
            int u0 = side == 0 ? 0 : 53;
            box(u0, -1, 9, u0 + 10, -1, 47, Blocks.GRAY_CONCRETE);
            for (int bay = 0; bay < 5; bay++) {
                int v = 11 + bay * 7;
                Block color = lines[(bay + side * 3) % lines.length];
                box(u0 + 1, 0, v, u0 + 1, 4, v, WHITE);
                box(u0 + 9, 0, v, u0 + 9, 4, v, WHITE);
                box(u0, 5, v - 1, u0 + 10, 5, v + 2, color);
                box(u0 + 1, 5, v, u0 + 9, 5, v + 1, WHITE);
                box(u0, 0, v - 1, u0 + 10, 0, v, Blocks.SMOOTH_STONE);
                if ((bay + side) % 2 == 0 && bay < 4) {
                    box(u0 + 1, 0, v + 3, u0 + 9, 0, v + 5, Blocks.BLACK_CONCRETE);
                    box(u0 + 1, 1, v + 3, u0 + 9, 3, v + 5, color);
                    box(u0 + 2, 2, v + 3, u0 + 8, 2, v + 5, Blocks.BLACK_STAINED_GLASS);
                    box(u0 + 1, 4, v + 3, u0 + 9, 4, v + 5, WHITE);
                }
            }
        }
        // La torre
        box(56, 0, 1, 60, 34, 5, WHITE);
        box(57, 2, 0, 59, 32, 0, Blocks.LIGHT_BLUE_STAINED_GLASS);
        for (int y = 5; y < 32; y += 5) {
            box(56, y, 1, 60, y, 5, lines[y / 5 - 1]);
        }
        box(55, 33, 0, 61, 33, 6, Blocks.ORANGE_CONCRETE);
        box(56, 35, 1, 60, 39, 5, Blocks.BLACK_CONCRETE);
        for (int side = 0; side < 2; side++) {
            box(57, 36, side == 0 ? 1 : 5, 59, 38, side == 0 ? 1 : 5, Blocks.SEA_LANTERN);
            box(side == 0 ? 56 : 60, 36, 2, side == 0 ? 56 : 60, 38, 4, Blocks.SEA_LANTERN);
        }
        box(55, 40, 0, 61, 40, 6, WHITE);
        for (int u : new int[] {8, 14, 49}) {
            path(u - 1, u + 1, 0, 1, Blocks.GRASS_BLOCK);
            tree(u, 1, 5);
        }
    }

    // --- Mercancias ---

    /** Un palacio de hierro y cristal en tres escalones, cruzado por una nave mas alta. Mide 64 por 40. */
    private void expoPalace() {
        path(0, 63, 0, 10, Blocks.SMOOTH_SANDSTONE);
        for (int u = 0; u < 64; u += 8) {
            path(u, u, 0, 10, Blocks.CUT_SANDSTONE);
        }
        Block iron = Blocks.WAXED_OXIDIZED_COPPER;
        Block pane = Blocks.LIGHT_BLUE_STAINED_GLASS;
        // Los tres escalones de la nave larga
        int[][] tiers = {{1, 14, 62, 38, 0, 9}, {5, 18, 58, 34, 10, 17}, {9, 21, 54, 31, 18, 23}};
        for (int[] tier : tiers) {
            glasshouse(tier[0], tier[1], tier[2], tier[3], tier[4], tier[5], iron, pane);
        }
        vault(9, 54, 21, 31, 24, iron, pane, false);
        // La nave que la cruza, con un gran arco en cada punta
        glasshouse(22, 11, 41, 39, 0, 23, iron, pane);
        vault(22, 41, 11, 39, 24, iron, pane, true);
        // Lo que se ensena, que se ve por los cristales
        for (int u = 5; u < 60; u += 6) {
            if (u < 20 || u > 43) {
                Block[] stand = {Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.BLUE_WOOL, Blocks.ORANGE_WOOL, Blocks.LIME_WOOL};
                box(u, 0, 17, u + 3, 0, 20, Blocks.SPRUCE_PLANKS);
                box(u, 1, 17, u + 3, 2, 18, stand[u / 6 % stand.length]);
                box(u, 0, 30, u + 3, 0, 33, Blocks.SPRUCE_PLANKS);
                box(u, 1, 32, u + 3, 2, 33, stand[(u / 6 + 2) % stand.length]);
            }
        }
        box(31, 0, 24, 32, 9, 25, Blocks.OAK_LOG);
        for (int du = -4; du <= 5; du++) {
            for (int dv = -4; dv <= 5; dv++) {
                for (int y = 8; y < 15; y++) {
                    if (Math.hypot(Math.hypot(du - 0.5, dv - 0.5), (y - 11) * 1.2) < 4.6) {
                        leaf(31 + du, y, 24 + dv, Blocks.OAK_LEAVES);
                    }
                }
            }
        }
        // La puerta y la escalinata
        box(27, 0, 11, 36, 7, 11, Blocks.AIR);
        box(27, 0, 11, 27, 7, 11, Blocks.GOLD_BLOCK);
        box(36, 0, 11, 36, 7, 11, Blocks.GOLD_BLOCK);
        box(27, 8, 11, 36, 8, 11, Blocks.GOLD_BLOCK);
        steps(26, 37, 9, 1, QUARTZ);
        // Las banderas de la cumbrera
        Block[] flags = {Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.BLUE_WOOL, Blocks.LIME_WOOL};
        int flag = 0;
        for (int u : new int[] {10, 18, 45, 53}) {
            box(u, 29, 26, u, 35, 26, Blocks.IRON_BARS);
            box(u + 1, 33, 26, u + 3, 35, 26, flags[flag++ % flags.length]);
        }
        for (int v : new int[] {12, 38}) {
            box(31, 34, v, 31, 42, v, Blocks.IRON_BARS);
            box(32, 39, v, 36, 42, v, Blocks.WHITE_WOOL);
            box(33, 40, v, 35, 41, v, Blocks.RED_WOOL);
        }
        // Dos fuentes y los parterres
        for (int u : new int[] {12, 51}) {
            for (int du = -5; du <= 5; du++) {
                for (int dv = -3; dv <= 3; dv++) {
                    double away = Math.hypot(du / 1.5, dv);
                    if (away < 3.2) {
                        if (away > 2.5) {
                            set(u + du, 0, 5 + dv, QUARTZ);
                        } else {
                            water(u + du, 5 + dv, Blocks.LIGHT_BLUE_CONCRETE);
                        }
                    }
                }
            }
            box(u, 0, 5, u, 2, 5, QUARTZ);
            box(u - 1, 3, 4, u + 1, 3, 6, QUARTZ);
            set(u, 4, 5, Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
        for (int u : new int[] {1, 21, 40, 60}) {
            planter(u, 0, 2, u + 2, 8);
        }
        for (int u : new int[] {19, 25, 38, 44}) {
            lamp(u, 1);
        }
    }

    /** Un cuerpo de cristal con armazon, sin nada dentro. */
    private void glasshouse(int u0, int v0, int u1, int v1, int y0, int y1, Block frame, Block pane) {
        for (int u = u0; u <= u1; u++) {
            for (int v = v0; v <= v1; v++) {
                boolean side = u == u0 || u == u1;
                boolean face = v == v0 || v == v1;
                for (int y = y0; y <= y1; y++) {
                    if (side || face) {
                        int along = face ? u - u0 : v - v0;
                        set(u, y, v, side && face || along % 4 == 0 || y == y1 ? frame : (y - y0) % 5 == 4 ? WHITE : pane);
                    } else {
                        set(u, y, v, y == y1 ? along(u - u0, v - v0) ? frame : pane : Blocks.AIR);
                    }
                }
            }
        }
    }

    private static boolean along(int one, int other) {
        return one % 4 == 0 || other % 4 == 0 && one % 2 == 0;
    }

    /** Una boveda de canon. @param deep si va hacia el fondo, y no a lo largo de la calle */
    private void vault(int u0, int u1, int v0, int v1, int y0, Block frame, Block pane, boolean deep) {
        double half = ((deep ? u1 - u0 : v1 - v0) + 1) / 2.0;
        double center = deep ? (u0 + u1) / 2.0 : (v0 + v1) / 2.0;
        for (int u = u0; u <= u1; u++) {
            for (int v = v0; v <= v1; v++) {
                double away = Math.abs((deep ? u : v) - center) / half;
                double next = Math.min(1, away + 1 / half);
                int top = (int) Math.round(half * Math.sqrt(Math.max(0, 1 - away * away)));
                int low = Math.min(top, (int) Math.round(half * Math.sqrt(Math.max(0, 1 - next * next))));
                int run = deep ? v - v0 : u - u0;
                boolean end = run == 0 || run == (deep ? v1 - v0 : u1 - u0);
                for (int y = end ? 0 : low; y <= top; y++) {
                    boolean shell = y >= low;
                    set(u, y0 + y, v, shell ? run % 4 == 0 || end ? frame : pane : Math.floorMod((int) Math.round((deep ? u : v) - center), 4) == 0 ? frame : pane);
                }
            }
        }
    }

    // --- Parques ---

    /** Un arbol enorme, con sus raices, sus ramas y faroles colgando, en medio de un circulo de piedras. Mide 40 por 40. */
    private void ancientTree() {
        double centerU = 19.5;
        double centerV = 19.5;
        for (int u = 0; u < 40; u++) {
            for (int v = 0; v < 40; v++) {
                double away = Math.hypot(u - centerU, v - centerV);
                if (away > 12.5 && away < 15) {
                    water(u, v, Blocks.MOSS_BLOCK);
                } else if (away <= 12.5) {
                    set(u, -1, v, (u * 7 + v * 13) % 5 == 0 ? Blocks.PODZOL : Blocks.MOSS_BLOCK);
                } else if (away > 16.5 && away < 18.5) {
                    set(u, -1, v, Blocks.GRAVEL);
                }
            }
        }
        // El puente de la entrada
        box(18, -1, 0, 21, -1, 9, Blocks.STONE_BRICKS);
        for (int v = 4; v < 9; v++) {
            box(18, 0, v, 18, 0, v, Blocks.COBBLESTONE_WALL);
            box(21, 0, v, 21, 0, v, Blocks.COBBLESTONE_WALL);
        }
        // Las raices
        for (int root = 0; root < 9; root++) {
            double turn = root * 2 * Math.PI / 9 + 0.35;
            for (double far = 3; far < 12; far += 0.4) {
                double bend = turn + 0.05 * far * (root % 2 == 0 ? 1 : -1);
                int u = (int) Math.round(centerU + far * Math.cos(bend));
                int v = (int) Math.round(centerV + far * Math.sin(bend));
                int high = (int) Math.round(6 * Math.pow(1 - far / 12, 1.6));
                box(u, 0, v, u, high, v, Blocks.OAK_WOOD);
            }
        }
        // El tronco, que se retuerce
        for (int y = 0; y < 34; y++) {
            double radius = 3.3 + 3 * Math.pow(1 - Math.min(1, y / 16.0), 2) - (y > 24 ? (y - 24) * 0.12 : 0);
            double u = centerU + 1.3 * Math.sin(y * 0.16);
            double v = centerV + 1.1 * Math.cos(y * 0.13) - 1.1;
            for (int du = -7; du <= 7; du++) {
                for (int dv = -7; dv <= 7; dv++) {
                    double turn = Math.atan2(dv, du);
                    if (Math.hypot(du, dv) <= radius + 0.5 * Math.sin(turn * 5 + y * 0.2)) {
                        set((int) Math.round(u + du), y, (int) Math.round(v + dv), Math.floorMod(du * 3 + dv * 5 + y / 3, 11) == 0 ? Blocks.STRIPPED_OAK_WOOD : Blocks.OAK_WOOD);
                    }
                }
            }
        }
        box(18, 0, 14, 20, 4, 15, Blocks.AIR); // un hueco en el tronco, con luz dentro
        box(18, 0, 16, 20, 3, 16, Blocks.SHROOMLIGHT);
        // Las ramas, y una nube de hojas en cada punta
        double[][] clouds = {{0, 0, 47, 10.5}, {9.5, 2, 38, 8.2}, {-9.5, -1, 40, 8.4}, {2, 9.5, 39, 8.4}, {-2, -9.5, 37, 8.2}, {7, -8, 45, 7}, {-7, 8, 46, 7.2}, {8, 8, 34, 6.4}, {-8, -8, 33, 6.2}, {0, 1, 55, 7}};
        for (double[] cloud : clouds) {
            for (double part = 0; part <= 1; part += 0.04) {
                int u = (int) Math.round(centerU + cloud[0] * part);
                int v = (int) Math.round(centerV + cloud[1] * part);
                int y = (int) Math.round(24 + (cloud[2] - 24) * Math.pow(part, 0.8));
                box(u, y, v, u + (part < 0.6 ? 1 : 0), y + 1, v + (part < 0.6 ? 1 : 0), Blocks.OAK_WOOD);
            }
        }
        for (double[] cloud : clouds) {
            double r = cloud[3];
            for (int du = (int) -r; du <= r; du++) {
                for (int dv = (int) -r; dv <= r; dv++) {
                    for (int dy = (int) (-r * 0.55); dy <= r * 0.7; dy++) {
                        double away = Math.hypot(Math.hypot(du, dv), dy < 0 ? dy * 1.8 : dy * 1.4) / r;
                        int grain = Math.floorMod(du * 31 + dv * 17 + dy * 7 + (int) cloud[2], 9);
                        if (away < 0.93 + grain * 0.012 && away > 0.55) {
                            int u = (int) Math.round(centerU + cloud[0]) + du;
                            int v = (int) Math.round(centerV + cloud[1]) + dv;
                            leaf(u, (int) cloud[2] + dy, v, grain < 2 ? Blocks.FLOWERING_AZALEA_LEAVES : grain < 7 ? Blocks.AZALEA_LEAVES : Blocks.OAK_LEAVES);
                        }
                    }
                }
            }
        }
        // Faroles que cuelgan
        for (int[] at : new int[][] {{11, 13, 27}, {28, 12, 28}, {29, 26, 26}, {12, 28, 28}, {20, 8, 27}, {20, 31, 29}}) {
            box(at[0], at[2], at[1], at[0], at[2] + 6, at[1], Blocks.IRON_BARS);
            set(at[0], at[2] - 1, at[1], Blocks.SHROOMLIGHT);
        }
        // Un circulo de piedras
        for (int stone = 0; stone < 14; stone++) {
            double turn = (stone + 0.5) * Math.PI / 7;
            int u = (int) Math.round(centerU + 18.6 * Math.cos(turn));
            int v = (int) Math.round(centerV + 18.6 * Math.sin(turn));
            if (Math.abs(u - centerU) > 3 || v > 10) {
                box(u, 0, v, u, 2 + stone % 3, v, stone % 2 == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE);
            }
        }
        for (int[] corner : new int[][] {{1, 1}, {38, 1}, {1, 38}, {38, 38}}) {
            leaf(corner[0], 0, corner[1], Blocks.FLOWERING_AZALEA_LEAVES);
        }
    }

    // --- Electricidad ---

    /** Una torre coronada de luz entre anillos de espejos que le mandan el sol. Mide 56 por 56. */
    private void solarCrown() {
        double center = 27.5;
        for (int u = 0; u < 56; u++) {
            for (int v = 0; v < 56; v++) {
                double away = Math.hypot(u - center, v - center);
                set(u, -1, v, away < 9 ? Blocks.SMOOTH_STONE : (int) away % 6 == 4 || Math.abs(u - center) < 2 && v < 20 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.SMOOTH_SANDSTONE);
            }
        }
        // Los espejos, inclinados hacia la torre
        for (int ring = 0; ring < 3; ring++) {
            double radius = 13.5 + ring * 6;
            int count = 12 + ring * 7;
            for (int i = 0; i < count; i++) {
                double turn = (i + 0.5) * 2 * Math.PI / count + Math.PI / 2;
                double u = center + radius * Math.cos(turn);
                double v = center + radius * Math.sin(turn);
                if (Math.abs(u - center) < 4 && v < center) {
                    continue; // el paseo de la entrada
                }
                mirror((int) Math.round(u), (int) Math.round(v), Math.cos(turn), Math.sin(turn), 1 + ring);
            }
        }
        for (int[] corner : new int[][] {{5, 5}, {50, 5}, {5, 50}, {50, 50}}) {
            mirror(corner[0], corner[1], corner[0] < 28 ? -0.7 : 0.7, corner[1] < 28 ? -0.7 : 0.7, 4);
        }
        // La sala de turbinas, al pie
        round(center, 0, center, 8.4, 0, Blocks.LIGHT_GRAY_CONCRETE);
        for (int u = 19; u <= 36; u++) {
            for (int v = 19; v <= 36; v++) {
                double r = Math.hypot(u - center, v - center);
                if (r > 7.9) {
                    continue;
                }
                for (int y = 1; y < 7; y++) {
                    set(u, y, v, r < 6.8 ? Blocks.GRAY_TERRACOTTA : y == 3 || y == 4 ? Blocks.YELLOW_STAINED_GLASS : WHITE);
                }
                set(u, 7, v, r > 6.8 ? Blocks.GOLD_BLOCK : Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        box(26, 0, 18, 29, 4, 20, WHITE);
        box(27, 0, 18, 28, 3, 18, Blocks.YELLOW_STAINED_GLASS);
        // La torre, que se afina
        for (int y = 8; y < 58; y++) {
            double radius = 2.6 + 2.6 * Math.pow(1 - (y - 8) / 50.0, 1.7);
            for (int u = 21; u <= 34; u++) {
                for (int v = 21; v <= 34; v++) {
                    if (Math.hypot(u - center, v - center) <= radius) {
                        int part = Math.floorMod((int) Math.round(Math.atan2(v - center, u - center) * 4 / Math.PI), 2);
                        set(u, y, v, y % 12 == 7 ? Blocks.GOLD_BLOCK : part == 0 ? WHITE : QUARTZ);
                    }
                }
            }
        }
        // La corona: ocho puntas de oro alrededor de la luz
        round(center, 58, center, 5.4, 58, Blocks.GOLD_BLOCK);
        round(center, 59, center, 3.8, 66, Blocks.SHROOMLIGHT);
        for (int u = 22; u <= 33; u++) {
            for (int v = 22; v <= 33; v++) {
                double r = Math.hypot(u - center, v - center);
                if (r <= 5.2 && r > 4) {
                    int part = Math.floorMod((int) Math.round(Math.atan2(v - center, u - center) * 8 / Math.PI), 2);
                    for (int y = 59; y < (part == 0 ? 71 : 62); y++) {
                        set(u, y, v, part == 0 ? Blocks.GOLD_BLOCK : Blocks.YELLOW_STAINED_GLASS);
                    }
                }
            }
        }
        round(center, 67, center, 2.4, 68, Blocks.SEA_LANTERN);
        for (int u : new int[] {24, 31}) {
            for (int v = 1; v < 18; v += 5) {
                lamp(u, v);
            }
        }
    }

    /** Un espejo en su poste. @param du hacia donde queda la torre, al reves */
    private void mirror(int u, int v, double du, double dv, int high) {
        box(u, 0, v, u, high, v, Blocks.IRON_BLOCK);
        boolean alongU = Math.abs(du) > Math.abs(dv);
        int away = (int) Math.signum(alongU ? du : dv);
        for (int row = -1; row <= 1; row++) {
            for (int side = -1; side <= 1; side++) {
                int mu = u + (alongU ? row * away : side);
                int mv = v + (alongU ? side : row * away);
                if (mu >= 0 && mu < width && mv >= 0 && mv < depth) {
                    set(mu, high + 1 + row, mv, side == 0 && row == 0 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_BLUE_STAINED_GLASS);
                    set(mu, high + row, mv, Blocks.IRON_BLOCK);
                }
            }
        }
    }

    // --- Turismo ---

    /** Una noria de cuarenta y seis bloques, con sus cabinas de colores y una feria a los pies. Mide 48 por 24. */
    private void greatWheel() {
        for (int u = 0; u < 48; u++) {
            for (int v = 0; v < 24; v++) {
                set(u, -1, v, (u / 2 + v / 2) % 2 == 0 ? Blocks.POLISHED_DIORITE : Blocks.PINK_TERRACOTTA);
            }
        }
        double centerU = 23.5;
        int axle = 29;
        double radius = 21.5;
        Block[] paint = {Blocks.RED_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.PURPLE_CONCRETE, Blocks.MAGENTA_CONCRETE};
        // Las patas, en A, delante y detras
        for (int v : new int[] {9, 16}) {
            for (int y = 0; y <= axle; y++) {
                double spread = 11.5 * (1 - (double) y / axle);
                for (int side = -1; side <= 1; side += 2) {
                    int u = (int) Math.round(centerU + side * spread);
                    box(u - (side < 0 ? 1 : 0), y, v, u + (side < 0 ? 0 : 1), y, v, WHITE);
                }
                if (y == 12) {
                    box((int) (centerU - spread), y, v, (int) Math.ceil(centerU + spread), y, v, Blocks.LIGHT_GRAY_CONCRETE);
                }
            }
        }
        // Los dos aros y los radios
        for (int v : new int[] {11, 14}) {
            for (int step = 0; step < 360; step++) {
                double turn = Math.toRadians(step);
                set((int) Math.round(centerU + radius * Math.cos(turn)), (int) Math.round(axle + radius * Math.sin(turn)), v, step % 15 < 3 ? Blocks.SEA_LANTERN : WHITE);
                set((int) Math.round(centerU + (radius - 4) * Math.cos(turn)), (int) Math.round(axle + (radius - 4) * Math.sin(turn)), v, Blocks.PINK_CONCRETE);
            }
            for (int spoke = v == 11 ? 0 : 1; spoke < 16; spoke += 2) {
                double turn = spoke * Math.PI / 8;
                for (double far = 2; far < radius; far += 0.5) {
                    set((int) Math.round(centerU + far * Math.cos(turn)), (int) Math.round(axle + far * Math.sin(turn)), v, v == 11 ? WHITE : Blocks.PINK_CONCRETE);
                }
            }
        }
        // El eje
        for (int u = 21; u <= 26; u++) {
            for (int y = axle - 3; y <= axle + 3; y++) {
                if (Math.hypot(u - centerU, y - axle) < 3) {
                    box(u, y, 9, u, y, 16, Math.hypot(u - centerU, y - axle) < 1.6 ? Blocks.GOLD_BLOCK : Blocks.MAGENTA_CONCRETE);
                }
            }
        }
        // Las cabinas, que cuelgan del aro
        for (int cabin = 0; cabin < 16; cabin++) {
            double turn = (cabin + 0.5) * Math.PI / 8;
            int u = (int) Math.round(centerU + radius * Math.cos(turn));
            int y = (int) Math.round(axle + radius * Math.sin(turn)) - 1;
            Block color = paint[cabin % paint.length];
            box(u - 1, y - 3, 11, u + 1, y - 3, 14, color);
            box(u - 1, y - 2, 11, u + 1, y - 1, 14, Blocks.LIGHT_BLUE_STAINED_GLASS);
            box(u, y - 2, 12, u, y - 1, 13, Blocks.GRAY_TERRACOTTA);
            box(u - 1, y, 11, u + 1, y, 14, color);
        }
        // El embarcadero
        box(17, 0, 8, 30, 1, 17, Blocks.SMOOTH_STONE);
        steps(21, 26, 6, 2, Blocks.SMOOTH_STONE);
        // Las casetas de la feria
        for (int i = 0; i < 4; i++) {
            int u = new int[] {1, 7, 36, 42}[i];
            box(u, 0, 18, u + 4, 3, 22, WHITE);
            box(u + 1, 1, 18, u + 3, 2, 18, Blocks.YELLOW_STAINED_GLASS);
            awning(u, u + 4, 4, 16, 22, new Block[] {Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.PURPLE_WOOL, Blocks.GREEN_WOOL}[i]);
            box(u + 1, 5, 18, u + 3, 5, 21, new Block[] {Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.PURPLE_WOOL, Blocks.GREEN_WOOL}[i]);
        }
        // Un tiovivo
        round(6.5, 0, 6.5, 5.4, 0, Blocks.POLISHED_DIORITE);
        box(6, 1, 6, 7, 6, 7, Blocks.GOLD_BLOCK);
        for (int post = 0; post < 8; post++) {
            double turn = post * Math.PI / 4;
            int u = (int) Math.round(6.5 + 4.2 * Math.cos(turn));
            int v = (int) Math.round(6.5 + 4.2 * Math.sin(turn));
            box(u, 1, v, u, 4, v, Blocks.IRON_BARS);
            set(u, 2, v, paint[post]);
        }
        for (int step = 0; step < 4; step++) {
            round(6.5, 5 + step, 6.5, 5.4 - step * 1.5, 5 + step, step % 2 == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
        }
        // La taquilla y los globos
        box(38, 0, 3, 43, 3, 7, WHITE);
        box(39, 1, 3, 42, 2, 3, Blocks.YELLOW_STAINED_GLASS);
        hip(37, 2, 44, 8, 4, Blocks.PINK_CONCRETE, 3);
        for (int i = 0; i < 3; i++) {
            int u = 33 + i;
            box(33, 0, 4, 33, 5, 4, Blocks.IRON_BARS);
            box(u, 6 + i % 2, 4, u, 7 + i % 2, 4, paint[i * 2]);
        }
        for (int u : new int[] {14, 33}) {
            lamp(u, 1);
        }
    }
}
