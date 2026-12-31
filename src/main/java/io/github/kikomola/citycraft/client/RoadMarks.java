package io.github.kikomola.citycraft.client;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;

import org.joml.Matrix4f;

import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.Lanes;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.Roundabout;
import io.github.kikomola.citycraft.core.Traffic;
import io.github.kikomola.citycraft.core.Trams;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** La pintura del asfalto: lineas, flechas, pasos de peatones y lineas de detencion. No son bloques, asi salen finas y rectas. */
final class RoadMarks implements AutoCloseable {
    private static final int WHITE = 0xFFD9DADB;
    /** Medio ancho de una linea. */
    private static final double LINE = 0.18;
    /** Lo que se levanta del suelo. */
    private static final double LIFT = 0.04;
    /** Lo que se acercan a la camara para que de lejos no se confundan con el asfalto. */
    private static final float PULL = 0.9985F;
    /** Paso de peatones y linea de detencion, desde donde acaba el cruce. */
    private static final double ZEBRA_FROM = 0.4;
    private static final double ZEBRA_TO = 2.2;
    private static final double STOP_FROM = 2.7;
    private static final double STOP_TO = 3.1;

    private final ClientCity city;
    private final TiledMesh mesh;

    RoadMarks(ClientCity city) {
        this.city = city;
        this.mesh = new TiledMesh(this::paint);
    }

    void rebuild(Collection<Long> regions) {
        mesh.rebuild(regions);
    }

    void draw(Vec3 eye, Matrix4f modelView, Matrix4f projection) {
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        mesh.draw(new Matrix4f(modelView).scale(PULL).translate((float) -eye.x, (float) -eye.y, (float) -eye.z), projection);
        RenderSystem.enableCull();
    }

    void rebuildAll() {
        mesh.rebuildAll();
    }

    /** Medio ancho entre los dos carriles de una via, y de cada uno. */
    private static final double GAUGE = 0.72;
    private static final double RAIL = 0.09;
    private static final int STEEL = 0xFFC4C9CE;

    /** Las vias que pasan por las esquinas de una loseta. */
    private void rails(BufferBuilder out, int tile) {
        RoadNetwork network = city.landscape().network();
        Set<Integer> nodes = new HashSet<>();
        Set<Integer> railway = new HashSet<>();
        for (Road road : network.roads()) {
            if (Trams.hasTrack(road)) {
                nodes.add(road.start());
                nodes.add(road.end());
            } else if (road.type() == RoadType.RAIL) {
                railway.add(road.start());
                railway.add(road.end());
            }
        }
        for (int node : railway) {
            if (TiledMesh.tileAt(Grid.center(Road.nodeX(node)), Grid.center(Road.nodeZ(node))) == tile) {
                railway(out, network, node);
            }
        }
        for (int node : nodes) {
            if (TiledMesh.tileAt(Grid.center(Road.nodeX(node)), Grid.center(Road.nodeZ(node))) == tile) {
                Trams.rails(network, node).forEach(rail -> rail(out, rail));
            }
        }
        for (Trams.Rail rail : city.traffic().trams().switches(network)) {
            if (TiledMesh.tileAt(rail.points()[0], rail.points()[1]) == tile) {
                rail(out, rail);
            }
        }
    }

    private static final int SLEEPER = 0xFF4B3524;

    /** Las vias de tren que pasan por una celda: las dos, con sus traviesas, de la mitad de un tramo a la mitad del siguiente. */
    private void railway(BufferBuilder out, RoadNetwork network, int node) {
        List<Road> here = network.at(node).stream().filter(road -> road.type() == RoadType.RAIL && !road.isBuried()).toList();
        double x = Grid.center(Road.nodeX(node));
        double z = Grid.center(Road.nodeZ(node));
        for (int i = 0; i < here.size(); i++) {
            Road from = here.get(i);
            double fx = from.worldX(0.5);
            double fz = from.worldZ(0.5);
            boolean alone = true;
            for (int j = 0; j < here.size(); j++) {
                Road to = here.get(j);
                double tx = to.worldX(0.5);
                double tz = to.worldZ(0.5);
                if (i == j || (x - fx) * (tx - x) + (z - fz) * (tz - z) < 0.1) {
                    continue;
                }
                alone = false;
                if (i < j) {
                    track(out, from, to, new double[] {fx, fz, x, z, tx, tz});
                }
            }
            if (alone) {
                track(out, from, from, new double[] {fx, fz, (fx + x) / 2, (fz + z) / 2, x + (x - fx) * 0.9, z + (z - fz) * 0.9});
            }
        }
    }

