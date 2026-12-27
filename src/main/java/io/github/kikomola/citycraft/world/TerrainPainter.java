package io.github.kikomola.citycraft.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.Roundabout;
import io.github.kikomola.citycraft.core.Terrain;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** El mapa en bloques: suelo, agua, hierba, arboles y carreteras. */
final class TerrainPainter {
    /** Por debajo no hay nada: no se ve nunca. */
    private static final int FLOOR_Y = Terrain.MIN_Y - 4;
    /** Lo que sobresale la copa de un arbol. */
    private static final int CROWN = 3;
    private static final Block[] FLOWERS = {Blocks.DANDELION, Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER};

    private final Landscape landscape;
    private final Terrain terrain;
    private final WorksPainter works;
    private final Map<Integer, Rise.Stage> rising;

    TerrainPainter(Landscape landscape) {
        this(landscape, Map.of());
    }

    /** @param rising los edificios que estan en obras */
    TerrainPainter(Landscape landscape, Map<Integer, Rise.Stage> rising) {
        this.rising = rising;
        this.landscape = landscape;
        this.terrain = landscape.terrain();
        this.works = new WorksPainter(landscape);
    }

    void paint(Canvas canvas) {
        for (int x = canvas.pos.getMinBlockX(); x <= canvas.pos.getMaxBlockX(); x++) {
            for (int z = canvas.pos.getMinBlockZ(); z <= canvas.pos.getMaxBlockZ(); z++) {
                column(canvas, x, z);
            }
        }
        for (int gx = grove(canvas.pos.getMinBlockX() - CROWN); gx <= grove(canvas.pos.getMaxBlockX() + CROWN); gx++) {
            for (int gz = grove(canvas.pos.getMinBlockZ() - CROWN); gz <= grove(canvas.pos.getMaxBlockZ() + CROWN); gz++) {
                Terrain.Tree tree = landscape.tree(gx, gz);
                if (tree != null) {
                    tree(canvas, tree);
                }
            }
        }
        for (Road road : landscape.roadsNear(canvas.pos.x, canvas.pos.z)) {
            landscape.plantedBy(road).forEach(tree -> tree(canvas, tree));
            Landscape.Lamp lamp = landscape.lamp(road);
            if (lamp != null) {
                works.lamp(canvas, lamp);
            }
            Landscape.Lamp planter = landscape.planter(road);
            if (planter != null) {
                works.planter(canvas, planter, road.direction() == 0);
            }
        }
        for (Roundabout ring : landscape.roundaboutsNear(canvas.pos.x, canvas.pos.z)) {
            works.island(canvas, ring);
            trees(ring).forEach(tree -> tree(canvas, tree));
        }
        landscape.buildingsNear(canvas.pos.x, canvas.pos.z).forEach(building -> Rise.paint(canvas, building, rising, works));
        landscape.pylonsNear(canvas.pos.x, canvas.pos.z).forEach(node -> works.pylon(canvas, node));
    }

    /** Los arboles que lleva una rotonda en medio. */
    private static List<Terrain.Tree> trees(Roundabout ring) {
        List<Terrain.Tree> trees = new ArrayList<>();
        if (ring.type() == RoadType.ROUNDABOUT_TREES) {
            trees.add(new Terrain.Tree((int) ring.centerX(), (int) ring.centerZ(), Terrain.Species.SPRUCE, 6));
            circle(trees, ring, 7, 6, Terrain.Species.BIRCH, 1);
            circle(trees, ring, 14, 12, Terrain.Species.OAK, 1);
        } else if (ring.type() == RoadType.ROUNDABOUT_FOUNTAIN) {
            circle(trees, ring, 16, 8, Terrain.Species.OAK, 0);
        }
        return trees;
    }

    private static void circle(List<Terrain.Tree> trees, Roundabout ring, double radius, int count, Terrain.Species species, int size) {
        for (int i = 0; i < count; i++) {
            double angle = 2 * Math.PI * (i + 0.5) / count;
            trees.add(new Terrain.Tree((int) Math.floor(ring.centerX() + Math.cos(angle) * radius), (int) Math.floor(ring.centerZ() + Math.sin(angle) * radius), species, size));
        }
    }

    private static int grove(int block) {
        return Math.floorDiv(block, Terrain.GROVE);
    }

