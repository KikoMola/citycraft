package io.github.kikomola.citycraft.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.Grid;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/**
 * Un edificio de zona, o un sitio de todos, a grandes rasgos, para verlo de lejos: unas cuantas cajas sacadas de sus propios bloques. Asi cada
 * forma nueva se ve bien de lejos sin tener que dibujarla dos veces.
 *
 * @param x    desde la esquina noroeste del solar, en bloques
 * @param side el color de las fachadas
 * @param roof el del tejado
 */
public record Silhouette(int x, int z, int width, int depth, int top, int side, int roof) {
    /** Lo que mide de lado cada trozo que se mira, y de cuanto en cuanto se redondea la altura. */
    private static final int CELL = 2;
    /** Dos trozos con colores mas parecidos que esto son el mismo. */
    private static final int ALIKE = 70;
    /** Desde aqui la altura se redondea al doble. */
    private static final int TALL = 12;
    private static final Map<Integer, List<Silhouette>> KNOWN = new ConcurrentHashMap<>();

    /** Las cajas de un edificio. Se guardan: iguales salen muchos. */
    public static List<Silhouette> of(Building building) {
        int look = Math.floorMod(building.x() * 7 + building.z() * 13, 4);
        int key = (((building.kind().ordinal() * 8 + building.grade()) * 8 + building.design()) * 4 + look) * 4 + building.facing();
        return KNOWN.computeIfAbsent(key * 2 + (building.abandoned() ? 1 : 0), fresh -> trace(building));
    }

    /** Lo que mide de alto un edificio, sea el que sea, en bloques. */
    public static int height(Building building) {
        BuildingKind kind = building.kind();
        return switch (kind) {
            case WIND -> WorksPainter.HUB + 13; // con las aspas
            case COAL -> WorksPainter.CHIMNEY + 2;
            case PUMP, TOWER, DRAIN, FOUNTAIN, PLAYGROUND, PARK, SPORTS -> 14;
            // Estos no salen de sus bloques, sino que van dibujados aparte: basta con lo que mide el mas alto.
            case LANDFILL, RECYCLER, STATION, HEADQUARTERS, PRISON, CLINIC, HEALTH_CENTRE, HOSPITAL, CEMETERY, CREMATORIUM, NURSERY, PRIMARY_SCHOOL, SECONDARY_SCHOOL, UNIVERSITY,
                    FIRE_STATION, FIRE_HEADQUARTERS, INCINERATOR -> ServicePainter.FLUE + 4;
            default -> of(building).stream().mapToInt(Silhouette::top).max().orElse(0);
        };
    }

    private static List<Silhouette> trace(Building building) {
        Sketch sketch = new Sketch(building);
        if (building.kind().isAirport()) {
            Runways.paint(sketch, building);
        } else if (building.kind().site == BuildingKind.Site.QUAY) {
            Quays.paint(sketch, building);
        } else if (building.kind().isRail()) {
            Stations.paint(sketch, building);
        } else if (building.kind().isWonder()) {
            Wonders.paint(sketch, building);
        } else if (building.kind().zone != null) {
            ZonePainter.paint(sketch, building);
        } else if (building.kind().isTrade()) {
            Depots.paint(sketch, building);
        } else {
            Commons.paint(sketch, building);
        }
        int wide = building.width() * Grid.CELL / CELL;
        int deep = building.depth() * Grid.CELL / CELL;
        Silhouette[] cells = new Silhouette[wide * deep];
        for (int i = 0; i < cells.length; i++) {
            cells[i] = sketch.cell(i % wide * CELL, i / wide * CELL);
        }
        List<Silhouette> boxes = new ArrayList<>();
        boolean[] used = new boolean[cells.length];
        for (int i = 0; i < cells.length; i++) {
            if (used[i]) {
                continue;
            }
            // Crece hacia el este todo lo que puede, y luego hacia el sur.
            int x = i % wide;
            int z = i / wide;
            int w = 1;
            while (x + w < wide && !used[i + w] && cells[i].isLike(cells[i + w])) {
                w++;
            }
            int d = 1;
            while (z + d < deep && fits(cells, used, cells[i], x, z + d, w, wide)) {
                d++;
            }
            for (int dz = 0; dz < d; dz++) {
                Arrays.fill(used, i + dz * wide, i + dz * wide + w, true);
            }
            boxes.add(new Silhouette(x * CELL, z * CELL, w * CELL, d * CELL, cells[i].top, cells[i].side, cells[i].roof));
        }
        return List.copyOf(boxes);
    }