    /** @param bend de donde a donde va, y el punto que tira de la curva */
    private void track(BufferBuilder out, Road from, Road to, double[] bend) {
        int parts = Math.max(4, (int) Math.round(Math.hypot(bend[4] - bend[0], bend[5] - bend[1])));
        double[][] at = new double[parts + 1][];
        for (int i = 0; i <= parts; i++) {
            double t = (double) i / parts;
            double x = (1 - t) * (1 - t) * bend[0] + 2 * t * (1 - t) * bend[2] + t * t * bend[4];
            double z = (1 - t) * (1 - t) * bend[1] + 2 * t * (1 - t) * bend[3] + t * t * bend[5];
            double dx = (1 - t) * (bend[2] - bend[0]) + t * (bend[4] - bend[2]);
            double dz = (1 - t) * (bend[3] - bend[1]) + t * (bend[5] - bend[3]);
            double length = Math.hypot(dx, dz);
            at[i] = new double[] {x, z, dx / length, dz / length};
        }
        for (int i = 0; i < parts; i++) {
            double[] one = at[i];
            double[] two = at[i + 1];
            Road road = 2 * i < parts ? from : to;
            float y = (float) (city.landscape().standY(road, (one[0] + two[0]) / 2, (one[1] + two[1]) / 2) + LIFT);
            for (int side = -2; side <= 2; side += 4) {
                strip(out, one, two, side - 1.25, side + 1.25, 0.2, 0.62, y, SLEEPER);
                for (int rail = -1; rail <= 1; rail += 2) {
                    strip(out, one, two, side + rail * GAUGE - RAIL, side + rail * GAUGE + RAIL, 0, 1, y + 0.03F, STEEL);
                }
            }
        }
    }

    /** Un trozo de una franja, entre dos puntos con su direccion. */
    private static void strip(BufferBuilder out, double[] one, double[] two, double near, double far, double start, double end, float y, int color) {
        for (double[] corner : new double[][] {{start, near}, {start, far}, {end, far}, {end, near}}) {
            double t = corner[0];
            double x = one[0] - one[3] * corner[1] + (two[0] - two[3] * corner[1] - one[0] + one[3] * corner[1]) * t;
            double z = one[1] + one[2] * corner[1] + (two[1] + two[2] * corner[1] - one[1] - one[2] * corner[1]) * t;
            out.addVertex((float) x, y, (float) z).setColor(color);
        }
    }

    private void rail(BufferBuilder out, Trams.Rail rail) {
        double[] points = rail.points();
        for (int i = 0; i + 3 < points.length; i += 2) {
            double length = Math.hypot(points[i + 2] - points[i], points[i + 3] - points[i + 1]);
            int parts = Math.max(1, (int) Math.round(length));
            for (int part = 0; part < parts; part++) {
                double x0 = Mth.lerp((double) part / parts, points[i], points[i + 2]);
                double z0 = Mth.lerp((double) part / parts, points[i + 1], points[i + 3]);
                double x1 = Mth.lerp((part + 1.0) / parts, points[i], points[i + 2]);
                double z1 = Mth.lerp((part + 1.0) / parts, points[i + 1], points[i + 3]);
                double dx = (points[i + 2] - points[i]) / length;
                double dz = (points[i + 3] - points[i + 1]) / length;
                float y = (float) (city.landscape().standY(rail.road(), (x0 + x1) / 2, (z0 + z1) / 2) + LIFT + 0.01);
                for (int side = -1; side <= 1; side += 2) {
                    double near = side * GAUGE - RAIL;
                    double far = side * GAUGE + RAIL;
                    out.addVertex((float) (x0 - dz * near), y, (float) (z0 + dx * near)).setColor(STEEL);
                    out.addVertex((float) (x0 - dz * far), y, (float) (z0 + dx * far)).setColor(STEEL);
                    out.addVertex((float) (x1 - dz * far), y, (float) (z1 + dx * far)).setColor(STEEL);
                    out.addVertex((float) (x1 - dz * near), y, (float) (z1 + dx * near)).setColor(STEEL);
                }
            }
        }
    }