    private void column(Canvas canvas, int x, int z) {
        Landscape.Column column = landscape.column(x, z);
        int top = column.ground();
        Terrain.Surface surface = column.paving() == null && top == terrain.groundY(x, z) || column.bridge() ? terrain.surface(x, z)
                : top <= Terrain.WATER_Y && terrain.groundY(x, z) <= Terrain.WATER_Y + 1 ? Terrain.Surface.SAND : Terrain.Surface.GRASS;
        BlockState under = (switch (surface) {
            case GRASS -> Blocks.DIRT;
            case ROCK -> Blocks.STONE;
            case SAND, SEABED -> Blocks.SAND;
        }).defaultBlockState();
        canvas.set(x, FLOOR_Y, z, Blocks.BEDROCK.defaultBlockState());
        for (int y = FLOOR_Y + 1; y < top; y++) {
            canvas.set(x, y, z, y < top - 3 ? Blocks.STONE.defaultBlockState() : under);
        }
        if (column.under() != null) {
            bore(canvas, x, z, column.under(), top);
        }
        double roll = terrain.scatter(x, z, 0);
        canvas.set(x, top, z, (switch (surface) {
            case GRASS -> Blocks.GRASS_BLOCK;
            case ROCK -> roll < 0.3 ? Blocks.ANDESITE : roll < 0.4 ? Blocks.COBBLESTONE : Blocks.STONE;
            case SAND -> Blocks.SAND;
            case SEABED -> roll < 0.12 ? Blocks.GRAVEL : Blocks.SAND;
        }).defaultBlockState());
        if (column.under() != null && column.under().mouth() && column.paving() == null) {
            // El remate de la boca, con su pretil.
            canvas.set(x, top, z, Blocks.STONE_BRICKS.defaultBlockState());
            canvas.set(x, top + 1, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
            return;
        }
        // Una zanja puede quedar por debajo del agua, pero no se inunda.
        for (int y = top + 1; y <= Terrain.WATER_Y && (column.paving() == null || column.bridge()); y++) {
            canvas.set(x, y, z, Blocks.WATER.defaultBlockState());
        }
        Landscape.Deck over = column.over();
        if (over != null) {
            // Los pilares, solo donde no estorban: en el campo y en las medianas.
            boolean open = column.paving() == null || column.paving() == Landscape.Paving.MEDIAN;
            deck(canvas, x, z, over.paving(), over.deck(), over.edge(), open ? Math.max(top, column.deck() / 2 - 1) : over.deck());
        }
        if (column.paving() != null) {
            pave(canvas, x, z, column);
        } else if (over != null) {
            return; // a la sombra no crecen flores
        } else if (surface == Terrain.Surface.GRASS) {
            // Las flores salen en corros: el mismo tipo en cada cuadro de 24 bloques.
            boolean meadow = terrain.scatter(x >> 3, z >> 3, 1) < 0.12;
            if (meadow && roll < 0.14) {
                canvas.set(x, top + 1, z, FLOWERS[(int) (terrain.scatter(Math.floorDiv(x, 24), Math.floorDiv(z, 24), 2) * FLOWERS.length)].defaultBlockState());
            } else if (roll > 0.94) {
                canvas.set(x, top + 1, z, Blocks.SHORT_GRASS.defaultBlockState());
            }
        }
    }

    /** El hueco de un tunel, con sus paredes, su techo y la fachada de la boca. @param ground el suelo de encima */
    private static void bore(Canvas canvas, int x, int z, Landscape.Under under, int ground) {
        int top = under.top();
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        for (int y = top; y <= top + 5; y++) {
            boolean open = under.paving() != null && y > top && y < top + 5;
            canvas.set(x, y, z, open ? Blocks.AIR.defaultBlockState() : y == top && under.paving() != null ? surface(under.paving(), false) : stone);
        }
        if (under.mouth()) {
            for (int y = top + 6; y < ground; y++) {
                canvas.set(x, y, z, stone);
            }
            if (under.paving() != null) {
                canvas.set(x, top + 5, z, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
            }
        }
    }

    // --- Carreteras ---

    private void pave(Canvas canvas, int x, int z, Landscape.Column column) {
        if (column.paving() == Landscape.Paving.LOT) {
            canvas.set(x, column.ground(), z, (terrain.scatter(x, z, 5) < 0.25 ? Blocks.ANDESITE : Blocks.GRAVEL).defaultBlockState());
            return;
        }
        boolean green = !column.bridge() && (column.paving() == Landscape.Paving.MEDIAN || column.paving() == Landscape.Paving.VERGE);
        boolean half = column.deck() % 2 != 0;
        int top = (column.deck() - 1) / 2;
        if (green) {
            // La hierba no tiene losa: se queda en el escalon de abajo.
            int y = half ? top - 1 : top;
            canvas.set(x, top, z, Blocks.AIR.defaultBlockState());
            canvas.set(x, y, z, Blocks.GRASS_BLOCK.defaultBlockState());
            if (column.paving() == Landscape.Paving.MEDIAN && terrain.scatter(x, z, 4) < 0.3) {
                canvas.leaf(x, y + 1, z, Blocks.AZALEA_LEAVES);
            }
            return;
        }
        if (column.bridge()) {
            deck(canvas, x, z, column.paving(), column.deck(), column.edge(), column.ground());
        } else {
            canvas.set(x, top, z, column.paving() == Landscape.Paving.DIRT ? Blocks.DIRT_PATH.defaultBlockState() : surface(column.paving(), half));
            if (column.paving() == Landscape.Paving.WALL) {
                screen(canvas, x, top + 1, z);
            }
        }
    }

    /** Una calzada en el aire, con su pretil y sus pilares. @param ground donde se apoyan */
    private static void deck(Canvas canvas, int x, int z, Landscape.Paving paving, int deck, boolean edge, int ground) {
        int top = (deck - 1) / 2;
        canvas.set(x, top - 1, z, Blocks.STONE_BRICKS.defaultBlockState());
        if (edge) {
            canvas.set(x, top, z, Blocks.STONE_BRICKS.defaultBlockState());
            canvas.set(x, top + 1, z, Blocks.STONE_BRICK_SLAB.defaultBlockState());
            if (paving == Landscape.Paving.WALL) {
                screen(canvas, x, top + 1, z);
            }
            return;
        }
        if (isPillar(x, z)) {
            for (int y = ground + 1; y < top - 1; y++) {
                canvas.set(x, y, z, Blocks.STONE_BRICKS.defaultBlockState());
            }
        }
        canvas.set(x, top, z, surface(paving, deck % 2 != 0));
    }

    /** La pantalla contra el ruido: un zocalo y cristal, con un montante de vez en cuando. */
    private static void screen(Canvas canvas, int x, int y, int z) {
        boolean post = Math.floorMod(x + z, 6) == 0;
        canvas.set(x, y, z, Blocks.CYAN_TERRACOTTA.defaultBlockState());
        for (int dy = 1; dy <= 2; dy++) {
            canvas.set(x, y + dy, z, (post ? Blocks.GRAY_CONCRETE : Blocks.LIGHT_BLUE_STAINED_GLASS).defaultBlockState());
        }
    }

    /** Pizarra pulida, y no hormigon, porque tiene losa: asi las cuestas son del mismo color. */
    private static BlockState surface(Landscape.Paving paving, boolean half) {
        return (switch (paving) {
            case ASPHALT -> half ? Blocks.POLISHED_DEEPSLATE_SLAB : Blocks.POLISHED_DEEPSLATE;
            case TRAM -> half ? Blocks.POLISHED_ANDESITE_SLAB : Blocks.POLISHED_ANDESITE;
            case BUS -> half ? Blocks.RED_NETHER_BRICK_SLAB : Blocks.RED_NETHER_BRICKS;
            case BIKE -> half ? Blocks.CUT_COPPER_SLAB : Blocks.CUT_COPPER;
            case DIRT -> Blocks.SPRUCE_PLANKS; // en un puente; en el suelo es un camino
            case PLAZA -> half ? Blocks.BRICK_SLAB : Blocks.BRICKS;
            case RAIL -> half ? Blocks.COBBLESTONE_SLAB : Blocks.COBBLESTONE;
            case PARKING -> half ? Blocks.STONE_SLAB : Blocks.STONE;
            default -> half ? Blocks.SMOOTH_STONE_SLAB : Blocks.SMOOTH_STONE;
        }).defaultBlockState();
    }

    /** Cuatro bloques en el centro de una celda si y otra no. */
    private static boolean isPillar(int x, int z) {
        int dx = Math.floorMod(x, Grid.CELL);
        int dz = Math.floorMod(z, Grid.CELL);
        return (dx == 3 || dx == 4) && (dz == 3 || dz == 4) && (Grid.cell(x) + Grid.cell(z)) % 2 == 0;
    }

    // --- Arboles ---

    private void tree(Canvas canvas, Terrain.Tree tree) {
        int y = landscape.column(tree.x(), tree.z()).ground() + 1;
        if (tree.species() == Terrain.Species.SPRUCE) {
            spruce(canvas, tree.x(), y, tree.z(), tree.size());
        } else {
            boolean birch = tree.species() == Terrain.Species.BIRCH;
            round(canvas, tree.x(), y, tree.z(), 4 + tree.size(), birch ? Blocks.BIRCH_LOG : Blocks.OAK_LOG,
                    birch ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES);
        }
    }

    private void round(Canvas canvas, int x, int y, int z, int height, Block log, Block leaves) {
        canvas.set(x, y - 1, z, Blocks.DIRT.defaultBlockState());
        for (int i = 0; i < height; i++) {
            canvas.set(x, y + i, z, log.defaultBlockState());
        }
        for (int dy = -2; dy <= 1; dy++) {
            int radius = dy < 0 ? 2 : 1;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    boolean corner = Math.abs(dx) == radius && Math.abs(dz) == radius;
                    if (!corner || dy == -2 && terrain.scatter(x + dx, z + dz, 3) < 0.5) {
                        canvas.leaf(x + dx, y + height - 1 + dy, z + dz, leaves);
                    }
                }
            }
        }
    }

    private static void spruce(Canvas canvas, int x, int y, int z, int size) {
        int height = 6 + size;
        canvas.set(x, y - 1, z, Blocks.DIRT.defaultBlockState());
        for (int i = 0; i < height; i++) {
            canvas.set(x, y + i, z, Blocks.SPRUCE_LOG.defaultBlockState());
        }
        canvas.leaf(x, y + height, z, Blocks.SPRUCE_LEAVES);
        for (int i = 2; i < height; i++) {
            int fromTop = height - i;
            int radius = fromTop <= 1 ? 1 : fromTop % 2 == 0 ? 1 : Math.min(3, 1 + fromTop / 3);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= radius + (radius > 1 ? 1 : 0)) {
                        canvas.leaf(x + dx, y + i, z + dz, Blocks.SPRUCE_LEAVES);
                    }
                }
            }
        }
    }
}
