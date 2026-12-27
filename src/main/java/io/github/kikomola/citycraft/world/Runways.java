package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingKind;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Los aeropuertos: la terminal da a la calle y la pista queda al fondo. Por donde van los aviones esta en {@code Planes}. */
final class Runways extends Yard {
    private static final Block TAR = Blocks.GRAY_CONCRETE;
    private static final Block APRON = Blocks.LIGHT_GRAY_CONCRETE;
    private static final Block PAINT = Blocks.WHITE_CONCRETE;
    private static final Block GUIDE = Blocks.YELLOW_CONCRETE;

    private Runways(Canvas canvas, Building building) {
        super(canvas, building);
    }

    static void paint(Canvas canvas, Building building) {
        Runways field = new Runways(canvas, building);
        if (building.kind() == BuildingKind.AIRPORT) {
            field.airport();
        } else {
            field.airfield();
        }
    }

    private void flat(int u0, int v0, int u1, int v1, Block block) {
        box(u0, -1, v0, u1, -1, v1, block);
    }

    /** Una pista a lo largo de todo el solar, con sus marcas y sus luces. @param middle por donde va su eje; @param half lo que mide a cada lado */
    private void runway(int middle, int half) {
        flat(2, middle - half, width - 3, middle + half, TAR);
        flat(2, middle - half, width - 3, middle - half, PAINT);
        flat(2, middle + half, width - 3, middle + half, PAINT);
        for (int u = 28; u < width - 30; u += 12) {
            flat(u, middle, u + 6, middle, PAINT);
        }
        for (int end = 0; end < 2; end++) {
            // Las teclas de piano y la zona de contacto
            int from = end == 0 ? 5 : width - 14;
            for (int v = middle - half + 2; v <= middle + half - 2; v += 2) {
                flat(from, v, from + 8, v, PAINT);
            }
            int touch = end == 0 ? 34 : width - 43;
            flat(touch, middle - 3, touch + 8, middle - 3, PAINT);
            flat(touch, middle + 3, touch + 8, middle + 3, PAINT);
        }
        for (int u = 4; u < width - 3; u += 12) {
            for (int side = -1; side <= 1; side += 2) {
                flat(u, middle + side * (half + 1), u, middle + side * (half + 1), Blocks.SEA_LANTERN);
            }
        }
        for (int v = middle - half + 1; v <= middle + half - 1; v += 3) {
            flat(1, v, 1, v, Blocks.REDSTONE_LAMP);
            flat(width - 2, v, width - 2, v, Blocks.REDSTONE_LAMP);
        }
    }

    /** La calle de rodaje, y sus dos salidas a la pista. */
    private void taxiway(int middle, int half, int runway, int edge) {
        flat(edge - half, middle - half, width - 1 - edge + half, middle + half, TAR);
        flat(edge, middle, width - 1 - edge, middle, GUIDE);
        for (int u : new int[] {edge, width - 1 - edge}) {
            flat(u - half, middle, u + half, runway, TAR);
            flat(u, middle, u, runway - half - 3, GUIDE);
            // Donde se espera antes de entrar en la pista
            flat(u - half, runway - half - 4, u + half, runway - half - 4, GUIDE);
        }
    }

    private void windsock(int u, int v) {
        box(u, 0, v, u, 5, v, PAINT);
        box(u + 1, 5, v, u + 1, 5, v, Blocks.ORANGE_CONCRETE);
        box(u + 2, 5, v, u + 2, 5, v, PAINT);
        box(u + 3, 5, v, u + 3, 5, v, Blocks.ORANGE_CONCRETE);
    }

    /** Un hangar en boveda, abierto hacia la pista. */
    private void hangar(int u0, int v0, int u1, int v1, int wall, Block roof) {
        int middle = (u0 + u1) / 2;
        double half = (u1 - u0) / 2.0;
        for (int u = u0; u <= u1; u++) {
            double off = (u - u0 - half) / (half + 0.5);
            int top = wall + (int) Math.round(half * 0.45 * Math.sqrt(1 - off * off));
            box(u, 0, v0, u, top, v0, Blocks.LIGHT_GRAY_CONCRETE);
            box(u, top, v0, u, top, v1, roof);
            box(u, top, v1, u, top, v1, PAINT);
        }
        box(u0, 0, v0, u0, wall, v1, Blocks.LIGHT_GRAY_CONCRETE);
        box(u1, 0, v0, u1, wall, v1, Blocks.LIGHT_GRAY_CONCRETE);
        flat(u0 + 1, v0 + 1, u1 - 1, v1, Blocks.SMOOTH_STONE);
        box(u0 + 1, 0, v1, u0 + 3, wall, v1, roof);
        box(u1 - 3, 0, v1, u1 - 1, wall, v1, roof);
        box(middle - 2, 0, v0 - 1, middle + 2, 2, v0 - 1, Blocks.IRON_BLOCK);
    }

