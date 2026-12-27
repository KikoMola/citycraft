package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

/**
 * Una tuberia a punto de enterrarse: en diagonal hasta ponerse a la altura del final, y luego recta. Pasa por debajo de
 * todo, y se salta los tramos donde ya hay una o una calle, que lleva la suya.
 *
 * @param path  las celdas por las que pasa
 * @param pipes los tramos nuevos
 */
public record PipeDraft(List<Integer> path, List<Span> pipes, long cost, @Nullable Problem problem) {
    /** Lo que cuesta cada tramo de una celda a la siguiente. */
    public static final int COST = 10;

    public enum Problem {
        PIPE_OUTSIDE, MONEY;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static PipeDraft of(City city, int from, int to) {
        int x = Road.nodeX(from);
        int z = Road.nodeZ(from);
        int toX = Road.nodeX(to);
        int toZ = Road.nodeZ(to);
        if (!city.parcels().contains(x, z) || !city.parcels().contains(toX, toZ)) {
            return new PipeDraft(List.of(), List.of(), 0, Problem.PIPE_OUTSIDE);
        }
        List<Integer> path = new ArrayList<>(List.of(Road.node(x, z)));
        List<Span> pipes = new ArrayList<>();
        while (x != toX || z != toZ) {
            int nextX = x + Integer.signum(toX - x);
            int nextZ = z + Integer.signum(toZ - z);
            Span pipe = Span.between(Road.node(x, z), Road.node(nextX, nextZ));
            Road street = city.roads().road(Road.between(x, z, nextX, nextZ, RoadType.STREET).key());
            if (!city.utilities().pipes().contains(pipe) && (street == null || !street.type().street)) {
                pipes.add(pipe);
            }
            x = nextX;
            z = nextZ;
            path.add(Road.node(x, z));
        }
        long cost = (long) pipes.size() * COST;
        return new PipeDraft(path, pipes, cost, path.stream().anyMatch(cell -> !city.roads().owns(cell)) ? Problem.PIPE_OUTSIDE : cost > city.money() ? Problem.MONEY : null);
    }

    public boolean isValid() {
        return problem == null && !pipes.isEmpty();
    }
}
