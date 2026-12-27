package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Lo que se pide al trazar una carretera: de que celda a que celda.
 *
 * @param corner si se hace un angulo recto en lugar de ir en linea recta
 * @param over   si pasa por encima de las carreteras que encuentre
 * @param under  si va por un tunel, por debajo de todo
 */
public record RoadOrder(RoadType type, int fromX, int fromZ, int toX, int toZ, boolean corner, boolean over, boolean under) {
    RoadOrder(RoadType type, int fromX, int fromZ, int toX, int toZ, boolean corner) {
        this(type, fromX, fromZ, toX, toZ, corner, false, false);
    }

    RoadOrder(RoadType type, int fromX, int fromZ, int toX, int toZ, boolean corner, boolean over) {
        this(type, fromX, fromZ, toX, toZ, corner, over, false);
    }

    /** Las celdas por las que pasa, en orden. En linea recta acaba donde mas cerca queda del final, en una de ocho direcciones. */
    public List<Integer> path() {
        List<Integer> path = new ArrayList<>();
        path.add(Road.node(fromX, fromZ));
        int dx = toX - fromX;
        int dz = toZ - fromZ;
        if (corner && type == RoadType.RAIL) {
            // Un tren no da la vuelta a una esquina: sale recto y acaba en diagonal.
            int far = Math.max(Math.abs(dx), Math.abs(dz)) - Math.min(Math.abs(dx), Math.abs(dz));
            walk(path, Math.abs(dx) >= Math.abs(dz) ? Integer.signum(dx) : 0, Math.abs(dx) >= Math.abs(dz) ? 0 : Integer.signum(dz), far);
            walk(path, Integer.signum(dx), Integer.signum(dz), Math.min(Math.abs(dx), Math.abs(dz)));
            return path;
        }
        if (corner) {
            boolean alongX = Math.abs(dx) >= Math.abs(dz);
            walk(path, alongX ? Integer.signum(dx) : 0, alongX ? 0 : Integer.signum(dz), Math.max(Math.abs(dx), Math.abs(dz)));
            walk(path, alongX ? 0 : Integer.signum(dx), alongX ? Integer.signum(dz) : 0, Math.min(Math.abs(dx), Math.abs(dz)));
            return path;
        }
        int most = Math.max(Math.abs(dx), Math.abs(dz));
        int least = Math.min(Math.abs(dx), Math.abs(dz));
        if (least * 2 > most) {
            walk(path, Integer.signum(dx), Integer.signum(dz), (most + least + 1) / 2);
        } else if (Math.abs(dx) >= Math.abs(dz)) {
            walk(path, Integer.signum(dx), 0, most);
        } else {
            walk(path, 0, Integer.signum(dz), most);
        }
        return path;
    }

    private static void walk(List<Integer> path, int stepX, int stepZ, int steps) {
        for (int i = 0; i < steps; i++) {
            int last = path.getLast();
            path.add(Road.node(Road.nodeX(last) + stepX, Road.nodeZ(last) + stepZ));
        }
    }
}
