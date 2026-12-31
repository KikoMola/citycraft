package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

/**
 * Por que no crece nada donde se ha marcado zona, aunque la pidan. No se guarda: se ve en la ciudad.
 *
 * @param group lo que piden
 * @param cell  donde pasa, o -1 si no es en ningun sitio
 */
public record Stall(Zone.Group group, Reason reason, int cell) {
    /** Lo que tienen que pedir algo para que merezca la pena decirlo. */
    private static final int WANTED = 45;
    /** Y para decir que no queda sitio donde ponerlo. */
    private static final int PRESSING = 60;

    public enum Reason {
        /** No queda ni un solar de esa zona en toda la ciudad. */
        FULL,
        /** No da a una calle, o no cabe un edificio entero de esa zona. */
        NO_PLOT,
        NO_POWER, NO_WATER,
        /** Llega, pero no sobra para uno mas. */
        SHORT_POWER, SHORT_WATER,
        /** Las normas del barrio no lo dejan. */
        BANNED,
        /** Tiene de todo, pero nadie lo pide. */
        NO_DEMAND,
        /** Esta al caer. */
        SOON;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Lo mas pedido que tiene zona libre y no puede crecer en ninguna parte, o {@code null}. */
    @Nullable
    public static Stall of(City city, Landscape landscape, Demand demand) {
        List<Zones.Front> fronts = Zones.fronts(city.roads());
        Stall full = null;
        for (Zone.Group group : Arrays.stream(Zone.Group.values()).filter(group -> demand.of(group) >= WANTED).sorted(Comparator.comparingInt(group -> -demand.of(group))).toList()) {
            List<Zones.Plot> plots = city.zones().plots(landscape.terrain(), city.roads(), city.utilities(), fronts, group);
            if (!plots.isEmpty()) {
                Reason reason = reason(city, landscape, demand, group, plots);
                if (reason != Reason.SOON && reason != Reason.BANNED) {
                    return new Stall(group, reason, plots.getFirst().node());
                }
            } else if (full == null && demand.of(group) >= PRESSING) {
                full = new Stall(group, Reason.FULL, -1);
            }
        }
        return full; // lo que tiene arreglo sin marcar mas zona va delante
    }

    /** Lo que pasa en una celda con zona y sin construir, o {@code null} si no lo es. */
    @Nullable
    public static Reason at(City city, Landscape landscape, Demand demand, int cell) {
        Zone zone = city.zones().at(cell);
        if (zone == null || !city.utilities().isFree(cell)) {
            return null;
        }
        List<Zones.Plot> plots = city.zones().plots(landscape.terrain(), city.roads(), city.utilities(), Zones.fronts(city.roads()), zone.group).stream()
                .filter(plot -> plot.building().covers(Road.nodeX(cell), Road.nodeZ(cell))).toList();
        return plots.isEmpty() ? Reason.NO_PLOT : reason(city, landscape, demand, zone.group, plots);
    }

    /**
     * Las celdas con zona en las que ahora no puede crecer nada, con lo que les falta. Las que sobran al lado de un solar bueno
     * no cuentan: ahi no hay nada que arreglar.
     *
     * @param free las que se pueden reservar, como en {@link Zones#available}
     */
    public static Map<Integer, Reason> blocked(City city, Landscape landscape, Set<Integer> free) {
        List<Zones.Front> fronts = Zones.fronts(city.roads());
        Map<Integer, Reason> best = new HashMap<>();
        for (Zone.Group group : Zone.Group.values()) {
            for (Zones.Plot plot : city.zones().plots(landscape.terrain(), city.roads(), city.utilities(), fronts, group)) {
                Reason reason = reason(city, landscape, WANTING, group, List.of(plot));
                Building building = plot.building();
                for (int x = 0; x < building.width(); x++) {
                    for (int z = 0; z < building.depth(); z++) {
                        best.merge(Road.node(building.x() + x, building.z() + z), reason, (one, other) -> one.compareTo(other) > 0 ? one : other);
                    }
                }
            }
        }
        Map<Integer, Reason> blocked = new HashMap<>();
        Set<Integer> seen = new HashSet<>();
        for (int cell : city.zones().cells()) {
            if (!free.contains(cell) || !seen.add(cell)) {
                continue;
            }
            // Toda la mancha de la misma zona: si en alguna parte cabe algo, lo demas son sobras.
            Zone zone = city.zones().at(cell);
            boolean left = false; // un hueco que ha quedado entre edificios de los suyos
            List<Integer> patch = new ArrayList<>(List.of(cell));
            for (int i = 0; i < patch.size(); i++) {
                int x = Road.nodeX(patch.get(i));
                int z = Road.nodeZ(patch.get(i));
                for (int next : new int[] {Road.node(x + 1, z), Road.node(x - 1, z), Road.node(x, z + 1), Road.node(x, z - 1)}) {
                    if (free.contains(next) && city.zones().at(next) == zone && seen.add(next)) {
                        patch.add(next);
                    }
                    left |= city.zones().at(next) == zone && !city.utilities().isFree(next);
                }
            }
            boolean fits = patch.stream().anyMatch(best::containsKey);
            for (int each : patch) {
                Reason reason = fits ? best.get(each) : left ? null : Reason.NO_PLOT;
                if (reason != null && reason != Reason.SOON) {
                    blocked.put(each, reason);
                }
            }
        }
        return blocked;
    }

    private static final Demand WANTING = new Demand(100, 100, 100, 100, 100, 100, 0);

    /** Lo que le falta al mejor de unos cuantos solares. */
    private static Reason reason(City city, Landscape landscape, Demand demand, Zone.Group group, List<Zones.Plot> plots) {
        List<Zones.Plot> lit = plots.stream().filter(plot -> landscape.power().reaches(plot.building(), plot.node())).toList();
        List<Zones.Plot> wet = lit.stream().filter(plot -> landscape.water().served().contains(plot.node())).toList();
        List<Zones.Plot> allowed = wet.stream().filter(plot -> city.districts().in(plot.building()).allows(plot.building().kind().zone)).toList();
        List<Zones.Plot> powered = allowed.stream().filter(plot -> plot.building().load() <= landscape.power().spare(plot.node())).toList();
        return lit.isEmpty() ? Reason.NO_POWER : wet.isEmpty() ? Reason.NO_WATER : allowed.isEmpty() ? Reason.BANNED
                : demand.of(group) == 0 ? Reason.NO_DEMAND : powered.isEmpty() ? Reason.SHORT_POWER
                : powered.stream().noneMatch(plot -> plot.building().water() <= landscape.water().spare(plot.node())) ? Reason.SHORT_WATER : Reason.SOON;
    }
}
