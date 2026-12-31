package io.github.kikomola.citycraft.client;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;

import org.joml.Matrix4f;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.Districts;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.MapColors;
import io.github.kikomola.citycraft.core.PowerStatus;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.Span;
import io.github.kikomola.citycraft.core.Stall;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.core.Zone;
import io.github.kikomola.citycraft.world.ServicePainter;
import io.github.kikomola.citycraft.world.WorksPainter;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Lo que no son bloques: los cables, las aspas, el humo, los chorros y las capas que ensenan a donde llegan la corriente y el agua. */
final class UtilityScenery implements AutoCloseable {
    private static final int WIRE = 0xFF1B1E22;
    private static final double WIRE_WIDTH = 0.09;
    /** Lo que cuelga un cable, por bloque de largo. */
    private static final double SAG = 0.045;
    private static final int WIRE_PARTS = 8;
    private static final int BLADE = 0xFFF2F4F5;
    private static final int BLADE_SHADE = 0xFFC9CED3;
    private static final double BLADE_LENGTH = 11;

    private static final int COVERED = 0x40FFD75E;
    private static final int SERVED = 0xA0FFC928;
    private static final int DARK = 0xB0E2452F;
    private static final int WET = 0xA03FA9F5;
    /** Las zonas sin central, el borde de unas y de otras, y las centrales. */
    private static final int LOOSE = 0x38E2452F;
    private static final int EDGE = 0xF0FFC21A;
    private static final int LOOSE_EDGE = 0xE0E2452F;
    private static final int PLANT = 0xD8FF8A1C;
    private static final int FREE = 0x48FFFFFF;
    private static final int PIPE = 0xFF2C7FD0;
    /** Medio ancho de una tuberia en la capa, y en cuantos trozos se parte para seguir el terreno. */
    private static final double PIPE_WIDTH = 0.7;
    private static final int PIPE_PARTS = 4;

    private final ClientCity city;
    private final TiledMesh wires;
    /** La capa de cada herramienta. Se rehacen solo mientras se ven. */
    private final Map<Tool, TiledMesh> layers = new EnumMap<>(Tool.class);

    UtilityScenery(ClientCity city) {
        this.city = city;
        this.wires = new TiledMesh(this::wires);
    }

    /** El viento donde aun no llega ninguna zona de corriente: dentro de ellas se ve lo mismo que con las demas herramientas de la luz. */
    private TiledMesh wind;
    private TiledMesh districts;
    /** El borde de las zonas de corriente: se ve tambien sobre el mapa del viento, que es cuando se elige donde poner un molino. */
    private TiledMesh edges;
    /** Solo el borde de los barrios, para que se vea lo que hay debajo. */
    private TiledMesh borders;

    void rebuild(Collection<Long> regions) {
        wires.rebuild(regions);
        refresh();
    }

    /** Lo que impide construir en las zonas marcadas, dibujado encima. */
    private TiledMesh signs;
    private Map<Integer, Stall.Reason> blocked;

    private void refreshSigns() {
        blocked = null;
        if (signs != null) {
            signs.rebuildAll();
        }
    }

    /** Pone al dia las capas. */
    void refresh() {
        refreshSigns();
        layers.values().forEach(TiledMesh::rebuildAll);
        if (wind != null) {
            wind.rebuildAll();
        }
        if (edges != null) {
            edges.rebuildAll();
        }
    }

    /** Solo la capa de zonas, y solo donde ha cambiado alguna celda. */
    void refreshZones(Collection<Integer> cells) {
        refreshSigns();
        TiledMesh layer = layers.get(Tool.ZONES);
        if (layer != null) {
            layer.rebuild(cells.stream().map(cell -> Landscape.regions(cell)).flatMap(Collection::stream).toList());
        }
    }

    void refreshDistricts(Collection<Integer> cells) {
        if (districts != null) {
            districts.rebuild(cells.stream().map(cell -> Landscape.regions(cell)).flatMap(Collection::stream).toList());
        }
        if (borders != null) {
            borders.rebuildAll();
        }
    }

    private void closeLayers() {
        if (districts != null) {
            districts.close();
            districts = null;
        }
        if (borders != null) {
            borders.close();
            borders = null;
        }
        if (edges != null) {
            edges.close();
            edges = null;
        }
        layers.values().forEach(TiledMesh::close);
        layers.clear();
    }

    // --- Cables ---