    private void paint(BufferBuilder out, int tile) {
        rails(out, tile);
        for (Road road : city.landscape().network().roads()) {
            if (road.isBuried()) {
                continue; // no se ve
            }
            if (TiledMesh.tileAt(road.worldX(0), road.worldZ(0)) == tile) {
                Roundabout ring = city.landscape().network().roundabout(road);
                if (ring != null) {
                    round(out, ring, road);
                } else {
                    new Brush(out, city.landscape(), road).paint();
                }
            }
        }
    }

    private static final int ARCS = 8;

    /** Las lineas de un tramo de rotonda: los bordes, que se abren en las entradas, y la que separa los dos carriles. */
    private void round(BufferBuilder out, Roundabout ring, Road road) {
        double from = Math.atan2(road.worldZ(0) - ring.centerZ(), road.worldX(0) - ring.centerX());
        double turn = Math.IEEEremainder(Math.atan2(road.worldZ(1) - ring.centerZ(), road.worldX(1) - ring.centerX()) - from, 2 * Math.PI);
        for (int i = 0; i < ARCS; i++) {
            double start = from + turn * i / ARCS;
            double end = from + turn * (i + 1) / ARCS;
            arc(out, ring, ring.inner() + 0.45, start, end);
            double middle = (start + end) / 2;
            double x = ring.centerX() + Math.cos(middle) * (ring.outer() + 0.8);
            double z = ring.centerZ() + Math.sin(middle) * (ring.outer() + 0.8);
            boolean open = city.landscape().column((int) Math.floor(x), (int) Math.floor(z)).paving() != Landscape.Paving.SIDEWALK;
            // Donde llega una calle, trazos: hay que ceder el paso.
            if (!open || i % 2 == 0) {
                arc(out, ring, ring.outer() - 0.45, start, end);
            }
            if (ring.type().lanes().length > 1 && i >= 2 && i < 6) {
                arc(out, ring, ring.radius(), start, end);
            }
        }
    }

    private void arc(BufferBuilder out, Roundabout ring, double radius, double from, double to) {
        double middle = (from + to) / 2;
        float y = (float) (city.landscape().standY(ring.centerX() + Math.cos(middle) * radius, ring.centerZ() + Math.sin(middle) * radius) + LIFT);
        for (double[] corner : new double[][] {{from, -LINE}, {from, LINE}, {to, LINE}, {to, -LINE}}) {
            out.addVertex((float) (ring.centerX() + Math.cos(corner[0]) * (radius + corner[1])), y, (float) (ring.centerZ() + Math.sin(corner[0]) * (radius + corner[1]))).setColor(WHITE);
        }
    }

    /**
     * Un cruce visto desde un extremo de un tramo.
     *
     * @param clear  a cuantos bloques del extremo dejan de pintarse lineas; negativo si no hay cruce cerca
     * @param zebra  si hay paso de peatones
     */
    private record Approach(double clear, boolean zebra, int node) {
        Approach(double clear, boolean zebra) {
            this(clear, zebra, -1);
        }
    }

    /** Pinta un tramo. Las posiciones son: a lo largo, desde su comienzo, y a la derecha de su eje. */
    private static final class Brush {
        private final BufferBuilder out;
        private final Landscape landscape;
        private final RoadNetwork network;
        private final Road road;
        private final RoadType type;
        private final double length;
        private final double dx;
        private final double dz;
        private final Approach start;
        private final Approach end;

        Brush(BufferBuilder out, Landscape landscape, Road road) {
            this.out = out;
            this.landscape = landscape;
            this.network = landscape.network();
            this.road = road;
            this.type = road.type();
            this.length = road.length();
            this.dx = (road.worldX(1) - road.worldX(0)) / length;
            this.dz = (road.worldZ(1) - road.worldZ(0)) / length;
            Approach first = approach(road, road.start());
            Approach last = approach(road, road.end());
            // Entre dos cruces pegados no caben los pasos de peatones.
            boolean cramped = first.zebra && last.zebra && length - first.clear - last.clear < 2 * STOP_TO + 1;
            this.start = cramped ? new Approach(first.clear, false, first.node) : first;
            this.end = cramped ? new Approach(last.clear, false, last.node) : last;
        }

