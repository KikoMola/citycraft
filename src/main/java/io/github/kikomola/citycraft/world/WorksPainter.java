package io.github.kikomola.citycraft.world;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.Roundabout;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;

/** Los edificios, los postes y las farolas en bloques. */
public final class WorksPainter {
    /** Altura del eje de las aspas y de la boca de las chimeneas sobre el solar, y del brazo de un poste sobre el suelo. */
    public static final int HUB = 23;
    public static final int CHIMNEY = 24;
    public static final int ARM = 9;
    /** De donde sale el agua de una fuente. */
    public static final int JET = 4;

    private final Landscape landscape;

    WorksPainter(Landscape landscape) {
        this.landscape = landscape;
    }

    void building(Canvas canvas, Building building) {
        int x = building.x() * Grid.CELL;
        int y = building.level() + 1;
        int z = building.z() * Grid.CELL;
        switch (building.kind()) {
            case WIND -> wind(canvas, x, y, z);
            case COAL -> coal(canvas, x, y, z);
            case TOWER -> tower(canvas, x, y, z);
            case PUMP -> pump(canvas, x, y, z);
            case DRAIN -> drain(canvas, x, y, z);
            case FOUNTAIN -> fountain(canvas, x, y, z, landscape.water().served().contains(building.key()));
            default -> {
                if (building.kind().isAirport()) {
                    Runways.paint(canvas, building);
                } else if (building.kind().site == BuildingKind.Site.QUAY) {
                    Quays.paint(canvas, building);
                } else if (building.kind().isRail()) {
                    Stations.paint(canvas, building);
                } else if (building.kind().isWonder()) {
                    Wonders.paint(canvas, building);
                } else if (building.kind().service != null) {
                    ServicePainter.paint(canvas, building, landscape);
                } else if (building.kind().isTrade()) {
                    Depots.paint(canvas, building);
                } else {
                    ZonePainter.paint(canvas, building);
                }
            }
        }
    }

    private static void wind(Canvas canvas, int x, int y, int z) {
        box(canvas, x + 2, y - 1, z + 2, x + 5, y, z + 5, Blocks.LIGHT_GRAY_CONCRETE);
        box(canvas, x + 3, y + 1, z + 3, x + 4, y + HUB, z + 4, Blocks.WHITE_CONCRETE);
        box(canvas, x + 3, y + HUB - 1, z + 2, x + 4, y + HUB, z + 5, Blocks.WHITE_CONCRETE);
    }

    /** Nave de calderas, torre de refrigeracion, dos chimeneas y el monton de carbon. Mide 32 por 24. */
    private static void coal(Canvas canvas, int x, int y, int z) {
        // Nave baja y sala de calderas
        hall(canvas, x + 2, y, z + 3, 15, 11, 8, Blocks.BRICKS);
        hall(canvas, x + 2, y, z + 15, 11, 7, 12, Blocks.IRON_BLOCK);
        // Chimeneas, con las franjas de aviso arriba
        for (int cx : new int[] {x + 15, x + 20}) {
            for (int dy = 0; dy < CHIMNEY; dy++) {
                Block block = dy < CHIMNEY - 6 ? Blocks.BRICKS : dy / 2 % 2 == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE;
                ring(canvas, cx + 1, y + dy, z + 19, 1.5, 0.6, block);
            }
        }
        // Torre de refrigeracion: se estrecha hacia la mitad
        for (int dy = 0; dy < 16; dy++) {
            double radius = 4.4 + 1.6 * Math.pow((dy - 10) / 10.0, 2);
            ring(canvas, x + 24.5, y + dy, z + 7.5, radius, 1.4, Blocks.LIGHT_GRAY_CONCRETE);
        }
        // Carbon
        for (int dx = 0; dx < 8; dx++) {
            for (int dz = 0; dz < 7; dz++) {
                int height = (int) Math.round(3.4 - Math.hypot(dx - 3.5, dz - 3) * 0.75);
                for (int dy = 0; dy < height; dy++) {
                    canvas.set(x + 23 + dx, y + dy, z + 16 + dz, Blocks.COAL_BLOCK.defaultBlockState());
                }
            }
        }
    }

