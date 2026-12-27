package io.github.kikomola.citycraft.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntPredicate;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.kikomola.citycraft.core.Airport;
import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.world.Silhouette;
import net.minecraft.world.phys.Vec3;

/** Los aviones que se ven: aterrizan, ruedan hasta su sitio, esperan y despegan. En cada aeropuerto se mueve uno cada vez, mas o menos. */
final class Planes {
    /** Desde cuantos bloques se ve venir uno, y hasta cuantos irse. */
    private static final double FAR = 760;
    /** La cuesta con la que suben y bajan si no hay nada en medio, y la mayor. */
    private static final double GLIDE = 0.2;
    private static final double STEEP = 0.55;
    private static final int[] PAINT = {0xC8372D, 0x2F5F9E, 0x3C7D4A, 0xD98A2B, 0x6C4A9E, 0x2E8C93};

    /** Lo que mide y como vuela cada uno, y las lineas del suelo por las que va, que son las de {@code Runways}. */
    enum Kind {
        PROPELLER(BuildingKind.AIRFIELD, new double[] {68, 92}, 24, 41, 56, 10, 25, 28, 6, 3),
        JET(BuildingKind.AIRPORT, new double[] {74, 110, 146, 182}, 43, 68, 86, 16, 34, 40, 8, 4);

        private final BuildingKind field;
        private final double[] gates;
        /** A que fondo queda aparcado, la calle de rodaje y la pista, y lo que dista la salida de la punta. */
        private final double stand;
        private final double taxi;
        private final double runway;
        private final double edge;
        /** Bloques por segundo al llegar, al despegar y rodando, y cuantos hay. */
        private final double landing;
        private final double lifting;
        private final double rolling;
        private final int count;

        Kind(BuildingKind field, double[] gates, double stand, double taxi, double runway, double edge, double landing, double lifting, double rolling, int count) {
            this.field = field;
            this.gates = gates;
            this.stand = stand;
            this.taxi = taxi;
            this.runway = runway;
            this.edge = edge;
            this.landing = landing;
            this.lifting = lifting;
            this.rolling = rolling;
            this.count = count;
        }
    }

    /** Un camino con lo mas deprisa que se puede ir en cada punto. */
    private static final class Leg {
        private static final double BRAKE = 3.2;
        private final List<Vec3> points = new ArrayList<>();
        private final List<Double> limits = new ArrayList<>();
        private double[] at;
        private double[] caps;

        Leg to(double u, double v, double height, double limit) {
            points.add(new Vec3(u, height, v));
            limits.add(limit);
            return this;
        }

        /** Dobla en una esquina y sigue. @param radius lo que se come de cada lado */
        Leg corner(double u, double v, double toU, double toV, double radius, double limit) {
            Vec3 last = points.getLast();
            Vec3 corner = new Vec3(u, last.y, v);
            Vec3 in = corner.add(new Vec3(last.x - u, 0, last.z - v).normalize().scale(radius));
            Vec3 out = corner.add(new Vec3(toU - u, 0, toV - v).normalize().scale(radius));
            for (int i = 0; i <= 8; i++) {
                double t = i / 8.0;
                Vec3 now = in.lerp(corner, t).lerp(corner.lerp(out, t), t);
                to(now.x, now.z, last.y, limit);
            }
            return this;
        }

        Leg done() {
            at = new double[points.size()];
            caps = new double[points.size()];
            for (int i = 1; i < at.length; i++) {
                at[i] = at[i - 1] + points.get(i).subtract(points.get(i - 1)).horizontalDistance();
            }
            for (int i = caps.length - 1; i >= 0; i--) {
                double limit = limits.get(i);
                caps[i] = i == caps.length - 1 ? limit : Math.min(limit, Math.sqrt(caps[i + 1] * caps[i + 1] + 2 * BRAKE * (at[i + 1] - at[i])));
            }
            return this;
        }

        double end() {
            return at[at.length - 1];
        }

        private int index(double blocks) {
            int i = Arrays.binarySearch(at, Math.clamp(blocks, 0, end()));
            return i >= 0 ? Math.min(i, at.length - 2) : Math.clamp(-i - 2, 0, at.length - 2);
        }

