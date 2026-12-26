package io.github.kikomola.citycraft.core;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

/** Los edificios colocados, el tendido electrico y las tuberias. Inmutable. Los postes salen de los cables: donde acaba uno hay un poste. */
public final class Utilities {
    public static final Utilities EMPTY = new Utilities(List.of(), Set.of(), Set.of());

    private final Map<Integer, Building> buildings = new HashMap<>();
    private final Set<Span> spans;
    /** Las tuberias, a tramos entre celdas vecinas. */
    private final Set<Span> pipes;
    private final Map<Integer, Building> byCell = new HashMap<>();
    private final Set<Integer> pylons = new HashSet<>();

    public Utilities(Collection<Building> buildings, Collection<Span> spans, Collection<Span> pipes) {
        this.spans = Set.copyOf(spans);
        this.pipes = Set.copyOf(pipes);
        for (Building building : buildings) {
            this.buildings.put(building.key(), building);
            for (int x = 0; x < building.kind().width; x++) {
                for (int z = 0; z < building.kind().depth; z++) {
                    byCell.put(Road.node(building.x() + x, building.z() + z), building);
                }
            }
        }
        for (Span span : this.spans) {
            pylons.add(span.from());
            pylons.add(span.to());
        }
        pylons.removeAll(this.buildings.keySet());
    }

    public Collection<Building> buildings() {
        return buildings.values();
    }

    public Set<Span> spans() {
        return spans;
    }

    public Set<Span> pipes() {
        return pipes;
    }

    /** Si alguna tuberia pasa por una celda. */
    public boolean hasPipe(int cell) {
        return pipes.stream().anyMatch(pipe -> pipe.touches(cell));
    }

    public Set<Integer> pylons() {
        return pylons;
    }

    /** El edificio que ocupa una celda. */
    @Nullable
    public Building at(int cell) {
        return byCell.get(cell);
    }

    /** El edificio de una clave, que es tambien a donde se enganchan sus cables. */
    @Nullable
    public Building building(int key) {
        return buildings.get(key);
    }

    public boolean isFree(int cell) {
        return !byCell.containsKey(cell) && !pylons.contains(cell);
    }

    Utilities with(Building building) {
        Set<Building> all = new HashSet<>(buildings.values());
        all.add(building);
        return new Utilities(all, spans, pipes);
    }

    Utilities withWires(Collection<Span> added) {
        Set<Span> all = new HashSet<>(spans);
        all.addAll(added);
        return new Utilities(buildings.values(), all, pipes);
    }

    Utilities withPipes(Collection<Span> added) {
        Set<Span> all = new HashSet<>(pipes);
        all.addAll(added);
        return new Utilities(buildings.values(), spans, all);
    }

    Utilities withoutPipes(int cell) {
        return new Utilities(buildings.values(), spans, pipes.stream().filter(pipe -> !pipe.touches(cell)).toList());
    }

    /** Sin un edificio o un poste, ni los cables que llegaban a el. */
    Utilities without(int node) {
        return new Utilities(buildings.values().stream().filter(building -> building.key() != node).toList(),
                spans.stream().filter(span -> !span.touches(node)).toList(), pipes);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Utilities utilities && buildings.equals(utilities.buildings) && spans.equals(utilities.spans) && pipes.equals(utilities.pipes);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * buildings.hashCode() + spans.hashCode()) + pipes.hashCode();
    }
}