    /** Una nave con ventanas y tejado de lucernarios. */
    private static void hall(Canvas canvas, int x, int y, int z, int width, int depth, int height, Block walls) {
        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < depth; dz++) {
                boolean corner = (dx == 0 || dx == width - 1) && (dz == 0 || dz == depth - 1);
                boolean wall = dx == 0 || dx == width - 1 || dz == 0 || dz == depth - 1;
                for (int dy = 0; dy < height && wall; dy++) {
                    boolean window = !corner && dy % 4 == 2 && (dx + dz) % 3 != 0;
                    canvas.set(x + dx, y + dy, z + dz, (window ? Blocks.YELLOW_STAINED_GLASS : walls).defaultBlockState());
                }
                boolean skylight = !wall && dx % 4 == 2;
                canvas.set(x + dx, y + height, z + dz, (skylight ? Blocks.LIGHT_BLUE_STAINED_GLASS : wall ? Blocks.SMOOTH_STONE_SLAB : Blocks.GRAY_CONCRETE).defaultBlockState());
            }
        }
    }

    /** Un deposito sobre cuatro patas. */
    private static void tower(Canvas canvas, int x, int y, int z) {
        for (int px : new int[] {2, 5}) {
            for (int pz : new int[] {2, 5}) {
                box(canvas, x + px, y, z + pz, x + px, y + 8, z + pz, Blocks.SPRUCE_LOG);
            }
        }
        box(canvas, x + 3, y, z + 3, x + 4, y + 8, z + 4, Blocks.LIGHT_GRAY_CONCRETE);
        for (int dy = 9; dy <= 14; dy++) {
            disc(canvas, x + 3.5, y + dy, z + 3.5, dy == 14 ? 2.6 : 3.6, dy == 14 ? Blocks.WAXED_COPPER_BLOCK : dy == 11 ? Blocks.WHITE_CONCRETE : Blocks.CYAN_TERRACOTTA);
        }
        disc(canvas, x + 3.5, y + 15, z + 3.5, 1.2, Blocks.WAXED_COPPER_BLOCK);
    }

    /** Caseta de bombas y dos depositos altos. Mide 16 por 16, como las dos siguientes. */
    private static void pump(Canvas canvas, int x, int y, int z) {
        box(canvas, x + 1, y - 1, z + 1, x + 14, y - 1, z + 14, Blocks.LIGHT_GRAY_CONCRETE);
        hall(canvas, x + 1, y, z + 2, 7, 12, 5, Blocks.WHITE_TERRACOTTA);
        for (int cz : new int[] {4, 11}) {
            for (int dy = 0; dy < 8; dy++) {
                disc(canvas, x + 11, y + dy, z + cz, 3.2, dy == 3 || dy == 7 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_BLUE_CONCRETE);
            }
        }
    }

    /** Dos balsas redondas, donde se posa lo que trae el agua, y una caseta. */
    private static void drain(Canvas canvas, int x, int y, int z) {
        box(canvas, x + 1, y - 1, z + 1, x + 14, y - 1, z + 14, Blocks.LIGHT_GRAY_CONCRETE);
        hall(canvas, x + 1, y, z + 5, 5, 6, 4, Blocks.BROWN_TERRACOTTA);
        for (int cz : new int[] {4, 11}) {
            disc(canvas, x + 11, y - 1, z + cz, 3.4, Blocks.BROWN_CONCRETE);
            disc(canvas, x + 11, y, z + cz, 3.4, Blocks.MUD);
            ring(canvas, x + 11, y, z + cz, 4.2, 1.1, Blocks.STONE_BRICKS);
            box(canvas, x + 8, y + 1, z + cz, x + 14, y + 1, z + cz, Blocks.IRON_BLOCK);
        }
    }

    /** Una plaza con arboles en las esquinas y una fuente en medio, que sin agua se queda seca. */
    private static void fountain(Canvas canvas, int x, int y, int z, boolean running) {
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                boolean cross = dx == 7 || dx == 8 || dz == 7 || dz == 8;
                boolean edge = dx == 0 || dx == 15 || dz == 0 || dz == 15;
                canvas.set(x + dx, y - 1, z + dz, (edge ? Blocks.SMOOTH_STONE : cross ? Blocks.POLISHED_ANDESITE : Blocks.POLISHED_DIORITE).defaultBlockState());
            }
        }
        for (int dx = 0; dx < 10; dx++) {
            for (int dz = 0; dz < 10; dz++) {
                double distance = Math.hypot(dx - 4.5, dz - 4.5);
                if (distance < 5) {
                    canvas.set(x + 3 + dx, y, z + 3 + dz, (distance > 4 ? Blocks.STONE_BRICKS : running ? Blocks.WATER : Blocks.AIR).defaultBlockState());
                    if (distance <= 4) {
                        canvas.set(x + 3 + dx, y - 1, z + 3 + dz, (running ? Blocks.PRISMARINE_BRICKS : Blocks.CRACKED_STONE_BRICKS).defaultBlockState());
                    }
                }
            }
        }
        box(canvas, x + 7, y, z + 7, x + 8, y + JET - 1, z + 8, Blocks.QUARTZ_BLOCK);
        if (running) {
            box(canvas, x + 7, y + JET, z + 7, x + 8, y + JET, z + 8, Blocks.WATER);
        }
        for (int cx : new int[] {1, 13}) {
            for (int cz : new int[] {1, 13}) {
                box(canvas, x + cx, y - 1, z + cz, x + cx + 1, y - 1, z + cz + 1, Blocks.GRASS_BLOCK);
                box(canvas, x + cx, y, z + cz, x + cx, y + 2, z + cz, Blocks.OAK_LOG);
                for (int dx = -1; dx <= 2; dx++) {
                    for (int dz = -1; dz <= 2; dz++) {
                        for (int dy = 3; dy <= 5; dy++) {
                            canvas.leaf(x + cx + dx, y + dy, z + cz + dz, Blocks.OAK_LEAVES);
                        }
                    }
                }
            }
        }
    }

    /** Lo que lleva una rotonda en medio, menos los arboles. */
    void island(Canvas canvas, Roundabout ring) {
        int cx = (int) ring.centerX();
        int cz = (int) ring.centerZ();
        int y = landscape.column(cx, cz).deck() / 2;
        // El centro cae entre cuatro bloques.
        double x = ring.centerX() - 0.5;
        double z = ring.centerZ() - 0.5;
        switch (ring.type()) {
            case ROUNDABOUT_FLOWERS -> {
                hedge(canvas, x, y, z, 11.4, 1);
                ring(canvas, x, y, z, 9.4, 1.5, Blocks.DANDELION);
                petals(canvas, x, y, z, 7.6, 2.4, Blocks.CHERRY_LEAVES);
                ring(canvas, x, y, z, 4.6, 1.6, Blocks.WHITE_TULIP);
                box(canvas, cx - 1, y, cz - 1, cx, y + 4, cz, Blocks.CHERRY_LOG);
                for (int dy = 3; dy <= 6; dy++) {
                    petals(canvas, x, y + dy, z, dy == 3 || dy == 6 ? 2.4 : 3.6, 4, Blocks.CHERRY_LEAVES);
                }
            }
            case ROUNDABOUT_OBELISK -> {
                hedge(canvas, x, y, z, 11.4, 1);
                disc(canvas, x, y - 1, z, 7.4, Blocks.POLISHED_DIORITE);
                ring(canvas, x, y - 1, z, 7.4, 1.2, Blocks.POLISHED_ANDESITE);
                box(canvas, cx - 3, y, cz - 3, cx + 2, y, cz + 2, Blocks.SMOOTH_QUARTZ);
                box(canvas, cx - 2, y + 1, cz - 2, cx + 1, y + 1, cz + 1, Blocks.SMOOTH_QUARTZ);
                box(canvas, cx - 1, y + 2, cz - 1, cx, y + 14, cz, Blocks.QUARTZ_BLOCK);
                box(canvas, cx - 1, y + 15, cz - 1, cx, y + 15, cz, Blocks.GOLD_BLOCK);
            }
            case ROUNDABOUT_FOUNTAIN -> {
                hedge(canvas, x, y, z, 18.4, 1);
                disc(canvas, x, y - 1, z, 13.4, Blocks.POLISHED_DIORITE);
                ring(canvas, x, y - 1, z, 13.4, 1.2, Blocks.POLISHED_ANDESITE);
                disc(canvas, x, y - 1, z, 9, Blocks.PRISMARINE_BRICKS);
                disc(canvas, x, y, z, 8.6, Blocks.WATER);
                ring(canvas, x, y, z, 9.4, 1.1, Blocks.STONE_BRICKS);
                disc(canvas, x, y, z, 3.6, Blocks.SMOOTH_QUARTZ);
                disc(canvas, x, y + 1, z, 2.6, Blocks.SMOOTH_QUARTZ);
                box(canvas, cx - 1, y + 2, cz - 1, cx, y + 4, cz, Blocks.QUARTZ_BLOCK);
                disc(canvas, x, y + 5, z, 2.6, Blocks.SMOOTH_QUARTZ);
                disc(canvas, x, y + 6, z, 1.6, Blocks.WATER);
                ring(canvas, x, y + 6, z, 2.6, 1.1, Blocks.QUARTZ_BLOCK);
                box(canvas, cx - 1, y + 7, cz - 1, cx, y + 8, cz, Blocks.WATER);
            }
            default -> hedge(canvas, x, y, z, 18.4, 1);
        }
    }

    /** Un seto en circulo. */
    private static void hedge(Canvas canvas, double centerX, int y, double centerZ, double radius, double thickness) {
        petals(canvas, centerX, y, centerZ, radius, thickness, null);
    }

    /** Hojas en circulo. @param leaves {@code null} para un seto con alguna flor */
    private static void petals(Canvas canvas, double centerX, int y, double centerZ, double radius, double thickness, @Nullable Block leaves) {
        for (int x = (int) Math.floor(centerX - radius); x <= centerX + radius; x++) {
            for (int z = (int) Math.floor(centerZ - radius); z <= centerZ + radius; z++) {
                double distance = Math.hypot(x - centerX, z - centerZ);
                if (distance <= radius && distance > radius - thickness) {
                    canvas.leaf(x, y, z, leaves != null ? leaves : Math.floorMod(x * 7 + z * 3, 5) == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES);
                }
            }
        }
    }

    private static void disc(Canvas canvas, double centerX, int y, double centerZ, double radius, Block block) {
        ring(canvas, centerX, y, centerZ, radius, radius + 1, block);
    }

    private static void box(Canvas canvas, int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    canvas.set(x, y, z, block.defaultBlockState());
                }
            }
        }
    }

    private static void ring(Canvas canvas, double centerX, int y, double centerZ, double radius, double thickness, Block block) {
        for (int x = (int) Math.floor(centerX - radius); x <= centerX + radius; x++) {
            for (int z = (int) Math.floor(centerZ - radius); z <= centerZ + radius; z++) {
                double distance = Math.hypot(x - centerX, z - centerZ);
                if (distance <= radius && distance > radius - thickness) {
                    canvas.set(x, y, z, block.defaultBlockState());
                }
            }
        }
    }

    void pylon(Canvas canvas, int node) {
        int x = (int) Grid.center(Road.nodeX(node));
        int z = (int) Grid.center(Road.nodeZ(node));
        int y = landscape.column(x, z).ground() + 1;
        for (int dy = 0; dy <= ARM; dy++) {
            canvas.set(x, y + dy, z, Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
        }
        boolean alongX = landscape.isArmAlongX(node);
        for (int side = -2; side <= 2; side++) {
            if (side != 0) {
                canvas.set(x + (alongX ? side : 0), y + ARM - 1, z + (alongX ? 0 : side), Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
            }
        }
    }

    /** Un macetero con un banco a cada lado. @param alongX si la calle va de este a oeste */
    void planter(Canvas canvas, Landscape.Lamp place, boolean alongX) {
        int y = (landscape.column(place.x(), place.z()).deck() + 1) / 2;
        canvas.set(place.x(), y, place.z(), Blocks.MOSS_BLOCK.defaultBlockState());
        canvas.leaf(place.x(), y + 1, place.z(), Blocks.FLOWERING_AZALEA_LEAVES);
        for (int side = -1; side <= 1; side += 2) {
            for (int step = 1; step <= 2; step++) {
                canvas.set(place.x() + (alongX ? side * step : 0), y, place.z() + (alongX ? 0 : side * step), Blocks.SPRUCE_SLAB.defaultBlockState());
            }
        }
    }

    void lamp(Canvas canvas, Landscape.Lamp lamp) {
        int y = (landscape.column(lamp.x(), lamp.z()).deck() + 1) / 2;
        for (int dy = 0; dy < 3; dy++) {
            canvas.set(lamp.x(), y + dy, lamp.z(), Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
        }
        canvas.set(lamp.x(), y + 3, lamp.z(), Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, lamp.lit()));
    }
}