        Vec3 point(double blocks) {
            int i = index(blocks);
            double t = at[i + 1] == at[i] ? 0 : (blocks - at[i]) / (at[i + 1] - at[i]);
            return points.get(i).lerp(points.get(i + 1), t); // mas alla de las puntas sigue recto
        }

        double cap(double blocks) {
            int i = index(blocks);
            double left = at[i + 1] - blocks;
            return Math.min(limits.get(i), Math.sqrt(caps[i + 1] * caps[i + 1] + 2 * BRAKE * Math.max(0, left)));
        }
    }

    enum State {
        AWAY, ARRIVING, PARKED, PUSHED, LEAVING
    }

    /** Un aeropuerto en marcha. */
    private static final class Field {
        private final Building building;
        private final Kind kind;
        private final double width;
        private final double depth;
        /** Si se vuela hacia el otro lado, porque por aqui hay algo alto. */
        private final boolean mirrored;
        private final double in;
        private final double out;
        private final List<Plane> planes = new ArrayList<>();
        /** El que se esta moviendo y no deja que se mueva otro. */
        @Nullable
        private Plane busy;
        private double pause;

        Field(Terrain terrain, City city, Building building) {
            this.building = building;
            this.kind = building.kind() == Kind.JET.field ? Kind.JET : Kind.PROPELLER;
            this.width = building.kind().width * Grid.CELL;
            this.depth = building.kind().depth * Grid.CELL;
            double[] slopes = {slope(terrain, city, false), slope(terrain, city, true)};
            // Se llega por la punta mas despejada: al irse se sube antes.
            this.mirrored = slopes[1] < slopes[0] - 0.02;
            this.in = slopes[mirrored ? 1 : 0];
            this.out = slopes[mirrored ? 0 : 1];
            for (int i = 0; i < kind.count; i++) {
                Plane plane = new Plane(this, PAINT[Math.floorMod(building.key() * 3 + i * 5, PAINT.length)]);
                planes.add(plane);
                if (i > 0) {
                    plane.gate = i - 1;
                    plane.park(6 + 26.0 * i);
                }
            }
        }

        /** La cuesta que hace falta para salvar lo que hay delante de una punta de la pista. */
        private double slope(Terrain terrain, City city, boolean end) {
            double most = GLIDE;
            for (double away = 20; away < 420; away += 8) {
                Vec3 at = place(end ? width + away : -away, kind.runway, 0);
                for (int side = -1; side <= 1; side++) {
                    boolean alongX = building.facing() % 2 == 0;
                    int x = (int) at.x + (alongX ? 0 : side * 10);
                    int z = (int) at.z + (alongX ? side * 10 : 0);
                    double top = terrain.groundY(x, z) + 1;
                    Building there = Grid.contains(Grid.cell(x), Grid.cell(z)) ? city.utilities().at(Road.node(Grid.cell(x), Grid.cell(z))) : null;
                    if (there != null) {
                        top = there.level() + 1 + Silhouette.height(there);
                    }
                    most = Math.max(most, (top + 7 - at.y) / (away + 30));
                }
            }
            return Math.min(STEEP, most);
        }

        /** De las medidas del solar a las del mundo, como en {@code Lot}. */
        private Vec3 place(double u, double v, double height) {
            double x = building.x() * Grid.CELL;
            double z = building.z() * Grid.CELL;
            double y = building.level() + 1 + height;
            return switch (building.facing()) {
                case 0 -> new Vec3(x + u, y, z + v);
                case 1 -> new Vec3(x + depth - v, y, z + u);
                case 2 -> new Vec3(x + u, y, z + depth - v);
                default -> new Vec3(x + v, y, z + u);
            };
        }

        Vec3 world(Vec3 local) {
            return place(mirrored ? width - local.x : local.x, local.z, local.y);
        }

        private double gate(int index) {
            return kind.gates[index] + 0.5;
        }

