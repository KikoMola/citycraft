package io.github.kikomola.citycraft.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.kikomola.citycraft.core.Boats;
import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Metro;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.core.Waterway;
import net.minecraft.world.phys.Vec3;

/** Los barcos que se ven: los ferris, que van y vienen, y los de mercancias, que entran de fuera, descargan y siguen. */
final class Ships {
    /** Donde queda la linea de flotacion. */
    private static final double SURFACE = Terrain.WATER_Y + 0.9;
    /** Lo que ganan y pierden de velocidad cada segundo. */
    private static final double GAIN = 1.6;
    private static final double BRAKE = 2;
    /** Desde cuantos bloques de un muelle se van arrimando a el. */
    private static final double APPROACH = 32;
    /** Lo que se separa uno de un muelle en el que no para, sin contar lo que mide de ancho. */
    private static final double PASSING = 3.5;
    /** Lo que tiene que haber libre alrededor de un muelle para entrar. */
    private static final double CLEAR = 46;
    /** A cuantos bloques de un muelle ocupado se espera. */
    private static final double QUEUE = 16;
    /** Los segundos que aguanta uno detras de otro, y los que sigue despues sin mirar. */
    private static final double PATIENCE = 30;
    private static final double PUSH = 10;

    /** Los bloques que sale uno marcha atras, si no puede seguir de frente, y los que tarda en dar la vuelta. */
    private static final double ASTERN = 70;
    private static final double TURNING = 90;

    /** El color de los ferris de fuera. */
    private static final int VISITOR = 0x8C949C;
    /** Hasta cuantos bloques a cada lado se busca la orilla. */
    private static final int BANKS = 18;

    enum Kind {
        /** @param lane lo que se aparta a su derecha; @param gap lo que queda del costado al centro de su celda en el muelle */
        FERRY(16, 2.5, 11, 6, 3.4, 1.2), BARGE(24, 3, 8, 14, 3.4, 0.7), SHIP(46, 5, 9, 20, 0, 6);

        final double length;
        final double half;
        final double cruise;
        final double dwell;
        final double lane;
        final double gap;

        Kind(double length, double half, double cruise, double dwell, double lane, double gap) {
            this.length = length;
            this.half = half;
            this.cruise = cruise;
            this.dwell = dwell;
            this.lane = lane;
            this.gap = gap;
        }
    }

    /** Un muelle en un recorrido. @param at en cual de sus celdas; @param toX y toZ hacia donde queda la orilla */
    private record Mooring(int at, int key, double toX, double toZ) {
        static Mooring of(int at, Building building) {
            int sea = Boats.seaward(building);
            return new Mooring(at, building.key(), -Integer.signum(Lane.DX[sea]), -Integer.signum(Lane.DZ[sea]));
        }
    }

    /** Un muelle cualquiera: el centro de su celda de agua, y hacia donde queda la orilla. */
    private record Dock(int key, double x, double z, double toX, double toZ) {
        static Dock of(Terrain terrain, Building building) {
            Mooring mooring = Mooring.of(0, building);
            int berth = Boats.berth(terrain, building);
            return new Dock(building.key(), Grid.center(Road.nodeX(berth)), Grid.center(Road.nodeZ(berth)), mooring.toX, mooring.toZ);
        }
    }

    private static final class Lane {
        private static final int[] DX = {1, 1, 0, -1, -1, -1, 0, 1};
        private static final int[] DZ = {0, 1, 1, 1, 0, -1, -1, -1};
    }

    /** Un recorrido sin dar la vuelta: por donde se pasa a cada bloque, y donde se para. */
    private static final class Run {
        private final double[] x;
        private final double[] z;
        private final double[] at;
        private final double[] stops;
        private final int[] berths;
        /** Hacia donde queda la proa en cada muelle: a lo largo de la orilla. */
        private final Vec3[] sides;
        /** Si va marcha atras. */
        private final boolean astern;

