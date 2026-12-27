package io.github.kikomola.citycraft.client;

import java.util.List;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.Parcels;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.Terrain;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/**
 * Camara que mira a un punto del suelo desde arriba, y que se acerca, gira y se inclina alrededor de el. Mueve al
 * jugador (espectador) para que el servidor cargue los chunks que hacen falta.
 */
public final class CityCamera {
    public static final double FOV = 40;
    private static final double TAN = Math.tan(Math.toRadians(FOV) / 2);
    /** Mirando al norte. */
    public static final double NORTH = 180;
    private static final double MIN_PITCH = 38;
    private static final double MAX_PITCH = 88;
    private static final double MIN_DISTANCE = 32;
    private static final double MAX_DISTANCE = 380;
    /** Lo menos que se separa del suelo que tiene justo debajo. */
    private static final double CLEARANCE = 5;

    private Landscape landscape;
    private double x;
    private double y;
    private double z;
    private double distance = 150;
    private double yaw = NORTH;
    private double pitch = 55;
    private double targetX;
    private double targetZ;
    private double targetDistance = distance;
    private double targetYaw = yaw;
    private double targetPitch = pitch;

    /** Desde donde se ve entero el primer enlace. */
    private static final double FIRST_DISTANCE = 190;

    CityCamera(Landscape landscape) {
        this.landscape = landscape;
        int start = landscape.terrain().start();
        targetX = x = Grid.center(Grid.cellX(start));
        targetZ = z = Grid.center(Grid.cellZ(start));
        List<Road> over = landscape.network().roads().stream().filter(Road::isOver).toList();
        if (!over.isEmpty()) {
            // El primer enlace, un poco a la izquierda para que no lo tapen los controles.
            targetDistance = distance = Math.min(FIRST_DISTANCE, MAX_DISTANCE);
            targetX = x = clamp(over.stream().mapToDouble(road -> road.worldX(0.5)).average().orElseThrow() + distance * 0.35, true);
            targetZ = z = clamp(over.stream().mapToDouble(road -> road.worldZ(0.5)).average().orElseThrow(), false);
        }
        y = groundLevel(x, z);
    }

    /** Cambia el suelo sobre el que se mueve, al terminar una obra. */
    void setLandscape(Landscape landscape) {
        this.landscape = landscape;
    }

    /** Vuelve a mirar lo que se miraba desde unos ojos, como al volver a una ciudad guardada. */
    void restore(Vec3 eye, double eyeYaw, double eyePitch) {
        if (eyePitch < MIN_PITCH - 1 || eyePitch > MAX_PITCH + 1) {
            return; // no es una mirada de esta camara: se queda donde empieza el mapa
        }
        targetYaw = yaw = Mth.positiveModulo(eyeYaw, 360);
        targetPitch = pitch = Mth.clamp(eyePitch, MIN_PITCH, MAX_PITCH);
        Vec3 forward = ray(0.5, 0.5, 1);
        for (double far = MIN_DISTANCE; far < 600; far += 1) {
            Vec3 at = eye.add(forward.scale(far));
            if (at.y <= groundLevel(at.x, at.z)) {
                targetX = x = clamp(at.x, true);
                targetZ = z = clamp(at.z, false);
                y = groundLevel(x, z);
                targetDistance = distance = Math.min(far, MAX_DISTANCE);
                return;
            }
        }
    }

    public double distance() {
        return distance;
    }

    public double x() {
        return x;
    }

    public double z() {
        return z;
    }

    public float yaw() {
        return (float) yaw;
    }

    public float pitch() {
        return (float) pitch;
    }

    // --- Moverla ---

    /** Se desplaza segun se ve en pantalla. @param right hacia la derecha @param ahead hacia arriba */
    public void slide(double right, double ahead) {
        double angle = Math.toRadians(yaw);
        pan(-Math.cos(angle) * right - Math.sin(angle) * ahead, -Math.sin(angle) * right + Math.cos(angle) * ahead);
    }

    public void pan(double dx, double dz) {
        targetX = clamp(targetX + dx, true);
        targetZ = clamp(targetZ + dz, false);
    }

    public void lookAt(double worldX, double worldZ) {
        targetX = clamp(worldX, true);
        targetZ = clamp(worldZ, false);
    }

    /** Se acerca o se aleja sin que se mueva el punto que hay bajo el raton. */
    public void zoom(double steps, @Nullable Vec3 anchor) {
        double before = targetDistance;
        targetDistance = Mth.clamp(targetDistance * Math.pow(0.86, steps), MIN_DISTANCE, MAX_DISTANCE);
        if (anchor != null) {
            double part = 1 - targetDistance / before;
            pan((anchor.x - targetX) * part, (anchor.z - targetZ) * part);
        }
    }

    public void turn(double degrees) {
        targetYaw += degrees;
    }

    public void tilt(double degrees) {
        targetPitch = Mth.clamp(targetPitch + degrees, MIN_PITCH, MAX_PITCH);
    }

    /** Vuelve a mirar al norte por el lado mas corto. */
    public void faceNorth() {
        targetYaw = yaw + Mth.wrapDegrees(NORTH - yaw);
    }

