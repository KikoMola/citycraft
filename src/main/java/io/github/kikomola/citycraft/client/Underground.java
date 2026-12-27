package io.github.kikomola.citycraft.client;

import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import org.joml.Matrix4f;

import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.RoadNetwork;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;

/** Lo que hay bajo tierra: la ciudad se apaga y los tuneles se ven a traves del suelo. */
final class Underground {
    private static final int DIM = 0xA00A1018;
    private static final int TUNNEL = 0xF05A6472;
    private static final int EDGE = 0xFF9FB4C8;
    private static final int LINE = 0xFFE6EBEF;
    private static final int TRENCH = 0x907D8894;
    private static final int GONE = 0xF0C8503E;

    private Underground() {
    }

    static void draw(ClientCity city, Vec3 eye, Matrix4f modelView, Matrix4f projection) {
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        // Un velo sobre toda la pantalla.
        BufferBuilder veil = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        veil.addVertex(-1, -1, 0).setColor(DIM);
        veil.addVertex(1, -1, 0).setColor(DIM);
        veil.addVertex(1, 1, 0).setColor(DIM);
        veil.addVertex(-1, 1, 0).setColor(DIM);
        upload(veil, new Matrix4f(), new Matrix4f());
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        RoadNetwork network = city.city().roads();
        // El que se quitaria al demoler.
        Road target = city.tool() == Tool.BULLDOZE ? city.roadTool().target() : null;
        List<Road> gone = target == null || !target.isUnder() ? List.of() : network.tunnel(target);
        for (Road road : network.roads()) {
            if (road.isUnder()) {
                band(out, eye, network, road, -road.type().half, road.type().half, gone.contains(road) ? GONE : road.isBuried() ? TUNNEL : TRENCH, 0);
            }
        }
        for (Road road : network.roads()) {
            if (road.isUnder()) {
                double half = road.type().half;
                band(out, eye, network, road, -half - 0.4, -half + 0.4, EDGE, 0.1);
                band(out, eye, network, road, half - 0.4, half + 0.4, EDGE, 0.1);
                band(out, eye, network, road, -0.25, 0.25, LINE, 0.1);
            }
        }
        MetroLines.draw(city, out, eye, city.people().clock());
        upload(out, modelView, projection);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    /** Una franja a lo largo de un tramo. @param from y {@code to}, a la derecha del eje */
    private static void band(BufferBuilder out, Vec3 eye, RoadNetwork network, Road road, double from, double to, int color, double lift) {
        double dx = (road.worldX(1) - road.worldX(0)) / road.length();
        double dz = (road.worldZ(1) - road.worldZ(0)) / road.length();
        for (double[] corner : new double[][] {{0, from}, {0, to}, {1, to}, {1, from}}) {
            out.addVertex((float) (road.worldX(corner[0]) - dz * corner[1] - eye.x), (float) (network.height(road, corner[0]) + 1 + lift - eye.y),
                    (float) (road.worldZ(corner[0]) + dx * corner[1] - eye.z)).setColor(color);
        }
    }

    static void upload(BufferBuilder out, Matrix4f modelView, Matrix4f projection) {
        MeshData mesh = out.build();
        if (mesh == null) {
            return;
        }
        Matrix4f before = new Matrix4f(RenderSystem.getProjectionMatrix());
        RenderSystem.getModelViewStack().pushMatrix().set(modelView);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(projection, RenderSystem.getVertexSorting());
        BufferUploader.drawWithShader(mesh);
        RenderSystem.setProjectionMatrix(before, RenderSystem.getVertexSorting());
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
    }
}
