package io.github.kikomola.citycraft.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.MapColors;
import io.github.kikomola.citycraft.core.Utilities;
import io.github.kikomola.citycraft.world.Rise;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Las obras. Son de este cliente y no se guardan: al entrar en una ciudad, todo lo que hay esta terminado. Para la simulacion
 * un edificio cuenta desde el primer dia, salvo que en una casa no vive nadie hasta que se acaba.
 */
public final class Sites {
    /** Las que se ven a la vez, como mucho. Lo demas sale hecho. */
    private static final int MOST = 48;
    /** Cada cuantos escalones se rehacen las sombras, que cuesta mas. */
    private static final int SHADE = 4;
    private static final int YELLOW = 0xF2B51D;
    private static final int DARK = 0x3B4048;
    private static final int GREY = 0x8E959C;

    private static final class Site {
        final Rise rise;
        final double seconds;
        double done;
        int step;
        Rise.Stage stage;

        Site(Rise rise, double seconds) {
            this.rise = rise;
            this.seconds = seconds;
            this.stage = new Rise.Stage(rise, 0);
        }
    }

    private final ClientCity city;
    private final Map<Integer, Site> sites = new HashMap<>();
    /** Lo que ha pasado con la ciudad en marcha, en segundos: en pausa, las gruas se quedan quietas. */
    private double clock;
    private long lastTick;

    Sites(ClientCity city) {
        this.city = city;
    }

    /** A velocidad doble no se ve nada de lo que pasa, asi que corren algo menos que la ciudad. */
    private double pace() {
        return switch (city.speed()) {
            case PAUSED -> 0;
            case NORMAL -> 1;
            case FAST -> 1.6;
            case FASTEST -> 2.5;
        };
    }

    /** Empieza las obras de lo que acaba de aparecer o de subir de nivel, y quita las de lo que ya no esta. */
    void change(Utilities before, Utilities now) {
        sites.entrySet().removeIf(entry -> !entry.getValue().rise.building().equals(now.building(entry.getKey())));
        for (Building building : now.buildings()) {
            Building old = before.building(building.key());
            if (building.equals(old) || building.abandoned() || old != null && (old.abandoned() || old.kind() == building.kind() && old.grade() >= building.grade()) || sites.size() >= MOST) {
                continue;
            }
            Rise rise = Rise.of(city.landscape(), building, old);
            sites.put(building.key(), new Site(rise, building.effort() * (old == null ? 1 : 0.7)));
        }
    }

