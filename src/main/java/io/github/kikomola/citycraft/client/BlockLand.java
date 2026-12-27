package io.github.kikomola.citycraft.client;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

import javax.annotation.Nullable;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;

import org.joml.Matrix4f;

import io.github.kikomola.citycraft.CityCraft;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.Parcels;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.world.CityBiomeSource;
import io.github.kikomola.citycraft.world.CityBuilder;
import io.github.kikomola.citycraft.world.Rise;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * El mapa con sus bloques, sus texturas y su luz, en todo lo que entra en la pantalla: no depende de lo que Minecraft tenga
 * cargado ni de su distancia de renderizado. Primero se hace lo que se ve, de cerca a lejos, y luego, sin prisa, lo demas.
 */
final class BlockLand implements AutoCloseable {
    private static final int SIDE = BlockTile.SIDE;
    /** Hasta donde se llega a ver con la camara lo mas lejos e inclinada que puede, en cuadros. */
    private static final int REACH = 960 / SIDE;
    /** Los cuadros de cada lado de una casilla. */
    private static final int ROW = Parcels.SIDE * Grid.CELL / SIDE;
    /** Los que se guardan de fuera del terreno de la ciudad, que son los que se asoman por sus bordes. */
    private static final int MOST = 520;
    /** Los chunks pintados que se guardan para no pintarlos otra vez con el cuadro de al lado. */
    private static final int PAINTED = 320;
    /** Lo que se tarda como mucho en subir mallas en un fotograma, en nanosegundos. */
    private static final long UPLOAD = 5_000_000;
    /** Los cuadros que se encargan a la vez: alguno de mas, para que ningun hilo espere al siguiente fotograma. */
    private static final int WORKERS = 2 * Math.clamp(Runtime.getRuntime().availableProcessors() - 1, 1, 8) + 2;

    private static final class Tile {
        final int x;
        final int z;
        final Map<BlockTile.Layer, VertexBuffer> meshes = new EnumMap<>(BlockTile.Layer.class);
        boolean ready;
        /** Si lo que hay ya no es lo que toca, y si se esta haciendo. */
        boolean stale = true;
        boolean busy;
        int low = Terrain.MIN_Y;
        int high = Terrain.MAX_Y + 40;
        long seen;

        Tile(int x, int z) {
            this.x = x;
            this.z = z;
        }

        double away(double toX, double toZ) {
            return Math.hypot((x + 0.5) * SIDE - toX, (z + 0.5) * SIDE - toZ);
        }

        void close() {
            meshes.values().forEach(VertexBuffer::close);
            meshes.clear();
        }
    }

    private record Done(Tile tile, @Nullable BlockTile.Result result) {
    }

    /** @param epoch cuando se pinto: si el chunk ha cambiado despues, no vale */
    private record Kept(BlockTile.Painted chunk, int epoch) {
    }

    private final ClientCity city;
    private final Map<Long, Tile> tiles = new HashMap<>();
    private final Queue<Done> done = new ConcurrentLinkedQueue<>();
    private final Map<Long, Kept> painted = new ConcurrentHashMap<>();
    private final Map<Long, Integer> changed = new ConcurrentHashMap<>();
    private List<Tile> visible = List.of();
    private int epoch;
    private int working;
    private long frame;
    private volatile boolean closed;
    /** De que modelos salieron las mallas: al recargar los recursos dejan de valer. */
    @Nullable
    private Object models;
    private boolean smooth;

    BlockLand(ClientCity city) {
        this.city = city;
    }

    private static long key(int x, int z) {
        return ChunkPos.asLong(x, z);
    }

