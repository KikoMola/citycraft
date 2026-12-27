package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

/** Las celdas reservadas. Inmutable. Una carretera o un edificio encima no borran la zona: vuelve a verse si se quitan. */
public final class Zones {
    public static final Zones EMPTY = new Zones(Map.of());
    /** Hasta donde se puede reservar desde una calle, en celdas. */
    public static final int DEPTH = 4;
    private static final int[] DX = {0, 1, 0, -1};
    private static final int[] DZ = {-1, 0, 1, 0};
    private static final int NONE = 15;
    /** La 0.1 guardaba la zona en tres bits. Ahora son cuatro, y los numeros van en negativo para distinguirlos. */
    private static final int OLD_BITS = 3;
    private static final int BITS = 4;
    private static final int OLD_ZONES = 5;

    private final Map<Integer, Zone> cells;

    private Zones(Map<Integer, Zone> cells) {
        this.cells = cells;
    }

    @Nullable
    public Zone at(int cell) {
        return cells.get(cell);
    }

    public Set<Integer> cells() {
        return cells.keySet();
    }

    /** @param zone {@code null} para quitarla */
    Zones paint(Set<Integer> painted, @Nullable Zone zone) {
        Map<Integer, Zone> next = new HashMap<>(cells);
        boolean changed = false;
        for (int cell : painted) {
            changed |= (zone == null ? next.remove(cell) : next.put(cell, zone)) != zone;
        }
        return changed ? new Zones(next) : this;
    }

    // --- Lo que se puede reservar ---

    /**
     * Un sitio pegado a una calle.
     *
     * @param node  la celda de la calle
     * @param cell  la celda que da a ella
     * @param facing hacia donde queda la calle
     */
    record Front(int node, int cell, int facing) {
    }

    /** Los frentes de todas las calles rectas. En las diagonales aun no crece nada. */
    static List<Front> fronts(RoadNetwork network) {
        Set<Front> fronts = new HashSet<>();
        for (Road road : network.roads()) {
            if (!road.type().street || road.type().ring > 0 || road.isDiagonal() || road.isOver() || road.isUnder()) {
                continue;
            }
            // Una carretera de este a oeste tiene frentes al norte y al sur, y al reves.
            for (int facing = road.direction() == 0 ? 0 : 1; facing < 4; facing += 2) {
                int away = (road.type().half + Grid.CELL / 2) / Grid.CELL;
                for (int node : new int[] {road.start(), road.end()}) {
                    int x = Road.nodeX(node) - DX[facing] * away;
                    int z = Road.nodeZ(node) - DZ[facing] * away;
                    if (network.parcels().contains(x, z)) {
                        fronts.add(new Front(node, Road.node(x, z), facing));
                    }
                }
            }
        }
        List<Front> sorted = new ArrayList<>(fronts);
        sorted.sort((one, other) -> one.cell != other.cell ? Integer.compare(one.cell, other.cell) : Integer.compare(one.facing, other.facing));
        return sorted;
    }

    /** Las celdas libres y secas que quedan a menos de {@link #DEPTH} de una calle. */
    public static Set<Integer> available(Terrain terrain, RoadNetwork network, Utilities utilities) {
        Set<Integer> cells = new HashSet<>();
        for (Front front : fronts(network)) {
            for (int back = 0; back < DEPTH; back++) {
                int x = Road.nodeX(front.cell) - DX[front.facing] * back;
                int z = Road.nodeZ(front.cell) - DZ[front.facing] * back;
                int cell = Road.node(x, z);
                if (!network.parcels().contains(x, z) || !terrain.isDry(x, z)) {
                    break;
                }
                if (!cells.contains(cell) && utilities.isFree(cell) && !isPaved(network, x, z)) {
                    cells.add(cell);
                }
            }
        }
        return cells;
    }

