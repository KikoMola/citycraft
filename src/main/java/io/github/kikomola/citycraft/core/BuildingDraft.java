package io.github.kikomola.citycraft.core;

import java.util.Locale;

import javax.annotation.Nullable;

/** Un edificio a punto de colocarse, con lo que lo impide, o {@code null}. */
public record BuildingDraft(Building building, @Nullable Problem problem) {
    /** Lo mas que puede cambiar el terreno dentro del solar. */
    private static final int UNEVEN = 8;

    public enum Problem {
        OUTSIDE, OCCUPIED, WATER, UNEVEN, NO_ROAD, MONEY;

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
            road |= gap < 2 && other.type().buildable;
        }
        return new BuildingDraft(building, occupied ? Problem.OCCUPIED : wet ? Problem.WATER : high - low > UNEVEN ? Problem.UNEVEN
                : kind.needsRoad && !road ? Problem.NO_ROAD : kind.cost > city.money() ? Problem.MONEY : null);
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
