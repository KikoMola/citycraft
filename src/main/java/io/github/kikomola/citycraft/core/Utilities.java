package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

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
        // Siempre en el mismo orden, para que dos partidas iguales lo recorran igual.
        for (Building building : buildings.stream().sorted(Comparator.comparingInt(Building::key)).toList()) {
            this.buildings.put(building.key(), building);
            for (int x = 0; x < building.width(); x++) {
                for (int z = 0; z < building.depth(); z++) {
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

    /** Lo que cambia de unas a otras. Los cables y las tuberias van enteros, o vacios si siguen igual. */
    public record Patch(List<Integer> removed, List<Integer> buildings, boolean lines, List<Integer> spans, List<Integer> pipes) {
    }

    public Patch patchTo(Utilities next) {
        List<Integer> added = new ArrayList<>();
        next.buildings.values().stream().filter(building -> !building.equals(buildings.get(building.key())))
                .forEach(building -> added.addAll(List.of(building.packPlace(), building.packKind())));
        List<Integer> removed = buildings.keySet().stream().filter(key -> !next.buildings.containsKey(key)).toList();
        boolean lines = !spans.equals(next.spans) || !pipes.equals(next.pipes);
        return new Patch(removed, added, lines, lines ? pack(next.spans) : List.of(), lines ? pack(next.pipes) : List.of());
    }

    public Utilities apply(Patch patch) {
        Map<Integer, Building> all = new HashMap<>(buildings);
        patch.removed.forEach(all::remove);
        for (int i = 0; i + 1 < patch.buildings.size(); i += 2) {
            Building building = Building.unpack(patch.buildings.get(i), patch.buildings.get(i + 1));
            all.put(building.key(), building);
        }
        return new Utilities(all.values(), patch.lines ? unpack(patch.spans) : spans, patch.lines ? unpack(patch.pipes) : pipes);
    }

    private static List<Integer> pack(Collection<Span> spans) {
        return spans.stream().flatMap(span -> Stream.of(span.from(), span.to())).toList();
    }

    private static List<Span> unpack(List<Integer> numbers) {
        return IntStream.range(0, numbers.size() / 2).mapToObj(i -> Span.between(numbers.get(2 * i), numbers.get(2 * i + 1))).toList();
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

    /** Cambia unos edificios por otros con la misma clave y quita los que ya no estan. */
    Utilities replace(Collection<Building> changed, Collection<Integer> fallen) {
        Map<Integer, Building> all = new HashMap<>(buildings);
        changed.forEach(building -> all.put(building.key(), building));
        fallen.forEach(all::remove);
        return new Utilities(all.values(), spans, pipes);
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
