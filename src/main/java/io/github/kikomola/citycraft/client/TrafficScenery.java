package io.github.kikomola.citycraft.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import javax.annotation.Nullable;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import org.joml.Matrix4f;

import io.github.kikomola.citycraft.core.BusLine;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Coverage;
import io.github.kikomola.citycraft.core.Crossing;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.Lanes;
import io.github.kikomola.citycraft.core.MapColors;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.Service;
import io.github.kikomola.citycraft.core.Speed;
import io.github.kikomola.citycraft.core.Traffic;
import io.github.kikomola.citycraft.core.Trams;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.phys.Vec3;

/**
 * La gente que se ve: coches y algun aldeano, solo cerca de la camara. No son nadie en concreto: salen donde hay trafico y
 * siguen por donde mas va.
 */
final class TrafficScenery implements AutoCloseable {
    private static final int MOST_CARS = 220;
    private static final int MOST_WALKERS = 24;
    /** Lo mas lejos que esta la camara para que se vean aldeanos. */
    private static final double WALKERS_FROM = 150;
    /** Cada cuantos ticks se puede volver a calcular el reparto. */
    private static final int PATIENCE = 60;
    /** Bloques por segundo de un coche en una calle, y de alguien a pie. */
    private static final double DRIVE = 9;
    private static final double WALK = 1.6;
    /** Sitio que ocupa un coche en su carril, con su distancia. */
    private static final double GAP = 1.8;
    /** Los segundos que aguanta parado un coche antes de quitarse: mas de lo que dura un semaforo. */
    private static final double PATIENCE_STUCK = 14;
    /** Lo que duran el verde, el ambar y el rojo para todos. */
    private static final double GREEN = 6;
    private static final double AMBER = 1.4;
    private static final double CLEAR = 0.8;
    /** Donde se para un coche, desde el borde del cruce. */
    private static final double LINE = 3.2;

    private final ClientCity city;
    private final RandomSource random = RandomSource.create();
    private final List<Car> cars = new ArrayList<>();
    private final List<Bus> buses = new ArrayList<>();
    private final List<Walker> walkers = new ArrayList<>();
    private final Trains trains = new Trains();
    private final Ships ships = new Ships();
    private final Planes planes = new Planes();
    /** El tiempo que llevan meciendose los barcos. */
    private double tide;
    private Traffic traffic = Traffic.NONE;
    private boolean stale = true;
    private int waited = PATIENCE;
    @Nullable
    private CompletableFuture<Traffic> pending;
    private List<Way> ways = List.of();
    /** Las calles cercanas con carril bici, y las peatonales. */
    private List<Road> lanes = List.of();
    private List<Road> walks = List.of();
    /** Los cruces cercanos con semaforos. */
    private int[] lit = {};
    /** Y los que tienen senales. */
    private int[] signed = {};
    /** Los vehiculos de los servicios que hay. */
    private List<Vehicle> duty = List.of();
    private double wantedCars;
    /** El reloj de los tranvias, que se para con la ciudad, y donde estan ahora. */
    private double tramClock;
    private List<List<Trams.Module>> trams = List.of();
    private int ticks;
    private long lastFrame = Util.getMillis();
    /** La vista de trafico. */
    @Nullable
    private TiledMesh layer;

    /** Un sentido de un tramo cercano con lo que atrae. */
    private record Way(Road road, boolean forward, double weight) {
    }

    TrafficScenery(ClientCity city) {
        this.city = city;
    }

    Traffic traffic() {
        return traffic;
    }

    /** Los segundos que lleva en marcha la ciudad, que se paran con ella. */
    double clock() {
        return tramClock;
    }

    /** Avisa de que la ciudad ha cambiado y de que alguien esta esperando a verlo. */
    void hurry() {
        stale = true;
        waited = PATIENCE;
    }

    /** Avisa de que la ciudad ha cambiado. */
    void refresh() {
        stale = true;
        duty = Arrays.stream(Service.values()).filter(service -> city.landscape().coverage().given(service) > 0).map(TrafficScenery::vehicle)
                .filter(Objects::nonNull).distinct().toList();
    }

    private static int paint(Vehicle kind, RandomSource random) {
        return switch (kind) {
            case GARBAGE -> 0x3F9A52;
            case POLICE, AMBULANCE -> 0xE8ECEF;
            case HEARSE -> 0x1E2126;
            case SCHOOL_BUS -> 0xF0B428;
            case FIRE_ENGINE -> 0xC4281E;
            default -> Vehicle.paint(random.nextInt(1000));
        };
    }

    /** El que lleva un servicio por las calles. */
    @Nullable
    private static Vehicle vehicle(Service service) {
        return switch (service) {
            case GARBAGE -> Vehicle.GARBAGE;
            case POLICE -> Vehicle.POLICE;
            case HEALTH -> Vehicle.AMBULANCE;
            case BURIAL -> Vehicle.HEARSE;
            case NURSERY, PRIMARY, SECONDARY, UNIVERSITY -> Vehicle.SCHOOL_BUS;
            case FIRE -> Vehicle.FIRE_ENGINE;
            case LEISURE -> null;
        };
    }

    // --- Al paso del juego ---

