package io.github.kikomola.citycraft.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.MapColors;
import io.github.kikomola.citycraft.core.Terrain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;

/**
 * El terreno entero en una malla sencilla, para ver el paisaje donde no llegan los chunks. Se dibuja antes que ellos y
 * despues se borra la profundidad, asi que cualquier bloque lo tapa.
 */
final class FarLand implements AutoCloseable {
    /** Lado de cada cuadro dentro del mapa y fuera de el, en bloques. */
    private static final int FINE = 4;
    private static final int COARSE = 32;
    /** Hasta donde sigue el paisaje fuera del mapa. */
    private static final int BEYOND = 896;
    /** Y hasta donde hay arboles. */
    private static final int WOODS = 256;

    private final VertexBuffer mesh = new VertexBuffer(VertexBuffer.Usage.STATIC);

    FarLand(Terrain terrain) {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        patch(out, terrain, 0, 0, Grid.BLOCKS, FINE);
        for (int x = -BEYOND; x < Grid.BLOCKS + BEYOND; x += COARSE) {
            for (int z = -BEYOND; z < Grid.BLOCKS + BEYOND; z += COARSE) {
                if (x < 0 || z < 0 || x >= Grid.BLOCKS || z >= Grid.BLOCKS) {
                    // Junto al mapa, igual de fino que el, para que no quede una grieta.
                    boolean near = x >= -COARSE * 4 && z >= -COARSE * 4 && x < Grid.BLOCKS + COARSE * 4 && z < Grid.BLOCKS + COARSE * 4;
                    patch(out, terrain, x, z, COARSE, near ? FINE : COARSE);
                }
            }
        }
        trees(out, terrain);
        mesh.bind();
        mesh.upload(out.buildOrThrow());
        VertexBuffer.unbind();
    }

    private static void patch(BufferBuilder out, Terrain terrain, int fromX, int fromZ, int side, int step) {
        int row = side / step + 1;
        float[] heights = new float[row * row];
        for (int i = 0; i < row; i++) {
            for (int j = 0; j < row; j++) {
                heights[i * row + j] = Math.max(terrain.groundY(fromX + i * step, fromZ + j * step) + 1, Terrain.WATER_Y + 0.9F);
            }
        }
        for (int i = 0; i + 1 < row; i++) {
            for (int j = 0; j + 1 < row; j++) {
                int x = fromX + i * step;
                int z = fromZ + j * step;
                float slope = (heights[(i + 1) * row + j] + heights[i * row + j + 1] - 2 * heights[i * row + j]) / step;
                int color = 0xFF000000 | MapColors.scale(MapColors.blocks(terrain, x + step / 2, z + step / 2), Math.clamp(1 - slope * 0.25, 0.75, 1.1));
                for (int corner : new int[] {i * row + j, i * row + j + 1, (i + 1) * row + j + 1, (i + 1) * row + j}) {
                    out.addVertex(fromX + corner / row * step, heights[corner], fromZ + corner % row * step).setColor(color);
                }
            }
        }
    }

    /** Cada arbol, como una caja del tamano de su copa. */
    private static void trees(BufferBuilder out, Terrain terrain) {
        int from = Math.floorDiv(-WOODS, Terrain.GROVE);
        int to = (Grid.BLOCKS + WOODS) / Terrain.GROVE;
        for (int gx = from; gx < to; gx++) {
            for (int gz = from; gz < to; gz++) {
                Terrain.Tree tree = terrain.tree(gx, gz);
                if (tree != null) {
                    boolean spruce = tree.species() == Terrain.Species.SPRUCE;
                    float ground = terrain.groundY(tree.x(), tree.z()) + 1;
                    int color = switch (tree.species()) {
                        case OAK -> 0x2C4A1C;
                        case BIRCH -> 0x3E5530;
                        case SPRUCE -> 0x26402A;
                    };
                    box(out, tree.x() - 1.5F, ground + (spruce ? 2 : 1 + tree.size()), tree.z() - 1.5F, 4,
                            ground + (spruce ? 5 : 4) + tree.size(), color);
                }
            }
        }
    }

    /** Las caras que se ven desde arriba. */
    private static void box(BufferBuilder out, float x, float bottom, float z, float side, float top, int color) {
        float east = x + side;
        float south = z + side;
        int lit = 0xFF000000 | color;
        int alongZ = 0xFF000000 | MapColors.scale(color, 0.8);
        int alongX = 0xFF000000 | MapColors.scale(color, 0.6);
        out.addVertex(x, top, z).setColor(lit).addVertex(x, top, south).setColor(lit)
                .addVertex(east, top, south).setColor(lit).addVertex(east, top, z).setColor(lit);
        for (float at : new float[] {z, south}) {
            out.addVertex(x, bottom, at).setColor(alongZ).addVertex(east, bottom, at).setColor(alongZ)
                    .addVertex(east, top, at).setColor(alongZ).addVertex(x, top, at).setColor(alongZ);
        }
        for (float at : new float[] {x, east}) {
            out.addVertex(at, bottom, z).setColor(alongX).addVertex(at, bottom, south).setColor(alongX)
                    .addVertex(at, top, south).setColor(alongX).addVertex(at, top, z).setColor(alongX);
        }
    }

    void draw(Vec3 eye, Matrix4f modelView, Matrix4f projection) {
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        mesh.bind();
        mesh.drawWithShader(new Matrix4f(modelView).translate((float) -eye.x, (float) -eye.y, (float) -eye.z), projection,
                GameRenderer.getPositionColorShader());
        VertexBuffer.unbind();
        RenderSystem.enableCull();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    @Override
    public void close() {
        mesh.close();
    }
}
