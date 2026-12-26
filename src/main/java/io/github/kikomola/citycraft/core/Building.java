package io.github.kikomola.citycraft.core;

/**
 * Un edificio colocado.
 *
 * @param x     celda de su esquina noroeste
 * @param level el bloque de suelo sobre el que se levanta, el mismo en todo el solar
 */
public record Building(BuildingKind kind, int x, int z, int level) {
    /** Lo que lo distingue de los demas: su esquina. */
    public int key() {
        return Road.node(x, z);
    }

    public boolean covers(int cellX, int cellZ) {
        return cellX >= x && cellX < x + kind.width && cellZ >= z && cellZ < z + kind.depth;
    }

    public double centerX() {
        return (x + kind.width / 2.0) * Grid.CELL;
    }

    public double centerZ() {
        return (z + kind.depth / 2.0) * Grid.CELL;
    }

    /** Lo que dista un punto del solar, en bloques; 0 si esta dentro. */
    public double distance(double worldX, double worldZ) {
        return distance(x, z, kind.width, kind.depth, worldX, worldZ);
    }

    static double distance(int x, int z, int width, int depth, double worldX, double worldZ) {
        double dx = Math.max(0, Math.max(x * Grid.CELL - worldX, worldX - (x + width) * Grid.CELL));
        double dz = Math.max(0, Math.max(z * Grid.CELL - worldZ, worldZ - (z + depth) * Grid.CELL));
        return Math.hypot(dx, dz);
    }

    public int power(Terrain terrain) {
        return kind.power(terrain, x, z);
    }

    public long refund() {
        return kind.cost / 2;
    }
}
