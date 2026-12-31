package io.github.kikomola.citycraft.client;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.kikomola.citycraft.core.Boats;
import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingDraft;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.BusLine;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Districts;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Interchange;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.LineDraft;
import io.github.kikomola.citycraft.core.Metro;
import io.github.kikomola.citycraft.core.PowerStatus;
import io.github.kikomola.citycraft.core.Parcels;
import io.github.kikomola.citycraft.core.Rail;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.RoadDraft;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.RoadUpgrade;
import io.github.kikomola.citycraft.core.Roundabout;
import io.github.kikomola.citycraft.core.RoundaboutDraft;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.core.Traffic;
import io.github.kikomola.citycraft.core.Trams;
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

    /** El limite del terreno de la ciudad, con una linea discontinua pegada al suelo. */
    static void border(ClientCity city, Vec3 eye) {
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(RenderType.debugQuads());
        Landscape terrain = city.landscape();
        Parcels parcels = city.city().parcels();
        int length = Parcels.SIDE * Grid.CELL;
        for (int parcel = 0; parcel < Parcels.COUNT; parcel++) {
            if (!parcels.owns(parcel)) {
                continue;
            }
            int cellX = Parcels.cellX(parcel);
            int cellZ = Parcels.cellZ(parcel);
            for (int side = 0; side <= 1; side++) {
                int beside = side == 0 ? -1 : Parcels.SIDE;
                double x = (cellX + side * Parcels.SIDE) * Grid.CELL;
                double z = (cellZ + side * Parcels.SIDE) * Grid.CELL;
                boolean open = !parcels.contains(cellX + beside, cellZ);
                boolean end = !parcels.contains(cellX, cellZ + beside);
                for (int from = 0; from < length && (open || end); from += DASH_AND_GAP) {
                    for (int along = from; along < from + DASH; along++) {
                        if (open) {
                            quad(out, terrain, eye, x - BORDER_WIDTH, cellZ * Grid.CELL + along, x + BORDER_WIDTH, cellZ * Grid.CELL + along + 1);
                        }
                        if (end) {
                            quad(out, terrain, eye, cellX * Grid.CELL + along, z - BORDER_WIDTH, cellX * Grid.CELL + along + 1, z + BORDER_WIDTH);
                        }
                    }
                }
            }
        }
        buffers.endBatch(RenderType.debugQuads());
    }

    private static void quad(VertexConsumer out, Landscape terrain, Vec3 eye, double x0, double z0, double x1, double z1) {
        double y = 0.12 + Math.max(terrain.standY(x0, z0), terrain.standY(x1 - 0.01, z1 - 0.01));
        out.addVertex((float) (x0 - eye.x), (float) (y - eye.y), (float) (z0 - eye.z)).setColor(BORDER);
        out.addVertex((float) (x0 - eye.x), (float) (y - eye.y), (float) (z1 - eye.z)).setColor(BORDER);
        out.addVertex((float) (x1 - eye.x), (float) (y - eye.y), (float) (z1 - eye.z)).setColor(BORDER);
        out.addVertex((float) (x1 - eye.x), (float) (y - eye.y), (float) (z0 - eye.z)).setColor(BORDER);
    }

    // --- Herramientas ---

    private static final int GRID = 0x38FFFFFF;
    private static final int GOOD = 0x46B4F0;
    private static final int BAD = 0xF05A46;
    /** Hasta donde se ve la cuadricula alrededor del raton, en celdas. */
    private static final int GRID_REACH = 7;

    static void tool(ClientCity city, Vec3 eye) {
        if (city.tool() == null) {
            if (city.view() == View.TRANSIT) {
                MultiBufferSource.BufferSource all = Minecraft.getInstance().renderBuffers().bufferSource();
                Ribbon ribbon = new Ribbon(all.getBuffer(RenderType.debugQuads()), city.landscape(), eye);
                tramLines(ribbon, city);
                metroLines(ribbon, city);
                trainLines(ribbon, city);
                boatLines(ribbon, city);
                lines(ribbon, city);
                all.endBatch(RenderType.debugQuads());
            }
            return;
        }
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Ribbon ribbon = new Ribbon(buffers.getBuffer(RenderType.debugQuads()), city.landscape(), eye);
        RoadTool tool = city.roadTool();
        if (city.tool() == Tool.BULLDOZE) {
            if (tool.obstacle() >= 0) {
                Building building = city.city().utilities().at(tool.obstacle());
                ribbon.lot(building != null ? building : new Building(BuildingKind.WIND, Road.nodeX(tool.obstacle()), Road.nodeZ(tool.obstacle()), 0), 0xA0000000 | BAD);
            }
            Road road = tool.target();
            if (road != null) {
                int color = city.city().canDemolish(road) ? 0xA0000000 | BAD : 0x60808080;
                Roundabout ring = city.city().roads().roundabout(road);
                if (ring != null) {
                    circle(ribbon, ring, color);
                } else if (road.isUnder() && !city.showsUnderground()) {
                    city.city().roads().tunnel(road).forEach(part -> ribbon.road(part, color, city.city().roads().height(part, 0), city.city().roads().height(part, 1)));
                } else if (!road.isUnder()) {
                    ribbon.road(road, color, city.city().roads().height(road, 0), city.city().roads().height(road, 1));
                }
            }
        } else if (city.tool() == Tool.POWER || city.tool() == Tool.WATER || city.tool() == Tool.SERVICES || city.tool() == Tool.INDUSTRY) {
            utility(ribbon, city);
        } else if (city.tool() == Tool.TRANSPORT) {
            lines(ribbon, city);
        } else if (city.districtTool().isOpen()) {
            DistrictTool districts = city.districtTool();
            int color = 0xB0000000 | (districts.chosen() == Districts.NONE ? BAD : DistrictTool.color(districts.chosen()));
            districts.marked().forEach(cell -> ribbon.cell(Road.nodeX(cell), Road.nodeZ(cell), color));
        } else if (city.tool() == Tool.ZONES) {
            ZoneTool zones = city.zoneTool();
            int color = 0xD0000000 | (zones.zone() == null ? BAD : UtilityScenery.color(zones.zone()));
            if (zones.hover() >= 0) {
                grid(ribbon, Road.nodeX(zones.hover()), Road.nodeZ(zones.hover()));
            }
            zones.chosen().forEach(cell -> ribbon.cell(Road.nodeX(cell), Road.nodeZ(cell), color));
        } else if (tool.page() == RoadTool.Page.JUNCTIONS) {
            return; // se dibuja encima de todo
        } else if (tool.page() == RoadTool.Page.UPGRADE) {
            RoadUpgrade upgrade = tool.upgrade();
            if (upgrade != null) {
                int color = 0x90000000 | (upgrade.problem() == null ? GOOD : BAD);
                for (Road road : upgrade.roads()) {
                    ribbon.road(road, color, city.city().roads().height(road, 0), city.city().roads().height(road, 1));
                    if (road.type().hasSides()) {
                        int back = road.reversed() ? 1 : 0;
                        ribbon.arrow(road.worldX(back), road.worldZ(back), road.worldX(1 - back), road.worldZ(1 - back), city.city().roads().height(road, 0.5) + 1, 0xF0FFFFFF);
                    }
                }
                upgrade.razed().forEach(building -> ribbon.lot(building, 0xC0000000 | BAD));
            }
        } else if (tool.hover() >= 0) {
            grid(ribbon, Road.nodeX(tool.hover()), Road.nodeZ(tool.hover()));
            RoundaboutDraft ring = tool.ringDraft();
            if (ring != null) {
                circle(ribbon, ring.roundabout(), 0x90000000 | (ring.problem() == null ? GOOD : BAD));
            }
            Interchange.Draft interchange = tool.interchangeDraft();
            if (interchange != null) {
                for (Road road : interchange.roads()) {
                    ribbon.road(road, 0x90000000 | (interchange.problem() == null ? GOOD : BAD), interchange.levels().get(road.start()), interchange.levels().get(road.end()));
                    if (road.type() == RoadType.RAMP) {
                        int back = road.reversed() ? 1 : 0;
                        ribbon.arrow(road.worldX(back), road.worldZ(back), road.worldX(1 - back), road.worldZ(1 - back), Math.max(interchange.levels().get(road.start()), interchange.levels().get(road.end())) + 1, 0xF0FFFFFF);
                    }
                }
            }
            RoadDraft draft = tool.draft();
            if (draft != null) {
                draft(ribbon, draft, tool.type());
            }
        }
        buffers.endBatch(RenderType.debugQuads());
    }

    /** Las vueltas de los autobuses y sus paradas. */
    private static void lines(Ribbon ribbon, ClientCity city) {
        if (city.metroTool().isOpen()) {
            return; // se dibuja a traves del suelo
        }
        if (city.tramTool().isOpen()) {
            tramLines(ribbon, city);
            return;
        }
        if (city.trainTool().isOpen()) {
            trainLines(ribbon, city);
            return;
        }
        if (city.boatTool().isOpen()) {
            boatLines(ribbon, city);
            return;
        }
        if (city.planeTool().isOpen()) {
            BuildingDraft draft = city.planeTool().draft();
            if (draft != null) {
                ribbon.lot(draft.building(), 0xA0000000 | (draft.problem() == null ? GOOD : BAD));
            }
            return;
        }
        if (city.transitTool().isOpen(TransitTool.Page.LINES)) {
            tramLines(ribbon, city);
            metroLines(ribbon, city);
            trainLines(ribbon, city);
            boatLines(ribbon, city);
        }
        BusTool tool = city.busTool();
        List<Traffic.Line> lines = city.traffic().lines();
        for (int i = 0; i < Math.min(lines.size(), city.city().lines().size()); i++) {
            boolean faint = tool.chosen() >= 0 ? tool.chosen() != i : !tool.stops().isEmpty();
            line(ribbon, lines.get(i).route(), city.city().lines().get(i).stops(), (faint ? 0x50000000 : 0xE0000000) | BusTool.color(city.city(), i), i % 8 * 0.25 - 0.8);
        }
        line(ribbon, tool.route(), tool.stops(), 0xE0000000 | BusTool.COLORS[lines.size() % BusTool.COLORS.length], 0);
        if (tool.hover() >= 0) {
            ribbon.cell(Road.nodeX(tool.hover()), Road.nodeZ(tool.hover()), 0x90FFFFFF);
            reached(ribbon, city, tool.hover());
        }
    }

    /** A quien le vendria bien una parada en una celda. */
    private static void reached(Ribbon ribbon, ClientCity city, int stop) {
        for (Building building : city.city().utilities().buildings()) {
            if (building.kind().zone != null && !building.abandoned() && BusLine.reaches(stop, building)) {
                ribbon.outline(building, 0xE0FFFFFF);
            }
        }
    }

    /** Por donde van las de metro, vistas desde la calle. */
    private static void metroLines(Ribbon ribbon, ClientCity city) {
        Metro metro = city.city().metro();
        for (int i = 0; i < metro.lines().size(); i++) {
            Metro.Route route = metro.route(metro.lines().get(i).stops());
            for (int j = 0; route != null && j + 1 < route.cells().size(); j++) {
                int from = route.cells().get(j);
                int to = route.cells().get(j + 1);
                double shift = (i % 4 - 1.5) * 1.1;
                ribbon.line(Grid.center(Road.nodeX(from)) + shift, Grid.center(Road.nodeZ(from)) + shift, Grid.center(Road.nodeX(to)) + shift, Grid.center(Road.nodeZ(to)) + shift, 0.55, 0xE0000000 | MetroTool.color(metro, i));
            }
        }
        metro.stations().forEach(node -> ribbon.cell(Road.nodeX(node), Road.nodeZ(node), 0xE0F1F5F9));
    }

    /** Las lineas de tren, las estaciones y la que se va a poner. */
    private static void trainLines(Ribbon ribbon, ClientCity city) {
        Rail rail = city.city().rail();
        TrainTool tool = city.trainTool();
        for (int i = 0; i < rail.lines().size(); i++) {
            boolean faint = tool.isOpen() && (tool.chosen() >= 0 ? tool.chosen() != i : !tool.stops().isEmpty());
            trainLine(ribbon, city, rail.route(city.city().roads(), rail.lines().get(i).stops()), (faint ? 0x50000000 : 0xE0000000) | TrainTool.color(rail, i), (i % 4 - 1.5) * 1.6);
        }
        rail.stations().forEach((node, station) -> ribbon.cell(Road.nodeX(node), Road.nodeZ(node), switch (station.kind()) {
            case HALT -> 0xE0F1F5F9;
            case TERMINAL -> 0xE0F2C230;
            case CARGO -> 0xE0E0803A;
        }));
        if (!tool.isOpen()) {
            return;
        }
        if (tool.stops().size() > 1) {
            trainLine(ribbon, city, rail.route(city.city().roads(), tool.stops()), 0xF0FFFFFF, 0);
        }
        tool.stops().forEach(node -> ribbon.cell(Road.nodeX(node), Road.nodeZ(node), 0xE0000000 | GOOD));
        Rail.Draft draft = tool.draft();
        if (draft != null) {
            for (Building building : draft.buildings()) {
                ribbon.lot(building, 0xA0000000 | (draft.isValid() ? GOOD : BAD));
            }
            reached(ribbon, city, draft.node());
        } else if (tool.hover() >= 0) {
            ribbon.cell(Road.nodeX(tool.hover()), Road.nodeZ(tool.hover()), 0xA0FFFFFF);
            reached(ribbon, city, tool.hover());
        }
    }

    private static void trainLine(Ribbon ribbon, ClientCity city, @Nullable Metro.Route route, int color, double shift) {
        for (int i = 0; route != null && i + 1 < route.cells().size(); i++) {
            int from = route.cells().get(i);
            int to = route.cells().get(i + 1);
            ribbon.slab(Grid.center(Road.nodeX(from)) + shift, Grid.center(Road.nodeZ(from)) + shift, city.city().roads().level(from) + 1.3, Grid.center(Road.nodeX(to)) + shift, Grid.center(Road.nodeZ(to)) + shift, city.city().roads().level(to) + 1.3, 0.7, color);
        }
    }

    /** Las lineas de ferry, los muelles y lo que se va a poner. */
    private static void boatLines(Ribbon ribbon, ClientCity city) {
        Boats boats = city.city().boats();
        BoatTool tool = city.boatTool();
        for (int i = 0; i < boats.lines().size(); i++) {
            boolean faint = tool.isOpen() && (tool.chosen() >= 0 ? tool.chosen() != i : !tool.stops().isEmpty());
            boatLine(ribbon, Boats.route(city.city().utilities(), boats.lines().get(i)), (faint ? 0x50000000 : 0xE0000000) | BoatTool.color(boats, i), (i % 4 - 1.5) * 1.6);
        }
        if (!tool.isOpen()) {
            return;
        }
        for (Building building : city.city().utilities().buildings()) {
            if (building.kind() == BuildingKind.FERRY_PIER) {
                ribbon.outline(building, tool.stops().contains(building.key()) ? 0xF0000000 | GOOD : building.key() == tool.hover() ? 0xF0FFFFFF : 0xC0F2C230);
            }
        }
        Building over = tool.hover() < 0 ? null : city.city().utilities().building(tool.hover());
        if (over != null) {
            reached(ribbon, city, Boats.door(over));
        }
        boatLine(ribbon, tool.stops().size() < 2 ? null : tool.plotted(), 0xF0FFFFFF, 0);
        BuildingDraft draft = tool.draft();
        if (draft != null) {
            ribbon.lot(draft.building(), 0xA0000000 | (draft.problem() == null ? GOOD : BAD));
            if (draft.building().kind() == BuildingKind.FERRY_PIER) {
                reached(ribbon, city, Boats.door(draft.building()));
            }
        }
    }

    private static void boatLine(Ribbon ribbon, @Nullable Metro.Route route, int color, double shift) {
        double y = Terrain.WATER_Y + 1.1;
        for (int i = 0; route != null && i + 1 < route.cells().size(); i++) {
            int from = route.cells().get(i);
            int to = route.cells().get(i + 1);
            ribbon.slab(Grid.center(Road.nodeX(from)) + shift, Grid.center(Road.nodeZ(from)) + shift, y, Grid.center(Road.nodeX(to)) + shift, Grid.center(Road.nodeZ(to)) + shift, y, 0.7, color);
        }
    }

    /** Las lineas de tranvia, y las estaciones: los finales, en rojo. */
    private static void tramLines(Ribbon ribbon, ClientCity city) {
        List<Trams.Line> lines = city.traffic().trams().lines();
        for (int i = 0; i < lines.size(); i++) {
            for (Trams.Leg leg : lines.get(i).legs()) {
                Road road = leg.road();
                ribbon.line(road.worldX(0), road.worldZ(0), road.worldX(1), road.worldZ(1), 0.5, 0xD0000000 | BusTool.COLORS[i % BusTool.COLORS.length]);
            }
        }
        city.city().stations().forEach((node, end) -> ribbon.cell(Road.nodeX(node), Road.nodeZ(node), end ? 0xE0E23B30 : 0xE0F4E3A0));
        TramTool tool = city.tramTool();
        if (tool.hover() >= 0) {
            ribbon.cell(Road.nodeX(tool.hover()), Road.nodeZ(tool.hover()), tool.mode() == TramTool.Mode.REMOVE ? 0xA0F05A46 : 0xA0FFFFFF);
            reached(ribbon, city, tool.hover());
        }
    }

    private static void line(Ribbon ribbon, @Nullable Traffic.Route route, List<Integer> stops, int color, double shift) {
        if (route != null) {
            for (Traffic.Leg leg : route.legs()) {
                Road road = leg.road();
                double side = (leg.forward() ? 1 : -1) * (road.type().busLane(leg.forward() != road.reversed()) + shift) / road.length();
                double x = -(road.worldZ(1) - road.worldZ(0)) * side;
                double z = (road.worldX(1) - road.worldX(0)) * side;
                ribbon.line(road.worldX(0) + x, road.worldZ(0) + z, road.worldX(1) + x, road.worldZ(1) + z, 0.4, color);
            }
        }
        for (int stop : stops) {
            ribbon.cell(Road.nodeX(stop), Road.nodeZ(stop), color);
        }
    }

    /** Las celdas de alrededor del raton, que se apagan al alejarse, y la elegida. */
    private static void grid(Ribbon ribbon, int cellX, int cellZ) {
        for (int i = -GRID_REACH; i <= GRID_REACH + 1; i++) {
            for (int j = -GRID_REACH; j <= GRID_REACH; j++) {
                int alpha = (int) (0x48 * (1 - Math.hypot(i - 0.5, j) / (GRID_REACH + 1.5)));
                if (alpha > 4) {
                    int color = alpha << 24 | GRID & 0xFFFFFF;
                    double side = (cellX + i) * Grid.CELL;
                    double from = (cellZ + j) * Grid.CELL;
                    ribbon.line(side, from, side, from + Grid.CELL, 0.12, color);
                    side = (cellZ + i) * Grid.CELL;
                    from = (cellX + j) * Grid.CELL;
                    ribbon.line(from, side, from + Grid.CELL, side, 0.12, color);
                }
            }
        }
        double x = cellX * Grid.CELL;
        double z = cellZ * Grid.CELL;
        int color = 0xE0FFFFFF;
        ribbon.line(x, z, x + Grid.CELL, z, 0.3, color);
        ribbon.line(x, z + Grid.CELL, x + Grid.CELL, z + Grid.CELL, 0.3, color);
        ribbon.line(x, z, x, z + Grid.CELL, 0.3, color);
        ribbon.line(x + Grid.CELL, z, x + Grid.CELL, z + Grid.CELL, 0.3, color);
    }

    private static void utility(Ribbon ribbon, ClientCity city) {
        UtilityTool tool = city.utilityTool();
        if (tool.hover() < 0) {
            return;
        }
        grid(ribbon, Road.nodeX(tool.hover()), Road.nodeZ(tool.hover()));
        BuildingDraft site = tool.building();
        if (site != null) {
            int color = site.problem() == null ? GOOD : BAD;
            if (city.tool() == Tool.POWER) {
                reach(ribbon, city, PowerStatus.around(site.building().x(), site.building().z(), site.building().kind().width, site.building().kind().depth));
            }
            for (Road road : tool.reached()) {
                ribbon.line(road.worldX(0), road.worldZ(0), road.worldX(1), road.worldZ(1), 0.5, 0xC0FFFFFF);
            }
            ribbon.lot(site.building(), 0xA0000000 | color);
        } else if (tool.pipe() != null) {
            int color = 0xF0000000 | (tool.pipe().problem() == null ? GOOD : BAD);
            for (int i = 0; i + 1 < tool.pipe().path().size(); i++) {
                int from = tool.pipe().path().get(i);
                int to = tool.pipe().path().get(i + 1);
                ribbon.line(Grid.center(Road.nodeX(from)), Grid.center(Road.nodeZ(from)), Grid.center(Road.nodeX(to)), Grid.center(Road.nodeZ(to)), 0.9, color);
            }
        } else if (tool.mode() == UtilityTool.Mode.LINE) {
            reach(ribbon, city, tool.zone());
            LineDraft line = tool.line();
            if (line != null) {
                int color = 0xE0000000 | (line.problem() == null ? GOOD : BAD);
                for (int i = 0; i < line.nodes().size(); i++) {
                    double x = Grid.center(Road.nodeX(line.nodes().get(i)));
                    double z = Grid.center(Road.nodeZ(line.nodes().get(i)));
                    ribbon.line(x - 1.5, z, x + 1.5, z, 1.5, color);
                    if (i > 0) {
                        ribbon.line(Grid.center(Road.nodeX(line.nodes().get(i - 1))), Grid.center(Road.nodeZ(line.nodes().get(i - 1))), x, z, 0.35, color);
                    }
                }
            }
        }
    }

    /** La calzada de una rotonda, y su borde. */
    private static void circle(Ribbon ribbon, Roundabout ring, int color) {
        int parts = 48;
        for (int i = 0; i < parts; i++) {
            double from = 2 * Math.PI * i / parts;
            double to = 2 * Math.PI * (i + 1) / parts;
            for (double[] band : new double[][] {{ring.radius(), (ring.outer() - ring.inner()) / 2}, {ring.edge() - 0.4, 0.4}}) {
                ribbon.line(ring.centerX() + Math.cos(from) * band[0], ring.centerZ() + Math.sin(from) * band[0],
                        ring.centerX() + Math.cos(to) * band[0], ring.centerZ() + Math.sin(to) * band[0], band[1], color);
            }
        }
    }

    /** La zona de algo que se va a poner, y los edificios sin luz a los que se la daria. */
    private static void reach(Ribbon ribbon, ClientCity city, Collection<Integer> cells) {
        PowerStatus power = city.landscape().power();
        Set<Building> lit = new HashSet<>();
        for (int cell : cells) {
            if (!power.covered().contains(cell)) {
                ribbon.cell(Road.nodeX(cell), Road.nodeZ(cell), 0x70FFE27A);
            }
            Building building = city.city().utilities().at(cell);
            if (building != null && building.load() > 0 && !building.abandoned() && !power.served().contains(building.key())) {
                lit.add(building);
            }
        }
        lit.forEach(building -> ribbon.outline(building, 0xF0FFFFFF));
    }

    private static void draft(Ribbon ribbon, RoadDraft draft, RoadType type) {
        int color = 0x90000000 | (draft.problem() == null ? GOOD : BAD);
        for (int i = 0; i + 1 < draft.path().size(); i++) {
            int from = draft.path().get(i);
            int to = draft.path().get(i + 1);
            double x0 = Grid.center(Road.nodeX(from));
            double z0 = Grid.center(Road.nodeZ(from));
            double x1 = Grid.center(Road.nodeX(to));
            double z1 = Grid.center(Road.nodeZ(to));
            double y0 = draft.levels().get(from) + 1;
            double y1 = draft.levels().get(to) + 1;
            // Lo que va bajo tierra se ve mas estrecho.
            boolean buried = Road.isDown(from) && Road.isDown(to);
            ribbon.slab(x0, z0, y0, x1, z1, y1, buried ? type.half * 0.6 : type.half, color);
            if (type.isOneWay()) {
                ribbon.arrow(x0, z0, x1, z1, Math.max(y0, y1), 0xF0FFFFFF);
            }
        }
    }

    /** Trazos anchos pegados al suelo, o a la altura que va a tener. */
    private record Ribbon(VertexConsumer out, Landscape landscape, Vec3 eye) {
        void line(double x0, double z0, double x1, double z1, double width, int color) {
            band(x0, z0, 0, x1, z1, 0, width, color);
        }

        /** El solar de un edificio. */
        void lot(Building building, int color) {
            double x = building.x() * Grid.CELL;
            double z = building.centerZ();
            double y = building.level() + 1;
            band(x, z, y, x + building.width() * Grid.CELL, z, y, building.depth() * Grid.CELL / 2.0, color);
        }

        /** El borde de un solar. */
        void outline(Building building, int color) {
            double x0 = building.x() * Grid.CELL;
            double z0 = building.z() * Grid.CELL;
            double x1 = x0 + building.width() * Grid.CELL;
            double z1 = z0 + building.depth() * Grid.CELL;
            line(x0, z0, x1, z0, 0.35, color);
            line(x0, z1, x1, z1, 0.35, color);
            line(x0, z0, x0, z1, 0.35, color);
            line(x1, z0, x1, z1, 0.35, color);
        }

        void cell(int cellX, int cellZ, int color) {
            double x = cellX * Grid.CELL;
            double z = cellZ * Grid.CELL;
            vertex(x, z, 0, color);
            vertex(x, z + Grid.CELL, 0, color);
            vertex(x + Grid.CELL, z + Grid.CELL, 0, color);
            vertex(x + Grid.CELL, z, 0, color);
        }

        void road(Road road, int color, double from, double to) {
            band(road.worldX(0), road.worldZ(0), from + 1, road.worldX(1), road.worldZ(1), to + 1, road.type().half, color);
        }

        void slab(double x0, double z0, double y0, double x1, double z1, double y1, double half, int color) {
            band(x0, z0, y0, x1, z1, y1, half, color);
        }

        /** A trozos de dos bloques, y nunca por debajo de lo que hay. */
        private void band(double x0, double z0, double y0, double x1, double z1, double y1, double half, int color) {
            double length = Math.hypot(x1 - x0, z1 - z0);
            double nx = -(z1 - z0) / length * half;
            double nz = (x1 - x0) / length * half;
            int parts = (int) Math.ceil(length / 2);
            int lanes = Math.max(1, (int) Math.ceil(half / 2));
            for (int lane = 0; lane < lanes; lane++) {
                double a = -1 + 2.0 * lane / lanes;
                double b = -1 + 2.0 * (lane + 1) / lanes;
                for (int i = 0; i < parts; i++) {
                    double t0 = (double) i / parts;
                    double t1 = (double) (i + 1) / parts;
                    vertex(x0 + (x1 - x0) * t0 + nx * a, z0 + (z1 - z0) * t0 + nz * a, y0 + (y1 - y0) * t0, color);
                    vertex(x0 + (x1 - x0) * t0 + nx * b, z0 + (z1 - z0) * t0 + nz * b, y0 + (y1 - y0) * t0, color);
                    vertex(x0 + (x1 - x0) * t1 + nx * b, z0 + (z1 - z0) * t1 + nz * b, y0 + (y1 - y0) * t1, color);
                    vertex(x0 + (x1 - x0) * t1 + nx * a, z0 + (z1 - z0) * t1 + nz * a, y0 + (y1 - y0) * t1, color);
                }
            }
        }

        void arrow(double x0, double z0, double x1, double z1, double y, int color) {
            double length = Math.hypot(x1 - x0, z1 - z0);
            double dx = (x1 - x0) / length;
            double dz = (z1 - z0) / length;
            double x = (x0 + x1) / 2;
            double z = (z0 + z1) / 2;
            double top = Math.max(y, landscape.standY(x, z)) + 0.3;
            corner(x - dx * 1.2 - dz * 1.4, top, z - dz * 1.2 + dx * 1.4, color);
            corner(x - dx * 1.2 + dz * 1.4, top, z - dz * 1.2 - dx * 1.4, color);
            corner(x + dx * 1.6, top, z + dz * 1.6, color);
            corner(x + dx * 1.6, top, z + dz * 1.6, color);
        }

        private void vertex(double x, double z, double y, int color) {
            corner(x, Math.max(y, landscape.standY(x, z)) + 0.15, z, color);
        }

        private void corner(double x, double y, double z, int color) {
            out.addVertex((float) (x - eye.x), (float) (y - eye.y), (float) (z - eye.z)).setColor(color);
        }
    }
}