    void tick(ClientLevel level) {
        waited++;
        if (pending != null && pending.isDone()) {
            Trams before = traffic.trams();
            traffic = pending.isCompletedExceptionally() ? Traffic.NONE : pending.join();
            pending = null;
            ticks = 0;
            if (before != traffic.trams()) {
                city.marks().rebuildAll(); // por los cambios de aguja
            }
            deploy();
            if (layer != null) {
                layer.rebuildAll();
            }
        }
        if (stale && pending == null && waited >= PATIENCE) {
            stale = false;
            waited = 0;
            City now = city.city(); // es inmutable: se puede calcular aparte sin que nadie la toque
            Coverage coverage = city.landscape().coverage();
            pending = CompletableFuture.supplyAsync(() -> Traffic.of(now, coverage), Util.backgroundExecutor());
        }
        if (ticks++ % 10 == 0) {
            lookAround();
        }
        RoadNetwork network = city.city().roads();
        cars.removeIf(car -> !car.isOn(network) || isFar(car));
        walkers.removeIf(walker -> !walker.isOn(network) || isFar(walker) || city.camera().distance() > WALKERS_FROM * 1.2);
        if (ways.isEmpty() && walks.isEmpty()) {
            return;
        }
        if (!lanes.isEmpty() && cars.size() < MOST_CARS && random.nextInt(3) == 0 && cars.stream().filter(car -> car.kind == Vehicle.BIKE).count() < Math.min(2 + lanes.size() / 2, traffic.cyclists() / 3 + 1)) {
            Bike bike = new Bike(lanes.get(random.nextInt(lanes.size())), random.nextBoolean(), random.nextDouble());
            bike.plan(network);
            cars.add(bike);
        }
        for (int i = 0; i < 4 && cars.size() < Math.min(MOST_CARS, wantedCars); i++) {
            Way way = pick(false);
            if (way != null) {
                Car car = new Car(way.road, way.forward, random.nextDouble());
                car.plan(network);
                // En el carril de al lado si puede haber otro.
                if (cars.stream().noneMatch(other -> other.position().distanceToSqr(car.position()) < (other.road == car.road && other.side != car.side ? 4 : 40))) {
                    cars.add(car);
                }
            }
        }
        if (walkers.size() < Math.min(MOST_WALKERS, city.city().population() / 6) && city.camera().distance() < WALKERS_FROM && random.nextInt(4) == 0) {
            Way way = pick(true);
            if (way != null) {
                Walker walker = new Walker(level, way.road, random.nextBoolean());
                walker.plan(network);
                walkers.add(walker);
            }
        }
        double step = city.speed() == Speed.PAUSED ? 0 : 1;
        walkers.forEach(walker -> walker.tick(step));
    }

    /** Lo que se oyen los aviones desde un punto, de 0 a 1. */
    double roar(double x, double z, double reach) {
        return planes.roar(x, z, reach);
    }

    /** Pone en marcha los autobuses que falten y retira los que sobren. Los de una linea que sigue igual no se tocan. */
    private void deploy() {
        trains.deploy(city.city());
        ships.deploy(city.city(), city.terrain());
        planes.deploy(city.city(), city.terrain(), city.sites()::isRising);
        List<BusLine> lines = city.city().lines();
        buses.removeIf(bus -> bus.line >= traffic.lines().size() || bus.line >= lines.size() || !bus.route.equals(traffic.lines().get(bus.line).route()));
        for (int line = 0; line < Math.min(lines.size(), traffic.lines().size()); line++) {
            Traffic.Route route = traffic.lines().get(line).route();
            int index = line;
            int count = route == null ? 0 : Math.min(lines.get(line).buses(), Math.max(1, route.legs().size() / 4));
            int paint = BusTool.color(city.city(), line);
            if (buses.stream().filter(bus -> bus.line == index).count() != count || buses.stream().anyMatch(bus -> bus.line == index && ((Car) bus).color != paint)) {
                buses.removeIf(bus -> bus.line == index);
            }
            if (route == null || buses.stream().anyMatch(bus -> bus.line == index)) {
                continue;
            }
            for (int i = 0; i < count; i++) {
                Bus bus = new Bus(line, route, route.legs().size() * i / count);
                bus.plan(city.city().roads());
                buses.add(bus);
            }
        }
    }

    private double reach() {
        return 60 + city.camera().distance() * 0.8;
    }

    private boolean isFar(Mover mover) {
        return Math.hypot(mover.road.worldX(0.5) - city.camera().x(), mover.road.worldZ(0.5) - city.camera().z()) > reach() * 1.15;
    }

    private void lookAround() {
        List<Way> near = new ArrayList<>();
        wantedCars = 0;
        double reach = reach();
        List<Road> cycled = new ArrayList<>();
        List<Road> walked = new ArrayList<>();
        for (Road road : city.city().roads().roads()) {
            if (Math.hypot(road.worldX(0.5) - city.camera().x(), road.worldZ(0.5) - city.camera().z()) > reach) {
                continue;
            }
            if (road.type().extra == RoadType.Extra.BIKE && traffic.cyclists() > 0) {
                cycled.add(road);
            } else if (road.type() == RoadType.PEDESTRIAN && !road.isOver() && !road.isUnder()) {
                walked.add(road);
            }
            for (boolean forward : new boolean[] {true, false}) {
                if (traffic.load(road, forward) > 0) {
                    double weight = (0.05 + 0.5 * Math.min(1.1, traffic.fullness(road, forward))) * road.type().lanes().length * road.length() / 8;
                    near.add(new Way(road, forward, weight));
                    wantedCars += weight;
                }
            }
        }
        ways = near;
        lanes = cycled;
        walks = walked;
        signed = city.city().roads().crossedAnew(RoadNetwork.EMPTY).stream().mapToInt(Integer::intValue)
                .filter(node -> Math.hypot(Grid.center(Road.nodeX(node)) - city.camera().x(), Grid.center(Road.nodeZ(node)) - city.camera().z()) < reach).toArray();
        lit = city.city().roads().roads().stream().flatMapToInt(road -> IntStream.of(road.start(), road.end())).distinct()
                .filter(node -> city.city().roads().hasLights(node) && Math.hypot(Grid.center(Road.nodeX(node)) - city.camera().x(), Grid.center(Road.nodeZ(node)) - city.camera().z()) < reach).toArray();
    }

