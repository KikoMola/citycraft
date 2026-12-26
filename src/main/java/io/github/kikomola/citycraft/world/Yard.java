package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Las piezas de todo lo que fabrica o guarda algo: naves, tanques, cintas, gruas, chimeneas y camiones. */
abstract class Yard extends Plan {
    static final Block[] TONES = {Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.WHITE_CONCRETE};

    Yard(Canvas canvas, Building building) {
        super(canvas, building);
    }

    // --- Lo que hay por el suelo ---

    /** Un camion aparcado hacia el fondo. Mide 3 por 6. */
    final void truck(int u, int v, Block tone) {
        truck(u, v, tone, Blocks.WHITE_CONCRETE);
    }

    /** @param load lo que lleva detras */
    final void truck(int u, int v, Block tone, Block load) {
        box(u, 0, v, u + 2, 0, v + 5, Blocks.BLACK_CONCRETE);
        box(u, 1, v + 2, u + 2, load == Blocks.WHITE_CONCRETE ? 3 : 2, v + 5, load);
        box(u, 1, v, u + 2, 2, v + 1, tone);
        box(u, 2, v, u + 2, 2, v, Blocks.GRAY_STAINED_GLASS);
    }

    /** Un coche. Mide 2 por 4. */
    final void car(int u, int v, Block tone) {
        box(u, 0, v, u + 1, 0, v + 3, tone);
        box(u, 1, v + 1, u + 1, 1, v + 2, Blocks.GRAY_STAINED_GLASS);
    }

    /** Un monton de algo suelto. */
    final void heap(double u, double v, double radius, int height, Block block) {
        for (int y = 0; y < height; y++) {
            round(u, y, v, radius * (1 - y / (double) height), y, block);
        }
    }

    /** Troncos apilados, con el corte hacia la calle. */
    final void logs(int u0, int v0, int u1, int v1, int rows) {
        for (int row = 0; row < rows && u0 + row <= u1 - row; row++) {
            box(u0 + row, row, v0, u1 - row, row, v1, row % 2 == 0 ? Blocks.OAK_WOOD : Blocks.SPRUCE_WOOD);
            box(u0 + row, row, v0, u1 - row, row, v0, Blocks.STRIPPED_OAK_WOOD);
        }
    }

    /** Agua de verdad, con su fondo. */
    final void water(int u0, int v0, int u1, int v1, Block bed) {
        box(u0, -2, v0, u1, -2, v1, bed);
        box(u0, -1, v0, u1, -1, v1, Blocks.WATER);
    }

    /** Un pino. */
    final void pine(int u, int v, int height) {
        box(u, 0, v, u, height - 1, v, Blocks.SPRUCE_LOG);
        for (int y = 1; y <= height; y++) {
            int wide = y == height ? 0 : (height - y) % 2 == 0 ? 1 : height > 5 ? 2 : 1;
            for (int du = -wide; du <= wide; du++) {
                for (int dv = -wide; dv <= wide; dv++) {
                    if (Math.abs(du) + Math.abs(dv) <= wide + (wide > 1 ? 1 : 0)) {
                        leaf(u + du, y, v + dv, Blocks.SPRUCE_LEAVES);
                    }
                }
            }
        }
    }

    final void fence(int u0, int v0, int u1, int v1) {
        rim(u0, 0, v0, u1, v1, Blocks.OAK_FENCE);
    }

    // --- Naves ---

    final void gate(int u0, int u1, int v, int height) {
        box(u0, 0, v, u1, height - 1, v, Blocks.IRON_BLOCK);
        for (int y = 1; y < height; y += 2) {
            box(u0, y, v, u1, y, v, Blocks.LIGHT_GRAY_CONCRETE);
        }
    }

    /** Muelles de carga: puertas en fila con su tope negro. */
    final void docks(int u0, int count, int v, Block tone) {
        for (int i = 0; i < count; i++) {
            gate(u0 + i * 4, u0 + i * 4 + 2, v, 3);
            box(u0 + i * 4, 3, v, u0 + i * 4 + 2, 3, v, tone);
        }
    }

    /** Una nave cerrada con una fila de cristal arriba y su azotea. */
    final void hall(int u0, int v0, int u1, int v1, int height, Block wall, Block band, Block roof) {
        skin(u0, 0, v0, u1, height - 1, v1, (along, y, last) -> y == height - 1 || y == 0 ? band : y == height - 2 && along % 3 != 0 && along < last ? GLASS : wall);
        box(u0, height, v0, u1, height, v1, roof);
    }

