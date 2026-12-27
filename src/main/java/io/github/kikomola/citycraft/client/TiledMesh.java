package io.github.kikomola.citycraft.client;

import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.IntPredicate;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;

import org.joml.Matrix4f;

import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Landscape;
import net.minecraft.client.renderer.GameRenderer;

/** Una malla de colores partida en losetas, para rehacer solo las que cambian. Lo de fuera del mapa va en una aparte. */
final class TiledMesh implements AutoCloseable {
    /** Lado de una loseta, en bloques. */
    static final int SIDE = 128;
    private static final int ROW = Grid.BLOCKS / SIDE;
    /** La loseta de lo que queda fuera del mapa. */
    static final int OUTER = ROW * ROW;

    private final VertexBuffer[] tiles = new VertexBuffer[OUTER + 1];
    private final BiConsumer<BufferBuilder, Integer> painter;
    /** Las que hay que rehacer: unas pocas en cada fotograma, para que una ciudad que crece no de tirones. */
    private final Set<Integer> dirty = new LinkedHashSet<>();
    private static final int PER_FRAME = 3;

    /** @param painter dibuja una loseta */
    TiledMesh(BiConsumer<BufferBuilder, Integer> painter) {
        this.painter = painter;
        for (int tile = 0; tile <= OUTER; tile++) {
            rebuild(tile);
        }
    }

    static int tileX(int tile) {
        return Grid.FROM + tile % ROW * SIDE;
    }

    static int tileZ(int tile) {
        return Grid.FROM + tile / ROW * SIDE;
    }

    /** La loseta en la que cae un bloque. */
    static int tileAt(double x, double z) {
        return !Grid.holds(x, z) ? OUTER : (int) (z - Grid.FROM) / SIDE * ROW + (int) (x - Grid.FROM) / SIDE;
    }

    /** Rehace lo que toquen unos chunks, dados con las claves de {@link Landscape#regions}. */
    void rebuild(Collection<Long> regions) {
        for (long region : regions) {
            dirty.add(tileAt(Landscape.regionX(region) * 16, Landscape.regionZ(region) * 16));
        }
        dirty.remove(OUTER); // fuera no se construye
    }

    /** Rehace todo, por turnos; mientras, se sigue viendo lo de antes. */
    void rebuildAll() {
        for (int tile = 0; tile < OUTER; tile++) {
            dirty.add(tile);
        }
    }

    private void rebuild(int tile) {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        painter.accept(out, tile);
        MeshData mesh = out.build();
        if (tiles[tile] != null) {
            tiles[tile].close();
            tiles[tile] = null;
        }
        if (mesh != null) {
            tiles[tile] = new VertexBuffer(VertexBuffer.Usage.STATIC);
            tiles[tile].bind();
            tiles[tile].upload(mesh);
            VertexBuffer.unbind();
        }
    }

    void draw(Matrix4f modelView, Matrix4f projection) {
        draw(modelView, projection, tile -> true);
    }

    /** @param wanted que losetas se dibujan */
    void draw(Matrix4f modelView, Matrix4f projection, IntPredicate wanted) {
        Iterator<Integer> next = dirty.iterator();
        for (int i = 0; i < PER_FRAME && next.hasNext(); i++) {
            int tile = next.next();
            next.remove();
            rebuild(tile);
        }
        for (int i = 0; i < tiles.length; i++) {
            VertexBuffer tile = tiles[i];
            if (tile != null && wanted.test(i)) {
                tile.bind();
                tile.drawWithShader(modelView, projection, GameRenderer.getPositionColorShader());
            }
        }
        VertexBuffer.unbind();
    }

    @Override
    public void close() {
        for (VertexBuffer tile : tiles) {
            if (tile != null) {
                tile.close();
            }
        }
    }
}