    private static boolean fits(Silhouette[] cells, boolean[] used, Silhouette first, int x, int z, int w, int wide) {
        for (int dx = 0; dx < w; dx++) {
            int i = z * wide + x + dx;
            if (used[i] || !first.isLike(cells[i])) {
                return false;
            }
        }
        return true;
    }

    private boolean isLike(Silhouette other) {
        return top == other.top && near(roof, other.roof) && (top == 0 || near(side, other.side));
    }

    private static boolean near(int one, int other) {
        return Math.abs((one >> 16 & 255) - (other >> 16 & 255)) + Math.abs((one >> 8 & 255) - (other >> 8 & 255)) + Math.abs((one & 255) - (other & 255)) < ALIKE;
    }

    /** Un solar suelto en memoria. */
    private static final class Sketch extends Canvas {
        private final Building building;
        private final int wide;
        private final int deep;
        private final Block[] blocks;

        Sketch(Building building) {
            super(ChunkPos.ZERO);
            this.building = building;
            this.wide = building.width() * Grid.CELL;
            this.deep = building.depth() * Grid.CELL;
            this.blocks = new Block[wide * deep * HEIGHT];
            Arrays.fill(blocks, Blocks.AIR);
        }

        private int index(int x, int y, int z) {
            return ((z - building.z() * Grid.CELL) * wide + x - building.x() * Grid.CELL) * HEIGHT + y;
        }

        @Override
        boolean contains(int x, int z) {
            int dx = x - building.x() * Grid.CELL;
            int dz = z - building.z() * Grid.CELL;
            return dx >= 0 && dz >= 0 && dx < wide && dz < deep;
        }

        @Override
        BlockState read(int x, int y, int z) {
            return blocks[index(x, y, z)].defaultBlockState();
        }

        @Override
        void write(int x, int y, int z, BlockState state) {
            blocks[index(x, y, z)] = state.getBlock();
        }

        /** Un trozo: la altura que tiene la mayor parte, el color de lo que se ve arriba y el de lo que hay debajo. */
        Silhouette cell(int x, int z) {
            int ground = building.level() + 1;
            int[] tops = new int[CELL * CELL];
            for (int i = 0; i < tops.length; i++) {
                int column = ((z + i / CELL) * wide + x + i % CELL) * HEIGHT;
                int y = HEIGHT - 1;
                while (y >= ground && blocks[column + y] == Blocks.AIR) {
                    y--;
                }
                tops[i] = y - ground + 1;
            }
            int[] sorted = tops.clone();
            Arrays.sort(sorted);
            int top = sorted[sorted.length / 2];
            Mean roof = new Mean();
            Mean side = new Mean();
            for (int i = 0; i < tops.length; i++) {
                int column = ((z + i / CELL) * wide + x + i % CELL) * HEIGHT + ground;
                roof.add(blocks[column + tops[i] - 1]);
                for (int y = 0; y < Math.min(top, tops[i]) - 1; y++) {
                    side.add(blocks[column + y]);
                }
            }
            int covered = roof.color(0x808080);
            return new Silhouette(x, z, CELL, CELL, top - top % (top < CELL ? 1 : top < TALL ? CELL : 2 * CELL), side.color(covered), covered);
        }
    }

    /** El color medio de unos cuantos bloques. */
    private static final class Mean {
        private int red;
        private int green;
        private int blue;
        private int count;

        void add(Block block) {
            // El fondo oscuro de detras de las ventanas no se ve.
            if (block != Blocks.AIR && block != Blocks.GRAY_TERRACOTTA) {
                int color = block == Blocks.GRASS_BLOCK ? 0x6C9A48 : block.defaultMapColor() == MapColor.PLANT ? 0x3E5C2A : block.defaultMapColor().col;
                red += color >> 16 & 255;
                green += color >> 8 & 255;
                blue += color & 255;
                count++;
            }
        }

        int color(int none) {
            return count == 0 ? none : red / count << 16 | green / count << 8 | blue / count;
        }
    }
}
