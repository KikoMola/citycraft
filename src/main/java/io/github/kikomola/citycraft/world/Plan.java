package io.github.kikomola.citycraft.world;

import java.util.function.IntUnaryOperator;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Un solar con las piezas que comparten los edificios de las zonas: tejados, fachadas, terrazas y jardines. */
abstract class Plan extends Lot {
    static final Block GLASS = Blocks.LIGHT_BLUE_STAINED_GLASS;
    static final Block DARK_GLASS = Blocks.BLUE_STAINED_GLASS;

    /** Un numero de 0 a 3 que sale del sitio, para que dos iguales no sean del mismo color. */
    final int look;
    final int grade;

    Plan(Canvas canvas, Building building) {
        super(canvas, building);
        this.grade = building.grade();
        this.look = Math.floorMod(building.x() * 7 + building.z() * 13, 4);
    }

    final Block pick(Block... blocks) {
        return blocks[look % blocks.length];
    }

    // --- Suelo ---

    final void ground(Block block) {
        box(0, -1, 0, width - 1, -1, depth - 1, block);
    }

    final void lawn() {
        ground(Blocks.GRASS_BLOCK);
    }

    final void path(int u0, int u1, int v0, int v1, Block block) {
        box(u0, -1, v0, u1, -1, v1, block);
    }

    /** Setos a los lados y al fondo. @param from desde que fondo */
    final void hedges(int from) {
        low(0, from, 0, depth - 1);
        low(width - 1, from, width - 1, depth - 1);
        low(1, depth - 1, width - 2, depth - 1);
    }

    final void pool(int u0, int v0, int u1, int v1) {
        box(u0, -1, v0, u1, -1, v1, Blocks.SMOOTH_QUARTZ);
        box(u0 + 1, -1, v0 + 1, u1 - 1, -1, v1 - 1, Blocks.LIGHT_BLUE_CONCRETE);
        box(u0, 0, v0, u1, 0, v1, Blocks.AIR);
    }

    final void flowers(int u0, int v0, int u1, int v1) {
        for (int u = u0; u <= u1; u++) {
            for (int v = v0; v <= v1; v++) {
                leaf(u, 0, v, Blocks.FLOWERING_AZALEA_LEAVES);
            }
        }
    }

    /** Setos y flores mezclados, a la altura que sea. */
    final void planter(int u0, int y, int v0, int u1, int v1) {
        for (int u = u0; u <= u1; u++) {
            for (int v = v0; v <= v1; v++) {
                leaf(u, y, v, (u + v) % 2 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES);
            }
        }
    }

    // --- Fachadas ---

    /** Que bloque va en cada sitio de una fachada. */
    interface Skin {
        /**
         * @param along lo que se lleva andado por la pared, desde su esquina
         * @param y     la altura desde donde empieza
         * @param last  la ultima posicion de esa pared
         */
        Block at(int along, int y, int last);
    }

    /** Cuatro paredes con el dibujo que se diga, y por dentro un fondo oscuro para que no se vea hueco. */
    final void skin(int u0, int y0, int v0, int u1, int y1, int v1, Skin skin) {
        for (int y = y0; y <= y1; y++) {
            for (int u = u0; u <= u1; u++) {
                for (int v = v0; v <= v1; v++) {
                    boolean side = u == u0 || u == u1;
                    boolean face = v == v0 || v == v1;
                    if (side || face) {
                        // Las esquinas son de la fachada, y asi casan las dos paredes.
                        set(u, y, v, face ? skin.at(u - u0, y - y0, u1 - u0) : skin.at(v - v0, y - y0, v1 - v0));
                    } else if (u == u0 + 1 || u == u1 - 1 || v == v0 + 1 || v == v1 - 1) {
                        set(u, y, v, Blocks.GRAY_TERRACOTTA);
                    }
                }
            }
        }
    }

    /** Ventanas en fila: un cristal corrido en cada planta. */
    static Skin bands(Block wall, Block glass, int floor) {
        return (along, y, last) -> along > 0 && along < last && y % floor > 0 && y % floor < (floor > 3 ? floor - 1 : floor) ? glass : wall;
    }

    /** Pilares de arriba abajo con cristal entre ellos. */
    static Skin ribs(Block rib, Block glass, Block slab, int gap, int floor) {
        return (along, y, last) -> along == 0 || along == last || along % gap == 0 ? rib : y % floor == floor - 1 ? slab : glass;
    }

    /** Ventanas sueltas. */
    static Skin holes(Block wall, Block glass, int floor, int gap) {
        return (along, y, last) -> along > 0 && along < last && y % floor > 0 && y % floor < (floor > 3 ? floor - 1 : floor) && along % (gap + 1) != 0 ? glass : wall;
    }

    final void door(int u0, int u1, int v, Block block) {
        box(u0, 0, v, u1, 1, v, block);
    }

    /** Un toldo a rayas. */
    final void awning(int u0, int u1, int y, int v0, int v1, Block color) {
        for (int u = u0; u <= u1; u++) {
            box(u, y, v0, u, y, v1, (u - u0) % 2 == 0 ? color : Blocks.WHITE_WOOL);
        }
    }

