package io.github.kikomola.citycraft.core;

/**
 * Un edificio colocado.
 *
 * @param x         celda de su esquina noroeste
 * @param level     el bloque de suelo sobre el que se levanta, el mismo en todo el solar
 * @param facing    hacia donde tiene la calle: 0, norte; 1, este; 2, sur; 3, oeste
 * @param abandoned si se ha quedado vacio por faltarle algo
 * @param grade     el nivel de lo que crece en una zona, de 1 a {@link Grade#MOST}
 */
public record Building(BuildingKind kind, int x, int z, int level, int facing, boolean abandoned, int grade) {
    public Building(BuildingKind kind, int x, int z, int level, int facing, boolean abandoned) {
        this(kind, x, z, level, facing, abandoned, 1);
    }

    public Building(BuildingKind kind, int x, int z, int level) {
        this(kind, x, z, level, 0, false);
    }

    Building abandon() {
        return new Building(kind, x, z, level, facing, true, grade);
    }

    Building graded(int now) {
        return new Building(kind, x, z, level, facing, abandoned, now);
    }

    /** Cuantas formas tiene lo que crece en cada zona. */
    public static final int DESIGNS = 8;

    /** Cual de ellas le toca, segun donde esta. */
    public int design() {
        return (int) Math.floorMod(Noise.hash(key(), 7, 61), (long) DESIGNS);
    }

    /** Vecinos o empleos que caben. */
    public int room() {
        return Grade.grown(kind.room, grade);
    }

    /** Kilovatios que gasta. */
    public int load() {
        return Grade.grown(kind.load, grade);
    }

    /** Metros cubicos al dia que gasta. */
    public int water() {
        return Grade.grown(kind.water, grade);
    }

    /** Lo que ensucia, de 0 a 100. Una fabrica mejor ensucia menos. */
    public int pollution() {
        return kind.pollution() * (5 - grade) / 4;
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
        return kind.ordinal() << 5 | grade - 1 << 3 | facing << 1 | (abandoned ? 1 : 0);
    }

    static Building unpack(int place, int kind) {
        BuildingKind[] kinds = BuildingKind.values();
        int node = place >>> 8;
        return new Building(kinds[Math.min(kind >>> 5, kinds.length - 1)], Road.nodeX(node), Road.nodeZ(node), place & 0xFF, kind >> 1 & 3, (kind & 1) != 0, Math.min(Grade.MOST, (kind >> 3 & 3) + 1));
    }
}
