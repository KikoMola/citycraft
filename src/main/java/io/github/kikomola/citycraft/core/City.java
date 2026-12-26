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
 * @param utilities  los edificios, el tendido y las tuberias
 */
public record City(long step, long money, int population, RoadNetwork roads, Utilities utilities) {
    public static final long STARTING_MONEY = 70_000;

    /** Una ciudad recien fundada, solo con la autopista que la une con el resto del mundo. */
    public static City found(Terrain terrain) {
        return new City(0, STARTING_MONEY, 0, Highway.lay(terrain), Utilities.EMPTY);
    }

    public Calendar date() {
        return Calendar.at(step);
    }

    /** Un paso de la simulacion. */
    public City advance() {
        return new City(step + 1, money, population, roads, utilities);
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
        RoadDraft draft = RoadDraft.of(terrain, this, order);
        return draft.isValid() ? new City(step, money - draft.cost(), population, roads.with(draft.roads(), draft.levels()), utilities) : this;
    }

    /** Lo que se recupera al demoler un tramo: la mitad de lo que cuesta en tierra firme. */
    public static long refund(Road road) {
        return road.type().cost / 2;
    }

    /** Demuele un tramo por su clave. Devuelve la misma ciudad si no hay nada o no se puede. */
    public City demolish(int key) {
        Road road = roads.road(key);
        return road == null || !road.type().buildable ? this
                : new City(step, money + refund(road), population, roads.without(List.of(key)), utilities);
    }

    /** Coloca un edificio con su esquina en una celda. Devuelve la misma ciudad si no se puede. */
    public City place(Terrain terrain, BuildingKind kind, int x, int z) {
        BuildingDraft draft = BuildingDraft.of(terrain, this, kind, x, z);
        return draft.problem() != null ? this : new City(step, money - kind.cost, population, roads, utilities.with(draft.building()));
    }

    /** Tiende un cable entre dos celdas. Devuelve la misma ciudad si no se puede. */
    public City wire(Terrain terrain, int from, int to) {
        LineDraft draft = LineDraft.of(terrain, this, from, to);
        return draft.isValid() ? new City(step, money - draft.cost(), population, roads, utilities.withWires(draft.spans())) : this;
    }

    /** Entierra una tuberia entre dos celdas. Devuelve la misma ciudad si no se puede. */
    public City pipe(int from, int to) {
        PipeDraft draft = PipeDraft.of(this, from, to);
        return draft.isValid() ? new City(step, money - draft.cost(), population, roads, utilities.withPipes(draft.pipes())) : this;
    }

    /** Quita el edificio o el poste de una celda, con sus cables, o si no las tuberias. Devuelve la misma ciudad si no hay nada. */
    public City clear(int cell) {
        Building building = utilities.at(cell);
        if (building == null && !utilities.pylons().contains(cell)) {
            return utilities.hasPipe(cell) ? new City(step, money + clearRefund(cell), population, roads, utilities.withoutPipes(cell)) : this;
        }
        return new City(step, money + clearRefund(cell), population, roads, utilities.without(building == null ? cell : building.key()));
    }

    /** Lo que se recupera al quitar lo que hay en una celda. */
    public long clearRefund(int cell) {
        Building building = utilities.at(cell);
        return building != null ? building.refund() : utilities.pylons().contains(cell) ? LineDraft.PYLON_COST / 2
                : utilities.pipes().stream().filter(pipe -> pipe.touches(cell)).count() * PipeDraft.COST / 2;
    }
}