    /** Rehace lo que toquen unos chunks, dados con las claves de {@link Landscape#regions}. */
    void rebuild(Collection<Long> regions) {
        epoch++;
        for (long region : regions) {
            int x = Landscape.regionX(region);
            int z = Landscape.regionZ(region);
            changed.put(key(x, z), epoch);
            painted.remove(key(x, z));
            // Lo de al lado tambien: cambian las caras que se tapan y la luz.
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Tile tile = tiles.get(key(Math.floorDiv(x + dx, BlockTile.CHUNKS), Math.floorDiv(z + dz, BlockTile.CHUNKS)));
                    if (tile != null) {
                        tile.stale = true;
                    }
                }
            }
        }
    }

    /** Si una loseta de las de {@link TiledMesh} ya se ve entera con bloques. */
    boolean covers(int tile) {
        if (tile == TiledMesh.OUTER) {
            return false;
        }
        for (int dx = 0; dx < TiledMesh.SIDE / SIDE; dx++) {
            for (int dz = 0; dz < TiledMesh.SIDE / SIDE; dz++) {
                Tile part = tiles.get(key(TiledMesh.tileX(tile) / SIDE + dx, TiledMesh.tileZ(tile) / SIDE + dz));
                if (part == null || !part.ready) {
                    return false;
                }
            }
        }
        return true;
    }

    // --- Que se hace y en que orden ---

    /** Mira que se ve, sube lo que este hecho y encarga lo que falte. */
    void prepare(Vec3 eye, Matrix4f modelView, Matrix4f projection) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        frame++;
        Object now = mc.getBlockRenderer().getBlockModel(Blocks.GRASS_BLOCK.defaultBlockState());
        if (models != now || smooth != Minecraft.useAmbientOcclusion()) {
            models = now;
            smooth = Minecraft.useAmbientOcclusion();
            tiles.values().forEach(tile -> tile.stale = true);
        }
        upload();
        Frustum frustum = new Frustum(modelView, projection);
        frustum.prepare(eye.x, eye.y, eye.z);
        int middleX = Math.floorDiv((int) Math.floor(eye.x), SIDE);
        int middleZ = Math.floorDiv((int) Math.floor(eye.z), SIDE);
        List<Tile> seen = new ArrayList<>();
        for (int x = middleX - REACH; x <= middleX + REACH; x++) {
            for (int z = middleZ - REACH; z <= middleZ + REACH; z++) {
                Tile tile = tiles.get(key(x, z));
                int low = tile == null ? Terrain.MIN_Y : tile.low;
                int high = tile == null ? Terrain.MAX_Y + 40 : tile.high;
                if (frustum.isVisible(new AABB(x * SIDE, low, z * SIDE, (x + 1) * SIDE, high, (z + 1) * SIDE))) {
                    if (tile == null) {
                        tiles.put(key(x, z), tile = new Tile(x, z));
                    }
                    tile.seen = frame;
                    seen.add(tile);
                }
            }
        }
        // De cerca a lejos, para que lo de delante tape lo de detras sin llegar a pintarlo.
        seen.sort(Comparator.comparingDouble(tile -> tile.away(eye.x, eye.z)));
        visible = seen;
        order(level, mc.getBlockRenderer());
        forget();
    }

    private void order(ClientLevel level, BlockRenderDispatcher blocks) {
        double x = city.camera().x();
        double z = city.camera().z();
        while (working < WORKERS) {
            Tile next = visible.stream().filter(tile -> tile.stale && !tile.busy).min(Comparator.comparingDouble(tile -> tile.away(x, z))).orElse(null);
            if (next == null) {
                next = spare(x, z);
            }
            if (next == null) {
                return;
            }
            make(next, level, blocks);
        }
    }

    /** Lo del terreno de la ciudad que no se ve, para que al moverse ya este hecho. Lo que no es suyo, solo cuando se mira. */
    @Nullable
    private Tile spare(double x, double z) {
        Tile best = null;
        Parcels parcels = city.city().parcels();
        for (int i = 0; i < Parcels.COUNT * ROW * ROW; i++) {
            int parcel = i / (ROW * ROW);
            if (!parcels.owns(parcel)) {
                continue;
            }
            int tileX = Parcels.cellX(parcel) * Grid.CELL / SIDE + i % ROW;
            int tileZ = Parcels.cellZ(parcel) * Grid.CELL / SIDE + i / ROW % ROW;
            Tile tile = tiles.get(key(tileX, tileZ));
            if (tile != null && (tile.busy || !tile.stale)) {
                continue;
            }
            tile = tile == null ? new Tile(tileX, tileZ) : tile;
            best = best == null || tile.away(x, z) < best.away(x, z) ? tile : best;
        }
        if (best != null) {
            tiles.put(key(best.x, best.z), best);
        }
        return best;
    }

    private void make(Tile tile, ClientLevel level, BlockRenderDispatcher blocks) {
        tile.stale = false;
        tile.busy = true;
        working++;
        Landscape landscape = city.landscape();
        Map<Integer, Rise.Stage> rising = city.sites().stages();
        int started = epoch;
        Registry<Biome> biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        Map<ResourceKey<Biome>, Biome> known = new HashMap<>();
        CityBiomeSource.ALL.forEach(biome -> known.put(biome, biomes.getOrThrow(biome)));
        CompletableFuture.supplyAsync(() -> {
            BlockTile.Source source = (x, z) -> {
                Kept kept = painted.get(key(x, z));
                if (kept != null && kept.epoch >= changed.getOrDefault(key(x, z), 0)) {
                    return kept.chunk;
                }
                BlockTile.Painted fresh = BlockTile.Painted.of(CityBuilder.blocks(landscape, rising, x, z));
                if (painted.size() > PAINTED) {
                    painted.clear();
                }
                painted.put(key(x, z), new Kept(fresh, started));
                return fresh;
            };
            return new BlockTile(level, source, (x, z) -> known.get(CityBiomeSource.biome(landscape.terrain(), x, z)), tile.x, tile.z).build(blocks);
        }, Util.backgroundExecutor()).whenComplete((result, problem) -> {
            if (problem != null) {
                CityCraft.LOGGER.error("No se ha podido dibujar el cuadro {}, {}", tile.x, tile.z, problem);
            }
            if (closed && result != null) {
                result.close();
            } else {
                done.add(new Done(tile, result));
            }
        });
    }

    private void upload() {
        long until = System.nanoTime() + UPLOAD;
        for (Done next = done.poll(); next != null; next = System.nanoTime() < until ? done.poll() : null) {
            working--;
            next.tile.busy = false;
            if (next.result == null) {
                continue;
            }
            if (closed) {
                next.result.close();
                continue;
            }
            next.tile.close();
            next.tile.low = next.result.low;
            next.tile.high = next.result.high;
            next.tile.ready = true;
            Map<BlockTile.Layer, VertexBuffer> meshes = next.tile.meshes;
            next.result.meshes.forEach((layer, mesh) -> {
                VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
                buffer.bind();
                buffer.upload(mesh);
                meshes.put(layer, buffer);
            });
            next.result.meshes.clear();
            next.result.close();
            VertexBuffer.unbind();
        }
    }

    /** Suelta lo que hace mas que no se ve, si ya hay demasiado. */
    private void forget() {
        Parcels parcels = city.city().parcels();
        int most = MOST + Integer.bitCount(parcels.owned()) * ROW * ROW;
        if (tiles.size() <= most) {
            return;
        }
        List<Tile> old = tiles.values().stream().filter(tile -> !tile.busy && tile.seen < frame && !parcels.contains(tile.x * SIDE / Grid.CELL, tile.z * SIDE / Grid.CELL))
                .sorted(Comparator.comparingLong(tile -> tile.seen)).limit(tiles.size() - most).toList();
        old.forEach(tile -> {
            tile.close();
            tiles.remove(key(tile.x, tile.z));
        });
    }

    // --- Dibujarlo ---

    void drawSolid(Vec3 eye, Matrix4f modelView, Matrix4f projection) {
        TextureAtlas atlas = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS);
        atlas.setBlurMipmap(false, Minecraft.getInstance().options.mipmapLevels().get() > 0);
        draw(BlockTile.Layer.OPAQUE, visible, eye, modelView, projection);
        atlas.restoreLastBlurMipmap();
        draw(BlockTile.Layer.PLANTS, visible, eye, modelView, projection);
    }

    /** El agua y los cristales de colores, de lejos a cerca. */
    void drawClear(Vec3 eye, Matrix4f modelView, Matrix4f projection) {
        draw(BlockTile.Layer.CLEAR, visible.reversed(), eye, modelView, projection);
    }

    private static void draw(BlockTile.Layer layer, List<Tile> tiles, Vec3 eye, Matrix4f modelView, Matrix4f projection) {
        RenderType type = layer.type();
        type.setupRenderState();
        ShaderInstance shader = RenderSystem.getShader();
        shader.setDefaultUniforms(VertexFormat.Mode.QUADS, modelView, projection, Minecraft.getInstance().getWindow());
        shader.apply();
        Uniform offset = shader.CHUNK_OFFSET;
        for (Tile tile : tiles) {
            VertexBuffer mesh = tile.meshes.get(layer);
            if (mesh != null) {
                if (offset != null) {
                    offset.set((float) (tile.x * SIDE - eye.x), (float) -eye.y, (float) (tile.z * SIDE - eye.z));
                    offset.upload();
                }
                mesh.bind();
                mesh.draw();
            }
        }
        if (offset != null) {
            offset.set(0F, 0F, 0F);
        }
        shader.clear();
        VertexBuffer.unbind();
        type.clearRenderState();
    }

    /** Lo que se esta haciendo se suelta cuando acabe, ya sin nadie que lo pinte. */
    @Override
    public void close() {
        closed = true;
        tiles.values().forEach(Tile::close);
        tiles.clear();
        visible = List.of();
        for (Done next = done.poll(); next != null; next = done.poll()) {
            if (next.result != null) {
                next.result.close();
            }
        }
    }
}