    /** Un balcon: el suelo y su barandilla. */
    final void balcony(int u0, int u1, int y, int v0, int v1, Block floor, Block rail) {
        box(u0, y, v0, u1, y, v1, floor);
        box(u0, y + 1, v0, u1, y + 1, v0, rail);
        box(u0, y + 1, v0, u0, y + 1, v1, rail);
        box(u1, y + 1, v0, u1, y + 1, v1, rail);
    }

    // --- Tejados ---

    /** Azotea con su borde. */
    final void flat(int u0, int v0, int u1, int v1, int y, Block floor, Block rim) {
        box(u0, y, v0, u1, y, v1, floor);
        rim(u0, y + 1, v0, u1, v1, rim);
    }

    /** A dos aguas con la cumbrera hacia el fondo: el pinon da a la calle. @param wall lo que cierra los pinones */
    final void gableDeep(int u0, int v0, int u1, int v1, int y, Block roof, Block wall) {
        int half = (u1 - u0 + 1) / 2;
        for (int step = 0; step < half + (u1 - u0 + 1) % 2; step++) {
            box(u0 + step, y + step, v0, u0 + step, y + step, v1, roof);
            box(u1 - step, y + step, v0, u1 - step, y + step, v1, roof);
            if (u0 + step + 1 <= u1 - step - 1) {
                box(u0 + step + 1, y + step, v0 + 1, u1 - step - 1, y + step, v0 + 1, wall);
                box(u0 + step + 1, y + step, v1 - 1, u1 - step - 1, y + step, v1 - 1, wall);
            }
        }
    }

    /** A dos aguas con la cumbrera a lo largo de la calle. */
    final void gableWide(int u0, int v0, int u1, int v1, int y, Block roof, Block wall) {
        int half = (v1 - v0 + 1) / 2;
        for (int step = 0; step < half + (v1 - v0 + 1) % 2; step++) {
            box(u0, y + step, v0 + step, u1, y + step, v0 + step, roof);
            box(u0, y + step, v1 - step, u1, y + step, v1 - step, roof);
            if (v0 + step + 1 <= v1 - step - 1) {
                box(u0 + 1, y + step, v0 + step + 1, u0 + 1, y + step, v1 - step - 1, wall);
                box(u1 - 1, y + step, v0 + step + 1, u1 - 1, y + step, v1 - step - 1, wall);
            }
        }
    }

    /** A cuatro aguas. @param most hasta cuantas filas sube; luego queda plano */
    final void hip(int u0, int v0, int u1, int v1, int y, Block roof, int most) {
        for (int step = 0; step < most && u0 + step <= u1 - step && v0 + step <= v1 - step; step++) {
            box(u0 + step, y + step, v0 + step, u1 - step, y + step, v1 - step, roof);
        }
    }

    final void chimney(int u, int y0, int v, int y1, Block block) {
        box(u, y0, v, u, y1, v, block);
    }

    /** Aparatos en una azotea: una caseta y una maquina. */
    final void plant(int u, int y, int v) {
        box(u, y, v, u + 2, y + 2, v + 2, Blocks.LIGHT_GRAY_CONCRETE);
        box(u + 4, y, v, u + 5, y, v + 1, Blocks.IRON_BLOCK);
    }

    final void panels(int u0, int y, int v0, int u1, int v1) {
        for (int v = v0; v <= v1; v += 2) {
            box(u0, y, v, u1, y, v, Blocks.BLUE_STAINED_GLASS);
        }
    }

    // --- Formas ---

    /** Una torre cuya planta cambia con la altura. @param inset cuanto se mete por cada lado a cada altura */
    final void tapered(int u0, int v0, int u1, int v1, int y0, int y1, IntUnaryOperator inset, Skin skin, Block slab) {
        for (int y = y0; y <= y1; y++) {
            int in = inset.applyAsInt(y - y0);
            int next = y == y1 ? 99 : inset.applyAsInt(y + 1 - y0);
            layer(u0 + in, v0 + in, u1 - in, v1 - in, y, y - y0, skin, next > in, slab);
        }
    }

    /** Una planta de una torre. @param closed si encima no va otra igual, y hay que taparla */
    final void layer(int u0, int v0, int u1, int v1, int y, int row, Skin skin, boolean closed, Block slab) {
        for (int u = u0; u <= u1; u++) {
            for (int v = v0; v <= v1; v++) {
                boolean face = v == v0 || v == v1;
                if (face || u == u0 || u == u1) {
                    set(u, y, v, face ? skin.at(u - u0, row, u1 - u0) : skin.at(v - v0, row, v1 - v0));
                } else {
                    set(u, y, v, closed ? slab : Blocks.GRAY_TERRACOTTA);
                }
            }
        }
    }

    /** Un cilindro de cristal con sus forjados. */
    final void drum(double centerU, double centerV, double radius, int y0, int y1, Block glass, Block slab, int floor) {
        for (int y = y0; y <= y1; y++) {
            boolean plate = (y - y0) % floor == floor - 1 || y == y1;
            round(centerU, y, centerV, radius, y, plate ? slab : glass);
            if (!plate) {
                round(centerU, y, centerV, radius - 1, y, Blocks.LIGHT_BLUE_TERRACOTTA);
            }
        }
    }
}
