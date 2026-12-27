package io.github.kikomola.citycraft.core;

/**
 * La cuadricula de la ciudad: celdas cuadradas de 8 bloques, media chunk. Una celda es una calle de dos carriles con
 * sus aceras, o el solar de una casa pequena. El terreno con el que se empieza va del bloque 0, 0 al 768, 768, en el centro
 * del mapa; lo de alrededor se compra por casillas ({@link Parcels}).
 */
public final class Grid {
    /** Lado de una celda, en bloques. */
    public static final int CELL = 8;
    /** Lado del terreno con el que se empieza, en celdas. */
    public static final int HOME = 96;
    /** La primera celda del mapa en cada eje, y la que va tras la ultima. */
    public static final int MIN = -32;
    public static final int MAX = HOME - MIN;
    /** Lado del mapa, en celdas. */
    public static final int SIZE = MAX - MIN;
    /** Lado del mapa, en bloques. */
    public static final int BLOCKS = SIZE * CELL;
    /** El primer bloque del mapa en cada eje, y el que va tras el ultimo. */
    public static final int FROM = MIN * CELL;
    public static final int TO = MAX * CELL;

    private Grid() {
    }

    public static boolean contains(int cellX, int cellZ) {
        return cellX >= MIN && cellX < MAX && cellZ >= MIN && cellZ < MAX;
    }

    public static int index(int cellX, int cellZ) {
        return (cellZ - MIN) * SIZE + cellX - MIN;
    }

    public static int cellX(int index) {
        return index % SIZE + MIN;
    }

    public static int cellZ(int index) {
        return index / SIZE + MIN;
    }

    /** Si un bloque cae dentro del mapa. */
    public static boolean holds(double x, double z) {
        return x >= FROM && x < TO && z >= FROM && z < TO;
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
