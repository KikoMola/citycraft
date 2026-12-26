package io.github.kikomola.citycraft.core;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

/** Lo que impide que llegue el primer vecino a una ciudad vacia. No se guarda: se ve en ella. */
public enum Hitch {
    /** No hay donde vivir junto a una calle. */
    NO_HOMES,
    /** Donde se quiere vivir no hay luz. */
    NO_POWER,
    /** Nadie saca agua, o nadie se la lleva. */
    NO_PUMP, NO_DRAIN,
    /** Lo hay, pero sin luz. */
    STOPPED,
    /** Lo hay y funciona, pero ninguna tuberia une una cosa con la otra. */
    APART,
    /** El agua corre, pero no llega a esa calle. */
    NO_WATER;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Lo primero que hay que arreglar, o {@code null} si ya vive alguien o si solo hay que esperar. */
    @Nullable
    public static Hitch of(City city, Landscape landscape) {
        if (city.population() > 0) {
            return null;
        }
        PowerStatus power = landscape.power();
        WaterStatus water = landscape.water();
        if (city.utilities().buildings().stream().anyMatch(building -> building.kind().zone != null && building.kind().zone.group == Zone.Group.HOMES && !building.abandoned())) {
            return null;
        }
        List<Zones.Plot> plots = city.zones().plots(landscape.terrain(), city.roads(), city.utilities(), Zones.fronts(city.roads()), Zone.Group.HOMES);
        if (plots.isEmpty()) {
            return NO_HOMES;
        }
        List<Zones.Plot> lit = plots.stream().filter(plot -> power.reaches(plot.building(), plot.node())).toList();
        if (lit.isEmpty()) {
            return NO_POWER;
        }
        if (lit.stream().anyMatch(plot -> water.served().contains(plot.node()))) {
            return null;
        }
        if (water.supply() == 0 || water.drained() == 0) {
            return water.stopped() > 0 ? STOPPED : water.supply() == 0 ? NO_PUMP : NO_DRAIN;
        }
        return water.apart() > 0 ? APART : NO_WATER;
    }
}
