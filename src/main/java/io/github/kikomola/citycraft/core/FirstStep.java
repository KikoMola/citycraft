package io.github.kikomola.citycraft.core;

import java.util.Locale;
import java.util.Set;

import javax.annotation.Nullable;

/** Los primeros pasos de una ciudad, en orden. No se guardan: se ve en ella cuales estan dados. */
public enum FirstStep {
    ROAD, POWER, WATER, ZONES, LIFE, SHOPS;

    /** Los tramos de calle con los que ya hay por donde empezar. */
    private static final int ROADS = 6;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * Lo que toca ahora, o {@code null} si ya no hace falta ayuda: al ser un pueblo, ya se sabe.
     *
     * @param start la red con la que se fundo la ciudad
     */
    @Nullable
    public static FirstStep of(City city, Landscape landscape, RoadNetwork start) {
        if (city.budget().milestone() != Milestone.HAMLET) {
            return null;
        }
        for (FirstStep step : values()) {
            if (!step.isDone(city, landscape, start)) {
                return step;
            }
        }
        return null;
    }

    private boolean isDone(City city, Landscape landscape, RoadNetwork start) {
        return switch (this) {
            case ROAD -> city.roads().roads().stream().filter(road -> road.type().street && start.road(road.key()) == null).count() >= ROADS;
            case POWER -> landscape.power().supply() > 0 && isServed(city, landscape.power().served());
            case WATER -> isServed(city, landscape.water().served());
            case ZONES -> has(city, Zone.Group.HOMES) && has(city, Zone.Group.INDUSTRY);
            case LIFE -> city.population() > 0;
            case SHOPS -> has(city, Zone.Group.SHOPS);
        };
    }

    /** Si llega a alguna calle, y no solo a un edificio. */
    private static boolean isServed(City city, Set<Integer> served) {
        return served.stream().anyMatch(place -> city.utilities().building(place) == null && city.roads().at(place).stream().anyMatch(road -> road.type().street));
    }

    private static boolean has(City city, Zone.Group group) {
        return city.zones().cells().stream().anyMatch(cell -> city.zones().at(cell).group == group);
    }
}