    /** No se sale del terreno de la ciudad: hasta el borde de lo que tenga mas lejos por cada lado. */
    private double clamp(double value, boolean alongX) {
        double least = 0;
        double most = Grid.HOME * Grid.CELL;
        for (int parcel = 0; parcel < Parcels.COUNT; parcel++) {
            if (landscape.network().parcels().owns(parcel)) {
                double from = (alongX ? Parcels.cellX(parcel) : Parcels.cellZ(parcel)) * Grid.CELL;
                least = Math.min(least, from);
                most = Math.max(most, from + Parcels.SIDE * Grid.CELL);
            }
        }
        return Mth.clamp(value, least, most);
    }

    // --- El mapa entero ---

    /** Desde donde cabe el mapa entero en la pantalla, y lo que se corre hacia abajo para que no lo tapen los controles. */
    private static final double ABOVE = 2_250;
    private static final double SHIFT = 130;

    /** Lo que se miraba antes de subir a ver el mapa entero: x, z, distancia, giro e inclinacion. */
    @Nullable
    private double[] before;

    /** Sube a ver el mapa entero, o vuelve a donde se estaba. */
    void overview(boolean wanted) {
        if (wanted == (before != null)) {
            return;
        }
        if (wanted) {
            before = new double[] {targetX, targetZ, targetDistance, targetYaw, targetPitch};
            targetX = (Grid.FROM + Grid.TO) / 2.0;
            targetZ = (Grid.FROM + Grid.TO) / 2.0 + SHIFT;
            targetDistance = ABOVE;
            faceNorth();
            targetPitch = MAX_PITCH;
        } else {
            targetX = before[0];
            targetZ = before[1];
            targetDistance = before[2];
            targetYaw = yaw + Mth.wrapDegrees(before[3] - yaw);
            targetPitch = before[4];
            before = null;
        }
    }

    /** Llega ya a donde iba. */
    public void settle() {
        x = targetX;
        z = targetZ;
        distance = targetDistance;
        yaw = targetYaw;
        pitch = targetPitch;
        y = groundLevel(x, z);
    }

    void update(double seconds) {
        double t = 1 - Math.exp(-seconds * 10);
        x += (targetX - x) * t;
        z += (targetZ - z) * t;
        y += (groundLevel(x, z) - y) * (1 - Math.exp(-seconds * 5));
        distance += (targetDistance - distance) * t;
        yaw += (targetYaw - yaw) * t;
        pitch += (targetPitch - pitch) * t;
    }

    /** Altura media del suelo alrededor de un punto, para no dar saltos con cada desnivel. */
    private double groundLevel(double atX, double atZ) {
        double sum = 0;
        for (int dx = -12; dx <= 12; dx += 6) {
            for (int dz = -12; dz <= 12; dz += 6) {
                sum += landscape.standY(atX + dx, atZ + dz);
            }
        }
        return sum / 25;
    }

    // --- De la pantalla al mundo y al reves ---

    public Vec3 position() {
        Vec3 eye = new Vec3(x, y, z).subtract(ray(0.5, 0.5, 1).scale(distance));
        return new Vec3(eye.x, Math.max(eye.y, landscape.standY(eye.x, eye.z) + CLEARANCE), eye.z);
    }

    /** Direccion del rayo que pasa por un punto de la pantalla (0 a 1 en cada eje). */
    private Vec3 ray(double screenX, double screenY, double aspect) {
        double tilt = Math.toRadians(pitch);
        double angle = Math.toRadians(yaw);
        double right = (screenX * 2 - 1) * TAN * aspect;
        double up = (1 - screenY * 2) * TAN;
        double ahead = Math.cos(tilt) + up * Math.sin(tilt);
        return new Vec3(-Math.sin(angle) * ahead - Math.cos(angle) * right, up * Math.cos(tilt) - Math.sin(tilt),
                Math.cos(angle) * ahead - Math.sin(angle) * right);
    }

    /** Punto de la pantalla (0 a 1 en cada eje) en el que se ve un punto del mundo. */
    public Vec2 project(Vec3 point, double aspect) {
        double tilt = Math.toRadians(pitch);
        double angle = Math.toRadians(yaw);
        Vec3 d = point.subtract(position());
        double ahead = -Math.sin(angle) * d.x + Math.cos(angle) * d.z;
        double right = -Math.cos(angle) * d.x - Math.sin(angle) * d.z;
        double depth = ahead * Math.cos(tilt) - d.y * Math.sin(tilt);
        double up = ahead * Math.sin(tilt) + d.y * Math.cos(tilt);
        return new Vec2((float) ((right / depth / (TAN * aspect) + 1) / 2), (float) ((1 - up / depth / TAN) / 2));
    }

    /** Punto del plano del suelo bajo un punto de la pantalla. */
    public Vec3 groundAt(double screenX, double screenY, double aspect) {
        Vec3 eye = position();
        Vec3 ray = ray(screenX, screenY, aspect);
        return eye.add(ray.scale((y - eye.y) / Math.min(ray.y, -0.05)));
    }

    /** Punto del terreno que se ve bajo un punto de la pantalla, o {@code null} fuera del mapa. */
    @Nullable
    public Vec3 pick(double screenX, double screenY, double aspect) {
        Vec3 eye = position();
        Vec3 ray = ray(screenX, screenY, aspect).normalize();
        double from = Math.max(0, (Terrain.MAX_Y + 1 - eye.y) / Math.min(ray.y, -0.05));
        for (double far = from; far < from + 900; far += 0.4) {
            Vec3 at = eye.add(ray.scale(far));
            if (at.y <= landscape.standY(at.x, at.z)) {
                return Grid.holds(at.x, at.z) ? at : null;
            }
        }
        return null;
    }
}