        /** @param cells los centros, en bloques */
        Run(Terrain terrain, List<Dock> docks, List<double[]> cells, List<Mooring> moorings, Kind kind, boolean astern) {
            this.astern = astern;
            // Se quitan los dientes de ir de celda en celda, sin mover los muelles.
            boolean[] fixed = new boolean[cells.size()];
            fixed[0] = fixed[cells.size() - 1] = true;
            moorings.forEach(mooring -> fixed[mooring.at] = true);
            List<double[]> soft = cells;
            for (int round = 0; round < (kind == Kind.SHIP ? 10 : 3); round++) {
                List<double[]> next = new ArrayList<>(soft);
                for (int i = 1; i + 1 < soft.size(); i++) {
                    if (!fixed[i]) {
                        double[] a = soft.get(i - 1);
                        double[] b = soft.get(i);
                        double[] c = soft.get(i + 1);
                        next.set(i, new double[] {(a[0] + 2 * b[0] + c[0]) / 4, (a[1] + 2 * b[1] + c[1]) / 4});
                    }
                }
                soft = next;
            }
            // Y luego se redondea cada esquina.
            List<double[]> points = new ArrayList<>(List.of(soft.getFirst()));
            int[] marks = new int[moorings.size()];
            for (int i = 1; i + 1 < soft.size(); i++) {
                double[] a = soft.get(i - 1);
                double[] b = soft.get(i);
                double[] c = soft.get(i + 1);
                for (int step = 0; step <= 5; step++) {
                    double t = step / 5.0;
                    double u = 1 - t;
                    points.add(new double[] {(u * u * (a[0] + b[0]) + t * t * (b[0] + c[0])) / 2 + 2 * u * t * b[0], (u * u * (a[1] + b[1]) + t * t * (b[1] + c[1])) / 2 + 2 * u * t * b[1]});
                    for (int j = 0; j < marks.length; j++) {
                        if (step == 2 && moorings.get(j).at == i) {
                            marks[j] = points.size() - 1;
                        }
                    }
                }
            }
            points.add(soft.getLast());
            for (int j = 0; j < marks.length; j++) {
                marks[j] = moorings.get(j).at == cells.size() - 1 ? points.size() - 1 : marks[j];
            }
            int count = points.size();
            x = new double[count];
            z = new double[count];
            at = new double[count];
            for (int i = 1; i < count; i++) {
                at[i] = at[i - 1] + Math.hypot(points.get(i)[0] - points.get(i - 1)[0], points.get(i)[1] - points.get(i - 1)[1]);
            }
            double[] shift = center(terrain, points);
            for (int i = 0; i < count; i++) {
                double[] before = points.get(Math.max(0, i - 1));
                double[] after = points.get(Math.min(count - 1, i + 1));
                double length = Math.max(1e-6, Math.hypot(after[0] - before[0], after[1] - before[1]));
                double near = 0;
                double toX = 0;
                double toZ = 0;
                for (int j = 0; j < marks.length; j++) {
                    double here = Math.clamp(1 - Math.abs(at[i] - at[marks[j]]) / APPROACH, 0, 1);
                    here = here * here * (3 - 2 * here);
                    near = Math.max(near, here);
                    toX += moorings.get(j).toX * here * kind.gap;
                    toZ += moorings.get(j).toZ * here * kind.gap;
                }
                // Marcha atras se vuelve por donde se vino.
                double lane = (kind.lane * (astern ? -1 : 1) + shift[i]) * (1 - near);
                x[i] = points.get(i)[0] - (after[1] - before[1]) / length * lane + toX;
                z[i] = points.get(i)[1] + (after[0] - before[0]) / length * lane + toZ;
                for (Dock dock : docks) {
                    // Por delante de los muelles en los que no para, pasa separado.
                    double dx = x[i] - dock.x;
                    double dz = z[i] - dock.z;
                    double along = Math.abs(dx * dock.toZ + dz * dock.toX);
                    double off = PASSING + kind.half + dx * dock.toX + dz * dock.toZ;
                    if (off > 0 && off < 2 * PASSING + kind.half && along < 2 * APPROACH) {
                        double weight = Math.clamp(2 - along / APPROACH, 0, 1);
                        for (Mooring mooring : moorings) {
                            weight *= mooring.key == dock.key ? 0 : 1 - near;
                        }
                        x[i] -= dock.toX * off * weight;
                        z[i] -= dock.toZ * off * weight;
                    }
                }
            }
            stops = Arrays.stream(marks).mapToDouble(mark -> at[mark]).toArray();
            berths = moorings.stream().mapToInt(Mooring::key).toArray();
            sides = new Vec3[stops.length];
            for (int j = 0; j < sides.length; j++) {
                Vec3 side = new Vec3(moorings.get(j).toZ, 0, moorings.get(j).toX);
                Vec3 course = point(stops[j] + 12).subtract(point(stops[j] - 12)).scale(astern ? -1 : 1);
                sides[j] = course.dot(side) > -1e-6 ? side : side.scale(-1);
            }
        }

