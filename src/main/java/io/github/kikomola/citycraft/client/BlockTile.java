package io.github.kikomola.citycraft.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;

import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.world.CityBuilder;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Un cuadro del mapa con sus bloques de verdad, su luz y su color, y la malla que sale de el. Hace lo mismo que Minecraft con
 * un chunk, pero sin que el chunk tenga que estar cargado: los bloques salen de la ciudad. Se hace entero en otro hilo.
 */
final class BlockTile implements BlockAndTintGetter {
    /** Lado, en chunks y en bloques. */
    static final int CHUNKS = 2;
    static final int SIDE = CHUNKS * 16;
    /** Los chunks que se miran, con uno de margen por cada lado: de ellos salen las caras tapadas, las esquinas oscuras y la luz. */
    private static final int WIDE = CHUNKS + 2;
    private static final int SPAN = WIDE * 16;
    private static final int MARGIN = 16;
    /** Por debajo no hay nada que ver. */
    private static final int FLOOR = Terrain.MIN_Y - 4;

    /** Las capas de Minecraft, juntando las dos que se pueden dibujar igual. */
    enum Layer {
        OPAQUE, PLANTS, CLEAR;

        RenderType type() {
            return switch (this) {
                case OPAQUE -> RenderType.cutoutMipped();
                case PLANTS -> RenderType.cutout();
                case CLEAR -> RenderType.translucent();
            };
        }

        static Layer of(RenderType type) {
            return type == RenderType.solid() || type == RenderType.cutoutMipped() ? OPAQUE : type == RenderType.cutout() ? PLANTS : CLEAR;
        }
    }

    /**
     * Los bloques de un chunk.
     *
     * @param low  lo mas bajo donde hay algo que no es macizo
     * @param high lo mas alto donde hay algo
     */
    record Painted(BlockState[] blocks, int low, int high) {
        static Painted of(BlockState[] blocks) {
            int low = CityBuilder.HEIGHT;
            int high = 0;
            for (int i = (FLOOR + 1) * 256; i < blocks.length; i++) {
                BlockState state = blocks[i];
                if (!state.isAir()) {
                    high = i >> 8;
                }
                if (i >> 8 < low && !solid(state)) {
                    low = i >> 8;
                }
            }
            return new Painted(blocks, low, high);
        }
    }

    /** De donde salen los chunks pintados, que se comparten con los cuadros de al lado. */
    interface Source {
        Painted chunk(int x, int z);
    }

    /** El bioma de cada sitio: solo da el tono de la hierba, de las hojas y del agua. */
    interface Tints {
        Biome at(int x, int z);
    }

    /** Lo que sale: las mallas, con la memoria en la que estan, que hay que soltar. */
    static final class Result {
        final Map<Layer, MeshData> meshes = new EnumMap<>(Layer.class);
        private final List<ByteBufferBuilder> memory = new ArrayList<>();
        int low;
        int high;

        void close() {
            meshes.values().forEach(MeshData::close);
            meshes.clear();
            memory.forEach(ByteBufferBuilder::close);
            memory.clear();
        }
    }

    private final BlockAndTintGetter level;
    private final Tints tints;
    private final int minX;
    private final int minZ;
    private final Painted[] chunks = new Painted[WIDE * WIDE];
    private final int low;
    private final int high;
    private final int tall;
    private final byte[] sky;
    private final byte[] glow;
    private int[] queue = new int[4096];
    private int queued;

    /** @param level el mundo de este cliente, del que solo se usa como sombrea las caras */
    BlockTile(BlockAndTintGetter level, Source source, Tints tints, int tileX, int tileZ) {
        this.level = level;
        this.tints = tints;
        this.minX = tileX * SIDE - MARGIN;
        this.minZ = tileZ * SIDE - MARGIN;
        int lowest = CityBuilder.HEIGHT;
        int highest = 0;
        for (int i = 0; i < chunks.length; i++) {
            chunks[i] = source.chunk((minX >> 4) + i % WIDE, (minZ >> 4) + i / WIDE);
            lowest = Math.min(lowest, chunks[i].low);
            highest = Math.max(highest, chunks[i].high);
        }
        this.low = Math.max(FLOOR + 1, lowest - 1);
        this.high = Math.min(CityBuilder.HEIGHT - 1, highest);
        this.tall = high - low + 2;
        this.sky = new byte[SPAN * SPAN * tall];
        this.glow = new byte[SPAN * SPAN * tall];
        light();
    }

