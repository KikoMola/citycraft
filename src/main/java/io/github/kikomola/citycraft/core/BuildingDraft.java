package io.github.kikomola.citycraft.core;

import java.util.Locale;

import javax.annotation.Nullable;

/** Un edificio a punto de colocarse, con lo que lo impide, o {@code null}. */
public record BuildingDraft(Building building, @Nullable Problem problem) {
    /** Lo mas que puede cambiar el terreno dentro del solar. */
    private static final int UNEVEN = 8;

    public enum Problem {
        OUTSIDE, OCCUPIED, WATER, UNEVEN, NO_ROAD, NO_SHORE, MONEY;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static BuildingDraft of(Terrain terrain, City city, BuildingKind kind, int x, int z) {
        if (!Grid.contains(x, z) || !Grid.contains(x + kind.width - 1, z + kind.depth - 1)) {
            return new BuildingDraft(new Building(kind, Math.clamp(x, 0, Grid.SIZE - kind.width), Math.clamp(z, 0, Grid.SIZE - kind.depth), Terrain.WATER_Y + 1),
                    Problem.OUTSIDE);
        }
        boolean wet = false;
        boolean occupied = false;
        int low = Integer.MAX_VALUE;
        int high = 0;
        long sum = 0;
        for (int cx = x; cx < x + kind.width; cx++) {
            for (int cz = z; cz < z + kind.depth; cz++) {
                wet |= !terrain.isDry(cx, cz);
                occupied |= !city.utilities().isFree(Road.node(cx, cz));
                int y = terrain.groundY((int) Grid.center(cx), (int) Grid.center(cz));
                low = Math.min(low, y);
                high = Math.max(high, y);
                sum += y;
            }
        }
        Building building = new Building(kind, x, z, Math.max(Terrain.WATER_Y + 1, (int) Math.round((double) sum / (kind.width * kind.depth))));
        boolean road = false;
        for (Road other : city.roads().roads()) {
            double gap = gap(building, other) - other.type().half;
            occupied |= gap < -0.5;
            road |= other.type().buildable && faces(building, other);
        }
        return new BuildingDraft(building, occupied ? Problem.OCCUPIED : wet ? Problem.WATER : high - low > UNEVEN ? Problem.UNEVEN
                : kind.site == BuildingKind.Site.STREET && !road ? Problem.NO_ROAD
                : kind.site == BuildingKind.Site.SHORE && !onShore(terrain, building) ? Problem.NO_SHORE : kind.cost > city.money() ? Problem.MONEY : null);
    }

    /** Hasta donde se busca orilla alrededor del raton, en celdas. */
    private static final int SNAP = 4;

    /** Lo mismo que {@link #of}, pero lo que va en la orilla se engancha al sitio bueno mas cercano, si lo hay. */
    public static BuildingDraft near(Terrain terrain, City city, BuildingKind kind, int x, int z) {
        BuildingDraft best = of(terrain, city, kind, x, z);
        if (kind.site != BuildingKind.Site.SHORE || best.problem() == null || best.problem() == Problem.MONEY) {
            return best;
        }
        int bestDistance = Integer.MAX_VALUE;
        for (int dx = -SNAP; dx <= SNAP; dx++) {
            for (int dz = -SNAP; dz <= SNAP; dz++) {
                int distance = dx * dx + dz * dz;
                if (distance < bestDistance) {
                    BuildingDraft other = of(terrain, city, kind, x + dx, z + dz);
                    if (other.problem() == null || other.problem() == Problem.MONEY) {
                        best = other;
                        bestDistance = distance;
                    }
                }
            }
        }
        return best;
    }

    /** Si alguna de las celdas de alrededor es de agua. */
    private static boolean onShore(Terrain terrain, Building building) {
        for (int x = building.x() - 1; x <= building.x() + building.kind().width; x++) {
            for (int z = building.z() - 1; z <= building.z() + building.kind().depth; z++) {
                if (terrain.isWater((int) Grid.center(x), (int) Grid.center(z))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Si un solar da a una calle. */
    static boolean faces(Building building, Road road) {
        return gap(building, road) - road.type().half < 2;
    }

    /** Lo que dista el eje de un tramo de un solar. */
    static double gap(Building building, Road road) {
        double least = Double.MAX_VALUE;
        for (int i = 0; i <= 8; i++) {
            least = Math.min(least, building.distance(road.worldX(i / 8.0), road.worldZ(i / 8.0)));
        }
        return least;
    }
}
