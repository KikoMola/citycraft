package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

/**
 * Un tendido a punto de construirse. Va recto de una celda a otra y pone un poste cada pocas, saltandose las que no
 * estan libres: asi cruza calles y rios.
 *
 * @param nodes   las celdas con poste o central por las que pasa
 * @param spans   los cables nuevos
 * @param problem lo que lo impide, o {@code null}
 */
public record LineDraft(List<Integer> nodes, List<Span> spans, long cost, @Nullable Problem problem) {
    /** Lo que cuesta cada poste nuevo, y cada cable. */
    public static final int PYLON_COST = 50;
    public static final int SPAN_COST = 20;

    public enum Problem {
        LINE_OUTSIDE, LINE_BLOCKED, MONEY;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static LineDraft of(Terrain terrain, City city, int from, int to) {
        if (!inside(from) || !inside(to)) {
            return new LineDraft(List.of(), List.of(), 0, Problem.LINE_OUTSIDE);
        }
        int start = hook(city.utilities(), from);
        int end = hook(city.utilities(), to);
        List<Integer> nodes = new ArrayList<>(List.of(start));
        List<Span> spans = new ArrayList<>();
        long cost = isNew(city.utilities(), start) ? PYLON_COST : 0;
        boolean blocked = !canHold(terrain, city, start) || !canHold(terrain, city, end);
        int here = start;
        while (here != end && !blocked) {
            int next = Span.length(here, end) <= Span.LONGEST ? end : farthest(terrain, city, start, here, end);
            if (next < 0) {
                blocked = true;
                break;
            }
            nodes.add(next);
            cost += isNew(city.utilities(), next) ? PYLON_COST : 0;
            Span span = Span.between(here, next);
            if (!city.utilities().spans().contains(span)) {
                spans.add(span);
                cost += SPAN_COST;
            }
            here = next;
        }
        if (blocked) {
            nodes.add(end);
        }
        return new LineDraft(nodes, spans, cost, blocked ? Problem.LINE_BLOCKED : cost > city.money() ? Problem.MONEY : null);
    }

    public boolean isValid() {
        return problem == null && !spans.isEmpty();
    }

    private static boolean inside(int node) {
        return Grid.contains(Road.nodeX(node), Road.nodeZ(node));
    }

    /** Un cable que llega a cualquier parte de un edificio se engancha a su esquina, que es su clave. */
    private static int hook(Utilities utilities, int cell) {
        Building building = utilities.at(cell);
        return building == null ? cell : building.key();
    }

    private static boolean isNew(Utilities utilities, int node) {
        return utilities.isFree(node);
    }

    /** Si en una celda hay ya de donde colgar un cable, o cabe un poste. */
    private static boolean canHold(Terrain terrain, City city, int node) {
        if (!city.utilities().isFree(node)) {
            return true;
        }
        double x = Grid.center(Road.nodeX(node));
        double z = Grid.center(Road.nodeZ(node));
        return !terrain.isWater((int) x, (int) z) && city.roads().roadAt(x, z) == null && city.roads().roundaboutAt(x, z, 1) == null;
    }

    /** La celda mas lejana de la recta en la que se puede poner el siguiente poste, o -1. */
    private static int farthest(Terrain terrain, City city, int start, int here, int end) {
        double total = Span.length(start, end);
        for (double along = Math.min(total, Span.length(start, here) + Span.LONGEST); along > Span.length(start, here) + 0.7; along -= 0.5) {
            int cell = Road.node((int) Math.round(Road.nodeX(start) + (Road.nodeX(end) - Road.nodeX(start)) * along / total),
                    (int) Math.round(Road.nodeZ(start) + (Road.nodeZ(end) - Road.nodeZ(start)) * along / total));
            if (cell != here && Span.length(cell, end) < Span.length(here, end) && Span.length(here, cell) <= Span.LONGEST
                    && city.utilities().at(cell) == null && canHold(terrain, city, cell)) {
                return cell;
            }
        }
        return -1;
    }
}
