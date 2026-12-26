package io.github.kikomola.citycraft.core;

/**
 * Un edificio colocado.
 *
 * @param x         celda de su esquina noroeste
 * @param level     el bloque de suelo sobre el que se levanta, el mismo en todo el solar
 * @param facing    hacia donde tiene la calle: 0, norte; 1, este; 2, sur; 3, oeste
 * @param abandoned si se ha quedado vacio por faltarle algo
 */
public record Building(BuildingKind kind, int x, int z, int level, int facing, boolean abandoned) {
    public Building(BuildingKind kind, int x, int z, int level) {
        this(kind, x, z, level, 0, false);
    }

    Building abandon() {
        return new Building(kind, x, z, level, facing, true);
    }

    /** Lo que ocupa de oeste a este y de norte a sur, en celdas. */
    public int width() {
        return facing % 2 == 0 ? kind.width : kind.depth;
    }

    public int depth() {
        return facing % 2 == 0 ? kind.depth : kind.width;
    }

    /** Lo que lo distingue de los demas: su esquina. */
    public int key() {
        return Road.node(x, z);
    }

    public boolean covers(int cellX, int cellZ) {
        return cellX >= x && cellX < x + width() && cellZ >= z && cellZ < z + depth();
    }

    public double centerX() {
        return (x + width() / 2.0) * Grid.CELL;
    }

    public double centerZ() {
        return (z + depth() / 2.0) * Grid.CELL;
    }

    /** Lo que dista un punto del solar, en bloques; 0 si esta dentro. */
    public double distance(double worldX, double worldZ) {
        double dx = Math.max(0, Math.max(x * Grid.CELL - worldX, worldX - (x + width()) * Grid.CELL));
        double dz = Math.max(0, Math.max(z * Grid.CELL - worldZ, worldZ - (z + depth()) * Grid.CELL));
        return Math.hypot(dx, dz);
    }

    public int power(Terrain terrain) {
        return kind.power(terrain, x, z);
    }

    public long refund() {
        return kind.cost / 2;
    }

    // --- Para guardarlo en dos numeros ---

    int packPlace() {
        return key() << 8 | level;
    }

    int packKind() {
        return kind.ordinal() << 3 | facing << 1 | (abandoned ? 1 : 0);
    }

    static Building unpack(int place, int kind) {
        BuildingKind[] kinds = BuildingKind.values();
        int node = place >>> 8;
        return new Building(kinds[Math.min(kind >>> 3, kinds.length - 1)], Road.nodeX(node), Road.nodeZ(node), place & 0xFF, kind >> 1 & 3, (kind & 1) != 0);
    }
}