    private void wires(BufferBuilder out, int tile) {
        for (Span span : city.landscape().utilities().spans()) {
            if (TiledMesh.tileAt(Grid.center(Road.nodeX(span.from())), Grid.center(Road.nodeZ(span.from()))) == tile) {
                Vec3[] from = tips(city.landscape(), span.from());
                Vec3[] to = tips(city.landscape(), span.to());
                boolean crossed = from[0].distanceTo(to[0]) + from[1].distanceTo(to[1]) > from[0].distanceTo(to[1]) + from[1].distanceTo(to[0]);
                for (int i = 0; i < 2; i++) {
                    wire(out, from[i], to[crossed ? 1 - i : i]);
                }
            }
        }
    }

    /** De donde cuelgan los dos cables que llegan a un poste o a una central. */
    private static Vec3[] tips(Landscape landscape, int node) {
        Building building = landscape.utilities().building(node);
        if (building != null) {
            double y = building.level() + (building.kind() == BuildingKind.WIND ? 8 : 9.5);
            double x = building.kind() == BuildingKind.WIND ? building.centerX() : building.x() * Grid.CELL + 9.5;
            double z = building.kind() == BuildingKind.WIND ? building.centerZ() : building.z() * Grid.CELL + 8.5;
            return new Vec3[] {new Vec3(x - 1, y, z), new Vec3(x + 1, y, z)};
        }
        double x = Grid.center(Road.nodeX(node)) + 0.5;
        double z = Grid.center(Road.nodeZ(node)) + 0.5;
        double y = landscape.column((int) x, (int) z).ground() + 1 + WorksPainter.ARM;
        boolean alongX = landscape.isArmAlongX(node);
        return new Vec3[] {new Vec3(x - (alongX ? 2 : 0), y, z - (alongX ? 0 : 2)), new Vec3(x + (alongX ? 2 : 0), y, z + (alongX ? 0 : 2))};
    }

    private static void wire(VertexConsumer out, Vec3 from, Vec3 to) {
        double length = from.distanceTo(to);
        double nx = -(to.z - from.z) / length * WIRE_WIDTH;
        double nz = (to.x - from.x) / length * WIRE_WIDTH;
        Vec3 last = from;
        for (int i = 1; i <= WIRE_PARTS; i++) {
            double t = (double) i / WIRE_PARTS;
            Vec3 next = from.lerp(to, t).add(0, -4 * t * (1 - t) * length * SAG, 0);
            // Dos cintas en cruz, para que se vea desde cualquier lado.
            quad(out, last.add(-nx, 0, -nz), last.add(nx, 0, nz), next.add(nx, 0, nz), next.add(-nx, 0, -nz), WIRE);
            quad(out, last.add(0, -WIRE_WIDTH, 0), last.add(0, WIRE_WIDTH, 0), next.add(0, WIRE_WIDTH, 0), next.add(0, -WIRE_WIDTH, 0), WIRE);
            last = next;
        }
    }

    private static void quad(VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
        for (Vec3 corner : new Vec3[] {a, b, c, d}) {
            out.addVertex((float) corner.x, (float) corner.y, (float) corner.z).setColor(color);
        }
    }

    // --- Aspas, humo y chorros ---

    void draw(Vec3 eye, Matrix4f modelView, Matrix4f projection) {
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        wires.draw(new Matrix4f(modelView).translate((float) -eye.x, (float) -eye.y, (float) -eye.z), projection);
        RenderSystem.enableCull();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(RenderType.debugQuads());
        double seconds = Util.getMillis() % 3_600_000L / 1000.0;
        city.city().fires().keySet().stream().map(city.city().utilities()::building).filter(Objects::nonNull).forEach(building -> flames(out, building, eye, seconds));
        for (Building building : city.city().utilities().buildings()) {
            if (building.kind() == BuildingKind.WIND && !city.sites().isRising(building.key())) {
                Vec3 hub = new Vec3(building.centerX(), building.level() + 1 + WorksPainter.HUB, building.centerZ() + 2.4).subtract(eye);
                double wind = city.terrain().wind(building.centerX(), building.centerZ());
                boolean marked = city.tool() == Tool.POWER || city.tool() == null && city.view() == View.POWER;
                for (int blade = 0; blade < 3; blade++) {
                    blade(out, hub, seconds * (0.3 + 2.2 * wind) + building.x() * 0.7 + blade * Math.PI * 2 / 3, marked);
                }
            }
        }
        city.sites().draw(out, eye);
        buffers.endBatch(RenderType.debugQuads());
    }

