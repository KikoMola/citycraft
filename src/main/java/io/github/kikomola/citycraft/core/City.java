package io.github.kikomola.citycraft.core;

import java.util.List;

/**
 * El estado de la ciudad: la unica fuente de verdad. Es inmutable y avanza a pasos fijos, asi que da lo mismo a que
 * velocidad se juegue: el mismo paso trae siempre el mismo resultado.
 *
 * @param step       pasos de la simulacion desde la fundacion
 * @param money      dinero en caja
 * @param population vecinos
 * @param roads      las carreteras
 */
public record City(long step, long money, int population, RoadNetwork roads) {
    public static final long STARTING_MONEY = 70_000;

    /** Una ciudad recien fundada, solo con la autopista que la une con el resto del mundo. */
    public static City found(Terrain terrain) {
        return new City(0, STARTING_MONEY, 0, Highway.lay(terrain));
    }

    public Calendar date() {
        return Calendar.at(step);
    }

    /** Un paso de la simulacion. */
    public City advance() {
        return new City(step + 1, money, population, roads);
    }

    public City advance(int steps) {
        City city = this;
        for (int i = 0; i < steps; i++) {
            city = city.advance();
        }
        return city;
    }

    /** Construye una carretera. Devuelve la misma ciudad si no se puede. */
    public City build(Terrain terrain, RoadOrder order) {
        if (!order.type().buildable) {
            return this;
        }
        RoadDraft draft = RoadDraft.of(terrain, roads, money, order);
        return draft.isValid() ? new City(step, money - draft.cost(), population, roads.with(draft.roads(), draft.levels())) : this;
    }

    /** Lo que se recupera al demoler un tramo: la mitad de lo que cuesta en tierra firme. */
    public static long refund(Road road) {
        return road.type().cost / 2;
    }

    /** Demuele un tramo por su clave. Devuelve la misma ciudad si no hay nada o no se puede. */
    public City demolish(int key) {
        Road road = roads.road(key);
        return road == null || !road.type().buildable ? this
                : new City(step, money + refund(road), population, roads.without(List.of(key)));
    }
}