        /** Lo que hay que apartarse a la derecha en cada punto para ir por el medio del cauce. */
        private static double[] center(Terrain terrain, List<double[]> points) {
            double[] shift = new double[points.size()];
            for (int i = 0; i < shift.length; i++) {
                double[] before = points.get(Math.max(0, i - 1));
                double[] after = points.get(Math.min(shift.length - 1, i + 1));
                double length = Math.max(1e-6, Math.hypot(after[0] - before[0], after[1] - before[1]));
                double[] free = new double[2];
                for (int side = 0; side < 2; side++) {
                    double sign = side == 0 ? 1 : -1;
                    while (free[side] < BANKS && terrain.isWater((int) Math.floor(points.get(i)[0] - (after[1] - before[1]) / length * sign * free[side]), (int) Math.floor(points.get(i)[1] + (after[0] - before[0]) / length * sign * free[side]))) {
                        free[side]++;
                    }
                }
                shift[i] = (free[0] - free[1]) / 2;
            }
            // Sin tirones de un punto al siguiente.
            for (int round = 0; round < 12; round++) {
                double[] soft = shift.clone();
                for (int i = 1; i + 1 < shift.length; i++) {
                    soft[i] = (shift[i - 1] + 2 * shift[i] + shift[i + 1]) / 4;
                }
                shift = soft;
            }
            return shift;
        }

        Vec3 point(double blocks) {
            int i = Arrays.binarySearch(at, Math.clamp(blocks, 0, end()));
            i = i >= 0 ? Math.min(i, at.length - 2) : Math.clamp(-i - 2, 0, at.length - 2);
            double t = at[i + 1] == at[i] ? 0 : (blocks - at[i]) / (at[i + 1] - at[i]);
            return new Vec3(x[i] + (x[i + 1] - x[i]) * t, SURFACE, z[i] + (z[i + 1] - z[i]) * t);
        }

        double end() {
            return at[at.length - 1];
        }
    }

    /** Lo que hacen sin parar unos cuantos barcos. @param source de donde sale, para saber si ha cambiado */
    private record Service(Object source, Kind kind, int count, int color, List<Run> runs) {
        double length() {
            return runs.stream().mapToDouble(Run::end).sum();
        }
    }

    private static final class Ship {
        private final Service service;
        /** Quien pasa antes si van a la par. */
        private final int order;
        /** Cambia en cada viaje, para que no lleve siempre lo mismo. */
        private int trip;
        private int run;
        /** El muelle al que va, o cuantos hay si ya no le queda ninguno. */
        private int next;
        private double at;
        private double speed;
        private double wait;
        private double waited;
        private Vec3 middle = Vec3.ZERO;
        /** Hacia donde mira, y hacia donde va. */
        private Vec3 way = new Vec3(1, 0, 0);
        private Vec3 course = way;

        Ship(Service service, double from, int trip, int order) {
            this.service = service;
            this.order = order;
            this.trip = trip;
            while (run + 1 < service.runs.size() && from > run().end()) {
                from -= run().end();
                run++;
            }
            at = from;
            while (next < run().stops.length && run().stops[next] < at) {
                next++;
            }
            place();
        }

        Run run() {
            return service.runs.get(run);
        }

        private void place() {
            double reach = service.kind.length * 0.35;
            Vec3 back = run().point(at - reach);
            Vec3 front = run().point(at + reach);
            middle = run().point(at).lerp(back.lerp(front, 0.5), 0.5);
            Vec3 ahead = front.subtract(back);
            if (ahead.lengthSqr() > 1e-6) {
                course = ahead.normalize();
                way = run().astern ? turned() : course;
            }
            // Al llegar se pone a lo largo del muelle.
            double range = service.kind.length * 0.9;
            for (int i = 0; i < run().stops.length; i++) {
                double near = 1 - Math.abs(run().stops[i] - at) / range;
                if (near > 0) {
                    Vec3 turned = way.lerp(run().sides[i], near * near * (3 - 2 * near));
                    way = turned.lengthSqr() > 1e-6 ? turned.normalize() : run().sides[i];
                }
            }
        }

        /** Sale marcha atras, y cuando ya esta lejos del muelle da la vuelta poco a poco. */
        private Vec3 turned() {
            double done = Math.clamp((at - ASTERN) / TURNING, 0, 1);
            double angle = Math.PI * (1 - done * done * (3 - 2 * done));
            return new Vec3(course.x * Math.cos(angle) - course.z * Math.sin(angle), 0, course.x * Math.sin(angle) + course.z * Math.cos(angle));
        }

