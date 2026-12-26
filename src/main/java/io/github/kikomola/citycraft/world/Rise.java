package io.github.kikomola.citycraft.world;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.Service;
import io.github.kikomola.citycraft.core.Zone;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Un edificio en obras: se allana el solar, se echan los cimientos y sube planta a planta, con la estructura por delante de las
 * paredes y los andamios alrededor. Sale de los bloques del edificio terminado, asi que vale para todos sin dibujar ninguno.
 * <p>
 * Lo que no sube, como un parque, se va haciendo de una punta a la otra. Al cambiar de nivel no se vuelve a empezar: se
 * ponen andamios a lo que habia y se sigue desde ahi.
 */
public final class Rise {
    /** Lo que se dibuja de un edificio en un momento dado. */
    public record Stage(Rise rise, int step) {
    }

    /** Hasta aqui no se levanta nada: se hace de una punta a la otra. */
    private static final int FLAT = 4;
    /** Desde aqui hace falta una grua. */
    private static final int TALL = 13;
    /** Lo que va por delante la estructura de las paredes, y las paredes de los cristales. */
    private static final int FRAME = 4;
    private static final int GLAZING = 8;
    /** Los andamios de un rascacielos no llegan al suelo. */
    private static final int SCAFFOLD = 24;
    /** Cada cuantos bloques lleva un andamio un montante. */
    private static final int POLE = 3;
    /** Cada cuantos bloques hay un pilar, y cada cuantos, un forjado. */
    private static final int BAY = 4;
    /** Que parte de la obra se va en el terreno, en los cimientos y en los remates. */
    private static final double GROUND = 0.16;
    private static final double BASE = 0.27;
    private static final double FINISH = 0.92;

    private final Building building;
    private final Shape now;
    /** Lo que habia, si es el mismo edificio en otro nivel. */
    @Nullable
    private final Shape before;
    private final int from;
    /** Los escalones en los que sube. */
    private final int storeys;
    private final BlockState frame;
    /** Si no sube, sino que se va haciendo de una punta a la otra: lo que es bajo, y los parques aunque tengan un tobogan. */
    private final boolean flat;

    private Rise(Building building, Shape now, @Nullable Shape before) {
        this.building = building;
        this.now = now;
        this.before = before;
        this.from = before == null ? 0 : Math.min(before.top, now.top);
        this.flat = now.top <= FLAT || building.kind().service == Service.LEISURE && now.top < TALL;
        this.storeys = flat ? 6 : Math.clamp((now.top - from + 2) / 3, 3, 16);
        BuildingKind kind = building.kind();
        boolean wooden = kind == BuildingKind.HOUSE || now.top < TALL && kind.zone != null && kind.zone.group != Zone.Group.INDUSTRY;
        // Madera en lo pequeno, vigas con su imprimacion en las naves y hormigon en lo demas.
        this.frame = (wooden ? Blocks.STRIPPED_OAK_LOG : kind.zone == Zone.INDUSTRY || kind.isTrade() ? Blocks.RED_TERRACOTTA : Blocks.LIGHT_GRAY_CONCRETE).defaultBlockState();
    }

    /** @param before lo que habia en el solar, o {@code null} */
    public static Rise of(Landscape landscape, Building building, @Nullable Building before) {
        boolean same = before != null && before.kind() == building.kind() && before.facing() == building.facing() && !before.abandoned();
        return new Rise(building, Shape.of(landscape, building), same ? Shape.of(landscape, before) : null);
    }

    public Building building() {
        return building;
    }

    /** Cuantas veces cambia lo que se ve, contando el principio. */
    public int steps() {
        return (before == null ? 2 : 1) + storeys + 1;
    }

    /** Lo que se ve cuando se lleva hecha una parte de la obra, de 0 a 1. */
    public int step(double done) {
        if (done >= FINISH) {
            return steps() - 1;
        }
        double base = before == null ? BASE : GROUND;
        if (done < base) {
            return done < GROUND ? 0 : 1;
        }
        return Math.min(steps() - 2, steps() - 1 - storeys + (int) (storeys * (done - base) / (FINISH - base)));
    }

    /** Si hay maquinas moviendo tierra. */
    public boolean digs(int step) {
        return before == null && step < 2;
    }

    public boolean hasCrane() {
        return now.top >= TALL;
    }

    /** Hasta donde se ha subido, en bloques sobre el solar. */
    public int height(int step) {
        int up = step - (steps() - 1 - storeys) + 1;
        return up <= 0 ? before == null ? 0 : before.top : step >= steps() - 1 ? now.top : from + (int) Math.ceil((now.top - from) * (double) up / storeys);
    }

    /**
     * Donde se planta la grua: la esquina del solar en la que menos estorba.
     *
     * @return su columna, en bloques del mundo, y lo que mide el edificio debajo
     */
    public int[] mast() {
        int[] best = null;
        for (int[] corner : new int[][] {{1, 1}, {now.wide - 2, 1}, {1, now.deep - 2}, {now.wide - 2, now.deep - 2}}) {
            int tall = now.columnTop(corner[0], corner[1]);
            if (best == null || tall < best[2]) {
                best = new int[] {now.x + corner[0], now.z + corner[1], tall};
            }
        }
        return best;
    }

