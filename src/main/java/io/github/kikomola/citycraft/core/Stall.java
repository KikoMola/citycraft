package io.github.kikomola.citycraft.core;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

/**
 * Por que no crece nada donde se ha marcado zona, aunque la pidan. No se guarda: se ve en la ciudad.
 *
 * @param group lo que piden
 */
public record Stall(Zone.Group group, Reason reason) {
    /** Lo que tienen que pedir algo para que merezca la pena decirlo. */
    private static final int WANTED = 45;

    public enum Reason {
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
        for (Zone.Group group : Arrays.stream(Zone.Group.values()).filter(group -> demand.of(group) >= WANTED).sorted(Comparator.comparingInt(group -> -demand.of(group))).toList()) {
            List<Zones.Plot> plots = city.zones().plots(landscape.terrain(), city.roads(), city.utilities(), fronts, group);
            if (!plots.isEmpty()) {
                Reason reason = reason(city, landscape, demand, group, plots);
                if (reason != Reason.SOON && reason != Reason.BANNED) {
                    return new Stall(group, reason);
                }
            }
        }
        return null;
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

    /** Lo que le falta al mejor de unos cuantos solares. */
    private static Reason reason(City city, Landscape landscape, Demand demand, Zone.Group group, List<Zones.Plot> plots) {
        List<Zones.Plot> lit = plots.stream().filter(plot -> landscape.power().reaches(plot.building(), plot.node())).toList();
        List<Zones.Plot> wet = lit.stream().filter(plot -> landscape.water().served().contains(plot.node())).toList();
        return lit.isEmpty() ? Reason.NO_POWER : wet.isEmpty() ? Reason.NO_WATER
                : wet.stream().noneMatch(plot -> city.districts().in(plot.building()).allows(plot.building().kind().zone)) ? Reason.BANNED
                : demand.of(group) == 0 ? Reason.NO_DEMAND
                : wet.stream().noneMatch(plot -> plot.building().load() <= landscape.power().spare(plot.node())) ? Reason.SHORT_POWER
                : wet.stream().noneMatch(plot -> plot.building().water() <= landscape.water().spare(plot.node())) ? Reason.SHORT_WATER : Reason.SOON;
    }
}