    @Nullable
    private Way pick(boolean onFoot) {
        if (onFoot && !walks.isEmpty() && random.nextInt(3) > 0) {
            return new Way(walks.get(random.nextInt(walks.size())), true, 0); // donde mas gente pasea
        }
        double roll = random.nextDouble() * wantedCars;
        for (Way way : ways) {
            roll -= way.weight;
            if (roll <= 0) {
                return onFoot && (!way.road.type().street || way.road.isOver() || way.road.isUnder()) ? null : way;
            }
        }
        return null;
    }

    // --- Quien se mueve ---

    private class Car extends Mover {
        final Vehicle kind;
        private final int color;
        double speed;
        /** Lo que lleva parado, en segundos. */
        double stuck;
        /** El ultimo cruce en el que se ha parado por un stop. */
        int halted = -1;

        Car(Road road, boolean forward, double done) {
            this(road, forward, done, dice());
        }

        private Car(Road road, boolean forward, double done, Vehicle kind) {
            this(road, forward, done, kind, paint(kind, random));
        }

        Car(Road road, boolean forward, double done, Vehicle kind, int color) {
            super(road, forward, done);
            this.kind = kind;
            this.color = color;
            double[] lanes = road.type().lanes(forward != road.reversed());
            side = lanes[random.nextInt(lanes.length)];
        }

        @Override
        void choose(RoadNetwork network) {
            next = null;
            double total = 0;
            boolean crossing = isCrossing(network, node());
            int arm = Lanes.arm(road, node());
            int mine = lane();
            // En un cruce solo se va a donde lleva el carril; si no lleva a ninguno, como si diera igual.
            boolean strict = crossing && network.links(node()).stream().anyMatch(link -> Lanes.fromArm(link) == arm && Lanes.fromLane(link) == mine && traffic.turning(road, forward, Lanes.toArm(link)) > 0);
            for (Road other : network.at(node())) {
                boolean ahead = (other.start() == node());
                int to = Lanes.arm(other, node());
                int load = !Traffic.allows(other, ahead) || !Traffic.turns(network, road, forward, other, ahead) || strict && network.links(node()).stream().noneMatch(link -> Lanes.fromArm(link) == arm && Lanes.fromLane(link) == mine && Lanes.toArm(link) == to) ? 0
                        : crossing ? traffic.turning(road, forward, to) : traffic.load(other, ahead);
                total += load;
                if (load > 0 && random.nextDouble() * total < load) {
                    next = other;
                    nextForward = ahead;
                }
            }
            if (next != null) {
                nextSide = lane(network);
            }
        }

        /** Sigue por su carril si puede; al girar, coge el de su lado. */
        private double lane(RoadNetwork network) {
            double[] lanes = next.type().lanes(nextForward != next.reversed());
            if (isCrossing(network, node())) {
                int arm = Lanes.arm(road, node());
                int to = Lanes.arm(next, node());
                int[] open = network.links(node()).stream().filter(link -> Lanes.fromArm(link) == arm && Lanes.fromLane(link) == lane() && Lanes.toArm(link) == to).mapToInt(Lanes::toLane).toArray();
                if (open.length > 0) {
                    return lanes[Math.min(lanes.length - 1, open[random.nextInt(open.length)])];
                }
            }
            if (next.type() == road.type() && next.direction() == road.direction()) {
                return lanes.length > 1 ? settle(network, lanes) : lanes[0];
            }
            boolean toHighway = next.type().isHighway();
            return lanes[toHighway ? lanes.length - 1 : random.nextInt(lanes.length)];
        }

        /** El carril por el que va, de izquierda a derecha. */
        private int lane() {
            double[] lanes = road.type().lanes(forward != road.reversed());
            int best = 0;
            for (int i = 1; i < lanes.length; i++) {
                best = Math.abs(lanes[i] - side) < Math.abs(lanes[best] - side) ? i : best;
            }
            return best;
        }

        /** Antes de un cruce se cambia a un carril que lleve adonde va la gente; si el suyo ya lleva, sigue en el. */
        private double settle(RoadNetwork network, double[] lanes) {
            int end = nextForward ? next.end() : next.start();
            if (!isCrossing(network, end)) {
                return side;
            }
            int arm = Lanes.arm(next, end);
            double[] weights = new double[lanes.length];
            double total = 0;
            for (int link : network.links(end)) {
                if (Lanes.fromArm(link) == arm && Lanes.fromLane(link) < lanes.length) {
                    int going = traffic.turning(next, nextForward, Lanes.toArm(link));
                    weights[Lanes.fromLane(link)] += going;
                    total += going;
                }
            }
            if (total == 0 || weights[lane()] > 0 && random.nextInt(3) > 0) {
                return side;
            }
            double roll = random.nextDouble() * total;
            for (int i = 0; i < lanes.length; i++) {
                roll -= weights[i];
                if (roll <= 0 && weights[i] > 0) {
                    return lanes[i];
                }
            }
            return side;
        }

        void drive(double seconds, double pace, double room) {
            double full = Math.max(0, traffic.fullness(road, forward) - 0.8);
            double wanted = DRIVE * road.type().speed() * pace * (1 - 0.7 * Math.min(1, full)) * (1 - 0.5 * turning());
            wanted = Math.min(wanted, Math.max(0, room) * 2.5);
            speed += (wanted - speed) * Math.min(1, seconds * (wanted < speed ? 8 : 2));
            stuck = pace > 0 && speed < 0.3 ? stuck + seconds : 0;
        }
    }

    /** Una bici, que no sale de los carriles bici. */
    private final class Bike extends Car {
        Bike(Road road, boolean forward, double done) {
            super(road, forward, done, Vehicle.BIKE, Vehicle.paint(random.nextInt(1000)));
            side = middle(road);
        }

        private static double middle(Road road) {
            return (road.type().extraFrom + road.type().extraTo) / 2.0;
        }

