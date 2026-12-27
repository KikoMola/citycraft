package io.github.kikomola.citycraft.client;

import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import org.joml.Matrix4f;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Parcels;
import io.github.kikomola.citycraft.core.Resource;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Comprar terreno: el mapa entero desde muy arriba, con sus casillas. Mientras esta abierta solo se dibuja la malla sencilla. */
public final class LandTool {
    /** Lo que miden las casillas, en bloques, y el hueco que se deja entre una y otra. */
    private static final int SIDE = Parcels.SIDE * Grid.CELL;
    private static final float GAP = 3;
    private static final float EDGE = 5;

    private static final int OPEN = 0x46B4F0;
    private static final int DEAR = 0xF05A46;
    private static final int OWN = 0x7ED957;

    private final ClientCity city;
    private int hover = -1;
    /** Lo que hay para sacar en la casilla que se mira. */
    private int looked = -1;
    private List<Resource> resources = List.of();

    LandTool(ClientCity city) {
        this.city = city;
    }

    /** Si se estan viendo las casillas. */
    public boolean isOpen() {
        return city.tool() == Tool.LAND;
    }

    public void hover(@Nullable Vec3 point) {
        hover = point == null ? -1 : Parcels.at(Grid.cell(point.x), Grid.cell(point.z));
    }

    /** La casilla que hay bajo el raton, o -1. */
    public int hover() {
        return hover;
    }

    /** Lo que hay para sacar en la casilla que hay bajo el raton. */
    public List<Resource> resources() {
        if (looked != hover) {
            looked = hover;
            resources = hover < 0 ? List.of() : Parcels.resources(city.terrain(), hover);
        }
        return resources;
    }

    public int price(int parcel) {
        return city.city().parcels().price(city.terrain(), parcel);
    }

    /** Compra la casilla que hay bajo el raton. Si ya es de la ciudad, se va a verla. */
    public void press() {
        if (hover < 0) {
            return;
        }
        if (city.city().parcels().owns(hover)) {
            int parcel = hover;
            city.dropTool();
            city.camera().lookAt(center(Parcels.cellX(parcel)), center(Parcels.cellZ(parcel)));
        } else if (city.city().parcels().canReach(hover) && price(hover) <= city.city().money()) {
            PacketDistributor.sendToServer(new Payloads.BuyLand(hover));
        }
    }

    private static double center(int cell) {
        return cell * Grid.CELL + SIDE / 2.0;
    }

    /** El centro de una casilla, para poner encima lo que cuesta. */
    public static Vec3 middle(int parcel) {
        return new Vec3(center(Parcels.cellX(parcel)), Terrain.WATER_Y + 4, center(Parcels.cellZ(parcel)));
    }

    /** Las casillas, planas y por encima de todo. */
    void draw(Vec3 eye, Matrix4f modelView, Matrix4f projection) {
        Parcels parcels = city.city().parcels();
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int parcel = 0; parcel < Parcels.COUNT; parcel++) {
            float x = Parcels.cellX(parcel) * Grid.CELL + GAP;
            float z = Parcels.cellZ(parcel) * Grid.CELL + GAP;
            float to = SIDE - 2 * GAP;
            boolean over = parcel == hover;
            if (parcels.owns(parcel)) {
                frame(out, x, z, to, (over ? 0xF0000000 : 0x90000000) | OWN);
            } else if (parcels.canReach(parcel)) {
                int color = price(parcel) <= city.city().money() ? OPEN : DEAR;
                quad(out, x, z, x + to, z + to, (over ? 0x70000000 : 0x38000000) | color);
                frame(out, x, z, to, (over ? 0xFF000000 : 0xA0000000) | color);
            } else {
                quad(out, x, z, x + to, z + to, 0x80101820);
            }
        }
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.getModelViewStack().pushMatrix().set(new Matrix4f(modelView).translate((float) -eye.x, (float) -eye.y, (float) -eye.z));
        RenderSystem.applyModelViewMatrix();
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
    }

    private static void frame(BufferBuilder out, float x, float z, float side, int color) {
        quad(out, x, z, x + side, z + EDGE, color);
        quad(out, x, z + side - EDGE, x + side, z + side, color);
        quad(out, x, z + EDGE, x + EDGE, z + side - EDGE, color);
        quad(out, x + side - EDGE, z + EDGE, x + side, z + side - EDGE, color);
    }

    private static void quad(BufferBuilder out, float x0, float z0, float x1, float z1, int color) {
        float y = Terrain.WATER_Y + 4;
        out.addVertex(x0, y, z0).setColor(color).addVertex(x0, y, z1).setColor(color).addVertex(x1, y, z1).setColor(color).addVertex(x1, y, z0).setColor(color);
    }
}
