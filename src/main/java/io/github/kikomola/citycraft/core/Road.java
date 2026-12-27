package io.github.kikomola.citycraft.core;

/**
 * Un tramo de carretera: une el centro de una celda con el de una de sus ocho vecinas. Siempre se cuenta desde el mismo
 * extremo; hacia donde se circula lo dice {@code reversed}.
 *
 * @param direction de 0 a 3: este, sureste, sur y suroeste
 * @param reversed  si se trazo desde el otro extremo
 * @param up        que extremos pasan por encima de otra carretera: 1, el primero; 2, el segundo. Y los que van por debajo del
 *                  suelo: 4, el primero; 8, el segundo
 */
public record Road(int x, int z, int direction, RoadType type, boolean reversed, int up) {
    private static final int[] DX = {1, 1, 0, -1};
    private static final int[] DZ = {0, 1, 1, 1};
    /** Las celdas se guardan en 10 bits: caben de -512 a 511. */
    private static final int OFFSET = 512;
    private static final int MASK = 1023;
    /** Los bits de una clave, y donde va lo que no cabe de la clase. */
    private static final int KEYS = (1 << 24) - 1;
    private static final int TYPE_REST = 28;
    private static final int TYPES = 7;
    /** El bit de los tramos que van por debajo: sus extremos se guardan donde los de los pasos elevados. */
    private static final int UNDER = 31;

    /** Lo que distingue el nodo de un paso elevado del que tiene debajo, en la misma celda. */
    public static final int UP = 1 << 20;
    /** Y lo que distingue el de un tunel del que tiene encima. */
    public static final int DOWN = 1 << 21;

    /** La celda de un nodo, vaya por donde vaya. */
    public static int cell(int node) {
        return node & ~(UP | DOWN);
    }

    /** Si un nodo va a ras del suelo. */
    public static boolean isGround(int node) {
        return (node & (UP | DOWN)) == 0;
    }

    public static boolean isDown(int node) {
        return (node & DOWN) != 0;
    }

    public static boolean isUp(int node) {
        return (node & UP) != 0;
    }

    /** El tramo que va de un nodo a otro de una celda vecina. */
    static Road between(int from, int to, RoadType type) {
        Road road = between(nodeX(from), nodeZ(from), nodeX(to), nodeZ(to), type);
        int start = road.reversed ? to : from;
        int end = road.reversed ? from : to;
        return new Road(road.x, road.z, road.direction, type, road.reversed, (isUp(start) ? 1 : 0) | (isUp(end) ? 2 : 0) | (isDown(start) ? 4 : 0) | (isDown(end) ? 8 : 0));
    }

    /** Si pasa por encima de otra carretera. */
    public boolean isOver() {
        return (up & 3) != 0;
    }

    /** Si es de un tunel: va por debajo, o baja hasta su boca. */
    public boolean isUnder() {
        return up > 3;
    }

    /** Si va entero por debajo del suelo. */
    public boolean isBuried() {
        return up == 12;
    }

    /** El tramo que va de una celda a otra vecina. */
    static Road between(int fromX, int fromZ, int toX, int toZ, RoadType type) {
        for (int direction = 0; direction < 4; direction++) {
            if (toX - fromX == DX[direction] && toZ - fromZ == DZ[direction]) {
                return new Road(fromX, fromZ, direction, type, false, 0);
            }
            if (fromX - toX == DX[direction] && fromZ - toZ == DZ[direction]) {
                return new Road(toX, toZ, direction, type, true, 0);
            }
        }
        throw new IllegalArgumentException("No son vecinas");
    }

    public int endX() {
        return x + DX[direction];
    }

    public int endZ() {
        return z + DZ[direction];
    }

    public int start() {
        return node(x, z) | (up & 1) * UP | (up >> 2 & 1) * DOWN;
    }

    public int end() {
        return node(endX(), endZ()) | (up >> 1 & 1) * UP | (up >> 3) * DOWN;
    }

    public boolean isDiagonal() {
        return direction % 2 == 1;
    }

    /** Largo en bloques. */
    public double length() {
        return isDiagonal() ? Grid.CELL * Math.sqrt(2) : Grid.CELL;
    }

    /** Lo que lo distingue de los demas tramos, sea de la clase que sea. */
    public int key() {
        return up << 22 | node(x, z) << 2 | direction;
    }

    /** En que punto del tramo, de 0 a 1, queda mas cerca una posicion del mundo. */
    public double nearest(double worldX, double worldZ) {
        double ax = Grid.center(x);
        double az = Grid.center(z);
        double dx = DX[direction] * Grid.CELL;
        double dz = DZ[direction] * Grid.CELL;
        return Math.clamp(((worldX - ax) * dx + (worldZ - az) * dz) / (dx * dx + dz * dz), 0, 1);
    }

    public double worldX(double t) {
        return Grid.center(x) + DX[direction] * Grid.CELL * t;
    }

    public double worldZ(double t) {
        return Grid.center(z) + DZ[direction] * Grid.CELL * t;
    }

    public double distance(double worldX, double worldZ) {
        double t = nearest(worldX, worldZ);
        return Math.hypot(worldX - worldX(t), worldZ - worldZ(t));
    }

    // --- Para guardarlo ---

    /** Una celda en un solo numero, tambien fuera del mapa. */
    public static int node(int x, int z) {
        return (x + OFFSET & MASK) << 10 | z + OFFSET & MASK;
    }

    public static int nodeX(int node) {
        return (node >> 10 & MASK) - OFFSET;
    }

    public static int nodeZ(int node) {
        return (node & MASK) - OFFSET;
    }

    int pack() {
        // Las clases que no cabian en los tres bits de antes llevan el resto arriba, y asi valen las partidas viejas.
        int place = (up | up >> 2) << 22 & KEYS | key() & (1 << 22) - 1;
        return (isUnder() ? 1 << UNDER : 0) | type.ordinal() >> 3 << TYPE_REST | place << 4 | (type.ordinal() & 7) << 1 | (reversed ? 1 : 0);
    }

    static Road unpack(int packed) {
        int key = packed >>> 4 & KEYS;
        int ordinal = (packed >>> TYPE_REST & TYPES) << 3 | packed >> 1 & 7;
        RoadType[] types = RoadType.values();
        return new Road(nodeX(key >> 2), nodeZ(key >> 2), key & 3, types[Math.min(ordinal, types.length - 1)], (packed & 1) != 0, key >> 22 << (packed >>> UNDER) * 2);
    }
}