        @Override
        void choose(RoadNetwork network) {
            List<Road> on = network.at(node()).stream().filter(other -> other.type().extra == RoadType.Extra.BIKE && other.key() != road.key()).toList();
            next = on.isEmpty() ? null : on.get(random.nextInt(on.size()));
            if (next != null) {
                nextForward = next.start() == node();
                nextSide = middle(next);
            }
        }

        @Override
        void drive(double seconds, double pace, double room) {
            double wanted = Math.min(4.2 * pace * (1 - 0.4 * turning()), Math.max(0, room) * 2.5);
            speed += (wanted - speed) * Math.min(1, seconds * 4);
            stuck = pace > 0 && speed < 0.3 ? stuck + seconds : 0;
        }
    }

    private Vehicle dice() {
        // De vez en cuando, uno de los servicios que hay.
        if (!duty.isEmpty() && random.nextInt(25) == 0) {
            return duty.get(random.nextInt(duty.size()));
        }
        int roll = random.nextInt(20);
        return roll == 0 ? Vehicle.TRUCK : roll < 4 ? Vehicle.VAN : Vehicle.CAR;
    }

    /** Un autobus, que sigue su vuelta y para en cada parada. */
    private final class Bus extends Car {
        private static final double WAIT = 2.5;

        private final int line;
        private final Traffic.Route route;
        /** En que tramo de la vuelta esta. */
        private int leg;
        private double waiting;

        Bus(int line, Traffic.Route route, int leg) {
            super(route.legs().get(leg).road(), route.legs().get(leg).forward(), 0, Vehicle.BUS, BusTool.color(city.city(), line));
            this.line = line;
            this.route = route;
            this.leg = leg - 1;
            side = road.type().busLane(forward != road.reversed());
        }

        @Override
        void choose(RoadNetwork network) {
            leg = (leg + 1) % route.legs().size();
            waiting = route.stops().contains(leg) ? WAIT : 0;
            Traffic.Leg after = route.legs().get((leg + 1) % route.legs().size());
            next = after.road();
            nextForward = after.forward();
            nextSide = next.type().busLane(nextForward != next.reversed());
        }

        @Override
        void drive(double seconds, double pace, double room) {
            if (waiting > 0) {
                waiting -= seconds * pace;
                speed = 0;
                return;
            }
            super.drive(seconds, pace, room);
            // Por su carril no le afectan los atascos.
            if (pace > 0 && road.type().extra == RoadType.Extra.BUS && room > 4) {
                speed = Math.max(speed, DRIVE * 0.9 * pace * (1 - 0.5 * turning()));
            }
        }
    }

    private final class Walker extends Mover {
        @Nullable
        private final Villager villager;
        private double before;

        Walker(ClientLevel level, Road road, boolean forward) {
            super(road, forward, random.nextDouble());
            side = road.type() == RoadType.PEDESTRIAN ? 0.8 + 1.8 * random.nextDouble() : kerb(road);
            villager = EntityType.VILLAGER.create(level);
            if (villager != null) {
                villager.setVillagerData(new VillagerData(BuiltInRegistries.VILLAGER_TYPE.getRandom(random).orElseThrow().value(),
                        BuiltInRegistries.VILLAGER_PROFESSION.getRandom(random).orElseThrow().value(), 1));
            }
        }

        private static double kerb(Road road) {
            return road.type().sidewalk - 0.6;
        }

        @Override
        void choose(RoadNetwork network) {
            List<Road> on = network.at(node()).stream().filter(other -> other.type().street && !other.isOver() && !other.isUnder() && other.key() != road.key()).toList();
            next = on.isEmpty() ? road : on.get(random.nextInt(on.size()));
            nextForward = on.isEmpty() ? !forward : next.start() == node();
            nextSide = kerb(next);
        }

        void tick(double step) {
            before = done;
            if (villager != null) {
                advance(city.city().roads(), WALK / 20 * step);
                villager.tickCount++;
                villager.walkAnimation.update((float) (0.35 * step), 0.4F);
            }
        }

        void draw(PoseStack pose, MultiBufferSource buffers, ClientLevel level, Vec3 eye, float partial) {
            if (villager == null) {
                return;
            }
            double now = done;
            done = before <= now ? before + (now - before) * partial : now;
            Vec3 at = position();
            Vec3 way = heading();
            done = now;
            float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
            villager.setPos(at);
            villager.setYRot(yaw);
            villager.yRotO = villager.yBodyRot = villager.yBodyRotO = villager.yHeadRot = villager.yHeadRotO = yaw;
            Minecraft.getInstance().getEntityRenderDispatcher().render(villager, at.x - eye.x, at.y - eye.y, at.z - eye.z, yaw, partial, pose, buffers,
                    LevelRenderer.getLightColor(level, BlockPos.containing(at.x, at.y + 1, at.z)));
        }
    }

    // --- Dibujo ---

