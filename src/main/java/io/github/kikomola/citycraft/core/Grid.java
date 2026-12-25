package io.github.kikomola.citycraft.core;

/**
 * La cuadricula de la ciudad: celdas cuadradas de 8 bloques, media chunk. Una celda es una calle de dos carriles con
 * sus aceras, o el solar de una casa pequena. El mapa empieza en el bloque 0, 0.
 */
public final class Grid {
    /** Lado de una celda, en bloques. */
    public static final int CELL = 8;
    /** Lado del mapa, en celdas. */
    public static final int SIZE = 96;
    /** Lado del mapa, en bloques. */
    public static final int BLOCKS = SIZE * CELL;

    private Grid() {
    }

    public static boolean contains(int cellX, int cellZ) {
        return cellX >= 0 && cellX < SIZE && cellZ >= 0 && cellZ < SIZE;
    }

    public static int index(int cellX, int cellZ) {
        return cellZ * SIZE + cellX;
    }

    public static int cellX(int index) {
        return index % SIZE;
    }

    public static int cellZ(int index) {
        return index / SIZE;
    }

    /** Celda en la que cae un bloque. */
    public static int cell(double block) {
        return Math.floorDiv((int) Math.floor(block), CELL);
    }

    /** Centro de una celda, en bloques. */
    public static double center(int cell) {
        return cell * CELL + CELL / 2.0;
    }
}
