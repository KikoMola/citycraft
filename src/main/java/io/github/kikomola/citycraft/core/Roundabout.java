package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Una rotonda prefabricada: un anillo de tramos de un solo sentido alrededor de una celda. No se guarda: sale de esos
 * tramos. En la red es un octogono, y se dibuja redonda.
 */
public record Roundabout(int x, int z, RoadType type) {
    /** Por donde va el eje de la calzada, donde empieza, donde acaba y hasta donde llega la acera, en bloques. */
    public double radius() {
        return type.ring == 2 ? 17 : 24;
    }

    public double inner() {
        return type.ring == 2 ? 14 : 20;
    }

    public double outer() {
        return type.ring == 2 ? 20 : 28;
    }

    public double edge() {
        return outer() + 2;
    }

    public double centerX() {
        return Grid.center(x);
    }

    public double centerZ() {
        return Grid.center(z);
    }

    public double distance(double worldX, double worldZ) {
        return Math.hypot(worldX - centerX(), worldZ - centerZ());
    }

    /** Las celdas del anillo en el sentido de la marcha: al reves que las agujas del reloj, que se conduce por la derecha. */
    public List<Integer> nodes() {
        int size = type.ring;
        List<int[]> quarter = new ArrayList<>();
        quarter.add(new int[] {0, size});
        for (int i = 1; i < size; i++) {
            quarter.add(new int[] {i, size == 2 ? 2 : 4 - i});
        }
        quarter.add(new int[] {size, 1});
        List<Integer> nodes = new ArrayList<>();
        for (int turn = 0; turn < 4; turn++) {
            for (int[] at : quarter) {
                int dx = at[0];
                int dz = at[1];
                for (int i = 0; i < turn; i++) {
                    int before = dx;
                    dx = dz;
                    dz = -before;
                }
                nodes.add(Road.node(x + dx, z + dz));
            }
        }
        return nodes;
    }

    public List<Road> roads() {
        List<Integer> nodes = nodes();
        List<Road> roads = new ArrayList<>();
        for (int i = 0; i < nodes.size(); i++) {
            roads.add(Road.between(nodes.get(i), nodes.get((i + 1) % nodes.size()), type));
        }
        return roads;
    }

    /** Las celdas a las que se le puede unir una carretera: las que quedan justo al norte, al sur, al este y al oeste, y en la grande tambien las esquinas. */
    public List<Integer> ports() {
        int size = type.ring;
        List<Integer> ports = new ArrayList<>(List.of(Road.node(x, z - size), Road.node(x + size, z), Road.node(x, z + size), Road.node(x - size, z)));
        if (size == 3) {
            ports.addAll(List.of(Road.node(x + 2, z - 2), Road.node(x + 2, z + 2), Road.node(x - 2, z + 2), Road.node(x - 2, z - 2)));
        }
        return ports;
    }

    /** La entrada mas cercana a un punto. */
    int port(double worldX, double worldZ) {
        int best = -1;
        double least = Double.MAX_VALUE;
        for (int port : ports()) {
            double away = Math.hypot(worldX - Grid.center(Road.nodeX(port)), worldZ - Grid.center(Road.nodeZ(port)));
            if (away < least) {
                least = away;
                best = port;
            }
        }
        return best;
    }

    /** Si una celda queda dentro del anillo, sin ser de el. */
    boolean surrounds(int node) {
        return distance(Grid.center(Road.nodeX(node)), Grid.center(Road.nodeZ(node))) < inner() && !nodes().contains(node);
    }
}
