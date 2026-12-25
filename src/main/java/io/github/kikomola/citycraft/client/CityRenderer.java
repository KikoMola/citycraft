package io.github.kikomola.citycraft.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Terrain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;

/** Dibuja sobre el mundo lo que no son bloques. */
final class CityRenderer {
    private static final int BORDER = 0xB0FFFFFF;
    /** Medio ancho de la linea, largo de cada trazo y de cada trazo con su hueco. */
    private static final double BORDER_WIDTH = 0.45;
    private static final int DASH = 5;
    private static final int DASH_AND_GAP = 8;

    private CityRenderer() {
    }

    /** El limite del mapa, con una linea discontinua pegada al terreno. */
    static void border(ClientCity city, Vec3 eye) {
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(RenderType.debugQuads());
        Terrain terrain = city.terrain();
        for (int from = 0; from < Grid.BLOCKS; from += DASH_AND_GAP) {
            for (int along = from; along < from + DASH; along++) {
                for (int side = 0; side <= Grid.BLOCKS; side += Grid.BLOCKS) {
                    quad(out, terrain, eye, along, side - BORDER_WIDTH, along + 1, side + BORDER_WIDTH);
                    quad(out, terrain, eye, side - BORDER_WIDTH, along, side + BORDER_WIDTH, along + 1);
                }
            }
        }
        buffers.endBatch(RenderType.debugQuads());
    }

    private static void quad(VertexConsumer out, Terrain terrain, Vec3 eye, double x0, double z0, double x1, double z1) {
        double y = 0.12 + Math.max(terrain.standY(x0, z0), terrain.standY(x1 - 0.01, z1 - 0.01));
        out.addVertex((float) (x0 - eye.x), (float) (y - eye.y), (float) (z0 - eye.z)).setColor(BORDER);
        out.addVertex((float) (x0 - eye.x), (float) (y - eye.y), (float) (z1 - eye.z)).setColor(BORDER);
        out.addVertex((float) (x1 - eye.x), (float) (y - eye.y), (float) (z1 - eye.z)).setColor(BORDER);
        out.addVertex((float) (x1 - eye.x), (float) (y - eye.y), (float) (z0 - eye.z)).setColor(BORDER);
    }
}