    /** @param marked si se esta viendo la electricidad: entonces van del color de las centrales */
    private static void blade(VertexConsumer out, Vec3 hub, double angle, boolean marked) {
        int face = marked ? 0xFF000000 | PLANT : BLADE;
        int shade = marked ? 0xFF000000 | MapColors.scale(PLANT & 0xFFFFFF, 0.8) : BLADE_SHADE;
        Vec3 along = new Vec3(Math.cos(angle), Math.sin(angle), 0);
        Vec3 across = new Vec3(-Math.sin(angle), Math.cos(angle), 0);
        Vec3 depth = new Vec3(0, 0, 0.35);
        Vec3 rootA = hub.add(across.scale(-0.5));
        Vec3 rootB = hub.add(across.scale(0.8));
        Vec3 tipA = hub.add(along.scale(BLADE_LENGTH)).add(across.scale(-0.2));
        Vec3 tipB = hub.add(along.scale(BLADE_LENGTH)).add(across.scale(0.2));
        quad(out, rootA.add(depth), rootB.add(depth), tipB.add(depth), tipA.add(depth), face);
        quad(out, rootA, rootA.add(depth), tipA.add(depth), tipA, shade);
        quad(out, rootB, rootB.add(depth), tipB.add(depth), tipB, shade);
        quad(out, rootA, rootB, tipB, tipA, shade);
    }