    void tick() {
        double seconds = pace() / 20;
        clock += seconds;
        lastTick = Util.getMillis();
        ClientLevel level = Minecraft.getInstance().level;
        for (Iterator<Site> all = sites.values().iterator(); all.hasNext();) {
            Site site = all.next();
            Building building = site.rise.building();
            site.done += seconds / site.seconds;
            if (site.done >= 1) {
                all.remove();
                city.blocks().rebuild(Landscape.under(building));
                city.sun().rebuild(Landscape.under(building));
                continue;
            }
            int step = site.rise.step(site.done);
            if (step != site.step) {
                site.step = step;
                site.stage = new Rise.Stage(site.rise, step);
                city.blocks().rebuild(Landscape.under(building));
                if (step % SHADE == 0) {
                    city.sun().rebuild(Landscape.under(building));
                }
            }
            if (seconds > 0 && level != null && site.rise.digs(step) && level.random.nextInt(3) == 0) {
                level.addAlwaysVisibleParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState()), true,
                        building.centerX() + level.random.nextGaussian() * building.width() * 2, building.level() + 1.6, building.centerZ() + level.random.nextGaussian() * building.depth() * 2, 0, 0.25, 0);
            }
        }
    }

    /** Lo que hay que dibujar de cada una, para los hilos que hacen las mallas. */
    Map<Integer, Rise.Stage> stages() {
        Map<Integer, Rise.Stage> stages = new HashMap<>();
        sites.forEach((key, site) -> stages.put(key, site.stage));
        return stages;
    }

    /** Si un edificio esta en obras. */
    public boolean isRising(int key) {
        return sites.containsKey(key);
    }

    // --- Las maquinas ---

    void draw(VertexConsumer out, Vec3 eye) {
        double now = clock + Math.min(0.05, (Util.getMillis() - lastTick) / 1000.0) * pace();
        for (Site site : sites.values()) {
            Building building = site.rise.building();
            if (site.rise.digs(site.step)) {
                digger(out, eye, building, now);
            }
            if (site.rise.hasCrane()) {
                crane(out, eye, site, now);
            }
        }
    }

    /** Una excavadora que va y viene por el solar, y mueve la pala al parar. */
    private static void digger(VertexConsumer out, Vec3 eye, Building building, double now) {
        double turn = now * 0.45 + building.key() * 0.7;
        double room = Math.min(building.width(), building.depth()) * Grid.CELL / 2.0 - 4;
        Vec3 way = new Vec3(Math.cos(turn), 0, Math.sin(turn));
        Vec3 at = new Vec3(building.centerX() - way.z * room * 0.4, building.level() + 1, building.centerZ() + way.x * room * 0.4).subtract(eye);
        Vehicle.Box box = new Vehicle.Box(out, at, way, 0);
        for (int side = -1; side <= 1; side += 2) {
            new Vehicle.Box(out, at.add(-way.z * side * 0.95, 0, way.x * side * 0.95), way, 0).of(-1.6, 1.6, 0.3, 0, 0.7, DARK);
        }
        box.of(-1.5, 0.9, 1.05, 0.7, 1.7, YELLOW);
        box.of(-0.5, 0.7, 0.7, 1.7, 2.8, 0x26323D);
        box.of(-0.6, 0.8, 0.75, 2.8, 3, YELLOW);
        // El brazo, en dos tramos, y la pala.
        double dig = 0.5 + 0.5 * Math.sin(now * 2.2 + building.key());
        double elbow = 2.6 + dig;
        double hand = 0.4 + 2 * dig;
        beam(out, at.add(way.scale(0.9)).add(0, 1.4, 0), at.add(way.scale(2.6)).add(0, elbow, 0), 0.22, YELLOW);
        beam(out, at.add(way.scale(2.6)).add(0, elbow, 0), at.add(way.scale(3.9)).add(0, hand, 0), 0.18, YELLOW);
        new Vehicle.Box(out, at.add(way.scale(3.8)).add(0, hand - 0.5, 0), way, 0).of(-0.35, 0.45, 0.5, 0, 0.6, GREY);
    }

    /** Una grua de torre: sube con el edificio, gira despacio y lleva algo colgando. */
    private static void crane(VertexConsumer out, Vec3 eye, Site site, double now) {
        Rise rise = site.rise;
        Building building = rise.building();
        int[] mast = rise.mast();
        double last = rise.height(Math.max(0, site.step - 1));
        double tall = Math.max(9, last + (rise.height(site.step) - last) * 0.5 + 9);
        Vec3 foot = new Vec3(mast[0] + 0.5, building.level() + 1, mast[1] + 0.5).subtract(eye);
        Vec3 north = new Vec3(1, 0, 0);
        double low = Math.min(mast[2], rise.height(site.step));
        // El mastil, en celosia: cuatro montantes y las diagonales.
        for (int i = 0; i < 4; i++) {
            new Vehicle.Box(out, foot.add(i % 2 == 0 ? -0.55 : 0.55, 0, i < 2 ? -0.55 : 0.55), north, 0).of(-0.12, 0.12, 0.12, low, tall, YELLOW);
        }
        for (double y = low; y < tall - 1.5; y += 2) {
            boolean odd = (int) (y / 2) % 2 == 0;
            for (int side = -1; side <= 1; side += 2) {
                beam(out, foot.add(odd ? -0.55 : 0.55, y, side * 0.55), foot.add(odd ? 0.55 : -0.55, y + 2, side * 0.55), 0.07, YELLOW);
                beam(out, foot.add(side * 0.55, y, odd ? -0.55 : 0.55), foot.add(side * 0.55, y + 2, odd ? 0.55 : -0.55), 0.07, YELLOW);
            }
        }
        double reach = Math.max(building.width(), building.depth()) * Grid.CELL * 0.95;
        double middle = Math.atan2(building.centerZ() - mast[1], building.centerX() - mast[0]);
        double angle = middle + 0.85 * Math.sin(now * 0.35 + building.key());
        Vec3 way = new Vec3(Math.cos(angle), 0, Math.sin(angle));
        Vec3 head = foot.add(0, tall, 0);
        Vehicle.Box top = new Vehicle.Box(out, head, way, 0);
        top.of(-0.9, 0.9, 0.9, 0, 0.5, DARK);
        new Vehicle.Box(out, head.add(-way.z * 1.1, 0, way.x * 1.1), way, 0).of(-0.7, 0.9, 0.6, -0.9, 0.9, 0xE8ECEF);
        // La pluma, el contrapeso y los tirantes.
        for (double side : new double[] {-0.45, 0.45}) {
            new Vehicle.Box(out, head.add(-way.z * side, 0, way.x * side), way, 0).of(-6, reach, 0.1, 0.5, 0.7, YELLOW);
        }
        top.of(-6, reach, 0.1, 1.5, 1.7, YELLOW);
        for (double along = 0; along < reach - 1; along += 2) {
            beam(out, head.add(way.scale(along)).add(0, 0.6, 0), head.add(way.scale(along + 1)).add(0, 1.6, 0), 0.07, YELLOW);
            beam(out, head.add(way.scale(along + 1)).add(0, 1.6, 0), head.add(way.scale(along + 2)).add(0, 0.6, 0), 0.07, YELLOW);
        }
        top.of(-6.2, -4.2, 0.8, -0.6, 1.2, GREY);
        top.of(-0.25, 0.25, 0.25, 0.5, 4.2, YELLOW);
        beam(out, head.add(0, 4.1, 0), head.add(way.scale(reach * 0.75)).add(0, 1.7, 0), 0.06, DARK);
        beam(out, head.add(0, 4.1, 0), head.add(way.scale(-5.4)).add(0, 1.2, 0), 0.06, DARK);
        // El carro va y viene, y el gancho sube y baja con la carga.
        double trolley = reach * (0.55 + 0.35 * Math.sin(now * 0.55 + 1));
        double drop = 2.5 + 3 * (0.5 + 0.5 * Math.sin(now * 0.8));
        Vec3 hook = head.add(way.scale(trolley)).add(0, 0.4 - drop, 0);
        new Vehicle.Box(out, head.add(way.scale(trolley)), way, 0).of(-0.5, 0.5, 0.6, 0.2, 0.5, DARK);
        beam(out, head.add(way.scale(trolley)).add(0, 0.3, 0), hook, 0.05, DARK);
        new Vehicle.Box(out, hook, way, 0).of(-1.6, 1.6, 0.35, -0.7, 0, building.kind().zone != null && building.key() % 2 == 0 ? 0xB5533C : 0xB9A27A);
    }

    /** Una barra de seccion cuadrada entre dos puntos. */
    private static void beam(VertexConsumer out, Vec3 from, Vec3 to, double half, int color) {
        Vec3 along = to.subtract(from).normalize();
        Vec3 side = Math.abs(along.y) > 0.99 ? new Vec3(1, 0, 0) : along.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(along).normalize();
        Vec3[] corners = {side.scale(half).add(up.scale(half)), side.scale(-half).add(up.scale(half)), side.scale(-half).add(up.scale(-half)), side.scale(half).add(up.scale(-half))};
        for (int i = 0; i < 4; i++) {
            Vec3 one = corners[i];
            Vec3 other = corners[(i + 1) % 4];
            int shade = 0xFF000000 | MapColors.scale(color, i == 0 ? 1 : i == 2 ? 0.6 : 0.8);
            for (Vec3 corner : new Vec3[] {from.add(one), from.add(other), to.add(other), to.add(one)}) {
                out.addVertex((float) corner.x, (float) corner.y, (float) corner.z).setColor(shade);
            }
        }
    }
}