    void paint(Canvas canvas, int step) {
        int x0 = Math.max(now.x, canvas.pos.getMinBlockX());
        int x1 = Math.min(now.x + now.wide - 1, canvas.pos.getMaxBlockX());
        int z0 = Math.max(now.z, canvas.pos.getMinBlockZ());
        int z1 = Math.min(now.z + now.deep - 1, canvas.pos.getMaxBlockZ());
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                column(canvas, x - now.x, z - now.z, step);
            }
        }
    }

    private void column(Canvas canvas, int dx, int dz, int step) {
        boolean done = step >= steps() - 1;
        if (before != null && step == 0) {
            before.column(canvas, dx, dz, Integer.MAX_VALUE);
            scaffold(canvas, before, dx, dz, before.top);
            return;
        }
        if (done || flat && dx + dz < (now.wide + now.deep) * (step - 1) / storeys) {
            now.column(canvas, dx, dz, Integer.MAX_VALUE);
            return;
        }
        int level = building.level();
        int up = height(step);
        boolean fresh = before == null;
        if (fresh) {
            boolean built = now.columnTop(dx, dz) > 0;
            int speck = Math.floorMod((dx * 73_428_767 ^ dz * 91_231_331) * 0x5BD1E995 >>> 13, 10);
            canvas.set(now.x + dx, level, now.z + dz, (built && step > 0 && !flat ? Blocks.SMOOTH_STONE : speck < 5 ? Blocks.COARSE_DIRT : speck < 8 ? Blocks.DIRT : Blocks.ROOTED_DIRT).defaultBlockState());
            if (!built) {
                yard(canvas, dx, dz, step);
            }
        } else {
            canvas.set(now.x + dx, level, now.z + dz, now.at(dx, -1, dz).isAir() ? canvas.read(now.x + dx, level, now.z + dz) : now.at(dx, -1, dz));
        }
        if (flat || up == 0) {
            return;
        }
        for (int y = 0; y < up; y++) {
            BlockState state = now.at(dx, y, dz);
            if (state.isAir() || isPlant(state)) {
                continue;
            }
            boolean ahead = y >= Math.max(from, up - FRAME);
            if (!ahead && (y < up - GLAZING || y < from || !Lot.PANES.contains(state.getBlock()))) {
                canvas.set(now.x + dx, level + 1 + y, now.z + dz, state);
            } else if (ahead && ((dx % BAY == 1 || dz % BAY == 1) && dx % BAY + dz % BAY < 4 && (dx % BAY == 1 && dz % BAY == 1 || y % BAY == BAY - 1 || isEdge(dx, dz)) || y % BAY == BAY - 1)) {
                canvas.set(now.x + dx, level + 1 + y, now.z + dz, frame);
            }
        }
        scaffold(canvas, now, dx, dz, up);
    }

    /** Un pilar en la fachada cada pocos bloques. */
    private boolean isEdge(int dx, int dz) {
        boolean side = now.columnTop(dx - 1, dz) == 0 || now.columnTop(dx + 1, dz) == 0;
        boolean face = now.columnTop(dx, dz - 1) == 0 || now.columnTop(dx, dz + 1) == 0;
        return side && face || side && dz % BAY == 1 || face && dx % BAY == 1;
    }

    private void scaffold(Canvas canvas, Shape shape, int dx, int dz, int up) {
        if (shape.columnTop(dx, dz) > 0 || shape.columnTop(dx - 1, dz) == 0 && shape.columnTop(dx + 1, dz) == 0 && shape.columnTop(dx, dz - 1) == 0 && shape.columnTop(dx, dz + 1) == 0) {
            return;
        }
        int near = Math.max(Math.max(shape.columnTop(dx - 1, dz), shape.columnTop(dx + 1, dz)), Math.max(shape.columnTop(dx, dz - 1), shape.columnTop(dx, dz + 1)));
        boolean pole = (dx + dz) % POLE == 0;
        for (int y = Math.max(0, up - SCAFFOLD); y < Math.min(up, near); y++) {
            if (!pole && y % BAY != BAY - 1 || !shape.at(dx, y, dz).isAir()) {
                continue; // entre montante y montante, solo la plataforma de cada planta
            }
            canvas.set(shape.x + dx, building.level() + 1 + y, shape.z + dz, Blocks.SCAFFOLDING.defaultBlockState());
        }
    }

    private static final List<Block> PILES = List.of(Blocks.BRICKS, Blocks.OAK_PLANKS, Blocks.GRAVEL, Blocks.IRON_BLOCK, Blocks.SAND);

    /** La valla del solar, con su entrada, y los montones de material. */
    private void yard(Canvas canvas, int dx, int dz, int step) {
        int x = now.x + dx;
        int z = now.z + dz;
        int y = building.level() + 1;
        if (isFenced(dx, dz)) {
            canvas.set(x, y, z, Blocks.OAK_FENCE.defaultBlockState().setValue(FenceBlock.WEST, isFenced(dx - 1, dz)).setValue(FenceBlock.EAST, isFenced(dx + 1, dz))
                    .setValue(FenceBlock.NORTH, isFenced(dx, dz - 1)).setValue(FenceBlock.SOUTH, isFenced(dx, dz + 1)));
        } else if (dx > 1 && dz > 1 && dx < now.wide - 2 && dz < now.deep - 2) {
            int plot = Math.floorMod((dx / 3 * 7919 + dz / 3 * 104_729 + building.key()) * 0x5BD1E995 >>> 11, 9);
            if (plot < PILES.size() && step > 0 && dx % 3 != 0 && dz % 3 != 0) {
                canvas.set(x, y, z, PILES.get(plot).defaultBlockState());
            }
        }
    }

    private boolean isFenced(int dx, int dz) {
        boolean border = dx == 0 || dz == 0 || dx == now.wide - 1 || dz == now.deep - 1;
        if (!border || dx < 0 || dz < 0 || dx >= now.wide || dz >= now.deep || now.columnTop(dx, dz) > 0) {
            return false;
        }
        boolean front = switch (building.facing()) {
            case 0 -> dz == 0;
            case 1 -> dx == now.wide - 1;
            case 2 -> dz == now.deep - 1;
            default -> dx == 0;
        };
        int along = building.facing() % 2 == 0 ? dx : dz;
        return !front || along < 2 || along > 5;
    }

    private static boolean isPlant(BlockState state) {
        return state.getBlock() instanceof LeavesBlock;
    }

    /** Los bloques de un solar, desde el suelo. */
    private static final class Shape extends Canvas {
        /** Lo que se puede pintar por debajo del suelo del edificio. */
        private static final int UNDER = 3;
        private static final BlockState AIR = Blocks.AIR.defaultBlockState();

        final int x;
        final int z;
        final int wide;
        final int deep;
        private final int ground;
        private final BlockState[] blocks;
        private final int[] tops;
        int top;

        private Shape(Building building) {
            super(ChunkPos.ZERO);
            x = building.x() * Grid.CELL;
            z = building.z() * Grid.CELL;
            wide = building.width() * Grid.CELL;
            deep = building.depth() * Grid.CELL;
            ground = building.level() + 1;
            blocks = new BlockState[wide * deep * (HEIGHT - ground + UNDER)];
            Arrays.fill(blocks, AIR);
            tops = new int[wide * deep];
        }

        static Shape of(Landscape landscape, Building building) {
            Shape shape = new Shape(building);
            new WorksPainter(landscape).building(shape, building);
            for (int dx = 0; dx < shape.wide; dx++) {
                for (int dz = 0; dz < shape.deep; dz++) {
                    int y = HEIGHT - shape.ground - 1;
                    while (y >= 0 && (shape.at(dx, y, dz).isAir() || isPlant(shape.at(dx, y, dz)))) {
                        y--;
                    }
                    shape.tops[dz * shape.wide + dx] = y + 1;
                    shape.top = Math.max(shape.top, y + 1);
                }
            }
            return shape;
        }

        /** Lo que mide una columna, sin contar las plantas; fuera del solar, nada. */
        int columnTop(int dx, int dz) {
            return dx < 0 || dz < 0 || dx >= wide || dz >= deep ? 0 : tops[dz * wide + dx];
        }

        BlockState at(int dx, int y, int dz) {
            return blocks[(y + UNDER) * wide * deep + dz * wide + dx];
        }

        /** Pone una columna entera en otro lienzo. */
        void column(Canvas canvas, int dx, int dz, int most) {
            for (int y = -UNDER; y < Math.min(most, HEIGHT - ground); y++) {
                BlockState state = at(dx, y, dz);
                if (!state.isAir()) {
                    canvas.set(x + dx, ground + y, z + dz, state);
                }
            }
        }

        @Override
        boolean contains(int blockX, int blockZ) {
            return blockX >= x && blockZ >= z && blockX < x + wide && blockZ < z + deep;
        }

        @Override
        BlockState read(int blockX, int y, int blockZ) {
            return at(blockX - x, y - ground, blockZ - z);
        }

        @Override
        void write(int blockX, int y, int blockZ, BlockState state) {
            blocks[(y - ground + UNDER) * wide * deep + (blockZ - z) * wide + blockX - x] = state;
        }
    }

    /** Las obras que hay, por la clave de su edificio. */
    static void paint(Canvas canvas, Building building, Map<Integer, Stage> works, WorksPainter painter) {
        Stage stage = works.get(building.key());
        if (stage != null && stage.rise.building.equals(building)) {
            stage.rise.paint(canvas, stage.step);
        } else {
            painter.building(canvas, building);
        }
    }
}
