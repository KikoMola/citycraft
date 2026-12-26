package io.github.kikomola.citycraft.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;

import org.joml.Matrix4f;

import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Land;
import io.github.kikomola.citycraft.core.MapColors;
import net.minecraft.world.phys.Vec3;

/** El mapa pintado de colores segun un dato de cada celda. */
final class HeatLayer implements AutoCloseable {
    private final ClientCity city;
    private final View view;
    private final TiledMesh mesh;
    private Land painted;

    HeatLayer(ClientCity city, View view) {
        this.city = city;
        this.view = view;
        this.painted = city.land();
        this.mesh = new TiledMesh(this::paint);
    }

    View view() {
        return view;
    }

    /** @return el color de un valor de 0 a 100, con su transparencia; 0 si no se pinta */
    static int color(View view, double amount) {
        return switch (view) {
            case VALUE -> 0xA8000000 | (amount < 45 ? MapColors.blend(amount / 45, 0xA8362B, 0xF2D13C) : MapColors.blend(Math.min(1, (amount - 45) / 40), 0xF2D13C, 0x1E9E5A));
            case POLLUTION -> amount < 2 ? 0 : (int) (0x30 + 0x98 * Math.min(1, amount / 60)) << 24 | MapColors.blend(Math.min(1, amount / 70), 0xB98A3C, 0x5B1F5E);
            default -> 0;
        };
    }

    private double amount(int cellX, int cellZ) {
        return view == View.VALUE ? city.land().value(cellX, cellZ) : city.land().pollution(cellX, cellZ);
    }

    private void paint(BufferBuilder out, int tile) {
        for (int dx = 0; dx < TiledMesh.SIDE / Grid.CELL && tile != TiledMesh.OUTER; dx++) {
            for (int dz = 0; dz < TiledMesh.SIDE / Grid.CELL; dz++) {
                int x = TiledMesh.tileX(tile) / Grid.CELL + dx;
                int z = TiledMesh.tileZ(tile) / Grid.CELL + dz;
                int color = city.terrain().isDry(x, z) ? color(view, amount(x, z)) : 0;
                if (color != 0) {
                    UtilityScenery.cell(out, city.landscape(), x, z, color);
                }
            }
        }
    }

    void draw(Vec3 eye, Matrix4f modelView, Matrix4f projection) {
        if (painted != city.land()) {
            painted = city.land();
            mesh.rebuildAll();
        }
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        mesh.draw(new Matrix4f(modelView).scale(0.998F).translate((float) -eye.x, (float) -eye.y, (float) -eye.z), projection);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    @Override
    public void close() {
        mesh.close();
    }
}
