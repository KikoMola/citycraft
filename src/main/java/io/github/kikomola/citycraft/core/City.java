package io.github.kikomola.citycraft.core;

import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

/**
 * El estado de la ciudad: la unica fuente de verdad. Es inmutable y avanza a pasos fijos, asi que da lo mismo a que
 * velocidad se juegue: el mismo paso trae siempre el mismo resultado.
 *
 * @param step       pasos de la simulacion desde la fundacion
 * @param money      dinero en caja
 * @param population vecinos
 * @param roads      las carreteras
 * @param utilities  los edificios, el tendido y las tuberias
 * @param zones      las celdas reservadas
 * @param life       lo que pasa dentro de cada edificio de una zona, por su clave
 */
public record City(long step, long money, int population, RoadNetwork roads, Utilities utilities, Zones zones, Map<Integer, Life> life) {
    public static final long STARTING_MONEY = 70_000;

    /** Una ciudad recien fundada, solo con la autopista que la une con el resto del mundo. */
    public static City found(Terrain terrain) {
        return new City(0, STARTING_MONEY, 0, Highway.lay(terrain), Utilities.EMPTY, Zones.EMPTY, Map.of());
    }

    public Calendar date() {
        return Calendar.at(step);
    }

    /** Una ciudad sin zonas ni vecinos. */
    public City(long step, long money, int population, RoadNetwork roads, Utilities utilities) {
        this(step, money, population, roads, utilities, Zones.EMPTY, Map.of());
    }

    /** Pasa un instante, sin que ocurra nada mas: de eso se encarga {@link Simulation}. */
    City next() {
        return new City(step + 1, money, population, roads, utilities, zones, life);
    }

    City with(Utilities now, Map<Integer, Life> lives, int people) {
        return new City(step, money, people, roads, now, zones, lives);
    }

    private City pay(long cost, RoadNetwork network, Utilities now) {
        return new City(step, money - cost, population, network, now, zones, life);
    }

    /** Reserva las celdas de un rectangulo. Devuelve la misma ciudad si no cambia ninguna. @param zone {@code null} para quitarla */
    public City paint(Terrain terrain, @Nullable Zone zone, int from, int to) {
        if (!Grid.contains(Road.nodeX(from), Road.nodeZ(from)) || !Grid.contains(Road.nodeX(to), Road.nodeZ(to))) {
            return this;
        }
        Set<Integer> cells = Zones.inside(zone == null ? zones.cells() : Zones.available(terrain, roads, utilities), from, to);
        Zones painted = zones.paint(cells, zone);
        return painted == zones ? this : new City(step, money, population, roads, utilities, painted, life);
    }

    /** Construye una carretera. Devuelve la misma ciudad si no se puede. */
    public City build(Terrain terrain, RoadOrder order) {
        if (!order.type().buildable) {
            return this;
        }
        RoadDraft draft = RoadDraft.of(terrain, this, order);
        return draft.isValid() ? pay(draft.cost(), roads.with(draft.roads(), draft.levels()), utilities) : this;
    }

    /** Lo que se recupera al demoler un tramo: la mitad de lo que cuesta en tierra firme. */
    public static long refund(Road road) {
        return road.type().cost / 2;
    }

    /** Demuele un tramo por su clave. Devuelve la misma ciudad si no hay nada o no se puede. */
    public City demolish(int key) {
        Road road = roads.road(key);
        return road == null || !road.type().buildable ? this
                : pay(-refund(road), roads.without(List.of(key)), utilities);
    }

    /** Coloca un edificio con su esquina en una celda. Devuelve la misma ciudad si no se puede. */
    public City place(Terrain terrain, BuildingKind kind, int x, int z) {
        BuildingDraft draft = BuildingDraft.of(terrain, this, kind, x, z);
        return kind.zone != null || draft.problem() != null ? this : pay(kind.cost, roads, utilities.with(draft.building()));
    }

    /** Tiende un cable entre dos celdas. Devuelve la misma ciudad si no se puede. */
    public City wire(Terrain terrain, int from, int to) {
        LineDraft draft = LineDraft.of(terrain, this, from, to);
        return draft.isValid() ? pay(draft.cost(), roads, utilities.withWires(draft.spans())) : this;
    }

    /** Entierra una tuberia entre dos celdas. Devuelve la misma ciudad si no se puede. */
    public City pipe(int from, int to) {
        PipeDraft draft = PipeDraft.of(this, from, to);
        return draft.isValid() ? pay(draft.cost(), roads, utilities.withPipes(draft.pipes())) : this;
    }

    /** Quita el edificio o el poste de una celda, con sus cables, o si no las tuberias. Devuelve la misma ciudad si no hay nada. */
    public City clear(int cell) {
        Building building = utilities.at(cell);
        if (building == null && !utilities.pylons().contains(cell)) {
            return utilities.hasPipe(cell) ? pay(-clearRefund(cell), roads, utilities.withoutPipes(cell)) : this;
        }
        return pay(-clearRefund(cell), roads, utilities.without(building == null ? cell : building.key()));
    }

    /** Lo que se recupera al quitar lo que hay en una celda. */
    public long clearRefund(int cell) {
        Building building = utilities.at(cell);
        return building != null ? building.refund() : utilities.pylons().contains(cell) ? LineDraft.PYLON_COST / 2
                : utilities.pipes().stream().filter(pipe -> pipe.touches(cell)).count() * PipeDraft.COST / 2;
    }
}