        /** Busca el cruce que haya de frente saliendo por un extremo, aunque quede uno o dos tramos mas alla. */
        private Approach approach(Road from, int node) {
            Road current = from;
            for (int hop = 0; hop < 3; hop++) {
                if (type == RoadType.RAMP && network.isHighway(node)) {
                    double wide = network.at(node).stream().filter(other -> other.type().isHighway()).mapToInt(other -> other.type().half).max().orElse(0);
                    return new Approach(wide * 1.5 - hop * length, false); // hasta el borde de la autopista
                }
                List<Road> here = network.main(node);
                Road last = current;
                if (network.isJunction(node)) {
                    double room = here.stream().filter(other -> other.direction() != last.direction())
                            .mapToDouble(other -> other.type().crossing()).max().orElse(0.5);
                    boolean acute = here.stream().anyMatch(other -> other.direction() != last.direction() && other.isDiagonal() != last.isDiagonal());
                    return new Approach(room * (acute ? 1.5 : 1) - hop * length, here.size() > 2 && type.street && type != RoadType.DIRT_ROAD && type != RoadType.PEDESTRIAN, node);
                }
                if (here.size() < 2) {
                    return new Approach(-1, false);
                }
                Road next = here.get(0).equals(current) ? here.get(1) : here.get(0);
                if (next.direction() != current.direction()) {
                    // Una curva: las lineas que no van por el eje se cortan antes.
                    return new Approach((type.median > 0 ? type.asphalt : 0) - hop * length, false);
                }
                node = next.start() == node ? next.end() : next.start();
                current = next;
            }
            return new Approach(-1, false);
        }

        void paint() {
            switch (type) {
                case STREET -> dash(0);
                case STREET_KERB -> {
                    dash(RoadType.KERB_AXIS * way());
                    bays(way() > 0 ? type.extraFrom : -type.extraTo, way() > 0 ? type.extraTo : -type.extraFrom, 2);
                }
                case STREET_PARKING -> {
                    dash(0);
                    bays(type.extraFrom, type.extraTo, 3);
                    bays(-type.extraTo, -type.extraFrom, 3);
                }
                case AVENUE, AVENUE_PARKING, AVENUE_BUS -> {
                    dash(-4);
                    dash(4);
                    if (type.extra == RoadType.Extra.PARKING) {
                        bays(type.extraFrom, type.extraTo, 2);
                        bays(-type.extraTo, -type.extraFrom, 2);
                    } else if (type.extra == RoadType.Extra.BUS) {
                        solid(-type.extraFrom);
                        solid(type.extraFrom);
                    }
                }
                case STREET_BIKE -> {
                    dash(0);
                    bikes();
                }
                case AVENUE_BIKE -> {
                    dash(-4);
                    dash(4);
                    bikes();
                }
                case BOULEVARD -> {
                    for (int side = -1; side <= 1; side += 2) {
                        dash(side * 4);
                        dash(side * 7);
                    }
                }
                case DIRT_ROAD, PEDESTRIAN -> {
                    return;
                }
                case RAIL -> {
                    return; // va de celda en celda
                }
                case HIGHWAY_ONE_WAY -> {
                    solid(-3.6);
                    solid(3.6);
                    dash(0);
                    arrow(-1.8);
                    arrow(1.8);
                }
                case AVENUE_TRAM -> {
                    dash(-7);
                    dash(7);
                    solid(-4.2);
                    solid(4.2);
                }
                case STREET_TRAM -> {
                }
                case STREET_TRAM_SIDE -> {
                    dash(0);
                    solid(3.2 * way());
                    bays(way() > 0 ? -type.extraTo : type.extraFrom, way() > 0 ? -type.extraFrom : type.extraTo, 2);
                }
                case ONE_WAY -> arrow(0);
                case RAMP -> {
                    solid(-2.6);
                    solid(2.6);
                    arrow(0);
                }
                case ONE_WAY_PARKING -> {
                    arrow(-1 * way());
                    bays(way() > 0 ? type.extraFrom : -type.extraTo, way() > 0 ? type.extraTo : -type.extraFrom, 2);
                }
                case ONE_WAY_DOUBLE -> {
                    dash(0);
                    arrow(-1.5);
                    arrow(1.5);
                }
                case ONE_WAY_BUS -> {
                    solid(0);
                    arrow(-1.5);
                    arrow(1.5);
                }
                case ROUNDABOUT_FLOWERS, ROUNDABOUT_OBELISK, ROUNDABOUT_FOUNTAIN, ROUNDABOUT_TREES -> {
                    return; // van aparte, en circulo
                }
                case HIGHWAY, HIGHWAY_WALLS -> {
                    for (int side = -1; side <= 1; side += 2) {
                        solid(side * 2.5);
                        dash(side * 5.5);
                        dash(side * 8.5);
                        shoulder(side * (type.extra == RoadType.Extra.WALLS ? 10.7 : 11.5));
                    }
                }
            }
            crossing(start, false);
            crossing(end, true);
            lanes(start, false);
            lanes(end, true);
        }

