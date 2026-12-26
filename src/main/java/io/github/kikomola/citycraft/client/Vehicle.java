package io.github.kikomola.citycraft.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.kikomola.citycraft.core.MapColors;
import net.minecraft.world.phys.Vec3;

/** Los coches, hechos de cajas. */
enum Vehicle {
    CAR(3.6), VAN(4.4), TRUCK(7.2);

    private static final int[] PAINT = {0xD8DCDF, 0x2B2E33, 0x8A9098, 0xB3322C, 0x2F5FA8, 0xE0E3DA, 0x3D6B4A, 0xD9A63A, 0x5B6B7A, 0x7A3B2E};
    private static final int GLASS = 0x26323D;
    private static final int LAMP = 0xFFF3C4;
    private static final int BRAKE = 0xC0261E;

    final double length;

    Vehicle(double length) {
        this.length = length;
    }

    static int paint(int seed) {
        return PAINT[Math.floorMod(seed, PAINT.length)];
    }

    /** @param at en el suelo, bajo el centro; @param way hacia donde mira */
    void draw(VertexConsumer out, Vec3 at, Vec3 way, double slope, int color) {
        Box box = new Box(out, at, way, slope);
        double half = length / 2;
        switch (this) {
            case CAR -> {
                box.of(-half, half, 0.85, 0.25, 0.9, color);
                box.of(-half + 0.6, half - 1.2, 0.72, 0.9, 1.4, GLASS);
                box.of(-half + 0.8, half - 1.5, 0.74, 1.4, 1.48, color);
            }
            case VAN -> {
                box.of(-half, half - 0.9, 0.95, 0.3, 2.1, color);
                box.of(half - 0.9, half, 0.93, 0.3, 1.1, color);
                box.of(half - 0.9, half - 0.3, 0.9, 1.1, 1.9, GLASS);
            }
            case TRUCK -> {
                box.of(-half, half - 2, 1.15, 0.6, 2.9, color);
                box.of(half - 1.8, half, 1.05, 0.35, 1.3, 0xE8E8E4);
                box.of(half - 1.8, half - 0.15, 1.03, 1.3, 2.3, GLASS);
                box.of(half - 1.8, half - 0.2, 1.05, 2.3, 2.4, 0xE8E8E4);
            }
        }
        double wide = this == TRUCK ? 1.05 : 0.85;
        for (int side = -1; side <= 1; side += 2) {
            box.plate(half + 0.02, side * wide * 0.7, LAMP);
            box.plate(-half - 0.02, side * wide * 0.7, BRAKE);
        }
    }

    /** Cajas en las medidas del vehiculo: a lo largo, a lo ancho y desde el suelo. */
    private record Box(VertexConsumer out, Vec3 at, Vec3 way, double slope) {
        void of(double back, double front, double half, double low, double high, int color) {
            int side = MapColors.scale(color, 0.78);
            int end = MapColors.scale(color, 0.62);
            face(color, back, -half, high, back, half, high, front, half, high, front, -half, high);
            face(side, back, -half, low, front, -half, low, front, -half, high, back, -half, high);
            face(side, back, half, low, front, half, low, front, half, high, back, half, high);
            face(end, front, -half, low, front, half, low, front, half, high, front, -half, high);
            face(end, back, -half, low, back, half, low, back, half, high, back, -half, high);
        }

        void plate(double along, double across, int color) {
            face(color, along, across - 0.18, 0.55, along, across + 0.18, 0.55, along, across + 0.18, 0.78, along, across - 0.18, 0.78);
        }

        private void face(int color, double... corners) {
            for (int i = 0; i < 12; i += 3) {
                double along = corners[i];
                double across = corners[i + 1];
                out.addVertex((float) (at.x + way.x * along - way.z * across), (float) (at.y + corners[i + 2] + slope * along),
                        (float) (at.z + way.z * along + way.x * across)).setColor(0xFF000000 | color);
            }
        }
    }
}