        /** El muelle en el que esta o al que llega, y lo que le falta, o mucho. */
        private double until(int berth) {
            if (wait > 0 && next > 0 && run().berths[next - 1] == berth) {
                return 0;
            }
            return next < run().stops.length && run().berths[next] == berth ? run().stops[next] - at : Double.MAX_VALUE;
        }

        /** Los bloques que puede avanzar sin molestar a otro. */
        double room(Ship other) {
            double room = Double.MAX_VALUE;
            if (next < run().stops.length) {
                double mine = run().stops[next] - at;
                double theirs = other.until(run().berths[next]);
                double line = service.kind.length / 2 + other.service.kind.length / 2 + QUEUE;
                if (theirs < Double.MAX_VALUE && (theirs < mine || theirs == mine && other.order < order)) {
                    room = Math.max(0, mine - line);
                }
                // Junto a un muelle no se cruzan dos: se espera a que salga el que viene de cara.
                if (mine > CLEAR && (theirs == Double.MAX_VALUE || theirs < mine) && other.middle.distanceTo(run().point(run().stops[next])) < CLEAR && course.dot(other.course) < 0.3) {
                    room = Math.min(room, mine - CLEAR);
                }
            }
            double side = course.dot(other.course);
            double ahead = other.middle.subtract(middle).dot(course);
            boolean yields = side > 0.3 && (ahead > 0.5 || ahead > -0.5 && other.order < order) || other.wait > 0 || service.kind != Kind.SHIP && other.service.kind == Kind.SHIP && side > -0.7;
            double look = speed * speed / (2 * BRAKE) + 14;
            double bow = service.kind.length / 2;
            if (!yields || other.middle.distanceTo(middle) > bow + look + other.service.kind.length) {
                return room;
            }
            for (double far = ahead > 0 && side > 0.3 ? 1 - bow : 1; far <= look; far += 3) {
                if (other.covers(run().point(at + bow + far), service.kind.half)) {
                    return Math.min(room, Math.max(0, far - 6));
                }
            }
            return room;
        }

        /** Si un punto queda encima de el, o casi. */
        private boolean covers(Vec3 point, double margin) {
            double dx = point.x - middle.x;
            double dz = point.z - middle.z;
            return Math.abs(dx * way.x + dz * way.z) < service.kind.length / 2 + 2 && Math.abs(dz * way.x - dx * way.z) < service.kind.half + margin - 0.6;
        }

        void move(double seconds, double room) {
            if (wait > 0) {
                wait -= seconds;
                return;
            }
            waited = room > 2 && waited <= PATIENCE ? 0 : waited + seconds;
            if (waited > PATIENCE + PUSH) {
                waited = 0;
            }
            double free = waited > PATIENCE ? Double.MAX_VALUE : room;
            boolean stops = next < run().stops.length;
            double left = (stops ? run().stops[next] : run().end()) - at;
            double wanted = Math.min(service.kind.cruise, Math.sqrt(2 * BRAKE * Math.max(0, Math.min(stops ? left : Double.MAX_VALUE, free))));
            speed = wanted < speed ? wanted : Math.min(wanted, speed + GAIN * seconds);
            at += Math.min(Math.max(left, 0), speed * seconds);
            if (left < 0.15) {
                if (stops) {
                    at = run().stops[next];
                    wait = service.kind.dwell;
                    speed = 0;
                    next++;
                }
                if (next >= run().stops.length && at >= run().end() - 0.15) {
                    run = (run + 1) % service.runs.size();
                    at = 0;
                    // El muelle del que sale ya esta hecho.
                    next = run().stops.length > 0 && run().stops[0] < 0.15 ? 1 : 0;
                    trip++;
                }
            }
            place();
        }
    }

    /** La pasarela de un muelle que queda lejos del agua. @param half la mitad de lo que mide */
    private record Gangway(Vec3 middle, Vec3 way, double half) {
    }

    private final List<Gangway> gangways = new ArrayList<>();
    private List<Service> services = List.of();
    private final List<Ship> ships = new ArrayList<>();
    private int launched;

