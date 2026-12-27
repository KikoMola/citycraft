package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** De que barrio es cada celda. Inmutable. Un edificio es del barrio en el que tiene la esquina. */
public final class Districts {
    public static final Districts EMPTY = new Districts(Map.of(), Map.of());
    /** Los que caben: van numerados desde cero. */
    public static final int MOST = 12;
    /** En lugar de un barrio, quitar el que haya. */
    public static final int NONE = 15;
    private static final int BITS = 4;

    private final Map<Integer, Integer> cells;
    private final Map<Integer, District> all;

    private Districts(Map<Integer, Integer> cells, Map<Integer, District> all) {
        this.cells = cells;
        this.all = all;
    }

    public static Districts of(List<Integer> packed, Map<Integer, District> all) {
        return new Districts(Map.of(), all).apply(packed, all);
    }

    /** El numero del barrio de una celda, o {@link #NONE}. */
    public int at(int cell) {
        return cells.getOrDefault(cell, NONE);
    }

    /** Los que hay, por su numero. */
    public Map<Integer, District> all() {
        return all;
    }

    /** El barrio de una celda. Fuera de todos, uno sin normas. */
    public District in(int cell) {
        return all.getOrDefault(at(cell), District.NEW);
    }

    District in(Building building) {
        return in(building.key());
    }

    /** Las celdas de un barrio. */
    public List<Integer> cells(int id) {
        return cells.entrySet().stream().filter(entry -> entry.getValue() == id).map(Map.Entry::getKey).toList();
    }

    /** Pinta un rectangulo. Si el barrio no existia, se funda. @param id su numero, o {@link #NONE} para quitar los que haya */
    Districts paint(Parcels parcels, int id, int from, int to) {
        if (id != NONE && (id < 0 || id >= MOST) || !Grid.contains(Road.nodeX(from), Road.nodeZ(from)) || !Grid.contains(Road.nodeX(to), Road.nodeZ(to))) {
            return this;
        }
        Map<Integer, Integer> next = new HashMap<>(cells);
        boolean changed = false;
        for (int cell : inside(from, to)) {
            if (id != NONE && !parcels.contains(Road.nodeX(cell), Road.nodeZ(cell))) {
                continue;
            }
            Integer old = id == NONE ? next.remove(cell) : next.put(cell, id);
            changed |= (old == null ? NONE : old) != id;
        }
        if (!changed) {
            return this;
        }
        Map<Integer, District> now = new TreeMap<>(all);
        if (id != NONE) {
            now.putIfAbsent(id, District.NEW);
        }
        return new Districts(next, now);
    }

    /** Las celdas de un rectangulo. */
    public static List<Integer> inside(int from, int to) {
        List<Integer> inside = new ArrayList<>();
        for (int x = Math.min(Road.nodeX(from), Road.nodeX(to)); x <= Math.max(Road.nodeX(from), Road.nodeX(to)); x++) {
            for (int z = Math.min(Road.nodeZ(from), Road.nodeZ(to)); z <= Math.max(Road.nodeZ(from), Road.nodeZ(to)); z++) {
                inside.add(Road.node(x, z));
            }
        }
        return inside;
    }

    /** Cambia el nombre o las normas de uno que exista. */
    Districts with(int id, District district) {
        if (!all.containsKey(id) || !district.isValid() || all.get(id).equals(district)) {
            return this;
        }
        Map<Integer, District> now = new TreeMap<>(all);
        now.put(id, district);
        return new Districts(cells, now);
    }

    /** Lo borra del todo. */
    Districts without(int id) {
        if (!all.containsKey(id)) {
            return this;
        }
        Map<Integer, Integer> next = new HashMap<>(cells);
        next.values().removeAll(Set.of(id));
        Map<Integer, District> now = new TreeMap<>(all);
        now.remove(id);
        return new Districts(next, now);
    }

    // --- Guardar y mandar ---

    public List<Integer> pack() {
        return cells.entrySet().stream().map(entry -> entry.getKey() << BITS | entry.getValue()).sorted().toList();
    }

    /** Las celdas que cambian, con su barrio nuevo. */
    public List<Integer> patchTo(Districts next) {
        List<Integer> patch = new ArrayList<>();
        next.cells.forEach((cell, id) -> {
            if (at(cell) != id) {
                patch.add(cell << BITS | id);
            }
        });
        cells.keySet().stream().filter(cell -> !next.cells.containsKey(cell)).forEach(cell -> patch.add(cell << BITS | NONE));
        return patch;
    }

    public Districts apply(List<Integer> patch, Map<Integer, District> now) {
        Map<Integer, Integer> next = new HashMap<>(cells);
        for (int packed : patch) {
            int id = packed & NONE;
            if (now.containsKey(id)) {
                next.put(packed >>> BITS, id);
            } else {
                next.remove(packed >>> BITS);
            }
        }
        return new Districts(next, new TreeMap<>(now));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Districts districts && cells.equals(districts.cells) && all.equals(districts.all);
    }

    @Override
    public int hashCode() {
        return cells.hashCode() * 31 + all.hashCode();
    }
}
