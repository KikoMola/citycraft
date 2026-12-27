package io.github.kikomola.citycraft.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.mojang.blaze3d.vertex.BufferBuilder;

import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.Metro;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.Span;
import net.minecraft.world.phys.Vec3;

/** El metro visto a traves del suelo: los tuneles, las lineas de su color, las estaciones y los trenes. */
final class MetroLines {
    private static final int TUNNEL = 0xF03A4452;
    private static final int RAIL = 0xFF8FA3B8;
    private static final int WHITE = 0xFFF1F5F9;
    private static final int DARK = 0xFF10151C;
    private static final int GOOD = 0xE046B4F0;
    private static final int BAD = 0xE0F05A46;
    private static final double HALF = 2.1;
    /** Bloques por segundo de un tren, y lo que para en cada estacion. */
    private static final double SPEED = 17;
    private static final double DWELL = 2.5;
    /** Lo que miden sus tres vagones y lo que hay de uno a otro. */
    private static final double CAR = 5.6;
    private static final double STEP = 6.2;

    private final BufferBuilder out;
    private final Vec3 eye;
    /** Lo que se engorda todo para que se lea desde lejos. */
    private final double scale;

    private MetroLines(BufferBuilder out, Vec3 eye, double scale) {
        this.out = out;
        this.eye = eye;
        this.scale = scale;
    }

    /** @param clock los segundos que lleva en marcha la ciudad */
    static void draw(ClientCity city, BufferBuilder out, Vec3 eye, double clock) {
        MetroLines lines = new MetroLines(out, eye, Math.clamp(city.camera().distance() / 130, 1, 2.6));
        Metro metro = city.city().metro();
        MetroTool tool = city.metroTool();
        boolean open = tool.isOpen();
        Set<Span> gone = open && tool.mode() == MetroTool.Mode.REMOVE && tool.hover() >= 0 && !metro.stations().contains(tool.hover()) ? metro.stretch(tool.hover()) : Set.of();
        for (Span track : metro.tracks()) {
            lines.track(track, gone.contains(track) ? BAD : TUNNEL);
        }
        for (Span track : metro.tracks()) {
            lines.rails(track);
        }
        int chosen = open ? tool.chosen() : -1;
        List<Metro.Route> routes = new ArrayList<>();
        for (int i = 0; i < metro.lines().size(); i++) {
            Metro.Route route = metro.route(metro.lines().get(i).stops());
            routes.add(route);
            if (route != null) {
                int alpha = chosen >= 0 && chosen != i || open && !tool.stops().isEmpty() ? 0x50000000 : 0xFF000000;
                lines.route(route.cells(), alpha | MetroTool.color(metro, i), (i % 4 - 1.5) * 0.75);
            }
        }
        if (open) {
            Metro.Draft draft = tool.draft();
            if (draft != null) {
                lines.route(draft.path(), draft.problem() == null ? GOOD : BAD, 0, HALF);
            }
            if (tool.stops().size() > 1) {
                Metro.Route route = metro.route(tool.stops());
                if (route != null) {
                    lines.route(route.cells(), WHITE, 0, 0.8);
                }
            }
        }
        for (int station : metro.stations()) {
            boolean over = open && tool.hover() == station;
            boolean doomed = over && tool.mode() == MetroTool.Mode.REMOVE;
            lines.station(city, station, doomed ? BAD : tool.stops().contains(station) && open ? GOOD : WHITE, over ? 1.35 : 1);
        }
        if (open && tool.hover() >= 0 && !metro.stations().contains(tool.hover())) {
            if (tool.mode() == MetroTool.Mode.STATION) {
                lines.station(city, tool.hover(), GOOD, 1.2);
            } else if (tool.mode() == MetroTool.Mode.TUNNEL) {
                lines.disc(tool.hover(), 1.8, GOOD);
            }
        }
        for (int i = 0; i < routes.size(); i++) {
            if (routes.get(i) != null) {
                lines.trains(routes.get(i), metro.lines().get(i).trains(), MetroTool.color(metro, i), clock, (i % 4 - 1.5) * 0.75);
            }
        }
    }

    private static double x(int cell) {
        return Grid.center(Road.nodeX(cell));
    }

    private static double z(int cell) {
        return Grid.center(Road.nodeZ(cell));
    }

    private void track(Span track, int color) {
        band(x(track.from()), z(track.from()), x(track.to()), z(track.to()), -HALF, HALF, 0, color);
        disc(track.from(), HALF, color);
        disc(track.to(), HALF, color);
    }

    private void rails(Span track) {
        for (int side = -1; side <= 1; side += 2) {
            band(x(track.from()), z(track.from()), x(track.to()), z(track.to()), side * HALF - 0.12, side * HALF + 0.12, 0.05, RAIL);
        }
    }

    private void route(List<Integer> cells, int color, double shift) {
        route(cells, color, shift, 0.3);
    }

    private void route(List<Integer> cells, int color, double shift, double half) {
        for (int i = 0; i + 1 < cells.size(); i++) {
            band(x(cells.get(i)), z(cells.get(i)), x(cells.get(i + 1)), z(cells.get(i + 1)), shift - half, shift + half, 0.1, color);
        }
    }

