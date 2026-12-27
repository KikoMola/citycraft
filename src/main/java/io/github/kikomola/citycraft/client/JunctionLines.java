package io.github.kikomola.citycraft.client;

import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import org.joml.Matrix4f;

import io.github.kikomola.citycraft.core.Crossing;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Lanes;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.RoadNetwork;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;

/** Los carriles de un cruce dibujados encima de todo: una punta por carril y una curva de su color hasta donde lleva. */
final class JunctionLines {
    private static final int DARK = 0xFF10151C;
    private static final int RING = 0xE0FFFFFF;
    private static final int STEPS = 14;
    private static final int ROUND = 40;

    private final BufferBuilder out;
    private final Vec3 eye;

    private JunctionLines(BufferBuilder out, Vec3 eye) {
        this.out = out;
        this.eye = eye;
    }

    static void draw(ClientCity city, Vec3 eye, Matrix4f modelView, Matrix4f projection) {
        JunctionTool tool = city.junctionTool();
        if (tool.node() < 0 && tool.hovered() < 0) {
            return;
        }
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        JunctionLines lines = new JunctionLines(Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR), eye);
        if (tool.hovered() >= 0 && tool.hovered() != tool.node()) {
            lines.ring(city, tool.hovered(), 0x90FFFFFF);
        }
        if (tool.node() >= 0) {
            lines.ring(city, tool.node(), RING);
            lines.lanes(city.city().roads(), tool);
        }
        Underground.upload(lines.out, modelView, projection);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    /** El circulo que rodea un cruce. */
    private void ring(ClientCity city, int node, int color) {
        RoadNetwork network = city.city().roads();
        double radius = network.at(node).stream().mapToDouble(road -> JunctionTool.span(network, node, road)).max().orElse(4) + 0.6;
        double x = Grid.center(Road.nodeX(node));
        double z = Grid.center(Road.nodeZ(node));
        double y = network.level(node) + 1.2;
        for (int i = 0; i < ROUND; i++) {
            double a = 2 * Math.PI * i / ROUND;
            double b = 2 * Math.PI * (i + 1) / ROUND;
            corner(x + Math.cos(a) * radius, y, z + Math.sin(a) * radius, color);
            corner(x + Math.cos(a) * (radius + 0.45), y, z + Math.sin(a) * (radius + 0.45), color);
            corner(x + Math.cos(b) * (radius + 0.45), y, z + Math.sin(b) * (radius + 0.45), color);
            corner(x + Math.cos(b) * radius, y, z + Math.sin(b) * radius, color);
        }
    }

    private void lanes(RoadNetwork network, JunctionTool tool) {
        List<JunctionTool.Tip> tips = tool.tips();
        JunctionTool.Tip source = tool.source();
        // Las del carril elegido, al final para que queden encima.
        for (int pass = 0; pass < 2; pass++) {
            int index = 0;
            for (JunctionTool.Tip from : tips) {
                if (!from.in()) {
                    continue;
                }
                int color = JunctionTool.color(index++);
                boolean mine = from.is(source);
                if (mine != (pass == 1)) {
                    continue;
                }
                int alpha = source == null || mine ? 0xFF000000 : 0x48000000;
                for (JunctionTool.Tip to : tips) {
                    if (!to.in() && network.links(tool.node()).contains(Lanes.link(from.arm(), from.lane(), to.arm(), to.lane()))) {
                        curve(from, to, 0.42, alpha | DARK & 0xFFFFFF);
                        curve(from, to, 0.26, alpha | color);
                    }
                }
            }
        }
        int index = 0;
        for (JunctionTool.Tip tip : tips) {
            boolean over = tip.is(tool.over());
            if (tip.in()) {
                int color = JunctionTool.color(index++);
                boolean lost = network.links(tool.node()).stream().noneMatch(link -> Lanes.fromArm(link) == tip.arm() && Lanes.fromLane(link) == tip.lane());
                diamond(tip.at(), over || tip.is(source) ? 1.35 : 0.95, DARK);
                diamond(tip.at(), over || tip.is(source) ? 1.05 : 0.7, 0xFF000000 | color);
                if (lost) {
                    cross(tip.at().add(tip.way().scale(-2.2)));
                }
            } else if (source != null && tool.canLink(source, tip)) {
                boolean linked = network.links(tool.node()).contains(Lanes.link(source.arm(), source.lane(), tip.arm(), tip.lane()));
                diamond(tip.at(), over ? 1.35 : 1.05, DARK);
                diamond(tip.at(), over ? 1.1 : 0.8, linked ? 0xFFFFFFFF : 0xFF8A97A5);
                if (!linked) {
                    diamond(tip.at(), 0.45, DARK);
                }
            }
        }
        boolean signed = tool.crossing().control() == Crossing.Control.SIGNS;
        for (int arm = 0; arm < Lanes.ARMS; arm++) {
            Vec3 at = tool.sign(arm);
            if (at != null) {
                Road road = Lanes.road(network, tool.node(), arm);
                sign(at, new Vec3(-Lanes.dx(arm), 0, -Lanes.dz(arm)).normalize(), network.sign(tool.node(), road), tool.signOver() == arm ? 1.5 : 1.15, signed || tool.signOver() == arm ? 0xFF000000 : 0x80000000);
            }
        }
    }