        /** A cuantos bloques del cruce van las flechas de los carriles. */
        private static final double AHEAD = 7.5;

        /** Donde caen en este tramo las flechas de un cruce, o -1 si caen en otro o no lleva. */
        private double lanesAt(Approach approach, boolean atEnd) {
            double at = approach.clear + AHEAD;
            if (approach.node < 0 || at < 0 || at >= length || !Traffic.allows(road, atEnd) || !Lanes.isOpen(network, approach.node)) {
                return -1;
            }
            Road last = nearest(approach.node);
            return last != null && (type.lanes().length > 1 || network.crossing(approach.node).links() != null) ? at : -1;
        }

        /** El tramo de esta misma carretera que llega al cruce. */
        @Nullable
        private Road nearest(int node) {
            return network.at(node).stream().filter(other -> other.direction() == road.direction() && other.type() == type)
                    .min(Comparator.comparingDouble(other -> Math.hypot(other.worldX(0.5) - road.worldX(0.5), other.worldZ(0.5) - road.worldZ(0.5)))).orElse(null);
        }

        /** Las flechas que dicen a donde lleva cada carril. */
        private void lanes(Approach approach, boolean atEnd) {
            double at = lanesAt(approach, atEnd);
            if (at < 0) {
                return;
            }
            int arm = Lanes.arm(nearest(approach.node), approach.node);
            double[] lanes = type.lanes(atEnd != road.reversed());
            for (int lane = 0; lane < lanes.length; lane++) {
                boolean left = false;
                boolean ahead = false;
                boolean right = false;
                for (int link : network.links(approach.node)) {
                    if (Lanes.fromArm(link) == arm && Lanes.fromLane(link) == lane) {
                        int turn = Lanes.turn(arm, Lanes.toArm(link));
                        // Si no se puede seguir de frente, desviarse un poco es seguir.
                        turn = Math.abs(turn) == 1 && Lanes.road(network, approach.node, (arm + 4) % Lanes.ARMS) == null ? 0 : turn;
                        left |= turn < 0;
                        ahead |= turn == 0;
                        right |= turn > 0;
                    }
                }
                Vec3 tip = new Vec3(atEnd ? length - at : at, 0, atEnd ? lanes[lane] : -lanes[lane]);
                int way = atEnd ? 1 : -1;
                if (left || ahead || right) {
                    piece(tip, way, -1.7, ahead ? 0.8 : 0.35, -0.16, 0.16);
                }
                if (ahead) {
                    head(tip, way, 0.7, 0, 1, 0);
                }
                if (left) {
                    piece(tip, way, 0, 0.32, -0.75, 0);
                    head(tip, way, 0.16, -0.65, 0, -1);
                }
                if (right) {
                    piece(tip, way, 0, 0.32, 0, 0.75);
                    head(tip, way, 0.16, 0.65, 0, 1);
                }
            }
        }

