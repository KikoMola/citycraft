package io.github.kikomola.citycraft.client;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.core.Roundabout;
import net.minecraft.world.phys.Vec3;

/** Algo que va por la red, de la mitad de un tramo a la mitad del siguiente: asi las esquinas salen redondas. */
abstract class Mover {
    Road road;
    boolean forward;
    /** Por donde sigue, o {@code null} si se acaba en la proxima celda. */
    @Nullable
    Road next;
    boolean nextForward;
    /** A que distancia del eje va, a la derecha de la marcha. */
    double side;
    double nextSide;
    /** Lo que lleva hecho, de 0 a 1. */
    double done;

    private Vec3 from;
    private Vec3 bend;
    private Vec3 to;
    private double fromY;
    private double bendY;
    private double toY;
    private double length;

    Mover(Road road, boolean forward, double done) {
        this.road = road;
        this.forward = forward;
        this.done = done;
    }

    /** Elige por donde seguir, y con ello {@link #next}, {@link #nextForward} y {@link #nextSide}. */
    abstract void choose(RoadNetwork network);

    final int node() {
        return forward ? road.end() : road.start();
    }

    private static Vec3 way(RoadNetwork network, Road road, boolean forward) {
        Roundabout ring = network.roundabout(road);
        if (ring != null) {
            // La tangente, contra las agujas del reloj.
            Vec3 out = outward(ring, road);
            return new Vec3(out.z, 0, -out.x).scale(forward != road.reversed() ? 1 : -1);
        }
        double sign = (forward ? 1 : -1) / road.length();
        return new Vec3((road.worldX(1) - road.worldX(0)) * sign, 0, (road.worldZ(1) - road.worldZ(0)) * sign);
    }

    private static Vec3 outward(Roundabout ring, Road road) {
        return new Vec3(road.worldX(0.5) - ring.centerX(), 0, road.worldZ(0.5) - ring.centerZ()).normalize();
    }

    private static Vec3 middle(RoadNetwork network, Road road, Vec3 way, double side) {
        Roundabout ring = network.roundabout(road);
        if (ring != null) {
            return new Vec3(ring.centerX(), 0, ring.centerZ()).add(outward(ring, road).scale(ring.radius() + side));
        }
        return new Vec3(road.worldX(0.5) - way.z * side, 0, road.worldZ(0.5) + way.x * side);
    }

    /** Calcula el recorrido hasta la mitad del siguiente tramo. */
    final void plan(RoadNetwork network) {
        choose(network);
        Vec3 way = way(network, road, forward);
        from = middle(network, road, way, side);
        fromY = network.height(road, 0.5);
        bendY = network.level(node());
        if (next == null) {
            to = from.add(way.scale(road.length() / 2));
            bend = from.lerp(to, 0.5);
            toY = bendY;
        } else {
            Vec3 onward = way(network, next, nextForward);
            to = middle(network, next, onward, nextSide);
            toY = network.height(next, 0.5);
            double cross = way.x * onward.z - way.z * onward.x;
            double reach = Math.abs(cross) < 0.1 ? -1 : ((to.x - from.x) * onward.z - (to.z - from.z) * onward.x) / cross;
            bend = reach > 0 && reach < 24 ? from.add(way.scale(reach)) : from.lerp(to, 0.5);
        }
        length = Math.max(1, from.distanceTo(bend) + bend.distanceTo(to));
    }

    /** Avanza unos bloques. @return si sigue en marcha */
    final boolean advance(RoadNetwork network, double blocks) {
        done += blocks / length;
        if (done < 1) {
            return true;
        }
        if (next == null) {
            return false;
        }
        done -= 1;
        road = next;
        forward = nextForward;
        side = nextSide;
        plan(network);
        return true;
    }

    final double length() {
        return length;
    }

    /** Lo que gira en este recorrido, de 0 a 1. */
    final double turning() {
        Vec3 in = bend.subtract(from).normalize();
        Vec3 out = to.subtract(bend).normalize();
        return Math.min(1, Math.abs(in.x * out.z - in.z * out.x));
    }

    final Vec3 position() {
        double back = 1 - done;
        double y = done < 0.5 ? fromY + (bendY - fromY) * done * 2 : bendY + (toY - bendY) * (done * 2 - 1);
        return new Vec3(back * back * from.x + 2 * back * done * bend.x + done * done * to.x, y + 1.05,
                back * back * from.z + 2 * back * done * bend.z + done * done * to.z);
    }

    /** Donde estara unos bloques mas alla, mientras no llegue al tramo siguiente. */
    final Vec3 ahead(double blocks) {
        double now = done;
        done = Math.min(1, now + blocks / length);
        double left = blocks - (done - now) * length;
        Vec3 at = position().add(heading().scale(left));
        done = now;
        return at;
    }

    final Vec3 heading() {
        Vec3 way = bend.subtract(from).scale(1 - done).add(to.subtract(bend).scale(done));
        return way.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : way.normalize();
    }

    /** Bloques que sube por cada uno que avanza. */
    final double slope() {
        return (done < 0.5 ? bendY - fromY : toY - bendY) * 2 / length;
    }

    /** Si su tramo sigue en pie. */
    final boolean isOn(RoadNetwork network) {
        return road.equals(network.road(road.key())) && (next == null || next.equals(network.road(next.key())));
    }
}
