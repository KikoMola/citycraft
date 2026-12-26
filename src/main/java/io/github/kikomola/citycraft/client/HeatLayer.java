package io.github.kikomola.citycraft.client;

import java.util.Arrays;
import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;

import org.joml.Matrix4f;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.Coverage;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Land;
import io.github.kikomola.citycraft.core.MapColors;
import io.github.kikomola.citycraft.core.Resource;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.Service;
import net.minecraft.world.phys.Vec3;

/** El mapa pintado de colores segun un dato de cada celda. */
final class HeatLayer implements AutoCloseable {
    static final int GIVES = 0xD02F6FD0;
    static final int SERVED = 0xC02FB56A;
    static final int BURNING = 0xF0FF7A1A;
    static final int PARTLY = 0xC8E3B93A;
    static final int MISSING = 0xC8E2452F;

    private final ClientCity city;
    private final View view;
    private final List<Service> services;
    private final TiledMesh mesh;
    private Object painted;
    /** Lo cerca que queda el servicio de la vista, por celda. */
    private double[] reach;

    HeatLayer(ClientCity city, View view, List<Service> services) {
        this.city = city;
        this.view = view;
        this.services = services;
        this.painted = source();
        this.mesh = new TiledMesh(this::paint);
    }

    /** De donde salen los datos: mientras no cambie, tampoco los colores. */
    private Object source() {
        return view == View.RESOURCES ? city.terrain() : services.isEmpty() ? city.land() : city.landscape().coverage();
    }

    List<Service> services() {
        return services;
    }

    View view() {
        return view;
    }

    /** @return el color de un valor de 0 a 100, con su transparencia; 0 si no se pinta */
    static int color(View view, double amount) {
        return switch (view) {
            case VALUE -> 0xA8000000 | (amount < 45 ? MapColors.blend(amount / 45, 0xA8362B, 0xF2D13C) : MapColors.blend(Math.min(1, (amount - 45) / 40), 0xF2D13C, 0x1E9E5A));
            case POLLUTION -> amount < 2 ? 0 : (int) (0x30 + 0x98 * Math.min(1, amount / 60)) << 24 | MapColors.blend(Math.min(1, amount / 70), 0xB98A3C, 0x5B1F5E);
            // Un servicio: de lejos a cerca. El rojo, para quien se queda sin el, se pone aparte.
            default -> amount < 2 ? 0 : 0x90000000 | MapColors.blend(Math.min(1, amount / 100), 0xD9D27A, 0x1E9E8A);
        };
    }

    /** De que color va una celda. */
    private int color(int cellX, int cellZ) {
        if (view == View.RESOURCES) {
            Resource resource = city.terrain().richest(cellX, cellZ);
            return resource == null ? 0 : (int) (0x70 + 0x80 * city.terrain().deposit(resource, cellX, cellZ)) << 24 | resource.color;
        }
        if (services.isEmpty()) {
            return color(view, view == View.VALUE ? city.land().value(cellX, cellZ) : city.land().pollution(cellX, cellZ));
        }
        Building building = city.city().utilities().at(Road.node(cellX, cellZ));
        if (building != null && building.kind().service != null && services.contains(building.kind().service)) {
            return GIVES;
        }
        Coverage coverage = city.landscape().coverage();
        if (building != null) {
            List<Service> wanted = services.stream().filter(service -> service.isFor(building) && (services.size() == 1 || coverage.matters(service))).toList();
            long served = wanted.stream().filter(service -> coverage.serves(service, building.key())).count();
            if (services.contains(Service.FIRE) && city.city().fires().containsKey(building.key())) {
                return BURNING;
            }
            if (!wanted.isEmpty()) {
                return served == wanted.size() ? SERVED : served == 0 ? MISSING : PARTLY;
            }
        }
        if (reach == null) {
            reach = new double[Grid.SIZE * Grid.SIZE];
            for (Service service : services) {
                double[] one = Land.reach(coverage, service);
                Arrays.setAll(reach, i -> reach[i] + one[i] / services.size());
            }
        }
        return color(view, 100 * reach[Grid.index(cellX, cellZ)]);
    }

    private void paint(BufferBuilder out, int tile) {
        for (int dx = 0; dx < TiledMesh.SIDE / Grid.CELL && tile != TiledMesh.OUTER; dx++) {
            for (int dz = 0; dz < TiledMesh.SIDE / Grid.CELL; dz++) {
                int x = TiledMesh.tileX(tile) / Grid.CELL + dx;
                int z = TiledMesh.tileZ(tile) / Grid.CELL + dz;
                int color = city.terrain().isDry(x, z) ? color(x, z) : 0;
                if (color != 0) {
                    UtilityScenery.cell(out, city.landscape(), x, z, color);
                }
            }
        }
    }

    void draw(Vec3 eye, Matrix4f modelView, Matrix4f projection) {
        if (painted != source()) {
            painted = source();
            reach = null;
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