    /** Un tejadillo sobre postes, abierto por los lados. */
    final void shed(int u0, int v0, int u1, int v1, int height, Block post, Block roof, boolean deep) {
        for (int u = u0 + 1; u < u1; u += Math.max(1, (u1 - u0 - 2) / Math.max(1, (u1 - u0) / 5))) {
            box(u, 0, v0 + 1, u, height - 1, v0 + 1, post);
            box(u, 0, v1 - 1, u, height - 1, v1 - 1, post);
        }
        if (deep) {
            gableDeep(u0, v0, u1, v1, height, roof, post);
        } else {
            gableWide(u0, v0, u1, v1, height, roof, post);
        }
    }

    /** Un tejado en dientes de sierra, con el cristal hacia un lado. */
    final void sawtooth(int u0, int v0, int u1, int v1, int y, Block roof) {
        box(u0, y, v0, u1, y, v1, roof);
        for (int u = u0; u + 3 <= u1; u += 4) {
            box(u, y + 1, v0, u, y + 3, v1, GLASS);
            box(u, y + 3, v0, u + 1, y + 3, v1, roof);
            box(u + 1, y + 1, v0, u + 1, y + 2, v1, roof);
            box(u + 2, y + 1, v0, u + 2, y + 2, v1, roof);
            box(u + 3, y + 1, v0, u + 3, y + 1, v1, roof);
        }
    }

    /** Una boveda a lo largo de la calle. */
    final void vault(int u0, int v0, int u1, int v1, int y, Block roof, Block end) {
        double half = (v1 - v0) / 2.0;
        for (int v = v0; v <= v1; v++) {
            double off = (v - v0 - half) / (half + 0.5);
            int rise = (int) Math.round(half * 0.62 * Math.sqrt(1 - off * off));
            box(u0, y, v, u0, y + rise, v, end);
            box(u1, y, v, u1, y + rise, v, end);
            box(u0 + 1, y + rise, v, u1 - 1, y + rise, v, roof);
            int next = v == v0 || v == v1 ? y : y + rise - 2;
            box(u0 + 1, next, v, u1 - 1, y + rise, v, roof);
        }
    }

    // --- Aparatos ---

    /** Una chimenea con sus franjas. */
    final void stack(int u, int v, int height, Block block) {
        box(u, 0, v, u + 2, height, v + 2, block);
        box(u, height - 4, v, u + 2, height - 3, v + 2, Blocks.WHITE_CONCRETE);
        box(u, height - 2, v, u + 2, height - 1, v + 2, Blocks.RED_CONCRETE);
        set(u + 1, height, v + 1, Blocks.BLACK_CONCRETE);
    }

    /** Un tubo fino. */
    final void pipe(int u, int v, int height, Block block) {
        box(u, 0, v, u, height, v, block);
        set(u, height, v, Blocks.BLACK_CONCRETE);
    }

    /** Un tanque o un silo, con una franja y su tapa. */
    final void tank(double u, double v, double radius, int y0, int y1, Block wall, Block band) {
        round(u, y0, v, radius, y1, wall);
        round(u, y1 - 1, v, radius, y1 - 1, band);
        round(u, y1 + 1, v, radius - 1, y1 + 1, Blocks.LIGHT_GRAY_CONCRETE);
    }

    /** Un silo con su tolva, sobre patas. */
    final void hopper(double u, double v, double radius, int y0, int y1, Block wall, Block band, Block legs) {
        int far = (int) Math.floor(radius * 0.8);
        for (int du = -1; du <= 1; du += 2) {
            for (int dv = -1; dv <= 1; dv += 2) {
                box((int) Math.round(u + du * far), 0, (int) Math.round(v + dv * far), (int) Math.round(u + du * far), y0, (int) Math.round(v + dv * far), legs);
            }
        }
        round(u, y0 - 1, v, radius - 1, y0 - 1, Blocks.IRON_BLOCK);
        tank(u, v, radius, y0, y1, wall, band);
    }