    private static boolean solid(BlockState state) {
        return state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    /** @param x desde la esquina, contando el margen */
    private BlockState local(int x, int y, int z) {
        return y < FLOOR + 1 ? Blocks.STONE.defaultBlockState() : y >= CityBuilder.HEIGHT ? Blocks.AIR.defaultBlockState()
                : chunks[(z >> 4) * WIDE + (x >> 4)].blocks[y << 8 | (z & 15) << 4 | x & 15];
    }

    // --- La luz ---

    private static int dims(BlockState state) {
        return state.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    private int cell(int x, int y, int z) {
        return ((y - low) * SPAN + z) * SPAN + x;
    }

    /** Como la reparte Minecraft: la del cielo baja sin perder fuerza, y al meterse bajo algo pierde una por bloque. */
    private void light() {
        int[] open = new int[SPAN * SPAN];
        for (int z = 0; z < SPAN; z++) {
            for (int x = 0; x < SPAN; x++) {
                int y = high + 1;
                while (y >= low && (y > high || dims(local(x, y, z)) == 0)) {
                    sky[cell(x, y, z)] = 15;
                    y--;
                }
                open[z * SPAN + x] = y + 1;
            }
        }
        for (int z = 0; z < SPAN; z++) {
            for (int x = 0; x < SPAN; x++) {
                int bottom = open[z * SPAN + x];
                if (bottom - 1 >= low && dims(local(x, bottom - 1, z)) < 15) {
                    push(cell(x, bottom, z));
                }
                for (int side = 0; side < 4; side++) {
                    int nx = x + (side - 1) % 2;
                    int nz = z + (side - 2) % 2;
                    if (nx >= 0 && nz >= 0 && nx < SPAN && nz < SPAN) {
                        for (int y = bottom; y < open[nz * SPAN + nx]; y++) {
                            push(cell(x, y, z));
                        }
                    }
                }
            }
        }
        spread(sky);
        for (int y = low; y <= high; y++) {
            for (int z = 0; z < SPAN; z++) {
                for (int x = 0; x < SPAN; x++) {
                    int shines = local(x, y, z).getLightEmission(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
                    if (shines > 0) {
                        glow[cell(x, y, z)] = (byte) shines;
                        push(cell(x, y, z));
                    }
                }
            }
        }
        spread(glow);
        queue = null;
    }

    private void push(int cell) {
        if (queued == queue.length) {
            queue = Arrays.copyOf(queue, queued * 2);
        }
        queue[queued++] = cell;
    }

    private void spread(byte[] light) {
        for (int at = 0; at < queued; at++) {
            int cell = queue[at];
            int x = cell % SPAN;
            int z = cell / SPAN % SPAN;
            int y = cell / (SPAN * SPAN) + low;
            int here = light[cell];
            for (Direction side : Direction.values()) {
                int nx = x + side.getStepX();
                int ny = y + side.getStepY();
                int nz = z + side.getStepZ();
                if (nx < 0 || nz < 0 || nx >= SPAN || nz >= SPAN || ny < low || ny > high) {
                    continue;
                }
                int next = cell(nx, ny, nz);
                if (light[next] < here - 1) {
                    int left = here - Math.max(1, dims(local(nx, ny, nz)));
                    if (left > light[next]) {
                        light[next] = (byte) left;
                        push(next);
                    }
                }
            }
        }
        queued = 0;
    }

    // --- La malla ---

    /** Donde escribe el agua, que se coloca contando desde la esquina de su seccion y no desde la del cuadro. */
    private static final class Shifted implements VertexConsumer {
        private VertexConsumer out;
        private float dx;
        private float dy;
        private float dz;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            out.addVertex(x + dx, y + dy, z + dz);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            out.setColor(red, green, blue, alpha);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            out.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            out.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            out.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            out.setNormal(x, y, z);
            return this;
        }
    }

    private static BufferBuilder begin(Result result, Map<Layer, BufferBuilder> layers, Layer layer) {
        return layers.computeIfAbsent(layer, fresh -> {
            ByteBufferBuilder memory = new ByteBufferBuilder(layer == Layer.OPAQUE ? 1 << 18 : 1 << 15);
            result.memory.add(memory);
            return new BufferBuilder(memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
        });
    }

    Result build(BlockRenderDispatcher blocks) {
        Result result = new Result();
        result.low = low;
        result.high = high + 1;
        Map<Layer, BufferBuilder> layers = new EnumMap<>(Layer.class);
        PoseStack pose = new PoseStack();
        RandomSource random = RandomSource.create();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Shifted shifted = new Shifted();
        ModelBlockRenderer.enableCaching();
        try {
            for (int y = low; y <= high; y++) {
                for (int z = MARGIN; z < MARGIN + SIDE; z++) {
                    for (int x = MARGIN; x < MARGIN + SIDE; x++) {
                        BlockState state = local(x, y, z);
                        if (state.isAir() || buried(x, y, z)) {
                            continue;
                        }
                        pos.set(minX + x, y, minZ + z);
                        FluidState fluid = state.getFluidState();
                        if (!fluid.isEmpty()) {
                            shifted.out = begin(result, layers, Layer.CLEAR);
                            shifted.dx = x - MARGIN - (pos.getX() & 15);
                            shifted.dy = y - (y & 15);
                            shifted.dz = z - MARGIN - (pos.getZ() & 15);
                            blocks.renderLiquid(pos, this, shifted, state, fluid);
                        }
                        if (state.getRenderShape() == RenderShape.MODEL) {
                            BakedModel model = blocks.getBlockModel(state);
                            random.setSeed(state.getSeed(pos));
                            for (RenderType type : model.getRenderTypes(state, random, ModelData.EMPTY)) {
                                pose.pushPose();
                                pose.translate(x - MARGIN, y, z - MARGIN);
                                blocks.renderBatched(state, pos, this, pose, begin(result, layers, Layer.of(type)), true, random, ModelData.EMPTY, type);
                                pose.popPose();
                            }
                        }
                    }
                }
            }
            layers.forEach((layer, out) -> {
                MeshData mesh = out.build();
                if (mesh != null) {
                    if (layer == Layer.CLEAR) {
                        // De abajo arriba, que se mira siempre desde lo alto.
                        ByteBufferBuilder order = new ByteBufferBuilder(1 << 14);
                        result.memory.add(order);
                        mesh.sortQuads(order, VertexSorting.byDistance(SIDE / 2F, 4_000, SIDE / 2F));
                    }
                    result.meshes.put(layer, mesh);
                }
            });
            return result;
        } catch (RuntimeException e) {
            result.close();
            throw e;
        } finally {
            ModelBlockRenderer.clearCache();
        }
    }

    /** Si no se le ve ninguna cara. */
    private boolean buried(int x, int y, int z) {
        return solid(local(x, y + 1, z)) && solid(local(x + 1, y, z)) && solid(local(x - 1, y, z)) && solid(local(x, y, z + 1)) && solid(local(x, y, z - 1))
                && solid(local(x, y - 1, z));
    }

    // --- Lo que preguntan los dibujantes de Minecraft ---

    @Override
    public BlockState getBlockState(BlockPos pos) {
        int x = pos.getX() - minX;
        int z = pos.getZ() - minZ;
        return x < 0 || z < 0 || x >= SPAN || z >= SPAN ? Blocks.AIR.defaultBlockState() : local(x, pos.getY(), z);
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Nullable
    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        return null;
    }

    @Override
    public int getBrightness(LightLayer layer, BlockPos pos) {
        int x = pos.getX() - minX;
        int z = pos.getZ() - minZ;
        int y = pos.getY();
        if (y > high || x < 0 || z < 0 || x >= SPAN || z >= SPAN) {
            return layer == LightLayer.SKY ? 15 : 0;
        }
        return y < low ? 0 : (layer == LightLayer.SKY ? sky : glow)[cell(x, y, z)];
    }

    @Override
    public float getShade(Direction side, boolean shade) {
        return level.getShade(side, shade);
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return level.getLightEngine();
    }

    /** Los tonos ya mezclados, de cuatro en cuatro bloques, por cada cosa que se tine. */
    private final Map<ColorResolver, int[]> tones = new IdentityHashMap<>();
    private static final int STEP = 4;

    @Override
    public int getBlockTint(BlockPos pos, ColorResolver resolver) {
        int[] all = tones.computeIfAbsent(resolver, fresh -> {
            int[] colors = new int[(SPAN / STEP) * (SPAN / STEP)];
            for (int i = 0; i < colors.length; i++) {
                int x = minX + i % (SPAN / STEP) * STEP + STEP / 2;
                int z = minZ + i / (SPAN / STEP) * STEP + STEP / 2;
                colors[i] = resolver.getColor(tints.at(x, z), x, z);
            }
            return colors;
        });
        int cx = Math.clamp((pos.getX() - minX) / STEP, 1, SPAN / STEP - 2);
        int cz = Math.clamp((pos.getZ() - minZ) / STEP, 1, SPAN / STEP - 2);
        int red = 0;
        int green = 0;
        int blue = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int color = all[(cz + dz) * (SPAN / STEP) + cx + dx];
                red += color >> 16 & 255;
                green += color >> 8 & 255;
                blue += color & 255;
            }
        }
        return red / 9 << 16 | green / 9 << 8 | blue / 9;
    }

    @Override
    public int getHeight() {
        return CityBuilder.HEIGHT;
    }

    @Override
    public int getMinBuildHeight() {
        return 0;
    }
}
