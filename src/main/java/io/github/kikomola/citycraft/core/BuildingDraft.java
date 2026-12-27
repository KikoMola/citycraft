package io.github.kikomola.citycraft.core;

import java.util.Locale;

import javax.annotation.Nullable;

/** Un edificio a punto de colocarse, con lo que lo impide, o {@code null}. */
public record BuildingDraft(Building building, @Nullable Problem problem) {
    /** Lo mas que puede cambiar el terreno dentro del solar. */
    private static final int UNEVEN = 8;

    public enum Problem {
        OUTSIDE, OCCUPIED, WATER, UNEVEN, NO_ROAD, NO_SHORE, MONEY, TOO_SMALL;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static BuildingDraft of(Terrain terrain, City city, BuildingKind kind, int x, int z) {
        return of(terrain, city, kind, x, z, 0);
    }

    /** @param facing hacia donde tiene la calle, como en {@link Building} */
    public static BuildingDraft of(Terrain terrain, City city, BuildingKind kind, int x, int z, int facing) {
        int width = facing % 2 == 0 ? kind.width : kind.depth;
        int depth = facing % 2 == 0 ? kind.depth : kind.width;
        if (!Grid.contains(x, z) || !Grid.contains(x + width - 1, z + depth - 1)) {
            return new BuildingDraft(new Building(kind, Math.clamp(x, 0, Grid.SIZE - width), Math.clamp(z, 0, Grid.SIZE - depth), Terrain.WATER_Y + 1, facing, false),
                    Problem.OUTSIDE);
        }
        boolean wet = false;
        boolean occupied = false;
        int low = Integer.MAX_VALUE;
        int high = 0;
        long sum = 0;
        for (int cx = x; cx < x + width; cx++) {
            for (int cz = z; cz < z + depth; cz++) {
                wet |= !terrain.isDry(cx, cz);
                occupied |= !city.utilities().isFree(Road.node(cx, cz));
                int y = terrain.groundY((int) Grid.center(cx), (int) Grid.center(cz));
                low = Math.min(low, y);
                high = Math.max(high, y);
                sum += y;
            }
        }
        Building building = new Building(kind, x, z, Math.max(Terrain.WATER_Y + 1, (int) Math.round((double) sum / (width * depth))), facing, false);
        boolean road = false;
        for (Road other : city.roads().roads()) {
            if (other.isBuried()) {
                continue; // por debajo de un edificio puede pasar un tunel
            }
            double gap = gap(building, other) - other.type().half;
            occupied |= gap < -0.5;
            road |= other.type().street && other.type().ring == 0 && faces(building, other);
        }
        for (Roundabout ring : city.roads().roundabouts()) {
            occupied |= building.distance(ring.centerX(), ring.centerZ()) < ring.edge();
        }
        return new BuildingDraft(building, !city.budget().reached(kind.from) ? Problem.TOO_SMALL : occupied ? Problem.OCCUPIED : wet ? Problem.WATER : high - low > UNEVEN ? Problem.UNEVEN
                : kind.site == BuildingKind.Site.STREET && !road ? Problem.NO_ROAD
                : kind.site == BuildingKind.Site.SHORE && !onShore(terrain, building) ? Problem.NO_SHORE : kind.cost > city.money() ? Problem.MONEY : null);
    }

    /** Con el raton en su centro y la fachada hacia la calle, si la hay. */
    public static BuildingDraft towardsStreet(Terrain terrain, City city, BuildingKind kind, double worldX, double worldZ) {
        BuildingDraft best = null;
        int most = -1;
        for (int facing = 0; facing < 4; facing++) {
            int width = facing % 2 == 0 ? kind.width : kind.depth;
            int depth = facing % 2 == 0 ? kind.depth : kind.width;
            BuildingDraft draft = of(terrain, city, kind, (int) Math.round(worldX / Grid.CELL - width / 2.0), (int) Math.round(worldZ / Grid.CELL - depth / 2.0), facing);
            int score = Math.min(99, ahead(city.roads(), draft.building)) + (draft.problem == null || draft.problem == Problem.MONEY ? 100 : 0);
            if (score > most) {
                most = score;
                best = draft;
            }
        }
        return best;
    }

    /** Los tramos de calle que quedan justo delante de la fachada. */
    private static int ahead(RoadNetwork network, Building building) {
        int count = 0;
        for (Road road : network.roads()) {
            if (!road.type().street || road.type().ring > 0 || road.isOver() || road.isUnder() || !faces(building, road)) {
                continue;
            }
            double x = road.worldX(0.5) / Grid.CELL;
            double z = road.worldZ(0.5) / Grid.CELL;
            boolean alongX = x > building.x() && x < building.x() + building.width();
            boolean alongZ = z > building.z() && z < building.z() + building.depth();
            count += switch (building.facing()) {
                case 0 -> alongX && z < building.z();
                case 1 -> alongZ && x > building.x() + building.width();
                case 2 -> alongX && z > building.z() + building.depth();
                default -> alongZ && x < building.x();
            } ? 1 : 0;
        }
        return count;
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
        for (int x = building.x() - 1; x <= building.x() + building.width(); x++) {
            for (int z = building.z() - 1; z <= building.z() + building.depth(); z++) {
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
