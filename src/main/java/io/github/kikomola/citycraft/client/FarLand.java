package io.github.kikomola.citycraft.client;

import java.util.Collection;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.MapColors;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.world.ServicePainter;
import io.github.kikomola.citycraft.world.WorksPainter;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * El terreno entero en una malla sencilla, para ver el paisaje donde no llegan los chunks. Se dibuja antes que ellos y
 * despues se borra la profundidad, asi que cualquier bloque lo tapa.
 */
final class FarLand implements AutoCloseable {
    /** Lado de cada cuadro donde hay carreteras, en el resto del mapa y lejos de el, en bloques. */
    private static final int FINEST = 2;
    private static final int FINE = 4;
    private static final int COARSE = 32;
    /** Hasta donde sigue el paisaje fuera del mapa. */
    private static final int BEYOND = 896;
    /** Y hasta donde hay arboles. */
    private static final int WOODS = 256;

    private final ClientCity city;
    private final TiledMesh mesh;
    /** Solo los edificios, para que tapen lo que se dibuja despues y queda detras: coches, cables y pintura. */
    private final TiledMesh towers;

    FarLand(ClientCity city) {
        this.city = city;
        this.mesh = new TiledMesh(this::paint);
        this.towers = new TiledMesh((out, tile) -> buildings(out, city.landscape(), tile));
    }

    void rebuild(Collection<Long> regions) {
        mesh.rebuild(regions);
        towers.rebuild(regions);
    }

    private void paint(BufferBuilder out, int tile) {
        Landscape landscape = city.landscape();
        if (tile != TiledMesh.OUTER) {
            int x = TiledMesh.tileX(tile);
            int z = TiledMesh.tileZ(tile);
            patch(out, landscape, x, z, TiledMesh.SIDE, touched(landscape, x, z, TiledMesh.SIDE) ? FINEST : FINE);
            trees(out, landscape, x, z, x + TiledMesh.SIDE, z + TiledMesh.SIDE, false);
            buildings(out, landscape, tile);
            return;
        }
        for (int x = -BEYOND; x < Grid.BLOCKS + BEYOND; x += COARSE) {
            for (int z = -BEYOND; z < Grid.BLOCKS + BEYOND; z += COARSE) {
                if (x < 0 || z < 0 || x >= Grid.BLOCKS || z >= Grid.BLOCKS) {
                    // Junto al mapa, igual de fino que el, para que no quede una grieta.
                    boolean near = x >= -COARSE * 4 && z >= -COARSE * 4 && x < Grid.BLOCKS + COARSE * 4 && z < Grid.BLOCKS + COARSE * 4;
                    patch(out, landscape, x, z, COARSE, touched(landscape, x, z, COARSE) ? FINEST : near ? FINE : COARSE);
                }
            }
        }
        trees(out, landscape, -WOODS, -WOODS, Grid.BLOCKS + WOODS, Grid.BLOCKS + WOODS, true);
    }