    /** Pone en marcha los que falten. Los de una linea que sigue igual no se tocan. */
    void deploy(City city, Terrain terrain) {
        List<Service> now = new ArrayList<>();
        Boats boats = city.boats();
        List<Dock> docks = city.utilities().buildings().stream().filter(building -> building.kind().site == BuildingKind.Site.QUAY).sorted(Comparator.comparingInt(Building::key)).map(building -> Dock.of(terrain, building)).toList();
        for (int i = 0; i < boats.lines().size(); i++) {
            Boats.Line line = boats.lines().get(i);
            Metro.Route route = Boats.route(city.utilities(), line);
            if (route != null) {
                int color = BoatTool.color(boats, i);
                now.add(known(List.of(docks, route, line.plan().trains(), color), () -> ferry(terrain, docks, city, line, route, color)));
            }
        }
        boats.ports().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            Building port = city.utilities().building(entry.getKey());
            if (port != null && port.kind() == BuildingKind.CARGO_PORT) {
                boolean big = boats.takesShips(city.roads(), entry.getKey());
                now.add(known(List.of(docks, entry.getValue(), port.key(), big), () -> cargo(terrain, docks, port, entry.getValue(), big ? Kind.SHIP : Kind.BARGE)));
            }
        });
        for (int key : boats.calls(city.utilities())) {
            Building pier = city.utilities().building(key);
            Boats.Passage passage = boats.ports().get(key);
            now.add(known(List.of(docks, passage, key), () -> cargo(terrain, docks, pier, passage, Kind.FERRY)));
        }
        gangways.clear();
        for (Building pier : city.utilities().buildings()) {
            int berth = pier.kind() == BuildingKind.FERRY_PIER ? Boats.berth(terrain, pier) : -1;
            if (berth >= 0 && berth != Boats.berth(pier)) {
                Mooring mooring = Mooring.of(0, pier);
                // Desde el costado del ferry hasta el borde del solar.
                double from = Kind.FERRY.half + Kind.FERRY.gap + 0.2;
                double to = 1.5 * Grid.CELL + 0.5;
                Vec3 shore = new Vec3(mooring.toX, 0, mooring.toZ);
                gangways.add(new Gangway(new Vec3(Grid.center(Road.nodeX(berth)), SURFACE, Grid.center(Road.nodeZ(berth))).add(shore.scale((from + to) / 2)), shore, (to - from) / 2));
            }
        }
        services = now;
        ships.removeIf(ship -> !services.contains(ship.service));
        for (Service service : services) {
            if (ships.stream().noneMatch(ship -> ship.service == service)) {
                for (int i = 0; i < service.count; i++) {
                    ships.add(new Ship(service, service.length() * ((i + 0.35 + 0.29 * services.indexOf(service)) / service.count % 1), i, launched++));
                }
            }
        }
    }

    /** El de antes, si sale de lo mismo. */
    private Service known(Object source, Supplier<Service> make) {
        for (Service old : services) {
            if (old.source.equals(source)) {
                return old;
            }
        }
        Service fresh = make.get();
        return new Service(source, fresh.kind, fresh.count, fresh.color, fresh.runs);
    }

    private static double[] center(int cell) {
        return new double[] {Grid.center(Road.nodeX(cell)), Grid.center(Road.nodeZ(cell))};
    }

    private static Service ferry(Terrain terrain, List<Dock> docks, City city, Boats.Line line, Metro.Route route, int color) {
        List<double[]> cells = new ArrayList<>(route.cells().stream().map(Ships::center).toList());
        List<Mooring> moorings = new ArrayList<>();
        for (int stop : route.stops()) {
            // Dos muelles pueden compartir celda de agua: da igual cual de ellos sea.
            Building pier = line.plan().stops().stream().map(city.utilities()::building).filter(building -> building != null && building.kind() == BuildingKind.FERRY_PIER && Boats.berth(terrain, building) == route.cells().get(stop)).findFirst().orElseThrow();
            moorings.add(Mooring.of(stop, pier));
        }
        List<Run> runs = new ArrayList<>(runs(terrain, docks, cells, moorings));
        runs.addAll(runs(terrain, docks, cells.reversed(), moorings.reversed().stream().map(mooring -> new Mooring(cells.size() - 1 - mooring.at, mooring.key, mooring.toX, mooring.toZ)).toList()));
        return new Service(route, Kind.FERRY, line.plan().trains(), color, runs);
    }

    /** Parte un recorrido en los muelles de los que se sale hacia otro lado: un ferry tiene dos proas. */
    private static List<Run> runs(Terrain terrain, List<Dock> docks, List<double[]> cells, List<Mooring> moorings) {
        List<Run> runs = new ArrayList<>();
        int from = 0;
        for (int i = 1; i < moorings.size(); i++) {
            int at = moorings.get(i).at;
            if (at == cells.size() - 1 || turns(cells.get(at - 1), cells.get(at), cells.get(at + 1))) {
                int start = moorings.get(from).at;
                runs.add(new Run(terrain, docks, cells.subList(start, at + 1), moorings.subList(from, i + 1).stream().map(mooring -> new Mooring(mooring.at - start, mooring.key, mooring.toX, mooring.toZ)).toList(), Kind.FERRY, false));
                from = i;
            }
        }
        return runs;
    }

    /** Si en una esquina hay que girar mas de 45 grados. */
    private static boolean turns(double[] a, double[] b, double[] c) {
        double dot = (b[0] - a[0]) * (c[0] - b[0]) + (b[1] - a[1]) * (c[1] - b[1]);
        return dot < 0.7 * Math.hypot(b[0] - a[0], b[1] - a[1]) * Math.hypot(c[0] - b[0], c[1] - b[1]);
    }

    /** Desde fuera hasta un puerto o un muelle, y otra vez fuera. */
    private static Service cargo(Terrain terrain, List<Dock> docks, Building port, Boats.Passage passage, Kind kind) {
        Waterway water = terrain.waterway();
        List<double[]> in = new ArrayList<>(outside(water, passage.in().getFirst(), passage.big()).reversed());
        passage.in().forEach(cell -> in.add(center(cell)));
        Mooring arrived = Mooring.of(in.size() - 1, port);
        boolean through = !passage.out().equals(passage.in().reversed());
        List<double[]> out = new ArrayList<>(passage.out().stream().map(Ships::center).toList());
        out.addAll(outside(water, passage.out().getLast(), passage.big()));
        if (!through) {
            return new Service(port, kind, 1, kind == Kind.FERRY ? VISITOR : port.key(), List.of(new Run(terrain, docks, in, List.of(arrived), kind, false), new Run(terrain, docks, out, List.of(Mooring.of(0, port)), kind, true)));
        }
        in.addAll(out.subList(1, out.size()));
        return new Service(port, kind, kind == Kind.SHIP ? 2 : kind == Kind.BARGE ? 3 : 1, kind == Kind.FERRY ? VISITOR : port.key(), List.of(new Run(terrain, docks, in, List.of(arrived), kind, false)));
    }

    private static List<double[]> outside(Waterway water, int exit, boolean big) {
        return water.beyond(exit, big).stream().map(cell -> new double[] {Grid.center(cell[0]), Grid.center(cell[1])}).toList();
    }

    /** @param seconds los que han pasado para la ciudad */
    void move(double seconds) {
        for (Ship ship : ships) {
            double room = Double.MAX_VALUE;
            for (Ship other : ships) {
                if (other != ship) {
                    room = Math.min(room, ship.room(other));
                }
            }
            ship.move(seconds, room);
        }
    }

    /** Donde esta cada uno, y si es de los de mercancias. */
    List<Vec3> places() {
        return ships.stream().map(ship -> ship.middle).toList();
    }

    void draw(VertexConsumer out, Vec3 eye, double clock) {
        gangways.forEach(gangway -> Vehicle.gangway(out, gangway.middle.subtract(eye), gangway.way, gangway.half));
        ships.stream().sorted(Comparator.comparingDouble(ship -> -ship.middle.distanceToSqr(eye))).forEach(ship -> {
            Vec3 at = ship.middle.subtract(eye).add(0, 0.07 * Math.sin(clock * 1.3 + ship.trip), 0);
            switch (ship.service.kind) {
                case FERRY -> Vehicle.ferry(out, at, ship.way, ship.service.color, ship.speed > 2);
                case BARGE -> Vehicle.barge(out, at, ship.way, ship.service.color + ship.trip, ship.speed > 2);
                case SHIP -> Vehicle.ship(out, at, ship.way, ship.service.color + ship.trip, ship.speed > 2);
            }
        });
    }

    void drawLights(VertexConsumer out, Vec3 eye, float night) {
        for (Ship ship : ships) {
            Vehicle.lights(out, ship.middle.subtract(eye).add(0, 0.6, 0), ship.way, 0, ship.service.kind.length / 2, night, true);
        }
    }
}