    void draw(Vec3 eye, float partial) {
        long now = Util.getMillis();
        double seconds = Math.min(0.1, (now - lastFrame) / 1000.0);
        lastFrame = now;
        double pace = Minecraft.getInstance().isPaused() ? 0 : switch (city.speed()) {
            case PAUSED -> 0;
            case NORMAL -> 1;
            case FAST -> 1.6;
            case FASTEST -> 2.4;
        };
        tramClock += seconds * pace;
        trams = traffic.trams().at(tramClock);
        trains.move(seconds * pace);
        ships.move(seconds * pace);
        planes.move(seconds * pace);
        tide += seconds;
        drive(seconds, pace);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(RenderType.debugQuads());
        for (Car car : cars) {
            car.kind.draw(out, car.position().subtract(eye), car.heading(), car.slope(), car.color);
        }
        for (Bus bus : buses) {
            if (!isFar(bus)) {
                bus.kind.draw(out, bus.position().subtract(eye), bus.heading(), bus.slope(), ((Car) bus).color);
            }
        }
        for (List<Trams.Module> tram : trams) {
            for (int part = 0; part < tram.size(); part++) {
                Trams.Module module = tram.get(part);
                Vehicle.tram(out, new Vec3(module.x(), module.y() + 1.05, module.z()).subtract(eye), new Vec3(module.dx(), 0, module.dz()), module.slope(), part);
            }
        }
        trains.draw(out, eye);
        ships.draw(out, eye, tide);
        planes.draw(out, eye);
        shelters(out, eye);
        platforms(out, eye);
        entrances(out, eye);
        lights(out, eye, false);
        signs(out, eye);
        buffers.endBatch(RenderType.debugQuads());
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && !walkers.isEmpty()) {
            PoseStack pose = new PoseStack();
            walkers.forEach(walker -> walker.draw(pose, buffers, level, eye, partial));
            buffers.endBatch();
        }
    }

    /** Los andenes del tranvia: junto a la via en las avenidas, y en la acera en las calles. */
    private void platforms(VertexConsumer out, Vec3 eye) {
        RoadNetwork network = city.city().roads();
        city.city().stations().forEach((node, end) -> {
            double x = Grid.center(Road.nodeX(node));
            double z = Grid.center(Road.nodeZ(node));
            if (!Trams.canStop(network, node)) {
                return;
            }
            Road road = network.at(node).getFirst();
            Vec3 way = new Vec3(road.worldX(1) - road.worldX(0), 0, road.worldZ(1) - road.worldZ(0)).scale(1 / road.length());
            double along = 0;
            if (end) {
                // El tranvia se queda con la cabeza en el final: el anden va hacia donde queda el resto.
                for (Trams.Line line : traffic.trams().lines()) {
                    Trams.Leg leg = line.stops().getFirst().equals(node) ? line.legs().getFirst() : line.stops().getLast().equals(node) ? line.legs().getLast() : null;
                    if (leg != null) {
                        boolean onward = leg.road().start() == node;
                        along = 7 * (onward ? 1 : -1) * (leg.road().direction() == road.direction() ? 1 : -1);
                    }
                }
            }
            double[] sides = switch (road.type()) {
                case AVENUE_TRAM -> new double[] {-3.6, 3.6};
                case STREET_TRAM -> new double[] {-5.7, 5.7};
                default -> new double[] {road.reversed() ? -6.7 : 6.7};
            };
            double px = x + way.x * along;
            double pz = z + way.z * along;
            double y = city.landscape().standY(road, px, pz);
            for (double side : sides) {
                Vehicle.platform(out, new Vec3(px - way.z * side, y, pz + way.x * side).subtract(eye), way, end ? 6 : 8, end);
            }
        });
    }

    /** Una boca de metro. @param way hacia donde baja su escalera */
    private record Entrance(Vec3 at, Vec3 way) {
    }

    private List<Entrance> mouths = List.of();
    @Nullable
    private Landscape mouthsOf;
    private Set<Integer> mouthsFor = Set.of();

    /** Las bocas del metro, una en cada acera. */
    private void entrances(VertexConsumer out, Vec3 eye) {
        Set<Integer> stations = city.city().metro().stations();
        if (mouthsOf != city.landscape() || !mouthsFor.equals(stations)) {
            mouthsOf = city.landscape();
            mouthsFor = stations;
            mouths = new ArrayList<>();
            stations.forEach(this::placeEntrances);
        }
        for (Entrance mouth : mouths) {
            if (Math.hypot(mouth.at.x - city.camera().x(), mouth.at.z - city.camera().z()) < reach() * 1.4) {
                Vehicle.entrance(out, mouth.at.subtract(eye), mouth.way);
            }
        }
    }

    /** Lo mas lejos de una estacion que va su boca, en bloques, y lo que ocupa a lo largo. */
    private static final int MOUTH_REACH = 22;
    private static final double MOUTH_HALF = 1.9;

    /** Busca sitio en las dos aceras de la calle: en un cruce, apartado de el. */
    private void placeEntrances(int node) {
        RoadNetwork network = city.city().roads();
        for (int side = -1; side <= 1; side += 2) {
            Entrance best = null;
            for (int along = 0; along <= MOUTH_REACH && best == null; along++) {
                for (Road road : network.at(node)) {
                    if (!road.type().street || !road.type().hasCars() && along == 0 && network.at(node).size() > 2) {
                        continue;
                    }
                    Vec3 way = way(road, road.start() == node);
                    double off = side * (road.type().sidewalk - 0.55);
                    double x = Grid.center(Road.nodeX(node)) + way.x * along - way.z * off;
                    double z = Grid.center(Road.nodeZ(node)) + way.z * along + way.x * off;
                    if (isKerb(x, z) && isKerb(x + way.x * MOUTH_HALF, z + way.z * MOUTH_HALF) && isKerb(x - way.x * MOUTH_HALF, z - way.z * MOUTH_HALF)) {
                        best = new Entrance(new Vec3(x, city.landscape().standY(road, x, z), z), way.scale(side));
                        break;
                    }
                }
            }
            if (best != null) {
                mouths.add(best);
            }
        }
    }

    private boolean isKerb(double x, double z) {
        Landscape.Paving paving = city.landscape().column((int) Math.floor(x), (int) Math.floor(z)).paving();
        return paving == Landscape.Paving.SIDEWALK || paving == Landscape.Paving.PLAZA;
    }

    /** Si delante de un coche cruza un tranvia. */
    private boolean yields(Car car) {
        Vec3 at = car.position();
        Vec3 way = car.heading();
        double x = at.x + way.x * 6;
        double z = at.z + way.z * 6;
        for (List<Trams.Module> tram : trams) {
            for (Trams.Module module : tram) {
                if (Math.abs(module.x() - x) + Math.abs(module.z() - z) < 9 && Math.abs(module.dx() * way.z - module.dz() * way.x) > 0.5
                        && Math.hypot(module.x() - at.x, module.z() - at.z) > 4) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Los faros y las luces de los tranvias, cuando ya se ha hecho de noche sobre lo demas. */
    void drawLights(Vec3 eye, float night) {
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(RenderType.debugQuads());
        List<Car> all = new ArrayList<>(cars);
        all.addAll(buses);
        for (Car car : all) {
            if (!isFar(car) && car.kind != Vehicle.BIKE) {
                Vehicle.lights(out, car.position().subtract(eye), car.heading(), car.slope(), car.kind.length / 2, night, true);
            }
        }
        trains.drawLights(out, eye, night);
        ships.drawLights(out, eye, night);
        planes.drawLights(out, eye, night);
        lights(out, eye, true);
        for (List<Trams.Module> tram : trams) {
            for (int part = 0; part < tram.size(); part += tram.size() - 1) {
                Trams.Module module = tram.get(part);
                Vec3 way = new Vec3(module.dx(), 0, module.dz()).scale(part == 0 ? 1 : -1);
                Vehicle.lights(out, new Vec3(module.x(), module.y() + 1.05, module.z()).subtract(eye), way, 0, 3.1, night, part == 0);
            }
        }
        buffers.endBatch(RenderType.debugQuads());
    }

    /** Las marquesinas, en la acera donde se para el autobus. */
    private void shelters(VertexConsumer out, Vec3 eye) {
        RoadNetwork network = city.city().roads();
        for (int line = 0; line < traffic.lines().size(); line++) {
            Traffic.Route route = traffic.lines().get(line).route();
            if (route == null) {
                continue;
            }
            int color = BusTool.color(city.city(), line);
            for (int stop : route.stops()) {
                Traffic.Leg leg = route.legs().get(stop);
                Road road = leg.road();
                if (!road.equals(network.road(road.key()))) {
                    continue;
                }
                double sign = (leg.forward() ? 1 : -1) / road.length();
                Vec3 way = new Vec3((road.worldX(1) - road.worldX(0)) * sign, 0, (road.worldZ(1) - road.worldZ(0)) * sign);
                double side = road.type().sidewalk - 0.7;
                Vec3 at = new Vec3(road.worldX(0.5) - way.z * side, network.height(road, 0.5) + 1.05, road.worldZ(0.5) + way.x * side).subtract(eye);
                Vehicle.shelter(out, at, way, color);
            }
        }
    }

    /** La luz que ve quien llega a un cruce por una calle: 0, verde; 1, ambar; 2, roja. Se turnan las que van en cada direccion. */
    private int light(int node, Road road) {
        double half = GREEN + AMBER + CLEAR;
        double at = (tramClock + Math.floorMod(node * 31L, 97) / 97.0 * 2 * half) % (2 * half) - (road.direction() < 2 ? 0 : half);
        return at < 0 || at >= GREEN + AMBER ? 2 : at < GREEN ? 0 : 1;
    }

    /** Lo que mide un cruce desde su centro para quien llega por una calle. */
    private static double span(RoadNetwork network, int node, Road road) {
        return network.at(node).stream().filter(other -> other.direction() != road.direction()).mapToDouble(other -> other.type().crossing() * (other.isDiagonal() != road.isDiagonal() ? 1.4 : 1)).max().orElse(4);
    }

    private static Vec3 way(Road road, boolean forward) {
        double sign = (forward ? 1 : -1) / road.length();
        return new Vec3((road.worldX(1) - road.worldX(0)) * sign, 0, (road.worldZ(1) - road.worldZ(0)) * sign);
    }

    /** Los bloques que le quedan a un coche hasta un semaforo que no esta en verde. En una calle ancha, el cruce empieza varios tramos antes. */
    private double untilLight(Car car) {
        RoadNetwork network = city.city().roads();
        if (car.road.type().ring > 0) {
            return Double.MAX_VALUE;
        }
        Vec3 way = way(car.road, car.forward);
        Vec3 at = car.position();
        Road road = car.road;
        int node = car.node();
        for (int hop = 0; hop < 3; hop++) {
            if (network.hasLights(node)) {
                double away = (Grid.center(Road.nodeX(node)) - at.x) * way.x + (Grid.center(Road.nodeZ(node)) - at.z) * way.z - span(network, node, road) - LINE - car.kind.length / 2;
                int light = light(node, road);
                return light == 0 || away < (light == 1 ? 4 : -0.8) ? Double.MAX_VALUE : Math.max(0, away);
            }
            Road before = road;
            Road onward = network.at(node).stream().filter(other -> other.key() != before.key() && other.direction() == before.direction()).findFirst().orElse(null);
            if (onward == null || network.isJunction(node)) {
                break;
            }
            node = onward.start() == node ? onward.end() : onward.start();
            road = onward;
        }
        return Double.MAX_VALUE;
    }

    private static boolean isCrossing(RoadNetwork network, int node) {
        return network.at(node).size() > 2 && Lanes.isOpen(network, node);
    }

    /** A cuantos bloques de un cruce se mira si viene alguien por la via con preferencia. */
    private static final double WATCH = 24;

    /** Lo que le queda a quien llega a un ceda o a un stop hasta donde tiene que esperar. */
    private double untilSign(Car car, List<Car> all) {
        RoadNetwork network = city.city().roads();
        Vec3 way = way(car.road, car.forward);
        Road road = car.road;
        int node = car.node();
        for (int hop = 0; hop < 2; hop++) {
            Crossing.Sign sign = network.sign(node, road);
            // Quien tiene preferencia tampoco se echa encima del que ya esta cruzando.
            if (network.crossing(node).control() == Crossing.Control.SIGNS) {
                Vec3 at = car.position();
                double x = Grid.center(Road.nodeX(node));
                double z = Grid.center(Road.nodeZ(node));
                double span = span(network, node, road);
                double away = (x - at.x) * way.x + (z - at.z) * way.z - span - LINE - car.kind.length / 2;
                if (away < -0.8) {
                    return Double.MAX_VALUE;
                }
                if (sign == Crossing.Sign.STOP && car.halted != node) {
                    car.halted = away < 0.6 && car.speed < 0.4 ? node : car.halted;
                    return Math.max(0, away);
                }
                for (Car other : all) {
                    Vec3 there = other.position();
                    double dx = x - there.x;
                    double dz = z - there.z;
                    double far = Math.hypot(dx, dz);
                    // Esta cruzando, o viene por la que tiene preferencia.
                    boolean inside = far < span * 0.8 && other.road.direction() != road.direction();
                    boolean coming = sign != Crossing.Sign.PRIORITY && far < WATCH + span && other.node() == node && network.sign(node, other.road) == Crossing.Sign.PRIORITY && other.heading().x * dx + other.heading().z * dz > 0;
                    if (other != car && (inside || coming)) {
                        return Math.max(0, away);
                    }
                }
                return Double.MAX_VALUE;
            }
            Road before = road;
            Road onward = network.at(node).stream().filter(other -> other.key() != before.key() && other.direction() == before.direction()).findFirst().orElse(null);
            if (onward == null || network.isJunction(node)) {
                break;
            }
            node = onward.start() == node ? onward.end() : onward.start();
            road = onward;
        }
        return Double.MAX_VALUE;
    }

    /** Lo que le queda a quien va a entrar en una rotonda, si por ella viene alguien. */
    private double untilRing(Car car, List<Car> all) {
        if (car.next == null || car.next.type().ring == 0 || car.road.type().ring > 0) {
            return Double.MAX_VALUE;
        }
        Vec3 port = new Vec3(Grid.center(Road.nodeX(car.node())), 0, Grid.center(Road.nodeZ(car.node())));
        Vec3 way = way(car.road, car.forward);
        double away = (port.x - car.position().x) * way.x + (port.z - car.position().z) * way.z - RoadType.ROUNDABOUT_FLOWERS.asphalt - car.kind.length / 2 - 0.5;
        if (away < -0.8) {
            return Double.MAX_VALUE;
        }
        for (Car other : all) {
            if (other.road.type().ring > 0) {
                double dx = port.x - other.position().x;
                double dz = port.z - other.position().z;
                if (Math.hypot(dx, dz) < 13 && other.heading().x * dx + other.heading().z * dz > -2) {
                    return Math.max(0, away);
                }
            }
        }
        return Double.MAX_VALUE;
    }

    /** El cruce que un coche esta pasando, o -1. */
    private int meets(Car car) {
        RoadNetwork network = city.city().roads();
        int behind = car.forward ? car.road.start() : car.road.end();
        int node = isCrossing(network, car.node()) ? car.node() : isCrossing(network, behind) ? behind : -1;
        if (node < 0 || car.kind == Vehicle.BIKE) {
            return -1;
        }
        Vec3 at = car.position();
        return Math.hypot(at.x - Grid.center(Road.nodeX(node)), at.z - Grid.center(Road.nodeZ(node))) < span(network, node, car.road) + LINE ? node : -1;
    }

    /** Lo que se adelanta al mirar si dos coches van a chocar, en segundos, y a que distancia lo hacen. */
    private static final double[] SOON = {0.25, 0.5, 0.8, 1.15};
    private static final double TOUCH = 3.1;

    /** En un cruce, quien gira deja pasar a quien sigue recto, y si no, pasa el que lleva mas hecho. */
    private double untilClash(Car car, Map<Integer, List<Car>> meeting) {
        int node = meets(car);
        List<Car> here = node < 0 ? List.of() : meeting.getOrDefault(node, List.of());
        for (Car other : here) {
            if (other == car || other.road == car.road && other.forward == car.forward || first(car, other)) {
                continue;
            }
            for (double soon : SOON) {
                Vec3 mine = car.ahead(Math.max(car.speed, 4) * soon + car.kind.length * 0.3);
                Vec3 there = other.ahead(other.speed * soon);
                if (Math.abs(mine.y - there.y) < 3 && Math.hypot(mine.x - there.x, mine.z - there.z) < TOUCH + (other.kind.length - 3.6) * 0.3) {
                    return 0;
                }
            }
        }
        return Double.MAX_VALUE;
    }

    /** Si entre dos coches pasa antes el primero. */
    private static boolean first(Car car, Car other) {
        int turns = Double.compare(other.turning() > 0.3 ? 1 : 0, car.turning() > 0.3 ? 1 : 0);
        return turns != 0 ? turns > 0 : car.done != other.done ? car.done > other.done : System.identityHashCode(car) > System.identityHashCode(other);
    }

    /** Los semaforos, en la acera de quien llega. @param night solo las luces, para cuando ya es de noche */
    private void lights(VertexConsumer out, Vec3 eye, boolean night) {
        RoadNetwork network = city.city().roads();
        for (int node : lit) {
            if (!network.hasLights(node)) {
                continue;
            }
            for (Road road : network.at(node)) {
                boolean forward = road.end() == node;
                if (!Traffic.allows(road, forward)) {
                    continue;
                }
                Vec3 way = way(road, forward);
                double back = span(network, node, road) + LINE - 0.4;
                double side = road.type().sidewalk - 0.6;
                double x = Grid.center(Road.nodeX(node)) - way.x * back - way.z * side;
                double z = Grid.center(Road.nodeZ(node)) - way.z * back + way.x * side;
                Vec3 at = new Vec3(x, city.landscape().standY(road, x, z), z).subtract(eye);
                if (night) {
                    Vehicle.trafficLamp(out, at, way, light(node, road));
                } else {
                    Vehicle.trafficLight(out, at, way, light(node, road));
                }
            }
        }
    }

    /** Las senales de los cruces cercanos, en la acera de quien llega. */
    private void signs(VertexConsumer out, Vec3 eye) {
        RoadNetwork network = city.city().roads();
        for (int node : signed) {
            for (Road road : network.at(node)) {
                boolean forward = road.end() == node;
                if (network.crossing(node).control() != Crossing.Control.SIGNS || !Traffic.allows(road, forward) || !road.type().hasCars()) {
                    continue;
                }
                Vec3 way = way(road, forward);
                double back = span(network, node, road) + LINE - 0.4;
                double side = Math.max(road.type().sidewalk - 0.6, road.type().asphalt + 0.4);
                double x = Grid.center(Road.nodeX(node)) - way.x * back - way.z * side;
                double z = Grid.center(Road.nodeZ(node)) - way.z * back + way.x * side;
                Vehicle.sign(out, new Vec3(x, city.landscape().standY(road, x, z), z).subtract(eye), way, network.sign(node, road));
            }
        }
    }

    /** Mueve los coches sin que se suban unos a otros. */
    private void drive(double seconds, double pace) {
        Map<Long, List<Car>> lanes = new HashMap<>();
        List<Car> all = new ArrayList<>(cars);
        all.addAll(buses);
        for (Car car : all) {
            lanes.computeIfAbsent(lane(car.road, car.forward, car.side), key -> new ArrayList<>()).add(car);
        }
        lanes.values().forEach(lane -> lane.sort(Comparator.comparingDouble(car -> car.done)));
        Map<Integer, List<Car>> meeting = new HashMap<>();
        for (Car car : all) {
            int node = meets(car);
            if (node >= 0) {
                meeting.computeIfAbsent(node, key -> new ArrayList<>()).add(car);
            }
        }
        for (List<Car> lane : lanes.values()) {
            for (int i = 0; i < lane.size(); i++) {
                Car car = lane.get(i);
                Car ahead = i + 1 < lane.size() ? lane.get(i + 1) : null;
                double away = ahead == null ? Double.MAX_VALUE : (ahead.done - car.done) * car.length();
                if (ahead == null && car.next != null) {
                    List<Car> onward = lanes.get(lane(car.next, car.nextForward, car.nextSide));
                    if (onward != null && onward.getFirst() != car) {
                        ahead = onward.getFirst();
                        away = (1 - car.done) * car.length() + ahead.done * ahead.length();
                    }
                }
                double room = !trams.isEmpty() && yields(car) ? 0 : ahead == null ? Double.MAX_VALUE : away - (car.kind.length + ahead.kind.length) / 2 - GAP;
                car.drive(seconds, pace, Math.min(room, Math.min(untilLight(car), Math.min(untilSign(car, all), Math.min(untilRing(car, all), untilClash(car, meeting))))));
            }
        }
        RoadNetwork network = city.city().roads();
        buses.removeIf(bus -> !bus.isOn(network) || !bus.advance(network, bus.speed * seconds));
        cars.removeIf(car -> car.stuck > PATIENCE_STUCK || !car.isOn(network) || !car.advance(network, car.speed * seconds));
    }

    private static long lane(Road road, boolean forward, double side) {
        return (long) road.key() << 8 | (long) (side * 2 + 40) << 1 | (forward ? 1 : 0);
    }

    // --- Vista ---

    void drawLayer(Vec3 eye, Matrix4f modelView, Matrix4f projection) {
        if (layer == null) {
            layer = new TiledMesh(this::paint);
        }
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        layer.draw(new Matrix4f(modelView).scale(0.998F).translate((float) -eye.x, (float) -eye.y, (float) -eye.z), projection);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    /** Cada sentido, de su color. */
    private void paint(BufferBuilder out, int tile) {
        for (Road road : city.city().roads().roads()) {
            if (TiledMesh.tileAt(road.worldX(0), road.worldZ(0)) != tile) {
                continue;
            }
            boolean both = !road.type().isOneWay();
            double edge = road.type().crossing();
            for (boolean forward : new boolean[] {true, false}) {
                if (Traffic.allows(road, forward)) {
                    double from = both ? forward ? road.type().median : -edge : -edge;
                    double to = both ? forward ? edge : -road.type().median : edge;
                    strip(out, road, from, to, color(traffic.fullness(road, forward), traffic.load(road, forward)));
                }
            }
        }
    }

    static int color(double full, int load) {
        if (load == 0) {
            return 0x60808890;
        }
        int hue = full < 0.6 ? MapColors.blend(full / 0.6, 0x3FBF6A, 0xF2D13C) : MapColors.blend(Math.min(1, (full - 0.6) / 0.6), 0xF2D13C, 0xE0352B);
        return 0xC0000000 | hue;
    }

    private void strip(BufferBuilder out, Road road, double from, double to, int color) {
        double dx = (road.worldX(1) - road.worldX(0)) / road.length();
        double dz = (road.worldZ(1) - road.worldZ(0)) / road.length();
        int parts = 4;
        for (int i = 0; i < parts; i++) {
            double t0 = (double) i / parts;
            double t1 = (double) (i + 1) / parts;
            double y0 = city.city().roads().height(road, t0) + 1.35;
            double y1 = city.city().roads().height(road, t1) + 1.35;
            corner(out, road.worldX(t0) - dz * from, y0, road.worldZ(t0) + dx * from, color);
            corner(out, road.worldX(t0) - dz * to, y0, road.worldZ(t0) + dx * to, color);
            corner(out, road.worldX(t1) - dz * to, y1, road.worldZ(t1) + dx * to, color);
            corner(out, road.worldX(t1) - dz * from, y1, road.worldZ(t1) + dx * from, color);
        }
    }

    private static void corner(VertexConsumer out, double x, double y, double z, int color) {
        out.addVertex((float) x, (float) y, (float) z).setColor(color);
    }

    @Override
    public void close() {
        if (layer != null) {
            layer.close();
        }
    }
}