    /** Una esfera sobre patas. */
    final void ball(double u, int y, double v, double radius, Block block, Block band) {
        int tall = (int) Math.round(radius * 2);
        int far = (int) Math.floor(radius * 0.7);
        for (int du = -1; du <= 1; du += 2) {
            for (int dv = -1; dv <= 1; dv += 2) {
                box((int) Math.round(u + du * far), 0, (int) Math.round(v + dv * far), (int) Math.round(u + du * far), y + tall / 3, (int) Math.round(v + dv * far), Blocks.IRON_BLOCK);
            }
        }
        for (int i = 0; i <= tall; i++) {
            double off = i - radius;
            round(u, y + i, v, Math.sqrt(Math.max(0.4, radius * radius - off * off)), y + i, i == tall / 2 ? band : block);
        }
    }

    /** Una cinta que sube, con sus postes. Es de dos bloques de ancho. */
    final void belt(int u0, int y0, int u1, int y1, int v, Block frame) {
        int step = u1 > u0 ? 1 : -1;
        int far = Math.abs(u1 - u0);
        for (int i = 0; i <= far; i++) {
            int y = y0 + (y1 - y0) * i / Math.max(1, far);
            box(u0 + i * step, y, v, u0 + i * step, y + 1, v + 1, i % 2 == 0 ? frame : Blocks.LIGHT_GRAY_CONCRETE);
            if (i % 4 == 2 && y > 0) {
                box(u0 + i * step, 0, v, u0 + i * step, y - 1, v, Blocks.IRON_BLOCK);
            }
        }
    }

    /** Una grua portico que cruza el solar hacia el fondo. */
    final void gantry(int u, int wide, int v0, int v1, int height, Block tone) {
        for (int v : new int[] {v0, v1}) {
            box(u, 0, v, u, height, v, tone);
            box(u + wide, 0, v, u + wide, height, v, tone);
        }
        box(u, height + 1, v0 - 1, u, height + 1, v1, tone);
        box(u + wide, height + 1, v0 - 1, u + wide, height + 1, v1, tone);
        int middle = (v0 + v1) / 2;
        box(u, height + 1, middle, u + wide, height + 2, middle + 1, Blocks.GRAY_CONCRETE);
        box(u + wide / 2, height - 3, middle, u + wide / 2, height, middle, Blocks.CHAIN);
    }

    /** Un puente de tuberias a lo largo de la calle, una de cada color. */
    final void pipes(int u0, int u1, int y, int v, Block... tones) {
        for (int i = 0; i < tones.length; i++) {
            box(u0, y, v + i, u1, y, v + i, tones[i]);
        }
        for (int u = u0 + 1; u < u1; u += 5) {
            box(u, 0, v, u, y - 1, v, Blocks.IRON_BLOCK);
            box(u, 0, v + tones.length - 1, u, y - 1, v + tones.length - 1, Blocks.IRON_BLOCK);
        }
    }

    /** Una torre de celosia que se estrecha. */
    final void lattice(int u, int v, int half, int height, Block block) {
        for (int y = 0; y <= height; y++) {
            int in = half - half * y / (height + 1);
            for (int du = -1; du <= 1; du += 2) {
                for (int dv = -1; dv <= 1; dv += 2) {
                    set(u + du * in, y, v + dv * in, block);
                }
            }
            if (y % 4 == 3) {
                rim(u - in, y, v - in, u + in, v + in, block);
            }
        }
    }

    /** Una caseta con ventanas. */
    final void office(int u0, int v0, int u1, int v1, int height, Block wall, Block roof) {
        skin(u0, 0, v0, u1, height - 1, v1, holes(wall, GLASS, 3, 2));
        box(u0, height, v0, u1, height, v1, roof);
        box((u0 + u1) / 2, 0, v0, (u0 + u1) / 2, 1, v0, Blocks.DARK_OAK_PLANKS);
    }

    /** Pales con cajas. */
    final void crates(int u0, int v0, int count, Block... kinds) {
        for (int i = 0; i < count; i++) {
            box(u0 + i * 3, 0, v0, u0 + i * 3 + 1, Math.floorMod(i * 5 + look, 2), v0 + 1, kinds[i % kinds.length]);
        }
    }

    /** Una lampara en su poste. */
    final void lamp(int u, int v) {
        box(u, 0, v, u, 3, v, Blocks.POLISHED_BLACKSTONE_WALL);
        set(u, 4, v, Blocks.SEA_LANTERN);
    }
}