    /** El humo de las chimeneas, el vapor de la torre y el agua de las fuentes. */
    void tick(ClientLevel level) {
        city.city().fires().keySet().stream().map(city.city().utilities()::building).filter(Objects::nonNull).forEach(building -> burn(level, building));
        for (Building building : city.city().utilities().buildings()) {
            if (city.sites().isRising(building.key())) {
                continue;
            }
            if (building.kind() == BuildingKind.COAL && level.random.nextInt(4) == 0) {
                int x = building.x() * Grid.CELL;
                int y = building.level() + 1;
                int z = building.z() * Grid.CELL;
                for (int chimney : new int[] {16, 21}) {
                    level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, x + chimney + 0.5, y + WorksPainter.CHIMNEY + 0.5, z + 19.5, 0.01, 0.07, 0);
                }
                level.addAlwaysVisibleParticle(ParticleTypes.CLOUD, true, x + 25 + level.random.nextGaussian() * 2, y + 16.5, z + 8 + level.random.nextGaussian() * 2,
                        0.01, 0.12, 0);
            }
            if (building.kind() == BuildingKind.INCINERATOR && level.random.nextInt(3) == 0) {
                double deep = building.kind().depth * Grid.CELL;
                double u = ServicePainter.FLUE_U + 0.5;
                double v = building.facing() == 1 || building.facing() == 2 ? deep - ServicePainter.FLUE_V - 0.5 : ServicePainter.FLUE_V + 0.5;
                boolean alongX = building.facing() % 2 == 0;
                level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, building.x() * Grid.CELL + (alongX ? u : v),
                        building.level() + 1.5 + ServicePainter.FLUE, building.z() * Grid.CELL + (alongX ? v : u), 0.01, 0.07, 0);
            }
            if (building.kind() == BuildingKind.FOUNTAIN && city.landscape().water().served().contains(building.key())) {
                for (int i = 0; i < 6; i++) {
                    level.addAlwaysVisibleParticle(ParticleTypes.SPLASH, true, building.centerX() + level.random.nextGaussian() * 0.4,
                            building.level() + 1.2 + WorksPainter.JET, building.centerZ() + level.random.nextGaussian() * 0.4,
                            level.random.nextGaussian() * 0.12, 0.3, level.random.nextGaussian() * 0.12);
                }
            }
        }
    }

    /** Las llamas de un edificio, y una columna de humo que se vea desde lejos. */
    private static void burn(ClientLevel level, Building building) {
        double wide = building.width() * Grid.CELL;
        double deep = building.depth() * Grid.CELL;
        int top = height(building);
        for (int i = 0; i < 4; i++) {
            Vec3 at = flame(building, level.random.nextInt(FLAMES));
            level.addAlwaysVisibleParticle(ParticleTypes.LAVA, true, at.x, at.y + 1, at.z, 0, 0, 0);
        }
        for (int i = 0; i < 2; i++) {
            level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, building.centerX() + level.random.nextGaussian() * wide / 6, building.level() + 2 + top,
                    building.centerZ() + level.random.nextGaussian() * deep / 6, 0.015, 0.09, 0);
        }
    }

    private static final int FLAMES = 22;

    /** Hasta donde llega un edificio de los que arden, mas o menos. */
    private static int height(Building building) {
        return switch (building.kind()) {
            case APARTMENTS -> 12 * (building.grade() + 1);
            case STORE, LEISURE_CENTRE -> 21 + 12 * building.grade();
            case OFFICE -> 14 * building.grade();
            case SHOP, VENUE, GALLERY -> 4 + 4 * building.grade();
            default -> 8;
        };
    }

    /** Donde prende cada llama: por las fachadas y en el tejado, siempre en los mismos sitios. */
    private static Vec3 flame(Building building, int index) {
        double wide = building.width() * Grid.CELL;
        double deep = building.depth() * Grid.CELL;
        double along = (index * 0.618 + building.key() * 0.137) % 1;
        double up = height(building) * ((index * 0.382 + 0.1) % 1);
        double x = building.x() * Grid.CELL;
        double z = building.z() * Grid.CELL;
        double y = building.level() + 1;
        return switch (index % 5) {
            case 0 -> new Vec3(x + wide * (0.2 + 0.6 * along), y + up, z + deep * 0.14);
            case 1 -> new Vec3(x + wide * (0.2 + 0.6 * along), y + up, z + deep * 0.8);
            case 2 -> new Vec3(x + wide * 0.08, y + up, z + deep * (0.25 + 0.5 * along));
            case 3 -> new Vec3(x + wide * 0.92, y + up, z + deep * (0.25 + 0.5 * along));
            default -> new Vec3(x + wide * (0.25 + 0.5 * along), y + height(building), z + deep * (0.25 + 0.5 * ((index * 0.27) % 1)));
        };
    }

    /** Las llamas, en cruz para que se vean desde cualquier lado. */
    private static void flames(VertexConsumer out, Building building, Vec3 eye, double seconds) {
        for (int i = 0; i < FLAMES; i++) {
            Vec3 at = flame(building, i).subtract(eye);
            double beat = 0.7 + 0.3 * Math.sin(seconds * (5 + i % 4) + i * 1.7);
            for (int layer = 0; layer < 3; layer++) {
                double size = (3 - layer) * 0.55;
                double tall = (5.2 - layer * 1.3) * beat;
                int color = new int[] {0xFFE2401C, 0xFFF98A1E, 0xFFFFE070}[layer];
                double sway = 0.35 * Math.sin(seconds * 4 + i);
                for (int turn = 0; turn < 3; turn++) {
                    double angle = turn * Math.PI / 3;
                    double dx = Math.cos(angle) * size;
                    double dz = Math.sin(angle) * size;
                    Vec3 tip = at.add(sway, tall, sway / 2);
                    quad(out, at.add(-dx, tall * 0.25, -dz), at.add(0, -0.3, 0), at.add(dx, tall * 0.25, dz), tip, color);
                    quad(out, tip, at.add(dx, tall * 0.25, dz), at.add(0, -0.3, 0), at.add(-dx, tall * 0.25, -dz), color);
                }
            }
        }
    }

    // --- Capa ---

    /** @param tool la electricidad, el agua o las zonas */
    void drawLayer(Tool tool, Vec3 eye, Matrix4f modelView, Matrix4f projection) {
        if (city.utilityTool().showsWind() && wind == null) {
            wind = new TiledMesh(this::wind);
        }
        boolean showsDistricts = tool == Tool.ZONES && city.districtTool().isOpen();
        if (showsDistricts && districts == null) {
            districts = new TiledMesh(this::districts);
        }
        boolean onlyBorders = city.districtTool().isSpecialising();
        if (onlyBorders && borders == null) {
            borders = new TiledMesh(this::borders);
        }
        TiledMesh layer = onlyBorders ? borders : showsDistricts ? districts : layers.computeIfAbsent(tool, key -> new TiledMesh((out, tile) -> {
            if (key == Tool.ZONES) {
                zones(out, tile);
            } else {
                cells(out, tile, key);
            }
        }));
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        Matrix4f view = new Matrix4f(modelView).scale(0.998F).translate((float) -eye.x, (float) -eye.y, (float) -eye.z);
        if (city.utilityTool().showsWind()) {
            wind.draw(view, projection);
        }
        layer.draw(view, projection);
        if (tool == Tool.ZONES && !onlyBorders && !showsDistricts) {
            if (signs == null) {
                signs = new TiledMesh(this::signs);
            }
            signs.draw(view, projection);
        }
        if (tool == Tool.POWER) {
            if (edges == null) {
                edges = new TiledMesh(this::edges);
            }
            edges.draw(view, projection);
        }
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    private void cells(BufferBuilder out, int tile, Tool tool) {
        Landscape landscape = city.landscape();
        PowerStatus power = landscape.power();
        Set<Integer> served = tool == Tool.POWER ? power.served() : landscape.water().served();
        if (tile == TiledMesh.OUTER) {
            return;
        }
        for (int dx = 0; dx < TiledMesh.SIDE / Grid.CELL; dx++) {
            for (int dz = 0; dz < TiledMesh.SIDE / Grid.CELL; dz++) {
                int x = TiledMesh.tileX(tile) / Grid.CELL + dx;
                int z = TiledMesh.tileZ(tile) / Grid.CELL + dz;
                int cell = Road.node(x, z);
                Building building = landscape.utilities().at(cell);
                boolean consumes = building != null ? consumes(building, tool) : landscape.network().at(cell).stream().anyMatch(road -> road.type().street);
                boolean plant = tool == Tool.POWER && building != null && building.kind().isPlant();
                int color = plant ? PLANT : !consumes ? tool != Tool.POWER ? 0 : power.idle().contains(cell) ? DARK : power.covered().contains(cell) ? COVERED : power.loose().contains(cell) ? LOOSE : 0
                        : !served(landscape, building, cell, served, tool) ? DARK : tool == Tool.POWER ? SERVED : WET;
                if (color == 0) {
                    continue;
                }
                if (building == null) {
                    cell(out, landscape, x, z, color);
                } else {
                    shell(out, building, x, z, color);
                }
            }
        }
        if (tool == Tool.WATER) {
            for (Span pipe : landscape.utilities().pipes()) {
                if (TiledMesh.tileAt(Grid.center(Road.nodeX(pipe.from())), Grid.center(Road.nodeZ(pipe.from()))) == tile) {
                    pipe(out, landscape, pipe);
                }
            }
        }
    }

    /** El trozo de un edificio que cae en una celda, coloreado entero: el tejado y las fachadas. */
    private void shell(BufferBuilder out, Building building, int cellX, int cellZ, int color) {
        int side = color & 0xFF000000 | MapColors.scale(color & 0xFFFFFF, 0.8);
        int dim = color & 0xFF000000 | MapColors.scale(color & 0xFFFFFF, 0.65);
        for (int i = 0; i < Grid.CELL; i += 2) {
            for (int j = 0; j < Grid.CELL; j += 2) {
                int x = cellX * Grid.CELL + i;
                int z = cellZ * Grid.CELL + j;
                double top = top(building, x, z) + 0.2;
                quad(out, new Vec3(x, top, z), new Vec3(x, top, z + 2), new Vec3(x + 2, top, z + 2), new Vec3(x + 2, top, z), color);
                double west = top(building, x - 2, z) + 0.2;
                double east = top(building, x + 2, z) + 0.2;
                double north = top(building, x, z - 2) + 0.2;
                double south = top(building, x, z + 2) + 0.2;
                if (west < top) {
                    quad(out, new Vec3(x - 0.05, west, z), new Vec3(x - 0.05, west, z + 2), new Vec3(x - 0.05, top, z + 2), new Vec3(x - 0.05, top, z), side);
                }
                if (east < top) {
                    quad(out, new Vec3(x + 2.05, east, z), new Vec3(x + 2.05, east, z + 2), new Vec3(x + 2.05, top, z + 2), new Vec3(x + 2.05, top, z), side);
                }
                if (north < top) {
                    quad(out, new Vec3(x, north, z - 0.05), new Vec3(x + 2, north, z - 0.05), new Vec3(x + 2, top, z - 0.05), new Vec3(x, top, z - 0.05), dim);
                }
                if (south < top) {
                    quad(out, new Vec3(x, south, z + 2.05), new Vec3(x + 2, south, z + 2.05), new Vec3(x + 2, top, z + 2.05), new Vec3(x, top, z + 2.05), dim);
                }
            }
        }
    }

    /** Lo que mide un edificio en un cuadro de dos bloques. Fuera de su solar, el suelo. */
    private double top(Building building, int x, int z) {
        double ground = building.level() + 1;
        if (!building.covers(Math.floorDiv(x, Grid.CELL), Math.floorDiv(z, Grid.CELL))) {
            return ground;
        }
        double top = ground;
        for (int i = 0; i < 4; i++) {
            top = Math.max(top, city.sun().top(x + i % 2, z + i / 2));
        }
        return top;
    }

    /** El borde de las zonas de corriente. */
    private void edges(BufferBuilder out, int tile) {
        PowerStatus power = city.landscape().power();
        for (int dx = 0; dx < TiledMesh.SIDE / Grid.CELL && tile != TiledMesh.OUTER; dx++) {
            for (int dz = 0; dz < TiledMesh.SIDE / Grid.CELL; dz++) {
                int x = TiledMesh.tileX(tile) / Grid.CELL + dx;
                int z = TiledMesh.tileZ(tile) / Grid.CELL + dz;
                boolean live = power.covered().contains(Road.node(x, z));
                Set<Integer> zone = live ? power.covered() : power.loose();
                if (live || zone.contains(Road.node(x, z))) {
                    int color = live ? EDGE : LOOSE_EDGE;
                    edge(out, x, z, -1, 0, zone, color);
                    edge(out, x, z, 1, 0, zone, color);
                    edge(out, x, z, 0, -1, zone, color);
                    edge(out, x, z, 0, 1, zone, color);
                }
            }
        }
    }

    /** Un lado de una celda, si da a otra que no es de su zona. */
    private void edge(BufferBuilder out, int cellX, int cellZ, int toX, int toZ, Set<Integer> zone, int color) {
        if (zone.contains(Road.node(cellX + toX, cellZ + toZ))) {
            return;
        }
        double x0 = (cellX + Math.max(0, toX)) * Grid.CELL;
        double z0 = (cellZ + Math.max(0, toZ)) * Grid.CELL;
        for (int i = 0; i < Grid.CELL; i += 2) {
            double x = x0 + (toX == 0 ? i : 0);
            double z = z0 + (toZ == 0 ? i : 0);
            double alongX = toX == 0 ? 2 : 0;
            double alongZ = toZ == 0 ? 2 : 0;
            double y = 0.35 + Math.max(city.landscape().standY(x, z), city.landscape().standY(x + alongX, z + alongZ));
            double wideX = toX == 0 ? 0 : 0.35;
            double wideZ = toZ == 0 ? 0 : 0.35;
            quad(out, new Vec3(x - wideX, y, z - wideZ), new Vec3(x + wideX, y, z + wideZ), new Vec3(x + alongX + wideX, y, z + alongZ + wideZ), new Vec3(x + alongX - wideX, y, z + alongZ - wideZ), color);
        }
    }

    /** Las celdas reservadas, con su color, y las que se pueden reservar. */
    private void districts(BufferBuilder out, int tile) {
        for (int dx = 0; dx < TiledMesh.SIDE / Grid.CELL && tile != TiledMesh.OUTER; dx++) {
            for (int dz = 0; dz < TiledMesh.SIDE / Grid.CELL; dz++) {
                int x = TiledMesh.tileX(tile) / Grid.CELL + dx;
                int z = TiledMesh.tileZ(tile) / Grid.CELL + dz;
                int id = city.city().districts().at(Road.node(x, z));
                if (id != Districts.NONE) {
                    cell(out, city.landscape(), x, z, 0x90000000 | DistrictTool.color(id));
                }
            }
        }
    }

    private void borders(BufferBuilder out, int tile) {
        for (int dx = 0; dx < TiledMesh.SIDE / Grid.CELL && tile != TiledMesh.OUTER; dx++) {
            for (int dz = 0; dz < TiledMesh.SIDE / Grid.CELL; dz++) {
                int x = TiledMesh.tileX(tile) / Grid.CELL + dx;
                int z = TiledMesh.tileZ(tile) / Grid.CELL + dz;
                int id = city.city().districts().at(Road.node(x, z));
                if (id != Districts.NONE) {
                    frame(out, city.landscape(), x, z, 0xE0000000 | DistrictTool.color(id), id);
                }
            }
        }
    }

    /** Los lados de una celda que dan a otro barrio. */
    private void frame(BufferBuilder out, Landscape landscape, int cellX, int cellZ, int color, int id) {
        Districts all = city.city().districts();
        boolean west = all.at(Road.node(cellX - 1, cellZ)) != id;
        boolean east = all.at(Road.node(cellX + 1, cellZ)) != id;
        boolean north = all.at(Road.node(cellX, cellZ - 1)) != id;
        boolean south = all.at(Road.node(cellX, cellZ + 1)) != id;
        int last = Grid.CELL - 2;
        for (int i = 0; i < Grid.CELL; i += 2) {
            for (int j = 0; j < Grid.CELL; j += 2) {
                if (i == 0 && west || i == last && east || j == 0 && north || j == last && south) {
                    patch(out, landscape, cellX * Grid.CELL + i, cellZ * Grid.CELL + j, 0.25, color);
                }
            }
        }
    }

    private void zones(BufferBuilder out, int tile) {
        Set<Integer> available = city.zoneTool().available();
        for (int dx = 0; dx < TiledMesh.SIDE / Grid.CELL && tile != TiledMesh.OUTER; dx++) {
            for (int dz = 0; dz < TiledMesh.SIDE / Grid.CELL; dz++) {
                int x = TiledMesh.tileX(tile) / Grid.CELL + dx;
                int z = TiledMesh.tileZ(tile) / Grid.CELL + dz;
                int cell = Road.node(x, z);
                Zone zone = city.city().zones().at(cell);
                if (available.contains(cell)) {
                    cell(out, city.landscape(), x, z, zone == null ? FREE : 0xA0000000 | color(zone));
                } else if (zone != null && !city.city().utilities().isFree(cell)) {
                    cell(out, city.landscape(), x, z, 0xC0000000 | color(zone));
                }
            }
        }
    }

    private static final String[] BOLT = {"   ##", "  ## ", " ##  ", "#####", "  ## ", " ##  ", "##   "};
    private static final String[] DROP = {"  #  ", "  #  ", " ### ", " ### ", "#####", "#####", " ### "};
    private static final String[] CROSS = {"     ", "#   #", "## ##", " ### ", "## ##", "#   #", "     "};
    /** Lo que mide cada punto de un dibujo, en bloques, y lo que se levanta del suelo. */
    private static final double DOT = 0.9;

    /**
     * En cada mancha en la que no puede crecer nada, un rayo si falta luz, una gota si falta agua y una cruz si no cabe un
     * edificio. No van en todas las celdas, para que se lean.
     */
    private void signs(BufferBuilder out, int tile) {
        if (tile == TiledMesh.OUTER) {
            return;
        }
        if (blocked == null) {
            blocked = Stall.blocked(city.city(), city.landscape(), city.zoneTool().available());
        }
        for (int dx = 0; dx < TiledMesh.SIDE / Grid.CELL; dx++) {
            for (int dz = 0; dz < TiledMesh.SIDE / Grid.CELL; dz++) {
                int x = TiledMesh.tileX(tile) / Grid.CELL + dx;
                int z = TiledMesh.tileZ(tile) / Grid.CELL + dz;
                Stall.Reason reason = blocked.get(Road.node(x, z));
                if (reason == null || !signed(x, z, reason)) {
                    continue;
                }
                switch (reason) {
                    case NO_POWER, SHORT_POWER -> sign(out, x, z, BOLT, 0xFFFFD02E);
                    case NO_WATER, SHORT_WATER -> sign(out, x, z, DROP, 0xFF5CC8FF);
                    default -> sign(out, x, z, CROSS, 0xFFFF6A55);
                }
            }
        }
    }

    /** Si le toca llevar el dibujo: una de cada dos celdas en cada sentido, y las que no tengan al lado ninguna que lo lleve. */
    private boolean signed(int x, int z, Stall.Reason reason) {
        if (x % 2 == 0 && z % 2 == 0) {
            return true;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean before = dz < 0 || dz == 0 && dx < 0;
                if (blocked.get(Road.node(x + dx, z + dz)) == reason && ((x + dx) % 2 == 0 && (z + dz) % 2 == 0 || before)) {
                    return false;
                }
            }
        }
        return true;
    }

    private void sign(BufferBuilder out, int cellX, int cellZ, String[] rows, int color) {
        Landscape landscape = city.landscape();
        for (int i = 0; i < Grid.CELL; i += 2) {
            for (int j = 0; j < Grid.CELL; j += 2) {
                patch(out, landscape, cellX * Grid.CELL + i, cellZ * Grid.CELL + j, 0.3, 0xD0141C26);
            }
        }
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < rows[row].length(); col++) {
                if (rows[row].charAt(col) == '#') {
                    double x = Grid.center(cellX) + (col - rows[row].length() / 2.0) * DOT;
                    double z = Grid.center(cellZ) + (row - rows.length / 2.0) * DOT;
                    double y = 0.5 + Math.max(landscape.standY(x, z), landscape.standY(x + DOT, z + DOT));
                    quad(out, new Vec3(x, y, z), new Vec3(x, y, z + DOT), new Vec3(x + DOT, y, z + DOT), new Vec3(x + DOT, y, z), color);
                }
            }
        }
    }

    static int color(Zone zone) {
        return switch (zone) {
            case RES_LOW -> 0x7ED957;
            case RES_HIGH -> 0x2E9E3F;
            case COM_LOW -> 0x63C5F2;
            case COM_HIGH -> 0x2767D6;
            case INDUSTRY -> 0xF2C230;
            case LEISURE_LOW -> 0xFF8AC4;
            case LEISURE_HIGH -> 0xD12F85;
            case CULTURE_LOW -> 0xC3A6FF;
            case CULTURE_HIGH -> 0x7B45E0;
            case OFFICES -> 0x1FC7B0;
        };
    }

    /** De nada, donde no sopla, a blanco azulado donde mas. */
    private void wind(BufferBuilder out, int tile) {
        if (tile == TiledMesh.OUTER) {
            return;
        }
        Landscape landscape = city.landscape();
        PowerStatus power = landscape.power();
        for (int x = TiledMesh.tileX(tile); x < TiledMesh.tileX(tile) + TiledMesh.SIDE; x += Grid.CELL) {
            for (int z = TiledMesh.tileZ(tile); z < TiledMesh.tileZ(tile) + TiledMesh.SIDE; z += Grid.CELL) {
                int cell = Road.node(x / Grid.CELL, z / Grid.CELL);
                if (power.covered().contains(cell) || power.loose().contains(cell)) {
                    continue;
                }
                double wind = landscape.terrain().wind(x + Grid.CELL / 2.0, z + Grid.CELL / 2.0);
                int color = (int) (0x18 + 0xB0 * wind) << 24 | (wind < 0.33 ? 0x3E6FA3 : wind < 0.66 ? 0x63B7D8 : 0xD9F6FF);
                float y = (float) Math.max(landscape.terrain().standY(x + 4, z + 4), Terrain.WATER_Y + 1) + 0.6F;
                quad(out, new Vec3(x, y, z), new Vec3(x, y, z + Grid.CELL), new Vec3(x + Grid.CELL, y, z + Grid.CELL), new Vec3(x + Grid.CELL, y, z), color);
            }
        }
    }

    /** Si un edificio necesita la corriente, o tiene que ver con el agua. */
    private static boolean consumes(Building building, Tool tool) {
        return !building.abandoned() && (tool == Tool.POWER ? building.kind().load > 0 : building.kind().water > 0 || building.kind().flow > 0);
    }

    private static boolean served(Landscape landscape, Building building, int cell, Set<Integer> served, Tool tool) {
        if (building != null && tool == Tool.WATER && building.kind().flow > 0) {
            return landscape.power().served().contains(building.key()); // una bomba o un desague: si estan en marcha
        }
        return served.contains(building == null ? cell : building.key());
    }

    private static void pipe(VertexConsumer out, Landscape landscape, Span pipe) {
        double x0 = Grid.center(Road.nodeX(pipe.from()));
        double z0 = Grid.center(Road.nodeZ(pipe.from()));
        double dx = (Grid.center(Road.nodeX(pipe.to())) - x0) / PIPE_PARTS;
        double dz = (Grid.center(Road.nodeZ(pipe.to())) - z0) / PIPE_PARTS;
        double nx = -dz / Math.hypot(dx, dz) * PIPE_WIDTH;
        double nz = dx / Math.hypot(dx, dz) * PIPE_WIDTH;
        for (int i = 0; i < PIPE_PARTS; i++) {
            double x = x0 + dx * i;
            double z = z0 + dz * i;
            double y = 0.3 + Math.max(landscape.standY(x, z), landscape.standY(x + dx, z + dz));
            quad(out, new Vec3(x - nx, y, z - nz), new Vec3(x + nx, y, z + nz), new Vec3(x + dx + nx, y, z + dz + nz), new Vec3(x + dx - nx, y, z + dz - nz), PIPE);
        }
    }

    /** Una celda pegada al suelo, en cuadros de dos bloques. */
    static void cell(VertexConsumer out, Landscape landscape, int cellX, int cellZ, int color) {
        for (int i = 0; i < Grid.CELL; i += 2) {
            for (int j = 0; j < Grid.CELL; j += 2) {
                patch(out, landscape, cellX * Grid.CELL + i, cellZ * Grid.CELL + j, 0.15, color);
            }
        }
    }

    /** Un cuadrado de dos bloques pegado a lo que haya. */
    private static void patch(VertexConsumer out, Landscape landscape, double x, double z, double lift, int color) {
        double y = lift + Math.max(landscape.standY(x, z), landscape.standY(x + 1, z + 1));
        quad(out, new Vec3(x, y, z), new Vec3(x, y, z + 2), new Vec3(x + 2, y, z + 2), new Vec3(x + 2, y, z), color);
    }

    @Override
    public void close() {
        wires.close();
        if (wind != null) {
            wind.close();
        }
        closeLayers();
    }
}