        /** De donde se ve venir hasta el sitio en el que aparca. */
        private Leg arrival(int gate) {
            double line = kind.runway + 0.5;
            double taxi = kind.taxi + 0.5;
            double exit = width - kind.edge - 0.5;
            double touch = 36;
            Leg leg = new Leg();
            for (double away = FAR; away > 0; away -= away > 80 ? 40 : 8) {
                // Al final planea para posarse suave.
                leg.to(touch - away, line, in * away * away / (away + 26), kind.landing);
            }
            leg.to(touch, line, 0, kind.landing);
            leg.corner(exit, line, exit, taxi, 7, kind.rolling);
            leg.corner(exit, taxi, 0, taxi, 7, kind.rolling);
            leg.corner(gate(gate), taxi, gate(gate), 0, 9, kind.rolling * 0.7);
            return leg.to(gate(gate), kind.stand, 0, 0.3).done();
        }

        /** Marcha atras, hasta quedar mirando a la salida. */
        private Leg pushback(int gate) {
            double taxi = kind.taxi + 0.5;
            Leg leg = new Leg().to(gate(gate), kind.stand, 0, 3);
            leg.corner(gate(gate), taxi, width, taxi, 9, 3);
            return leg.to(gate(gate) + 20, taxi, 0, 0.3).done();
        }

        private Leg departure(int gate) {
            double line = kind.runway + 0.5;
            double taxi = kind.taxi + 0.5;
            double from = kind.edge + 0.5;
            Leg leg = new Leg().to(gate(gate) + 20, taxi, 0, kind.rolling);
            leg.corner(from, taxi, from, line, 7, kind.rolling * 0.7);
            leg.corner(from, line, width, line, 7, kind.rolling * 0.7);
            leg.to(from + 14, line, 0, kind.lifting);
            double lift = lift();
            leg.to(lift, line, 0, kind.lifting);
            for (double away = 8; away <= FAR; away += away < 80 ? 8 : 40) {
                leg.to(lift + away, line, out * away * away / (away + 40), kind.lifting);
            }
            return leg.done();
        }

        /** Donde deja el suelo. */
        private double lift() {
            return width * 0.66;
        }

        private boolean isFree(int gate) {
            return planes.stream().noneMatch(plane -> plane.state != State.AWAY && plane.state != State.LEAVING && plane.gate == gate);
        }

        void move(double seconds) {
            planes.forEach(plane -> plane.move(seconds));
            pause -= seconds;
            if (busy != null || pause > 0) {
                return;
            }
            // Sale o llega el que mas lleva esperando.
            Plane next = planes.stream().filter(plane -> plane.wait <= 0 && (plane.state == State.PARKED || plane.state == State.AWAY && freeGate() >= 0)).min(Comparator.comparingDouble(plane -> plane.wait)).orElse(null);
            if (next != null) {
                busy = next;
                if (next.state == State.PARKED) {
                    next.start(State.PUSHED, pushback(next.gate));
                } else {
                    next.gate = freeGate();
                    next.start(State.ARRIVING, arrival(next.gate));
                    next.speed = kind.landing;
                }
            }
        }

        private int freeGate() {
            for (int i = 0; i < kind.gates.length; i++) {
                if (isFree(i)) {
                    return i;
                }
            }
            return -1;
        }

        void release(Plane plane) {
            if (busy == plane) {
                busy = null;
                pause = 5;
            }
        }
    }

    private static final class Plane {
        private final Field field;
        private final int color;
        private State state = State.AWAY;
        private int gate;
        /** Lo que le falta para moverse; por debajo de cero, lo que lleva esperando. */
        private double wait;
        @Nullable
        private Leg leg;
        private double at;
        private double speed;
        private double pitch;
        private Vec3 middle = Vec3.ZERO;
        private Vec3 way = new Vec3(1, 0, 0);

        Plane(Field field, int color) {
            this.field = field;
            this.color = color;
        }

        void start(State now, Leg along) {
            state = now;
            leg = along;
            at = 0;
            place();
        }

        void park(double seconds) {
            state = State.PARKED;
            wait = seconds;
            speed = 0;
            leg = null;
            pitch = 0;
            middle = field.world(new Vec3(field.gate(gate), 0, field.kind.stand));
            way = field.world(new Vec3(field.gate(gate), 0, 0)).subtract(middle).multiply(1, 0, 1).normalize();
        }

        private void place() {
            Vec3 back = field.world(leg.point(at - 5));
            Vec3 front = field.world(leg.point(at + 5));
            middle = field.world(leg.point(at));
            way = front.subtract(back).multiply(1, 0, 1).normalize().scale(state == State.PUSHED ? -1 : 1);
        }