    /** Si una carretera se mete en una celda. */
    static boolean isPaved(RoadNetwork network, int x, int z) {
        if (network.roundaboutAt(Grid.center(x), Grid.center(z), Grid.CELL / 2.0 - 0.5) != null) {
            return true;
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (Road road : network.around(Road.node(x + dx, z + dz))) {
                    if (road.distance(Grid.center(x), Grid.center(z)) < road.type().half + Grid.CELL / 2.0 - 0.5) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Las celdas de un rectangulo que estan entre las que se pueden reservar. */
    public static Set<Integer> inside(Set<Integer> available, int from, int to) {
        Set<Integer> inside = new HashSet<>();
        for (int x = Math.min(Road.nodeX(from), Road.nodeX(to)); x <= Math.max(Road.nodeX(from), Road.nodeX(to)); x++) {
            for (int z = Math.min(Road.nodeZ(from), Road.nodeZ(to)); z <= Math.max(Road.nodeZ(from), Road.nodeZ(to)); z++) {
                if (available.contains(Road.node(x, z))) {
                    inside.add(Road.node(x, z));
                }
            }
        }
        return inside;
    }

    // --- Solares ---

    /**
     * Donde cabe un edificio.
     *
     * @param node la celda de calle a la que da su entrada
     */
    record Plot(Building building, int node) {
    }

    /** Los solares libres de una zona en los que cabe su edificio. */
    List<Plot> plots(Terrain terrain, RoadNetwork network, Utilities utilities, List<Front> fronts, Zone.Group group) {
        List<Plot> plots = new ArrayList<>();
        Set<Front> all = new HashSet<>(fronts);
        for (Front front : fronts) {
            Zone zone = cells.get(front.cell);
            if (zone == null || zone.group != group || !utilities.isFree(front.cell)) {
                continue;
            }
            Plot plot = plot(terrain, network, utilities, all, front, zone);
            if (plot != null) {
                plots.add(plot);
            }
        }
        return plots;
    }

    @Nullable
    private Plot plot(Terrain terrain, RoadNetwork network, Utilities utilities, Set<Front> fronts, Front front, Zone zone) {
        BuildingKind kind = BuildingKind.of(zone);
        int facing = front.facing;
        // A lo largo de la calle se cuenta hacia el este o hacia el sur.
        int alongX = facing % 2 == 0 ? 1 : 0;
        int alongZ = 1 - alongX;
        int street = network.level(front.node);
        int minX = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        for (int i = 0; i < kind.width; i++) {
            int faceX = Road.nodeX(front.cell) + alongX * i;
            int faceZ = Road.nodeZ(front.cell) + alongZ * i;
            int node = Road.node(Road.nodeX(front.node) + alongX * i, Road.nodeZ(front.node) + alongZ * i);
            if (!fronts.contains(new Front(node, Road.node(faceX, faceZ), facing)) || Math.abs(network.level(node) - street) > 2) {
                return null;
            }
            for (int back = 0; back < kind.depth; back++) {
                int x = faceX - DX[facing] * back;
                int z = faceZ - DZ[facing] * back;
                int cell = Road.node(x, z);
                if (cells.get(cell) != zone || !utilities.isFree(cell) || !network.parcels().contains(x, z) || !terrain.isDry(x, z) || isPaved(network, x, z)
                        || Math.abs(terrain.groundY((int) Grid.center(x), (int) Grid.center(z)) - street) > 6) {
                    return null;
                }
                minX = Math.min(minX, x);
                minZ = Math.min(minZ, z);
            }
        }
        return new Plot(new Building(kind, minX, minZ, street, facing, false), front.node);
    }

    // --- Guardar y mandar ---

    public List<Integer> pack() {
        return cells.entrySet().stream().map(entry -> pack(entry.getKey(), entry.getValue().ordinal())).sorted().toList();
    }

    private static int pack(int cell, int zone) {
        return ~(cell << BITS | zone);
    }

    public static Zones unpack(List<Integer> packed) {
        return EMPTY.apply(packed);
    }

    /** Lo que cambia: cada celda con su zona nueva, o sin ninguna. */
    public List<Integer> patchTo(Zones next) {
        List<Integer> patch = new ArrayList<>();
        next.cells.forEach((cell, zone) -> {
            if (cells.get(cell) != zone) {
                patch.add(pack(cell, zone.ordinal()));
            }
        });
        cells.keySet().stream().filter(cell -> !next.cells.containsKey(cell)).forEach(cell -> patch.add(pack(cell, NONE)));
        return patch;
    }

    public Zones apply(List<Integer> patch) {
        Map<Integer, Zone> next = new HashMap<>(cells);
        for (int packed : patch) {
            int bits = packed < 0 ? BITS : OLD_BITS;
            int number = packed < 0 ? ~packed : packed;
            int cell = number >>> bits;
            int zone = number & (1 << bits) - 1;
            if (zone < Zone.values().length && (packed < 0 || zone < OLD_ZONES)) {
                next.put(cell, Zone.values()[zone]);
            } else {
                next.remove(cell);
            }
        }
        return new Zones(next);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Zones zones && cells.equals(zones.cells);
    }

    @Override
    public int hashCode() {
        return cells.hashCode();
    }
}