        /** Un rectangulo medido desde el centro de una flecha, en el sentido de la marcha. */
        private void piece(Vec3 tip, int way, double from, double to, double left, double right) {
            double y = height(tip.x, tip.z);
            vertex(tip.x + way * from, tip.z + way * left, y);
            vertex(tip.x + way * from, tip.z + way * right, y);
            vertex(tip.x + way * to, tip.z + way * right, y);
            vertex(tip.x + way * to, tip.z + way * left, y);
        }

        private void head(Vec3 tip, int way, double along, double side, double dx, double dz) {
            double y = height(tip.x, tip.z);
            vertex(tip.x + way * (along - dz * 0.5), tip.z + way * (side + dx * 0.5), y);
            vertex(tip.x + way * (along + dz * 0.5), tip.z + way * (side - dx * 0.5), y);
            vertex(tip.x + way * (along + dx * 0.9), tip.z + way * (side + dz * 0.7), y);
            vertex(tip.x + way * (along + dx * 0.9), tip.z + way * (side + dz * 0.7), y);
        }

        /** Las rayas de un carril bici, y una bici pintada en un tramo si y otro no. */
        private void bikes() {
            for (int side = -1; side <= 1; side += 2) {
                solid(side * type.extraFrom);
                double middle = length / 2;
                double center = side * (type.extraFrom + type.extraTo) / 2.0;
                if ((road.x() + road.z()) % 2 != 0 || middle - 1.6 < from() || middle + 1.6 > to()) {
                    continue;
                }
                for (double wheel : new double[] {-0.9, 0.9}) {
                    strip(middle + wheel - 0.45, middle + wheel + 0.45, center - 0.55, center - 0.4);
                    strip(middle + wheel - 0.45, middle + wheel + 0.45, center + 0.4, center + 0.55);
                    strip(middle + wheel - 0.55, middle + wheel - 0.4, center - 0.5, center + 0.5);
                    strip(middle + wheel + 0.4, middle + wheel + 0.55, center - 0.5, center + 0.5);
                }
                strip(middle - 0.9, middle + 0.9, center - 0.09, center + 0.09);
            }
        }

        private double from() {
            return Math.max(0, start.clear + (start.zebra ? STOP_TO : 0));
        }

        private double to() {
            return length - Math.max(0, end.clear + (end.zebra ? STOP_TO : 0));
        }

        private void dash(double side) {
            strip(Math.max(from(), length * 0.25), Math.min(to(), length * 0.75), side - LINE, side + LINE);
        }

        /** La raya del borde de la autopista, que se corta donde sale una rampa. */
        private void shoulder(double side) {
            for (double at = from(); at < to(); at++) {
                if (!hasRamp(x(at + 0.5, side), z(at + 0.5, side))) {
                    strip(at, Math.min(at + 1, to()), side - LINE, side + LINE);
                }
            }
        }

        private boolean hasRamp(double worldX, double worldZ) {
            for (int cx = -1; cx <= 1; cx++) {
                for (int cz = -1; cz <= 1; cz++) {
                    for (Road other : network.at(Road.node(Grid.cell(worldX) + cx, Grid.cell(worldZ) + cz))) {
                        if (other.type() == RoadType.RAMP && other.distance(worldX, worldZ) < RoadType.RAMP.asphalt) {
                            return true;
                        }
                    }
                }
            }
            return false;
        }

        private void solid(double side) {
            strip(from(), to(), side - LINE, side + LINE);
        }

        private int way() {
            return road.reversed() ? -1 : 1;
        }

        /** Las plazas de aparcamiento: dos por tramo en linea y tres en bateria. */
        private void bays(double left, double right, int count) {
            if (!landscape.hasParking(road)) {
                return;
            }
            for (int i = 0; i < count; i++) {
                double at = length * (i + 0.5) / count;
                double middle = (left + right) / 2;
                if (landscape.column((int) Math.floor(x(at, middle)), (int) Math.floor(z(at, middle))).paving() == Landscape.Paving.PARKING) {
                    strip(at - LINE, at + LINE, left, right);
                }
                park(length * i / count, middle, right - left > 3);
            }
        }