        void move(double seconds) {
            wait -= seconds;
            if (leg == null) {
                return;
            }
            double cap = leg.cap(at);
            double gain = state == State.LEAVING && at > leg.end() - FAR - field.width ? 4.2 : 1.6;
            speed = Math.min(cap, speed + gain * seconds);
            if (state == State.LEAVING && isLinedUp() && wait > 0) {
                speed = 0; // un momento en la cabecera, antes de acelerar
            }
            boolean before = isLinedUp();
            at += speed * seconds;
            if (state == State.LEAVING && !before && isLinedUp()) {
                wait = 3;
            }
            Vec3 now = leg.point(at);
            double climb = leg.point(at + 6).y - leg.point(at - 6).y;
            // Subiendo levanta el morro, y al posarse tambien un poco.
            double wanted = climb > 0.05 ? 0.8 * climb / 12 : now.y > 0.05 ? Math.max(-0.03, 0.09 - now.y * 0.004) : 0;
            pitch += (wanted - pitch) * Math.min(1, seconds * 2.5);
            place();
            if (state == State.LEAVING && now.x > field.width) {
                field.release(this);
            }
            if (at >= leg.end() - 0.2) {
                switch (state) {
                    case ARRIVING -> {
                        park(38 + 17.0 * gate);
                        field.release(this);
                    }
                    case PUSHED -> {
                        speed = 0;
                        start(State.LEAVING, field.departure(gate));
                    }
                    default -> {
                        state = State.AWAY;
                        leg = null;
                        wait = 14;
                        field.release(this);
                    }
                }
            }
        }

        private boolean isLinedUp() {
            return leg.point(at).z > field.kind.runway && leg.point(at).x > field.kind.edge + 8;
        }

        boolean isThere() {
            return state != State.AWAY;
        }
    }

    private List<Field> fields = List.of();
    /** Los que estan en obras. */
    private IntPredicate rising = key -> false;

    void deploy(City city, Terrain terrain, IntPredicate underWay) {
        rising = underWay;
        List<Field> now = new ArrayList<>();
        for (Building building : city.utilities().buildings()) {
            if (Airport.isOpen(city, building)) {
                now.add(fields.stream().filter(field -> field.building.equals(building)).findFirst().orElseGet(() -> new Field(terrain, city, building)));
            }
        }
        fields = now;
    }

    void move(double seconds) {
        for (Field field : fields) {
            if (!rising.test(field.building.key())) {
                field.move(seconds);
            }
        }
    }

    /** Donde esta cada uno de los que se ven. */
    List<Vec3> places() {
        return fields.stream().flatMap(field -> field.planes.stream()).filter(Plane::isThere).map(plane -> plane.middle).toList();
    }

    /** Lo que ruge el que despega o aterriza mas cerca de un punto, de 0 a 1. */
    double roar(double x, double z, double reach) {
        double most = 0;
        for (Field field : fields) {
            for (Plane plane : field.planes) {
                if (plane.isThere() && plane.speed > 14) {
                    most = Math.max(most, (plane.state == State.LEAVING ? 1 : 0.6) * (1 - plane.middle.distanceTo(new Vec3(x, plane.middle.y * 0.4, z)) / reach));
                }
            }
        }
        return most;
    }

    void draw(VertexConsumer out, Vec3 eye) {
        for (Field field : fields) {
            if (rising.test(field.building.key())) {
                continue;
            }
            for (Plane plane : field.planes) {
                if (plane.isThere()) {
                    Vehicle.plane(out, plane.middle.subtract(eye), plane.way, plane.pitch, field.kind == Kind.JET, plane.color, plane.state != State.PARKED, plane.middle.y - field.building.level() - 1 < 40);
                }
            }
        }
    }

    void drawLights(VertexConsumer out, Vec3 eye, float night) {
        for (Field field : fields) {
            if (rising.test(field.building.key())) {
                continue;
            }
            for (Plane plane : field.planes) {
                if (plane.isThere() && plane.state != State.PARKED && plane.middle.y < field.building.level() + 6) {
                    Vehicle.lights(out, plane.middle.subtract(eye).add(0, 0.5, 0), plane.way, plane.pitch, field.kind == Kind.JET ? 13 : 8, night, true);
                }
            }
        }
    }
}