    /** La torre de control. */
    private void tower(int u, int v, int height, Block band) {
        box(u, 0, v, u + 5, 3, v + 5, PAINT);
        box(u + 1, 4, v + 1, u + 4, height, v + 4, PAINT);
        box(u + 1, height - 4, v + 1, u + 4, height - 3, v + 4, band);
        box(u - 1, height + 1, v - 1, u + 6, height + 1, v + 6, Blocks.LIGHT_GRAY_CONCRETE);
        box(u, height + 2, v, u + 5, height + 4, v + 5, GLASS);
        for (int du : new int[] {0, 5}) {
            for (int dv : new int[] {0, 5}) {
                box(u + du, height + 2, v + dv, u + du, height + 4, v + dv, PAINT);
            }
        }
        box(u - 1, height + 5, v - 1, u + 6, height + 5, v + 6, PAINT);
        box(u + 2, height + 6, v + 2, u + 3, height + 8, v + 3, Blocks.GRAY_CONCRETE);
        set(u + 2, height + 9, v + 2, Blocks.REDSTONE_BLOCK);
    }

    /** Filas de coches. */
    private void parking(int u0, int v0, int u1, int salt) {
        flat(u0, v0, u1, v0 + 4, TAR);
        for (int u = u0 + 1; u + 2 < u1; u += 3) {
            flat(u - 1, v0, u - 1, v0 + 4, PAINT);
            if (Math.floorMod(u * 7 + salt + look, 4) != 0) {
                car(u, v0, TONES[Math.floorMod(u * 5 + salt + look, TONES.length)]);
            }
        }
    }

    /** Mide 256 por 96. */
    private void airport() {
        lawn();
        Block tone = pick(Blocks.CYAN_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.RED_CONCRETE, Blocks.ORANGE_CONCRETE);
        runway(86, 7);
        taxiway(68, 4, 86, 16);
        flat(50, 24, 205, 64, APRON);
        flat(6, 40, 49, 63, APRON);
        for (int u = 50; u < 206; u += 13) {
            flat(u, 24, u, 63, Blocks.SMOOTH_STONE);
        }
        // Donde aparca cada avion, y su pasarela
        for (int gate : new int[] {74, 110, 146, 182}) {
            flat(gate, 30, gate, 68, GUIDE);
            flat(gate - 3, 30, gate + 3, 30, GUIDE);
            box(gate + 3, 4, 24, gate + 5, 6, 33, PAINT);
            box(gate + 3, 5, 24, gate + 5, 5, 32, Blocks.LIGHT_BLUE_STAINED_GLASS);
            box(gate + 2, 4, 33, gate + 5, 6, 35, tone);
            box(gate + 4, 0, 34, gate + 4, 3, 34, Blocks.IRON_BLOCK);
            box(gate + 4, 0, 27, gate + 4, 3, 27, Blocks.IRON_BLOCK);
            // Los carros de las maletas
            box(gate - 8, 0, 36, gate - 7, 0, 37, tone);
            box(gate - 8, 0, 39, gate - 7, 1, 40, Blocks.BROWN_CONCRETE);
            box(gate - 8, 0, 42, gate - 7, 1, 43, Blocks.GREEN_CONCRETE);
        }
        // La acera, la via de llegada y el aparcamiento
        flat(44, 0, 211, 9, Blocks.SMOOTH_STONE);
        flat(44, 6, 211, 8, TAR);
        for (int u = 46; u < 210; u += 6) {
            flat(u, 7, u + 2, 7, PAINT);
        }
        parking(46, 0, 118, 1);
        parking(138, 0, 210, 5);
        flat(119, 0, 137, 5, Blocks.POLISHED_ANDESITE);
        for (int u : new int[] {122, 134}) {
            tree(u, 2, 4);
        }
        for (int u = 56; u < 206; u += 18) {
            lamp(u, 9);
        }
        // La terminal: un vestibulo alto en medio y dos alas, todo de cristal bajo un tejado en ola
        for (int u = 58; u <= 197; u++) {
            boolean middle = u >= 108 && u <= 147;
            int top = middle ? 13 + (int) Math.round(3 * Math.sin((u - 108) * Math.PI / 39)) : 8 + (int) Math.round(1.6 * Math.sin((u - 58) * Math.PI / 12.5));
            boolean rib = u % 6 == 4 || u == 58 || u == 197;
            int front = middle ? 10 : 11;
            box(u, 0, front, u, top - 1, front, rib ? PAINT : GLASS);
            box(u, 0, 23, u, top - 1, 23, rib ? PAINT : GLASS);
            box(u, 4, front, u, 4, front, PAINT);
            box(u, 4, 23, u, 4, 23, PAINT);
            box(u, 0, front + 1, u, top - 1, front + 1, Blocks.GRAY_TERRACOTTA);
            box(u, 0, 22, u, top - 1, 22, Blocks.GRAY_TERRACOTTA);
            box(u, top, front - 2, u, top, 25, PAINT);
            box(u, top, front - 2, u, top, front - 2, tone);
            box(u, top, 25, u, top, 25, tone);
        }
        for (int u : new int[] {58, 197}) {
            box(u, 0, 11, u, 7, 23, PAINT);
        }
        for (int u : new int[] {108, 147}) {
            box(u, 8, 10, u, 12, 23, PAINT);
        }
        for (int u = 114; u < 144; u += 7) {
            box(u, 0, 10, u + 2, 2, 10, Blocks.BLACK_STAINED_GLASS);
        }
        box(118, 9, 9, 137, 11, 9, tone);
        box(120, 10, 9, 135, 10, 9, PAINT);
        for (int u = 64; u < 194; u += 11) {
            box(u, 10, 15, u + 3, 10, 17, u >= 104 && u <= 150 ? Blocks.AIR : Blocks.IRON_BLOCK);
        }
        // La torre, los hangares, el combustible y los bomberos
        tower(216, 14, 30, tone);
        hangar(8, 8, 42, 39, 7, Blocks.LIGHT_BLUE_TERRACOTTA);
        for (int i = 0; i < 3; i++) {
            tank(230.5 + i * 8, 34, 3, 0, 6, PAINT, tone);
        }
        hall(214, 40, 236, 52, 5, Blocks.RED_CONCRETE, PAINT, APRON);
        for (int u = 216; u < 234; u += 6) {
            gate(u, u + 3, 52, 4);
        }
        flat(212, 53, 240, 63, APRON);
        windsock(246, 52);
        rim(0, 0, 0, width - 1, depth - 1, Blocks.IRON_BARS);
        box(44, 0, 0, 211, 0, 0, Blocks.AIR);
        for (int[] tree : new int[][] {{10, 4}, {24, 3}, {38, 4}, {226, 6}, {240, 5}, {250, 14}, {250, 40}}) {
            tree(tree[0], tree[1], 4);
        }
    }