    /** Si hay carreteras en un cuadro. */
    private static boolean touched(Landscape landscape, int x, int z, int side) {
        for (int cx = x >> 4; cx < x + side >> 4; cx++) {
            for (int cz = z >> 4; cz < z + side >> 4; cz++) {
                if (landscape.touches(cx, cz)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void patch(BufferBuilder out, Landscape landscape, int fromX, int fromZ, int side, int step) {
        int row = side / step + 1;
        float[] heights = new float[row * row];
        for (int i = 0; i < row; i++) {
            for (int j = 0; j < row; j++) {
                heights[i * row + j] = (float) landscape.column(fromX + i * step, fromZ + j * step).standY();
            }
        }
        for (int i = 0; i + 1 < row; i++) {
            for (int j = 0; j + 1 < row; j++) {
                int x = fromX + i * step;
                int z = fromZ + j * step;
                float slope = (heights[(i + 1) * row + j] + heights[i * row + j + 1] - 2 * heights[i * row + j]) / step;
                int color = 0xFF000000 | MapColors.scale(MapColors.blocks(landscape, x + step / 2, z + step / 2), Math.clamp(1 - slope * 0.25, 0.75, 1.1));
                for (int corner : new int[] {i * row + j, i * row + j + 1, (i + 1) * row + j + 1, (i + 1) * row + j}) {
                    out.addVertex(fromX + corner / row * step, heights[corner], fromZ + corner % row * step).setColor(color);
                }
            }
        }
    }

    /** Cada arbol, como una caja del tamano de su copa. @param outside si solo valen los de fuera del mapa */
    private static void trees(BufferBuilder out, Landscape landscape, int fromX, int fromZ, int toX, int toZ, boolean outside) {
        for (int gx = Math.floorDiv(fromX, Terrain.GROVE); gx * Terrain.GROVE < toX; gx++) {
            for (int gz = Math.floorDiv(fromZ, Terrain.GROVE); gz * Terrain.GROVE < toZ; gz++) {
                Terrain.Tree tree = landscape.tree(gx, gz);
                if (tree != null && tree.x() >= fromX && tree.x() < toX && tree.z() >= fromZ && tree.z() < toZ
                        && (!outside || TiledMesh.tileAt(tree.x(), tree.z()) == TiledMesh.OUTER)) {
                    tree(out, landscape, tree);
                }
            }
        }
        for (Road road : landscape.network().roads()) {
            if (!outside && road.worldX(0) >= fromX && road.worldX(0) < toX && road.worldZ(0) >= fromZ && road.worldZ(0) < toZ) {
                landscape.plantedBy(road).forEach(tree -> tree(out, landscape, tree));
            }
        }
    }

    private static void buildings(BufferBuilder out, Landscape landscape, int tile) {
        for (Building building : landscape.utilities().buildings()) {
            if (TiledMesh.tileAt(building.centerX(), building.centerZ()) == tile) {
                building(out, building, landscape);
            }
        }
    }

    /** Si una loseta queda entera fuera de lo que Minecraft dibuja con bloques. */
    static boolean isBeyond(int tile, Vec3 eye) {
        if (tile == TiledMesh.OUTER) {
            return false;
        }
        double x = eye.x - Math.clamp(eye.x, TiledMesh.tileX(tile), TiledMesh.tileX(tile) + TiledMesh.SIDE);
        double z = eye.z - Math.clamp(eye.z, TiledMesh.tileZ(tile), TiledMesh.tileZ(tile) + TiledMesh.SIDE);
        return Math.hypot(x, z) > Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 + 8;
    }

    /** Un edificio a grandes rasgos. Los postes no se ven desde tan lejos; sus cables, si. */
    private static void building(BufferBuilder out, Building building, Landscape landscape) {
        int x = building.x() * Grid.CELL;
        int y = building.level() + 1;
        int z = building.z() * Grid.CELL;
        switch (building.kind()) {
            case WIND -> box(out, x + 3, y, z + 3, 2, 2, y + WorksPainter.HUB, 0xCFD5D6);
            case COAL -> {
                box(out, x + 2, y, z + 3, 15, 11, y + 9, 0x96614F);
                box(out, x + 2, y, z + 15, 11, 7, y + 13, 0xDCDCDC);
                box(out, x + 15, y, z + 18, 3, 3, y + WorksPainter.CHIMNEY, 0x96614F);
                box(out, x + 20, y, z + 18, 3, 3, y + WorksPainter.CHIMNEY, 0x96614F);
                box(out, x + 20, y, z + 3, 9, 9, y + 16, 0x7D7D73);
            }
            case TOWER -> {
                box(out, x + 2, y, z + 2, 4, 4, y + 9, 0x6B5233);
                box(out, x + 1, y + 9, z + 1, 6, 6, y + 15, 0x575B5B);
            }
            case PUMP -> {
                box(out, x + 1, y, z + 2, 7, 12, y + 6, 0xD1B1A1);
                box(out, x + 9, y, z + 2, 5, 5, y + 8, 0x3AAFD9);
                box(out, x + 9, y, z + 9, 5, 5, y + 8, 0x3AAFD9);
            }
            case DRAIN -> {
                box(out, x + 1, y, z + 5, 5, 6, y + 5, 0x4D3323);
                box(out, x + 8, y, z + 1, 6, 6, y + 1, 0x5E503A);
                box(out, x + 8, y, z + 8, 6, 6, y + 1, 0x5E503A);
            }
            case FOUNTAIN -> {
                box(out, x, y, z, 16, 16, y + 0.1F, 0xB9BABA);
                box(out, x + 4, y, z + 4, 8, 8, y + 1, 0x57859A);
            }
            case HOUSE -> {
                part(out, building, 0, 0, 8, 16, 0, 0.1F, 0x6C9A48);
                part(out, building, 1, 3, 6, 7, 0, 7, 0xD1B1A1);
                part(out, building, 0, 2, 8, 9, 6, 8, 0x7A4A3C);
                part(out, building, 2, 2, 4, 9, 8, 10, 0x7A4A3C);
            }
            case APARTMENTS -> {
                part(out, building, 0, 0, 16, 16, 0, 0.1F, 0x6C9A48);
                part(out, building, 1, 2, 14, 11, 0, 13 + 12 * building.grade(), 0xC8C9C6);
            }
            case SHOP -> {
                part(out, building, 0, 1, 8, 2, 0, 4, 0xC46A5C);
                part(out, building, 0, 2, 8, 10, 0, 9, 0x96614F);
                if (building.grade() > 1) {
                    part(out, building, 1, 5, 6, 6, 9, 6 + 4 * building.grade(), 0xB9A08C);
                }
            }
            case STORE -> {
                part(out, building, 0, 1, 16, 14, 0, 8, 0xE4E0D8);
                part(out, building, 2, 3, 12, 10, 8, 24 + 12 * building.grade(), 0x5F86B8);
            }
            case FACTORY -> {
                part(out, building, 0, 0, 24, 16, 0, 0.1F, 0x4A4E52);
                part(out, building, 1, 4, 16, 11, 0, 9, 0xA0A09A);
                if (building.design() == 1) {
                    part(out, building, 12, 3, 10, 11, 0, 11, 0xC9CDD0);
                    return;
                }
                if (building.design() == 2) {
                    part(out, building, 1, 5, 22, 10, 0, 10, 0xB4B6B2);
                    return;
                }
                part(out, building, 18, 12, 3, 3, 0, building.grade() == 3 ? 13 : 17, building.grade() == 3 ? 0xE4E0D8 : 0x96614F);
                part(out, building, 18, 3, 5, 6, 0, 3, 0x4B5F8E);
            }
            case LANDFILL -> {
                float full = 0.45F + 0.55F * landscape.stage(building) / 6;
                part(out, building, 0, 0, 32, 32, 0, 0.1F, 0x6B5038);
                part(out, building, 3, 2, 7, 4, 0, 5, 0xC9CDB8);
                part(out, building, 4, 14, 11, 12, 0, 6 * full, 0x6E5A4A);
                part(out, building, 14, 15, 13, 14, 0, 7 * full, 0x75675C);
            }
            case RECYCLER -> {
                part(out, building, 0, 0, 24, 24, 0, 0.1F, 0x7D7D73);
                part(out, building, 7, 4, 16, 14, 0, 10, 0x6E8F45);
                part(out, building, 17, 1, 6, 3, 0, 6, 0xE4E0D8);
            }
            case STATION -> {
                part(out, building, 0, 0, 16, 16, 0, 0.1F, 0x9A9A94);
                part(out, building, 1, 3, 14, 9, 0, 9, 0xD6DADC);
            }
            case HEADQUARTERS -> {
                part(out, building, 0, 0, 24, 24, 0, 0.1F, 0x9A9A94);
                part(out, building, 1, 4, 22, 13, 0, 9, 0xD6DADC);
                part(out, building, 5, 5, 14, 11, 9, 25, 0x4D6E9E);
            }
            case PRISON -> {
                part(out, building, 0, 0, 40, 32, 0, 0.1F, 0x8E8474);
                part(out, building, 4, 4, 32, 6, 0, 9, 0xA9A9A2);
                part(out, building, 7, 10, 6, 17, 0, 13, 0x9A9A94);
                part(out, building, 27, 10, 6, 17, 0, 13, 0x9A9A94);
            }
            case CLINIC -> {
                part(out, building, 0, 0, 16, 16, 0, 0.1F, 0x6C9A48);
                part(out, building, 1, 3, 14, 9, 0, 6, 0xE6E8E8);
            }
            case HEALTH_CENTRE -> {
                part(out, building, 0, 0, 24, 16, 0, 0.1F, 0x9A9A94);
                part(out, building, 1, 3, 22, 10, 0, 9, 0xE6E8E8);
            }
            case HOSPITAL -> {
                part(out, building, 0, 0, 32, 24, 0, 0.1F, 0x9A9A94);
                part(out, building, 1, 5, 30, 14, 0, 9, 0xE6E8E8);
                part(out, building, 3, 6, 11, 12, 9, 29, 0xDDE2E4);
                part(out, building, 18, 6, 11, 12, 9, 21, 0xDDE2E4);
            }
            case CEMETERY -> {
                part(out, building, 0, 0, 32, 24, 0, 0.2F, 0x5F8A40);
                part(out, building, 13, 15, 7, 7, 0, 9, 0xA9A9A2);
            }
            case CREMATORIUM -> {
                part(out, building, 0, 0, 16, 16, 0, 0.1F, 0x6C9A48);
                part(out, building, 2, 3, 12, 9, 0, 6, 0xB8A088);
                part(out, building, 11, 10, 2, 2, 0, 12, 0x8E8E86);
            }
            case NURSERY -> {
                part(out, building, 0, 0, 16, 16, 0, 0.1F, 0x6C9A48);
                part(out, building, 1, 3, 14, 7, 0, 6, 0xE8B64A);
            }
            case PRIMARY_SCHOOL -> {
                part(out, building, 0, 0, 24, 16, 0, 0.1F, 0x7D7D73);
                part(out, building, 1, 2, 22, 7, 0, 9, 0xB56A4A);
            }
            case SECONDARY_SCHOOL -> {
                part(out, building, 0, 0, 24, 24, 0, 0.1F, 0x7D7D73);
                part(out, building, 1, 2, 22, 8, 0, 13, 0xC9B48A);
                part(out, building, 1, 10, 7, 12, 0, 9, 0xC9B48A);
            }
            case UNIVERSITY -> {
                part(out, building, 0, 0, 40, 32, 0, 0.1F, 0x6C9A48);
                part(out, building, 2, 5, 36, 7, 0, 13, 0xD8C8A0);
                part(out, building, 2, 12, 7, 17, 0, 11, 0xD8C8A0);
                part(out, building, 31, 12, 7, 17, 0, 11, 0xD8C8A0);
                part(out, building, 17, 5, 6, 6, 13, 26, 0xD8C8A0);
            }
            case FIRE_STATION -> {
                part(out, building, 0, 0, 16, 16, 0, 0.1F, 0x9A9A94);
                part(out, building, 1, 4, 14, 9, 0, 8, 0xB03A2C);
                part(out, building, 11, 9, 4, 4, 8, 15, 0xD8D0C4);
            }
            case FIRE_HEADQUARTERS -> {
                part(out, building, 0, 0, 24, 24, 0, 0.1F, 0x9A9A94);
                part(out, building, 1, 5, 22, 11, 0, 9, 0xB03A2C);
                part(out, building, 17, 10, 5, 5, 9, 24, 0xD8D0C4);
            }
            case PLAYGROUND -> part(out, building, 0, 0, 16, 16, 0, 0.1F, 0xC9B27A);
            case PARK -> {
                part(out, building, 0, 0, 32, 32, 0, 0.1F, 0x6C9A48);
                part(out, building, 11, 12, 10, 9, 0, 0.3F, 0x4F8FBF);
                for (int[] tree : new int[][] {{3, 3}, {25, 3}, {3, 25}, {25, 25}}) {
                    part(out, building, tree[0], tree[1], 4, 4, 2, 6, 0x2C4A1C);
                }
            }
            case SPORTS -> {
                part(out, building, 0, 0, 32, 24, 0, 0.1F, 0xA8543C);
                part(out, building, 5, 7, 22, 13, 0, 0.2F, 0x4F8A3A);
                part(out, building, 5, 1, 22, 4, 0, 4, 0xB4B6B2);
            }
            case INCINERATOR -> {
                part(out, building, 0, 0, 24, 24, 0, 0.1F, 0x4A4E52);
                part(out, building, 2, 3, 11, 7, 0, 8, 0x7D7D73);
                part(out, building, 4, 10, 13, 12, 0, 15, 0xC9C9C6);
                part(out, building, 18, 18, 4, 4, 0, ServicePainter.FLUE, 0x8E8E86);
            }
        }
    }

    /** Una caja en las medidas de {@code ZonePainter}: a lo largo de la calle y hacia el fondo. */
    private static void part(BufferBuilder out, Building building, int u, int v, int width, int depth, float bottom, float top, int color) {
        int deep = building.kind().depth * Grid.CELL;
        boolean alongX = building.facing() % 2 == 0;
        int back = building.facing() == 1 || building.facing() == 2 ? deep - v - depth : v;
        int y = building.level() + 1;
        int shade = building.abandoned() ? MapColors.blend(0.55, color, 0x3E3A34) : color;
        box(out, building.x() * Grid.CELL + (alongX ? u : back), y + bottom, building.z() * Grid.CELL + (alongX ? back : u), alongX ? width : depth,
                alongX ? depth : width, y + top, shade);
    }

    private static void tree(BufferBuilder out, Landscape landscape, Terrain.Tree tree) {
        boolean spruce = tree.species() == Terrain.Species.SPRUCE;
        float ground = landscape.column(tree.x(), tree.z()).ground() + 1;
        int color = switch (tree.species()) {
            case OAK -> 0x2C4A1C;
            case BIRCH -> 0x3E5530;
            case SPRUCE -> 0x26402A;
        };
        box(out, tree.x() - 1.5F, ground + (spruce ? 2 : 1 + tree.size()), tree.z() - 1.5F, 4, 4, ground + (spruce ? 5 : 4) + tree.size(), color);
    }

    /** Las caras que se ven desde arriba. */
    private static void box(BufferBuilder out, float x, float bottom, float z, float width, float depth, float top, int color) {
        float east = x + width;
        float south = z + depth;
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
        mesh.draw(new Matrix4f(modelView).translate((float) -eye.x, (float) -eye.y, (float) -eye.z), projection);
        city.sun().keepFar();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        towers.draw(new Matrix4f(modelView).translate((float) -eye.x, (float) -eye.y, (float) -eye.z), projection, tile -> isBeyond(tile, eye));
        RenderSystem.enableCull();
    }

    @Override
    public void close() {
        mesh.close();
        towers.close();
    }
}