        /** Un coche aparcado, si por alli vive o trabaja alguien. @param across si esta en bateria */
        private void park(double along, double side, boolean across) {
            double x = x(along, side);
            double z = z(along, side);
            int seed = Math.floorMod((int) (x * 31) + (int) (z * 17) * 7, 997);
            if (seed % 10 > 5 || landscape.column((int) Math.floor(x), (int) Math.floor(z)).paving() != Landscape.Paving.PARKING
                    || landscape.buildingsNear((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4).stream()
                            .noneMatch(building -> building.kind().zone != null && !building.abandoned() && building.distance(x, z) < 14)) {
                return;
            }
            double sign = seed % 2 == 0 ? 1 : -1;
            Vec3 way = across ? new Vec3(-dz * sign, 0, dx * sign) : new Vec3(dx * way() * Math.signum(side), 0, dz * way() * Math.signum(side));
            Vehicle.CAR.draw(out, new Vec3(x, height(along, side), z), way, 0, Vehicle.paint(seed / 7));
        }

        /** Hacia donde se circula, en un tramo si y otro no. */
        private void arrow(double side) {
            double middle = length / 2;
            if ((road.x() + road.z()) % 2 != 0 && road.direction() != 1 || road.direction() == 1 && road.x() % 2 != 0
                    || middle - 1.8 < from() || middle + 1.8 > to() || lanesAt(start, false) >= 0 || lanesAt(end, true) >= 0) {
                return;
            }
            double way = way();
            strip(Math.min(middle - 1.6 * way, middle + 0.3 * way), Math.max(middle - 1.6 * way, middle + 0.3 * way), side - 0.16, side + 0.16);
            double y = height(middle, side);
            vertex(middle + 0.2 * way, side - 0.8, y);
            vertex(middle + 0.2 * way, side + 0.8, y);
            vertex(middle + 1.7 * way, side, y);
            vertex(middle + 1.7 * way, side, y);
        }

        private void crossing(Approach approach, boolean atEnd) {
            if (!approach.zebra) {
                return;
            }
            for (double side = -type.crossing() + 0.3; side + 0.7 <= type.crossing(); side += 1.3) {
                if (Math.abs(side + 0.35) >= type.median) {
                    across(approach.clear + ZEBRA_FROM, approach.clear + ZEBRA_TO, side, side + 0.7, atEnd);
                }
            }
            // Solo se detiene quien llega al cruce: por la derecha, o por toda la calzada si es de un sentido.
            double gap = Math.max(type.median, 0.2);
            if (!type.isOneWay()) {
                double axis = type == RoadType.STREET_KERB ? RoadType.KERB_AXIS * way() : 0;
                across(approach.clear + STOP_FROM, approach.clear + STOP_TO, atEnd ? axis + gap : -type.crossing() + 0.2, atEnd ? type.crossing() - 0.2 : axis - gap, atEnd);
            } else if (atEnd != road.reversed()) {
                across(approach.clear + STOP_FROM, approach.clear + STOP_TO, -type.crossing() + 0.2, type.crossing() - 0.2, atEnd);
            }
        }

        /** Un trazo medido desde uno de los extremos. */
        private void across(double near, double far, double left, double right, boolean atEnd) {
            strip(atEnd ? length - far : near, atEnd ? length - near : far, left, right);
        }

        /** Un rectangulo, partido para seguir los escalones de las cuestas y recortado a lo que mide el tramo. */
        private void strip(double from, double to, double left, double right) {
            from = Math.max(0, from);
            to = Math.min(length, to);
            while (from < to - 0.01) {
                double next = Math.min(to, network.level(road.start()) == network.level(road.end()) ? to : from + 0.5);
                double y = height((from + next) / 2, (left + right) / 2);
                vertex(from, left, y);
                vertex(from, right, y);
                vertex(next, right, y);
                vertex(next, left, y);
                from = next;
            }
        }

        private double height(double along, double side) {
            return landscape.standY(road, x(along, side), z(along, side)) + LIFT;
        }

        private double x(double along, double side) {
            return road.worldX(0) + dx * along - dz * side;
        }

        private double z(double along, double side) {
            return road.worldZ(0) + dz * along + dx * side;
        }

        private void vertex(double along, double side, double y) {
            out.addVertex((float) x(along, side), (float) y, (float) z(along, side)).setColor(WHITE);
        }
    }

    @Override
    public void close() {
        mesh.close();
    }
}