    /** Mide 160 por 64. */
    private void airfield() {
        lawn();
        Block tone = pick(Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE);
        runway(56, 5);
        taxiway(41, 3, 56, 10);
        flat(46, 14, 113, 38, APRON);
        flat(6, 27, 45, 38, APRON);
        for (int gate : new int[] {68, 92}) {
            flat(gate, 17, gate, 41, GUIDE);
            flat(gate - 2, 17, gate + 2, 17, GUIDE);
        }
        // La terminal, pequena, con su terraza
        flat(46, 0, 113, 4, Blocks.SMOOTH_STONE);
        parking(48, 0, 66, 2);
        parking(94, 0, 112, 3);
        hall(56, 5, 104, 12, 5, PAINT, tone, APRON);
        box(72, 0, 5, 88, 6, 5, PAINT);
        for (int u = 74; u < 87; u += 5) {
            box(u, 0, 5, u + 2, 3, 5, GLASS);
        }
        box(70, 5, 3, 90, 5, 4, tone);
        box(76, 6, 5, 84, 7, 5, tone);
        rim(57, 6, 6, 103, 11, Blocks.IRON_BARS);
        tower(108, 6, 13, tone);
        hangar(8, 6, 24, 25, 4, tone);
        hangar(28, 6, 44, 25, 4, tone);
        for (int i = 0; i < 2; i++) {
            tank(124.5 + i * 7, 9, 2.4, 0, 4, PAINT, tone);
        }
        hall(120, 18, 134, 26, 4, Blocks.RED_CONCRETE, PAINT, APRON);
        gate(122, 125, 26, 3);
        gate(128, 131, 26, 3);
        flat(118, 27, 136, 38, APRON);
        windsock(146, 29);
        rim(0, 0, 0, width - 1, depth - 1, Blocks.OAK_FENCE);
        box(46, 0, 0, 113, 0, 0, Blocks.AIR);
        for (int[] tree : new int[][] {{4, 3}, {26, 2}, {142, 6}, {152, 12}, {152, 22}}) {
            tree(tree[0], tree[1], 3);
        }
    }
}