    /** Un anden con su disco, y el hueco que sube hasta la calle. */
    private void station(ClientCity city, int cell, int color, double size) {
        double x = x(cell);
        double z = z(cell);
        Landscape landscape = city.landscape();
        double top = landscape.standY(x, z);
        for (int side = 0; side < 2; side++) {
            double dx = side == 0 ? 0.35 * scale : 0;
            double dz = 0.35 * scale - dx;
            corner(x - dx, Metro.LEVEL + 1, z - dz, color & 0xFFFFFF | 0x90000000);
            corner(x + dx, Metro.LEVEL + 1, z + dz, color & 0xFFFFFF | 0x90000000);
            corner(x + dx, top, z + dz, color & 0xFFFFFF | 0x30000000);
            corner(x - dx, top, z - dz, color & 0xFFFFFF | 0x30000000);
        }
        disc(cell, 3.6 * size, DARK);
        disc(cell, 3.1 * size, color);
        disc(cell, 1.7 * size, DARK);
    }

    private void disc(int cell, double radius, int color) {
        double x = x(cell);
        double z = z(cell);
        radius *= scale;
        int sides = 20;
        for (int i = 0; i < sides; i++) {
            double a = 2 * Math.PI * i / sides;
            double b = 2 * Math.PI * (i + 1) / sides;
            corner(x, Metro.LEVEL + 1, z, color);
            corner(x + Math.cos(a) * radius, Metro.LEVEL + 1, z + Math.sin(a) * radius, color);
            corner(x + Math.cos(b) * radius, Metro.LEVEL + 1, z + Math.sin(b) * radius, color);
            corner(x, Metro.LEVEL + 1, z, color);
        }
    }

    // --- Los trenes ---

    /** Van y vienen todos con el mismo horario, repartidos por la linea. */
    private void trains(Metro.Route route, int count, int color, double clock, double shift) {
        List<Double> stops = new ArrayList<>();
        for (int stop : route.stops()) {
            stops.add(route.length(0, stop));
        }
        double length = stops.getLast();
        double once = length / SPEED + DWELL * (stops.size() - 1);
        for (int i = 0; i < count; i++) {
            double at = (clock + 2 * once * i / count) % (2 * once);
            boolean back = at >= once;
            double done = along(stops, back ? 2 * once - at : at);
            for (int car = -1; car <= 1; car++) {
                double middle = Math.clamp(done, STEP + CAR / 2, Math.max(STEP + CAR / 2, length - STEP - CAR / 2)) + car * STEP;
                car(route, middle, color, shift + (back ? -0.9 : 0.9));
            }
        }
    }

    /** Lo que ha andado un tren desde la primera estacion. */
    private static double along(List<Double> stops, double seconds) {
        for (int i = 0; i + 1 < stops.size(); i++) {
            double leg = (stops.get(i + 1) - stops.get(i)) / SPEED;
            if (seconds < DWELL) {
                return stops.get(i);
            }
            seconds -= DWELL;
            if (seconds < leg) {
                // Arranca y frena con suavidad.
                double t = seconds / leg;
                return stops.get(i) + (stops.get(i + 1) - stops.get(i)) * t * t * (3 - 2 * t);
            }
            seconds -= leg;
        }
        return stops.getLast();
    }

    private void car(Metro.Route route, double middle, int color, double side) {
        Vec3 back = at(route, middle - CAR / 2);
        Vec3 front = at(route, middle + CAR / 2);
        band(back.x, back.z, front.x, front.z, side - 0.85, side + 0.85, 0.2, DARK);
        band(back.x, back.z, front.x, front.z, side - 0.7, side + 0.7, 0.25, 0xFFE8ECEF);
        band(back.x, back.z, front.x, front.z, side - 0.35, side + 0.35, 0.3, 0xFF000000 | color);
    }

    private static Vec3 at(Metro.Route route, double blocks) {
        List<Integer> cells = route.cells();
        for (int i = 0; i + 1 < cells.size(); i++) {
            double leg = route.length(i, i + 1);
            if (blocks <= leg || i + 2 == cells.size()) {
                double t = Math.clamp(blocks / leg, 0, 1);
                return new Vec3(x(cells.get(i)) + (x(cells.get(i + 1)) - x(cells.get(i))) * t, 0, z(cells.get(i)) + (z(cells.get(i + 1)) - z(cells.get(i))) * t);
            }
            blocks -= leg;
        }
        return Vec3.ZERO;
    }

    private void band(double x0, double z0, double x1, double z1, double from, double to, double lift, int color) {
        double length = Math.max(0.01, Math.hypot(x1 - x0, z1 - z0));
        double dx = (x1 - x0) / length;
        double dz = (z1 - z0) / length;
        double y = Metro.LEVEL + 1 + lift;
        from *= scale;
        to *= scale;
        corner(x0 - dz * from, y, z0 + dx * from, color);
        corner(x0 - dz * to, y, z0 + dx * to, color);
        corner(x1 - dz * to, y, z1 + dx * to, color);
        corner(x1 - dz * from, y, z1 + dx * from, color);
    }

    private void corner(double x, double y, double z, int color) {
        out.addVertex((float) (x - eye.x), (float) (y - eye.y), (float) (z - eye.z)).setColor(color);
    }
}
