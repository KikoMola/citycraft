package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingKind;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Los muelles de los barcos. El agua queda al fondo del solar, y la fachada mira a la calle. */
final class Quays extends Yard {
    private Quays(Canvas canvas, Building building) {
        super(canvas, building);
    }

    static void paint(Canvas canvas, Building building) {
        Quays quays = new Quays(canvas, building);
        if (building.kind() == BuildingKind.CARGO_PORT) {
            quays.port();
        } else {
            quays.pier();
        }
    }

    /** El borde de piedra, con sus norays. */
    private void edge(int apart) {
        box(0, -1, depth - 2, width - 1, -1, depth - 1, Blocks.STONE_BRICKS);
        for (int u = apart / 2; u < width; u += apart) {
            set(u, 0, depth - 1, Blocks.POLISHED_BLACKSTONE_WALL);
        }
    }

    /** Mide 24 por 16: la taquilla, la marquesina y la pasarela del ferry. */
    private void pier() {
        ground(Blocks.SMOOTH_STONE);
        box(0, -1, 7, width - 1, -1, depth - 3, Blocks.SPRUCE_PLANKS);
        edge(6);
        Block tone = pick(Blocks.BLUE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.RED_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE);
        // La taquilla, con su torre del reloj
        skin(1, 0, 2, 8, 3, 6, (along, y, last) -> y == 0 || along == 0 || along == last ? Blocks.QUARTZ_BLOCK : y == 1 || y == 2 ? along % 3 == 0 ? Blocks.WHITE_CONCRETE : GLASS : Blocks.WHITE_CONCRETE);
        box(4, 0, 2, 5, 1, 2, Blocks.DARK_OAK_PLANKS);
        hip(0, 1, 9, 7, 4, tone, 2);
        box(6, 4, 3, 8, 8, 5, Blocks.WHITE_CONCRETE);
        box(7, 7, 2, 7, 7, 2, Blocks.SEA_LANTERN);
        hip(5, 2, 9, 6, 9, tone, 2);
        // La marquesina, de cara al agua
        for (int u = 11; u <= 22; u += 11) {
            box(u, 0, 8, u, 3, 8, Blocks.GRAY_CONCRETE);
            box(u, 0, 11, u, 3, 11, Blocks.GRAY_CONCRETE);
        }
        box(12, 0, 8, 21, 2, 8, Blocks.LIGHT_BLUE_STAINED_GLASS);
        box(10, 4, 7, 23, 4, 12, tone);
        box(10, 4, 12, 23, 4, 12, Blocks.WHITE_CONCRETE);
        box(13, 0, 9, 15, 0, 9, Blocks.SPRUCE_PLANKS);
        box(18, 0, 9, 20, 0, 9, Blocks.SPRUCE_PLANKS);
        set(16, 3, 10, Blocks.SEA_LANTERN);
        // La pasarela
        box(9, 0, 13, 9, 1, 15, Blocks.WHITE_CONCRETE);
        box(14, 0, 13, 14, 1, 15, Blocks.WHITE_CONCRETE);
        box(10, -1, 13, 13, -1, 15, Blocks.YELLOW_TERRACOTTA);
        // El mastil, las jardineras y las farolas
        box(1, 0, 13, 1, 9, 13, Blocks.WHITE_CONCRETE);
        box(2, 8, 13, 4, 9, 13, tone);
        planter(12, 0, 2, 15, 3);
        planter(18, 0, 2, 21, 3);
        lamp(11, 5);
        lamp(22, 5);
        lamp(5, 13);
    }

    /** Mide 48 por 32: las naves, la campa de contenedores y dos gruas con el brazo en alto. */
    private void port() {
        ground(Blocks.LIGHT_GRAY_CONCRETE);
        box(0, -1, 0, width - 1, -1, 5, Blocks.GRAY_CONCRETE);
        box(0, -1, 13, width - 1, -1, 14, Blocks.GRAY_CONCRETE);
        edge(8);
        Block tone = TONES[look % TONES.length];
        hall(2, 6, 20, 12, 6, Blocks.WHITE_CONCRETE, tone, Blocks.LIGHT_GRAY_CONCRETE);
        docks(4, 4, 6, tone);
        truck(8, 0, TONES[(look + 3) % TONES.length]);
        truck(34, 7, TONES[(look + 5) % TONES.length], Blocks.BLUE_CONCRETE);
        office(25, 6, 31, 11, 7, Blocks.BRICKS, Blocks.GRAY_CONCRETE);
        tank(42.5, 8, 3, 0, 7, Blocks.WHITE_CONCRETE, tone);
        for (int u = 24; u < 33; u += 3) {
            car(u, 1, TONES[(look + u) % TONES.length]);
        }
        // Los contenedores
        for (int row = 0; row < 3; row++) {
            for (int i = 0; i < 6; i++) {
                int high = Math.floorMod(i * 7 + row * 5 + look, 4);
                for (int y = 0; y < high; y++) {
                    Block paint = TONES[Math.floorMod(i * 3 + row + y * 2 + look, TONES.length)];
                    box(2 + i * 7 + i / 3, y * 2, 15 + row * 3, 7 + i * 7 + i / 3, y * 2 + 1, 16 + row * 3, paint);
                    box(2 + i * 7 + i / 3, y * 2, 15 + row * 3, 2 + i * 7 + i / 3, y * 2 + 1, 16 + row * 3, Blocks.LIGHT_GRAY_CONCRETE);
                }
            }
        }
        crane(8, Blocks.RED_CONCRETE);
        crane(32, Blocks.RED_CONCRETE);
        lamp(1, 14);
        lamp(23, 14);
        lamp(46, 14);
    }

    /** Una grua de puerto, con las patas a los dos lados de sus carriles. */
    private void crane(int u, Block paint) {
        box(u - 1, -1, 24, u + 9, -1, 24, Blocks.IRON_BLOCK);
        box(u - 1, -1, 29, u + 9, -1, 29, Blocks.IRON_BLOCK);
        for (int leg : new int[] {u, u + 7}) {
            box(leg, 0, 24, leg, 15, 24, paint);
            box(leg, 0, 29, leg, 15, 29, paint);
            box(leg, 7, 24, leg, 7, 29, paint);
            box(leg, 15, 20, leg, 15, 30, paint);
        }
        box(u, 7, 24, u + 7, 7, 24, paint);
        box(u, 15, 24, u + 7, 15, 24, paint);
        box(u, 15, 29, u + 7, 15, 29, paint);
        // La sala de maquinas, detras, y la cabina colgada
        box(u + 1, 16, 20, u + 6, 18, 23, Blocks.WHITE_CONCRETE);
        box(u + 2, 13, 27, u + 3, 14, 28, Blocks.GRAY_STAINED_GLASS);
        // El brazo levantado
        for (int i = 0; i < 12; i++) {
            box(u + 3, 16 + i, 30 - i / 6, u + 4, 16 + i, 30 - i / 6, paint);
        }
        box(u + 3, 15, 28, u + 4, 24, 28, Blocks.WHITE_CONCRETE);
        box(u + 3, 9, 27, u + 3, 12, 27, Blocks.CHAIN);
    }
}