    /** De una punta a otra, con una curva como la que hace un coche. */
    private void curve(JunctionTool.Tip from, JunctionTool.Tip to, double half, int color) {
        Vec3 a = from.at();
        Vec3 b = to.at();
        double cross = from.way().x * to.way().z - from.way().z * to.way().x;
        double reach = Math.abs(cross) < 0.1 ? -1 : ((b.x - a.x) * to.way().z - (b.z - a.z) * to.way().x) / cross;
        Vec3 bend = reach > 0 ? a.add(from.way().scale(reach)) : null;
        double far = a.distanceTo(b) * 0.4;
        Vec3 one = bend != null ? a.lerp(bend, 2 / 3.0) : a.add(from.way().scale(far));
        Vec3 two = bend != null ? b.lerp(bend, 2 / 3.0) : b.subtract(to.way().scale(far));
        Vec3 before = a;
        for (int i = 1; i <= STEPS; i++) {
            double t = (double) i / STEPS;
            double s = 1 - t;
            Vec3 now = a.scale(s * s * s).add(one.scale(3 * s * s * t)).add(two.scale(3 * s * t * t)).add(b.scale(t * t * t));
            Vec3 way = now.subtract(before).normalize().scale(half);
            corner(before.x - way.z, before.y + 0.2, before.z + way.x, color);
            corner(before.x + way.z, before.y + 0.2, before.z - way.x, color);
            corner(now.x + way.z, now.y + 0.2, now.z - way.x, color);
            corner(now.x - way.z, now.y + 0.2, now.z + way.x, color);
            before = now;
        }
    }

    private void diamond(Vec3 at, double size, int color) {
        corner(at.x - size, at.y + 0.25, at.z, color);
        corner(at.x, at.y + 0.25, at.z + size, color);
        corner(at.x + size, at.y + 0.25, at.z, color);
        corner(at.x, at.y + 0.25, at.z - size, color);
    }

    /** Un aspa roja: por ese carril no se va a ningun sitio. */
    private void cross(Vec3 at) {
        for (int side = -1; side <= 1; side += 2) {
            for (int pass = 0; pass < 2; pass++) {
                double half = pass == 0 ? 0.42 : 0.22;
                double size = pass == 0 ? 1.1 : 0.95;
                int color = pass == 0 ? DARK : 0xFFFF3B30;
                double nx = half * side * 0.7;
                double nz = half * 0.7;
                corner(at.x - size - nx, at.y + 0.3, at.z - size * side + nz, color);
                corner(at.x - size + nx, at.y + 0.3, at.z - size * side - nz, color);
                corner(at.x + size + nx, at.y + 0.3, at.z + size * side - nz, color);
                corner(at.x + size - nx, at.y + 0.3, at.z + size * side + nz, color);
            }
        }
    }

    /** Una senal tumbada en el suelo, para leerla desde arriba. @param way hacia donde va quien la ve */
    private void sign(Vec3 at, Vec3 way, Crossing.Sign sign, double size, int alpha) {
        switch (sign) {
            case PRIORITY -> {
                shape(at, way, size * 1.15, 4, 0, alpha | 0xF4F6F8);
                shape(at, way, size * 0.8, 4, 0, alpha | 0xF2B624);
            }
            case YIELD -> {
                shape(at, way, size * 1.25, 3, Math.PI, alpha | 0xD9302A);
                shape(at, way, size * 0.7, 3, Math.PI, alpha | 0xF4F6F8);
            }
            case STOP -> {
                shape(at, way, size * 1.15, 8, Math.PI / 8, alpha | 0xF4F6F8);
                shape(at, way, size, 8, Math.PI / 8, alpha | 0xD9302A);
                Vec3 side = new Vec3(-way.z, 0, way.x).scale(size * 0.62);
                Vec3 up = way.scale(size * 0.16);
                for (Vec3 point : new Vec3[] {side.add(up), side.subtract(up), side.scale(-1).subtract(up), side.scale(-1).add(up)}) {
                    corner(at.x + point.x, at.y + 0.3, at.z + point.z, alpha | 0xF4F6F8);
                }
            }
        }
    }

    /** Un poligono regular con una punta hacia delante. */
    private void shape(Vec3 at, Vec3 way, double radius, int sides, double turned, int color) {
        double from = Math.atan2(way.z, way.x) + turned;
        for (int i = 0; i < sides; i++) {
            double a = from + 2 * Math.PI * i / sides;
            double b = from + 2 * Math.PI * (i + 1) / sides;
            corner(at.x, at.y + 0.25, at.z, color);
            corner(at.x + Math.cos(a) * radius, at.y + 0.25, at.z + Math.sin(a) * radius, color);
            corner(at.x + Math.cos(b) * radius, at.y + 0.25, at.z + Math.sin(b) * radius, color);
            corner(at.x, at.y + 0.25, at.z, color);
        }
    }

    private void corner(double x, double y, double z, int color) {
        out.addVertex((float) (x - eye.x), (float) (y - eye.y), (float) (z - eye.z)).setColor(color);
    }
}
