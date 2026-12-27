package io.github.kikomola.citycraft.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.kikomola.citycraft.core.Crossing;
import io.github.kikomola.citycraft.core.MapColors;
import net.minecraft.Util;
import net.minecraft.world.phys.Vec3;

/** Los coches, hechos de cajas. */
enum Vehicle {
    CAR(3.6), VAN(4.4), TRUCK(7.2), BUS(9), GARBAGE(6.6), POLICE(3.9), AMBULANCE(5), HEARSE(5), SCHOOL_BUS(6.8), FIRE_ENGINE(7.4), BIKE(1.9);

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
            case BIKE -> {
                box.of(-0.9, -0.3, 0.07, 0, 0.6, 0x23262B);
                box.of(0.3, 0.9, 0.07, 0, 0.6, 0x23262B);
                box.of(-0.6, 0.6, 0.06, 0.45, 0.6, color);
                box.of(-0.35, 0.05, 0.26, 0.75, 1.5, color);
                box.of(-0.05, 0.5, 0.3, 1.1, 1.25, color);
                box.of(-0.3, 0.2, 0.24, 1.5, 1.98, 0xBD8B72);
                box.of(-0.32, 0.22, 0.26, 1.88, 2.08, 0xE8ECEF);
            }
            case CAR -> {
                box.of(-half, half, 0.85, 0.25, 0.9, color);
                box.of(-half + 0.6, half - 1.2, 0.72, 0.9, 1.4, GLASS);
                box.of(-half + 0.8, half - 1.5, 0.74, 1.4, 1.48, color);
            }
            case POLICE -> {
                box.of(-half, half, 0.88, 0.25, 0.62, 0x1F3F8F);
                box.of(-half, half, 0.87, 0.62, 0.92, color);
                box.of(-half + 0.6, half - 1.2, 0.72, 0.92, 1.42, GLASS);
                box.of(-half + 0.8, half - 1.5, 0.74, 1.42, 1.5, color);
                boolean blink = Util.getMillis() / 350 % 2 == 0;
                box.of(-0.25, 0.15, 0.6, 1.5, 1.66, blink ? 0x3F7BFF : 0x24407A);
            }
            case AMBULANCE -> {
                box.of(-half, half - 1.2, 1, 0.3, 2.4, color);
                box.of(-half - 0.01, half - 1.2, 1.01, 1, 1.35, 0xD23A32);
                box.of(half - 1.2, half, 0.96, 0.3, 1.15, color);
                box.of(half - 1.2, half - 0.3, 0.93, 1.15, 2, GLASS);
                boolean blink = Util.getMillis() / 350 % 2 == 0;
                box.of(half - 1.7, half - 1.3, 0.7, 2.4, 2.6, blink ? 0x3F7BFF : 0x24407A);
            }
            case HEARSE -> {
                box.of(-half, half, 0.88, 0.25, 0.95, color);
                box.of(-half + 0.2, half - 1.5, 0.75, 0.95, 1.6, GLASS);
                box.of(-half + 0.1, half - 1.7, 0.77, 1.6, 1.7, color);
            }
            case FIRE_ENGINE -> {
                box.of(-half, half - 2, 1.15, 0.45, 2.3, color);
                box.of(-half, half - 2, 1.16, 0.8, 1, 0xF2F4F5);
                box.of(half - 1.9, half, 1.12, 0.4, 1.35, color);
                box.of(half - 1.9, half - 0.1, 1.08, 1.35, 2.2, GLASS);
                box.of(half - 1.9, half - 0.15, 1.12, 2.2, 2.4, color);
                box.of(-half + 0.2, half - 0.8, 0.35, 2.45, 2.7, 0xC9CDD0);
                boolean blink = Util.getMillis() / 350 % 2 == 0;
                box.of(half - 1.4, half - 1, 0.9, 2.4, 2.62, blink ? 0x3F7BFF : 0x24407A);
            }
            case VAN -> {
                box.of(-half, half - 0.9, 0.95, 0.3, 2.1, color);
                box.of(half - 0.9, half, 0.93, 0.3, 1.1, color);
                box.of(half - 0.9, half - 0.3, 0.9, 1.1, 1.9, GLASS);
            }
            case BUS, SCHOOL_BUS -> {
                box.of(-half, half, 1.2, 0.35, 1.35, color);
                box.of(-half + 0.15, half - 0.05, 1.17, 1.35, 2.35, GLASS);
                box.of(-half, half, 1.2, 2.35, 2.75, color);
                box.of(-half + 1.5, half - 2.5, 0.6, 2.75, 3, 0xD8DCDF);
                for (double post = -half; post <= half; post += (length - 0.3) / 4) {
                    box.of(post, post + 0.3, 1.19, 1.35, 2.35, color);
                }
            }
            case GARBAGE -> {
                box.of(-half + 0.5, half - 1.9, 1.15, 0.6, 2.7, color);
                box.of(-half, -half + 0.9, 1.1, 0.5, 2.3, 0x5B6066);
                box.of(-half + 1.2, half - 2.4, 0.7, 2.7, 2.95, 0x5B6066);
                box.of(half - 1.7, half, 1.05, 0.35, 1.3, 0xE8E8E4);
                box.of(half - 1.7, half - 0.15, 1.03, 1.3, 2.2, GLASS);
                box.of(half - 1.7, half - 0.2, 1.05, 2.2, 2.35, 0xF0A030);
            }
            case TRUCK -> {
                box.of(-half, half - 2, 1.15, 0.6, 2.9, color);
                box.of(half - 1.8, half, 1.05, 0.35, 1.3, 0xE8E8E4);
                box.of(half - 1.8, half - 0.15, 1.03, 1.3, 2.3, GLASS);
                box.of(half - 1.8, half - 0.2, 1.05, 2.3, 2.4, 0xE8E8E4);
            }
        }
        double wide = this == TRUCK || this == BUS || this == SCHOOL_BUS || this == GARBAGE || this == FIRE_ENGINE ? 1.05 : 0.85;
        for (int side = -1; side <= 1; side += 2) {
            box.plate(half + 0.02, side * wide * 0.7, LAMP);
            box.plate(-half - 0.02, side * wide * 0.7, BRAKE);
        }
    }

    /** Un modulo de tranvia, de seis bloques. @param part 0, la cabeza; 1, el de en medio; 2, la cola */
    static void tram(VertexConsumer out, Vec3 at, Vec3 way, double slope, int part) {
        // La cola es una cabeza que mira al otro lado.
        Box box = part == 2 ? new Box(out, at, way.scale(-1), -slope) : new Box(out, at, way, slope);
        double front = part == 1 ? 3 : 2.4;
        box.of(-3, front, 1.22, 0.12, 0.32, 0x4A4E52);
        box.of(-3, front, 1.25, 0.32, 1.15, 0xC8201E);
        box.of(-3, front, 1.2, 1.15, 2.35, GLASS);
        box.of(-3, front, 1.25, 2.35, 2.8, 0xC8201E);
        box.of(-3, front, 1.26, 0.5, 0.62, 0xE8ECEF);
        box.of(-2.4, front - 0.8, 0.85, 2.8, 3.1, 0xC9CDD0);
        // Los fuelles
        box.of(-3.3, -3, 1.05, 0.4, 2.65, 0x2B2E33);
        for (double post = -3; post <= front - 0.3; post += (front + 2.7) / 3) {
            box.of(post, post + 0.3, 1.24, 1.15, 2.35, 0xC8201E);
        }
        if (part == 1) {
            box.of(3, 3.3, 1.05, 0.4, 2.65, 0x2B2E33);
            // El pantografo
            box.of(-0.7, 0.7, 0.5, 3.1, 3.2, 0x3B4048);
            box.of(-0.1, 0.1, 0.08, 3.2, 3.9, 0x3B4048);
            box.of(-0.1, 0.1, 0.8, 3.9, 4, 0x3B4048);
            return;
        }
        box.of(front, 3.1, 1.12, 0.32, 1.2, 0xC8201E);
        box.of(front, 2.9, 1.08, 1.2, 2.45, GLASS);
        box.of(front, 2.75, 1.1, 2.45, 2.75, 0xC8201E);
        for (int side = -1; side <= 1; side += 2) {
            box.plate(3.12, side * 0.75, part == 0 ? LAMP : BRAKE);
        }
    }

    /** Un vagon de tren, de diez bloques. @param part 0, la cabeza; 1, el de en medio; 2, la cola; @param color el de su linea */
    static void train(VertexConsumer out, Vec3 at, Vec3 way, double slope, int part, int color) {
        Box box = part == 2 ? new Box(out, at, way.scale(-1), -slope) : new Box(out, at, way, slope);
        double front = part == 1 ? 5 : 3.8;
        for (int bogie = -1; bogie <= 1; bogie += 2) {
            box.of(bogie * 3.2 - 1, bogie * 3.2 + 1, 1, 0.1, 0.55, 0x2B2E33);
        }
        box.of(-5, front, 1.4, 0.55, 1.05, 0x4A4E52);
        box.of(-5, front, 1.45, 1.05, 1.95, 0xE8ECEF);
        box.of(-5, front, 1.46, 1.3, 1.6, color);
        box.of(-5, front, 1.38, 1.95, 3.05, GLASS);
        box.of(-5, front, 1.45, 3.05, 3.5, 0xE8ECEF);
        box.of(-4.6, front - 0.6, 1.1, 3.5, 3.75, 0x9AA3AD);
        box.of(-2, 0.6, 0.7, 3.75, 4, 0x6B7683);
        // Las puertas y los montantes de las ventanas
        for (double door : new double[] {-2.9, 1.9}) {
            box.of(door, door + 1.1, 1.47, 1.1, 3.1, color);
            box.of(door + 0.15, door + 0.95, 1.48, 1.95, 2.95, GLASS);
        }
        for (double post : new double[] {-5, -0.6, front - 0.3}) {
            box.of(post, post + 0.35, 1.44, 1.95, 3.05, 0xE8ECEF);
        }
        // El fuelle
        box.of(-5.3, -5, 1.1, 0.7, 3.2, 0x2B2E33);
        if (part == 1) {
            return;
        }
        // El morro, que se va afinando
        box.of(front, 4.6, 1.36, 0.55, 1.9, color);
        box.of(front, 4.4, 1.3, 1.9, 2.9, GLASS);
        box.of(front, 4.1, 1.36, 2.9, 3.4, color);
        box.of(4.6, 5, 1.2, 0.55, 1.5, color);
        for (int side = -1; side <= 1; side += 2) {
            box.plate(5.02, side * 0.8, part == 0 ? LAMP : BRAKE);
        }
    }

    /** Los colores de los contenedores. */
    private static final int[] BOXES = {0xB5412E, 0x2F5F9E, 0x3C7D4A, 0xD98A2B, 0x8C949C, 0x2E8C93, 0xE3D9C4};

    /** Un vagon de un tren de mercancias, de diez bloques. @param part 0, la locomotora; los demas, contenedores; @param load que lleva */
    static void freight(VertexConsumer out, Vec3 at, Vec3 way, double slope, int part, int load) {
        Box box = new Box(out, at, way, slope);
        for (int bogie = -1; bogie <= 1; bogie += 2) {
            box.of(bogie * 3.2 - 1.2, bogie * 3.2 + 1.2, 1, 0.1, 0.6, 0x2B2E33);
        }
        box.of(-5.3, -5, 0.3, 0.7, 1, 0x2B2E33);
        if (part > 0) {
            box.of(-5, 5, 1.35, 0.6, 0.95, 0x4A4E52);
            for (int i = 0; i < 2; i++) {
                int color = BOXES[Math.floorMod(load * 3 + part * 2 + i * 5, BOXES.length)];
                double from = i == 0 ? -4.8 : 0.15;
                box.of(from, from + 4.65, 1.3, 0.95, 3.35, color);
                for (double rib = from + 0.5; rib < from + 4.4; rib += 0.9) {
                    box.of(rib, rib + 0.2, 1.34, 1.1, 3.2, color);
                }
                box.of(from - 0.02, from + 0.12, 1.32, 0.95, 3.38, 0xD8DCE0);
            }
            return;
        }
        // La cabina delante, y detras el motor, mas estrecho, con su barandilla
        box.of(-5, 4.8, 1.4, 0.6, 1.2, 0x33373C);
        box.of(-4.7, 1.6, 1.05, 1.2, 3, 0xC8372D);
        box.of(-4.7, 1.6, 1.07, 1.7, 1.95, 0xF1F5F9);
        for (double vent = -4.2; vent < 1.2; vent += 1.1) {
            box.of(vent, vent + 0.7, 1.08, 2.15, 2.8, 0x4A4E52);
        }
        box.of(-3.4, -2.2, 0.6, 3, 3.3, 0x33373C);
        box.of(-0.8, 0, 0.35, 3, 3.5, 0x2B2E33);
        box.of(1.6, 4.3, 1.4, 1.2, 3.6, 0xC8372D);
        box.of(1.9, 4.34, 1.42, 2.3, 3.2, GLASS);
        box.of(1.5, 4.4, 1.45, 3.6, 3.75, 0x33373C);
        box.of(4.3, 5, 1.2, 0.6, 1.9, 0xF2C230);
        for (int side = -1; side <= 1; side += 2) {
            box.plate(5.02, side * 0.8, LAMP);
        }
    }

    /** La espuma que deja detras, en copos que se van abriendo y encogiendo. Opaca, que se dibuja antes que el agua. */
    private static void wake(VertexConsumer out, Vec3 at, Vec3 way, double stern, double half) {
        double drift = Util.getMillis() / 260.0;
        for (int i = 0; i < 9; i++) {
            double back = i + drift - Math.floor(drift);
            double size = (0.55 + half * 0.05) * (1 - back / 9.5);
            // Cada copo conserva su sitio mientras se queda atras.
            int flake = i - (int) Math.floor(drift);
            for (int side = -1; side <= 1; side += 2) {
                double across = side * (half * 0.75 + back * 0.32) + 0.4 * Math.sin(flake * 2.4);
                double along = stern - back * (1 + half * 0.18) + 0.5 * Math.sin(flake * 1.7 + side);
                new Box(out, shift(at, way, across), way, 0).of(along - size, along + size, size * 0.8, 0, 0.1, i < 4 ? 0xF1F8FB : 0xCFE6F1);
            }
            if (i < 6) {
                double along = stern - 0.4 - back * 0.9;
                new Box(out, shift(at, way, half * 0.45 * Math.sin(flake * 3.1)), way, 0).of(along - size, along + size, size, 0, 0.09, 0xE2F1F7);
            }
        }
    }

    /** La pasarela de madera hasta un ferry. */
    static void gangway(VertexConsumer out, Vec3 at, Vec3 way, double half) {
        Box box = new Box(out, at, way, 0);
        box.of(-half, half, 1.5, 0.75, 1.02, 0x9A7B55);
        for (double plank = -half; plank < half - 0.3; plank += 1) {
            box.of(plank, plank + 0.12, 1.51, 0.8, 1.04, 0x6B5338);
        }
        for (int side = -1; side <= 1; side += 2) {
            Box rail = new Box(out, shift(at, way, side * 1.4), way, 0);
            rail.of(-half, half, 0.07, 1.75, 1.88, 0xF1F5F9);
            for (double post = -half; post <= half; post += (half * 2 - 0.2) / 3) {
                rail.of(post, post + 0.2, 0.1, -1.5, 1.85, post == -half ? 0xF1F5F9 : 0x6B5338);
            }
        }
    }

    /** Un ferry, de dieciseis bloques y con dos proas. @param at en la linea de flotacion */
    static void ferry(VertexConsumer out, Vec3 at, Vec3 way, int color, boolean moving) {
        Box box = new Box(out, at, way, 0);
        if (moving) {
            wake(out, at, way, -7.6, 2.5);
        }
        box.of(-6.4, 6.4, 2.5, -0.5, 0.75, 0xF1F5F9);
        box.of(-6.42, 6.42, 2.52, 0.3, 0.55, color);
        for (int end = -1; end <= 1; end += 2) {
            box.of(Math.min(end * 6.4, end * 7.4), Math.max(end * 6.4, end * 7.4), 1.8, -0.5, 0.75, 0xF1F5F9);
            box.of(Math.min(end * 7.4, end * 8), Math.max(end * 7.4, end * 8), 0.9, -0.4, 0.75, color);
            // Las barandillas de las puntas
            box.of(Math.min(end * 5.6, end * 5.75), Math.max(end * 5.6, end * 5.75), 2.3, 0.75, 1.35, 0x8C949C);
        }
        box.of(-6.4, 6.4, 2.3, 0.75, 0.8, 0x9A7B55);
        box.of(-4.6, 4.6, 2, 0.8, 1.15, 0xF1F5F9);
        box.of(-4.6, 4.6, 1.95, 1.15, 2, GLASS);
        for (double post = -4.6; post <= 4.4; post += 1.5) {
            box.of(post, post + 0.25, 2.01, 1.15, 2, 0xF1F5F9);
        }
        box.of(-5, 5, 2.2, 2, 2.2, color);
        box.of(-1.1, 1.1, 1.2, 2.2, 2.85, GLASS);
        box.of(-1.3, 1.3, 1.35, 2.85, 3, 0xF1F5F9);
    }

    /** Una barcaza de contenedores, de veinticuatro bloques y tan baja que cabe por los puentes. @param load que lleva */
    static void barge(VertexConsumer out, Vec3 at, Vec3 way, int load, boolean moving) {
        Box box = new Box(out, at, way, 0);
        if (moving) {
            wake(out, at, way, -12, 3);
        }
        box.of(-12, 10.4, 3, -0.5, 0.85, 0x33373C);
        box.of(-12.02, 10.42, 3.02, -0.1, 0.15, 0x8E2F25);
        box.of(10.4, 11.4, 2.2, -0.4, 0.85, 0x33373C);
        box.of(11.4, 12, 1.2, -0.3, 0.85, 0x33373C);
        box.of(-11.8, 10.2, 2.7, 0.85, 0.9, 0x6B5A47);
        for (int row = 0; row < 3; row++) {
            for (int side = -1; side <= 1; side += 2) {
                container(new Box(out, shift(at, way, side * 1.28), way, 0), -6 + row * 5.2, 0.9, Math.floorMod(load * 3 + row * 2 + side, BOXES.length));
            }
        }
        box.of(-11, -7.4, 2, 0.9, 1.7, 0xF1F5F9);
        box.of(-10.8, -7.6, 1.8, 1.7, 2.5, GLASS);
        box.of(-11.1, -7.3, 2.1, 2.5, 2.7, 0xC8372D);
    }

    private static Vec3 shift(Vec3 at, Vec3 way, double across) {
        return at.add(-way.z * across, 0, way.x * across);
    }

    private static void container(Box box, double from, double floor, int color) {
        box.of(from, from + 4.9, 1.2, floor, floor + 2, BOXES[color]);
        for (double rib = from + 0.4; rib < from + 4.6; rib += 0.95) {
            box.of(rib, rib + 0.2, 1.23, floor + 0.15, floor + 1.85, BOXES[color]);
        }
        box.of(from - 0.02, from + 0.12, 1.22, floor, floor + 2.02, 0xD8DCE0);
    }

    /** Un barco de contenedores, de cuarenta y seis bloques. @param load que lleva */
    static void ship(VertexConsumer out, Vec3 at, Vec3 way, int load, boolean moving) {
        Box box = new Box(out, at, way, 0);
        if (moving) {
            wake(out, at, way, -23, 5);
        }
        int hull = new int[] {0x24466E, 0x2C5B4A, 0x6E2B28, 0x33373C}[Math.floorMod(load, 4)];
        // El casco, que se afina hacia la proa
        double[][] parts = {{-23, 14, 5}, {14, 17.5, 4.2}, {17.5, 20.5, 3}, {20.5, 23, 1.5}};
        for (double[] part : parts) {
            double bow = part[2] < 5 ? 1 : 0;
            box.of(part[0], part[1], part[2], -0.5, 0.7, 0x8E2F25);
            box.of(part[0], part[1], part[2] + 0.02, 0.7, 3.6 + bow, hull);
            box.of(part[0], part[1], part[2] + 0.05, 3.35 + bow, 3.65 + bow, 0xF1F5F9);
        }
        for (int row = 0; row < 5; row++) {
            for (int side = -1; side <= 1; side++) {
                int high = 1 + Math.floorMod(load * 7 + row * 5 + side * 3, 3);
                for (int up = 0; up < high; up++) {
                    container(new Box(out, shift(at, way, side * 2.75), way, 0), -12.4 + row * 5.3, 3.65 + up * 2.05, Math.floorMod(load + row * 3 + side * 2 + up * 4, BOXES.length));
                }
            }
        }
        // El puente y la chimenea, a popa
        box.of(-20, -14.5, 4.2, 3.6, 9, 0xF1F5F9);
        for (double floor = 4.6; floor < 8.6; floor += 1.5) {
            box.of(-20.02, -14.48, 4.22, floor, floor + 0.6, GLASS);
        }
        box.of(-19, -14.3, 5, 9, 10.6, GLASS);
        box.of(-19.2, -14.1, 5.1, 10.6, 10.9, 0xF1F5F9);
        box.of(-22.4, -20.4, 1.4, 3.6, 10, hull);
        box.of(-22.42, -20.38, 1.42, 8, 9, 0xF1F5F9);
        box.of(-17, -16.7, 0.15, 10.9, 13, 0x8C949C);
        box.of(-16.9, -16.8, 1.2, 12, 12.2, 0x8C949C);
        box.of(18, 18.3, 0.15, 4.6, 8, 0x8C949C);
    }

    /**
     * Un avion: de reaccion, de veintisiete bloques, o de helices, de dieciseis.
     *
     * @param at     en el suelo, bajo el centro
     * @param moving si tiene los motores en marcha
     * @param low    si lleva las ruedas fuera
     */
    static void plane(VertexConsumer out, Vec3 at, Vec3 way, double pitch, boolean jet, int color, boolean moving, boolean low) {
        Box box = new Box(out, at, way, pitch);
        int white = 0xF1F5F9;
        if (jet) {
            // El fuselaje, que se afina por las dos puntas
            box.of(-9.5, 9, 1.5, 1.2, 4, white);
            box.of(-9, 8.5, 1.1, 1, 4.25, white);
            box.of(9, 11.3, 1.2, 1.35, 3.6, white);
            box.of(11.3, 12.8, 0.75, 1.6, 2.9, color);
            box.of(9.7, 11.32, 1.05, 2.9, 3.62, GLASS);
            box.of(-12, -9.5, 1.1, 1.9, 4, white);
            box.of(-13.6, -12, 0.6, 2.7, 3.9, white);
            box.of(-9, 8.2, 1.52, 2.75, 3.15, GLASS);
            for (double post = -8.2; post < 8; post += 1.4) {
                box.of(post, post + 0.7, 1.54, 2.7, 3.2, white);
            }
            box.of(-9.5, 9, 1.53, 2.15, 2.45, color);
            // Las alas, en flecha
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < 5; i++) {
                    Box wing = new Box(out, shift(at, way, side * (2.4 + i * 2.1)), way, pitch);
                    wing.of(-3.4 - i * 0.75, 2.6 - i * 1.15, 1.06, 1.55 + i * 0.13, 1.85 + i * 0.13, 0xD5DBE0);
                }
                Box tip = new Box(out, shift(at, way, side * 11.9), way, pitch);
                tip.of(-7.2, -5.4, 0.12, 2.1, 3.3, color);
                Box engine = new Box(out, shift(at, way, side * 4.6), way, pitch);
                engine.of(-0.8, 2.7, 0.75, 0.35, 1.75, 0x9AA3AD);
                engine.of(2.7, 2.85, 0.6, 0.5, 1.6, 0x2B2E33);
                Box tail = new Box(out, shift(at, way, side * 2.4), way, pitch);
                tail.of(-13.6, -11.3, 2, 3.6, 3.85, 0xD5DBE0);
            }
            box.of(-13.4, -9.9, 0.2, 3.9, 5.6, color);
            box.of(-13.9, -11.2, 0.18, 5.6, 7.9, color);
        } else {
            box.of(-4.6, 5, 1.1, 0.8, 2.9, white);
            box.of(5, 6.6, 0.85, 0.95, 2.2, white);
            box.of(5, 5.9, 0.9, 2.2, 2.8, GLASS);
            box.of(6.6, 7.4, 0.5, 1.1, 1.8, color);
            box.of(-6.4, -4.6, 0.75, 1.4, 2.8, white);
            box.of(-8, -6.4, 0.4, 2, 2.7, white);
            box.of(-4.2, 4.4, 1.12, 2, 2.45, GLASS);
            for (double post = -3.6; post < 4.4; post += 1.3) {
                box.of(post, post + 0.6, 1.14, 1.95, 2.5, white);
            }
            box.of(-4.6, 5, 1.13, 1.45, 1.7, color);
            box.of(-0.7, 1.9, 9, 2.9, 3.15, 0xD5DBE0);
            box.of(-8, -5.6, 0.15, 2.7, 5.4, color);
            box.of(-8.1, -6.2, 3, 5.3, 5.5, 0xD5DBE0);
            boolean turned = moving && Util.getMillis() / 60 % 2 == 0;
            for (int side = -1; side <= 1; side += 2) {
                Box engine = new Box(out, shift(at, way, side * 3.4), way, pitch);
                engine.of(-1, 2.9, 0.5, 2.2, 3.1, color);
                engine.of(2.9, 3.05, turned ? 1.35 : 0.12, turned ? 2.55 : 1.3, turned ? 2.75 : 4, 0x33373C);
            }
        }
        if (low) {
            double main = jet ? 2.1 : 1.6;
            double top = jet ? 1.3 : 0.9;
            for (int side = -1; side <= 1; side += 2) {
                Box wheel = new Box(out, shift(at, way, side * main), way, pitch);
                wheel.of(-1.5, -0.6, 0.25, 0, 0.75, 0x23262B);
                wheel.of(-1.2, -0.9, 0.12, 0.6, top + 0.6, 0x8C949C);
            }
            box.of(jet ? 8.6 : 5, jet ? 9.3 : 5.6, 0.25, 0, 0.65, 0x23262B);
            box.of(jet ? 8.8 : 5.2, jet ? 9 : 5.4, 0.1, 0.5, top + 0.3, 0x8C949C);
        }
        // Las luces que parpadean
        if (Util.getMillis() / 90 % 11 == 0) {
            box.of(-0.3, 0.3, 0.3, jet ? 4.25 : 3.15, jet ? 4.5 : 3.4, 0xFF3A2A);
        }
    }

    /** Los faros, con el haz en el suelo, y las luces de atras. @param half medio largo; @param front si van delante los blancos */
    static void lights(VertexConsumer out, Vec3 at, Vec3 way, double slope, double half, float night, boolean front) {
        int strong = (int) (0x58 * night) << 24;
        if (front) {
            for (int side = -1; side <= 1; side += 2) {
                double lamp = side * 0.55;
                beam(out, at, way, slope, half, lamp - 0.25, half + 7, side * 1.5 - 1, strong | 0xFFE9B0);
                glow(out, at, way, slope, half + 0.06, lamp, 0xFFFFF6D8);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            glow(out, at, way, slope, front ? -half - 0.06 : half + 0.06, side * 0.55, 0xFFFF3A2A);
        }
    }

    private static void beam(VertexConsumer out, Vec3 at, Vec3 way, double slope, double from, double fromSide, double to, double toSide, int color) {
        double[][] corners = {{from, fromSide, 1}, {from, fromSide + 0.5, 1}, {to, toSide + 2, 0}, {to, toSide, 0}};
        for (double[] corner : corners) {
            out.addVertex((float) (at.x + way.x * corner[0] - way.z * corner[1]), (float) (at.y + 0.06 + slope * corner[0]), (float) (at.z + way.z * corner[0] + way.x * corner[1]))
                    .setColor(corner[2] > 0 ? color : color & 0xFFFFFF);
        }
    }

    private static void glow(VertexConsumer out, Vec3 at, Vec3 way, double slope, double along, double across, int color) {
        for (double[] corner : new double[][] {{-0.2, 0.5}, {0.2, 0.5}, {0.2, 0.82}, {-0.2, 0.82}}) {
            double side = across + corner[0];
            out.addVertex((float) (at.x + way.x * along - way.z * side), (float) (at.y + corner[1] + slope * along), (float) (at.z + way.z * along + way.x * side)).setColor(color);
        }
    }

    /**
     * Un semaforo, mirando a quien llega. Lleva las luces tambien por detras, para que se vean desde cualquier lado.
     *
     * @param way   hacia donde va quien lo mira
     * @param light la encendida: 0, verde; 1, ambar; 2, roja
     */
    static void trafficLight(VertexConsumer out, Vec3 at, Vec3 way, int light) {
        Box box = new Box(out, at, way, 0);
        box.of(-0.1, 0.1, 0.1, 0, 3.1, 0x4A4F57);
        box.of(-0.3, 0.3, 0.45, 3.1, 5.4, 0x23272D);
        for (int lamp = 0; lamp < 3; lamp++) {
            trafficLamp(out, at, way, lamp, lamp == light ? LAMPS[lamp] : MapColors.scale(LAMPS[lamp], 0.25));
        }
    }

    private static final int[] LAMPS = {0x4CF07A, 0xFFC832, 0xFF3A2A};

    /** Solo la luz encendida, para verla de noche. */
    static void trafficLamp(VertexConsumer out, Vec3 at, Vec3 way, int light) {
        trafficLamp(out, at, way, light, LAMPS[light]);
    }

    private static void trafficLamp(VertexConsumer out, Vec3 at, Vec3 way, int lamp, int color) {
        double low = 3.2 + lamp * 0.72;
        for (int face = -1; face <= 1; face += 2) {
            for (double[] corner : new double[][] {{-0.32, 0}, {0.32, 0}, {0.32, 0.62}, {-0.32, 0.62}}) {
                out.addVertex((float) (at.x + way.x * face * 0.33 - way.z * corner[0]), (float) (at.y + low + corner[1]), (float) (at.z + way.z * face * 0.33 + way.x * corner[0]))
                        .setColor(0xFF000000 | color);
            }
        }
    }

    /** Una senal de trafico en su poste, vista por los dos lados. */
    static void sign(VertexConsumer out, Vec3 at, Vec3 way, Crossing.Sign sign) {
        new Box(out, at, way, 0).of(-0.07, 0.07, 0.07, 0, 2.6, 0x8A9098);
        double middle = 2.9;
        switch (sign) {
            case PRIORITY -> {
                plate(out, at, way, middle, 0.75, 4, 0, 0.1, 0xF4F6F8);
                plate(out, at, way, middle, 0.55, 4, 0, 0.14, 0xF2B624);
            }
            case YIELD -> {
                plate(out, at, way, middle, 0.85, 3, Math.PI, 0.1, 0xD9302A);
                plate(out, at, way, middle, 0.48, 3, Math.PI, 0.14, 0xF4F6F8);
            }
            case STOP -> {
                plate(out, at, way, middle, 0.8, 8, Math.PI / 8, 0.1, 0xF4F6F8);
                plate(out, at, way, middle, 0.7, 8, Math.PI / 8, 0.12, 0xD9302A);
                new Box(out, at, way, 0).of(-0.16, 0.16, 0.45, middle - 0.1, middle + 0.1, 0xF4F6F8);
            }
        }
    }

    /** Un poligono de pie, con una punta hacia arriba. */
    private static void plate(VertexConsumer out, Vec3 at, Vec3 way, double middle, double radius, int sides, double turned, double off, int color) {
        for (int face = -1; face <= 1; face += 2) {
            for (int i = 0; i < sides; i++) {
                double a = turned + 2 * Math.PI * i / sides;
                double b = turned + 2 * Math.PI * (i + 1) / sides;
                for (double[] corner : new double[][] {{0, 0}, {Math.sin(a), Math.cos(a)}, {Math.sin(b), Math.cos(b)}, {0, 0}}) {
                    out.addVertex((float) (at.x + way.x * face * off - way.z * corner[0] * radius), (float) (at.y + middle + corner[1] * radius), (float) (at.z + way.z * face * off + way.x * corner[0] * radius))
                            .setColor(0xFF000000 | color);
                }
            }
        }
    }

    /** Una boca de metro: la barandilla, la escalera que baja y su farol. */
    static void entrance(VertexConsumer out, Vec3 at, Vec3 way) {
        Box box = new Box(out, at, way, 0);
        box.of(-1.7, 1.7, 0.42, 0.02, 0.06, 0x15191F);
        for (int step = 0; step < 5; step++) {
            box.of(-1.7 + step * 0.5, -1.3 + step * 0.5, 0.4, 0.06, 0.12 - step * 0.01, MapColors.scale(0x9AA3AD, 1 - step * 0.17));
        }
        for (int side = -1; side <= 1; side += 2) {
            Box rail = new Box(out, at.add(-way.z * side * 0.46, 0, way.x * side * 0.46), way, 0);
            rail.of(-1.7, 1.8, 0.05, 0.85, 0.95, 0x2F6FB0);
            for (double post = -1.7; post <= 1.8; post += 0.7) {
                rail.of(post, post + 0.08, 0.04, 0, 0.9, 0x2F6FB0);
            }
        }
        box.of(1.72, 1.8, 0.46, 0, 0.95, 0x2F6FB0);
        box.of(1.9, 2, 0.05, 0, 2.7, 0x3B4048);
        box.of(1.6, 2.3, 0.35, 2.7, 3.4, 0x2F8FE0);
        box.of(1.75, 2.15, 0.36, 2.85, 3.25, 0xF1F5F9);
    }

    /** Un anden con su marquesina. @param half medio largo; @param end si es un final de linea */
    static void platform(VertexConsumer out, Vec3 at, Vec3 way, double half, boolean end) {
        Box box = new Box(out, at, way, 0);
        box.of(-half, half, 0.5, 0, 0.3, 0xB9BEC2);
        box.of(-half, half, 0.51, 0.3, 0.34, 0xE8C23A);
        for (int i = -1; i <= 1; i += 2) {
            double middle = i * half * 0.45;
            box.of(middle - 2, middle + 2, 0.48, 2.4, 2.55, 0xC8201E);
            for (double post : new double[] {middle - 1.8, middle + 1.7}) {
                box.of(post, post + 0.1, 0.06, 0.3, 2.4, 0x3B4048);
            }
        }
        for (int i = end ? -1 : 0; i <= (end ? 1 : 0); i++) {
            box.of(i * (half - 0.4) - 0.07, i * (half - 0.4) + 0.07, 0.07, 0.3, 3.2, 0x3B4048);
            box.of(i * (half - 0.4) - 0.4, i * (half - 0.4) + 0.4, 0.1, 2.7, 3.4, 0xC8201E);
        }
    }

    /** Una marquesina con su poste, de espaldas a los edificios. */
    static void shelter(VertexConsumer out, Vec3 at, Vec3 way, int color) {
        Box box = new Box(out, at, way, 0);
        box.of(-1.6, 1.6, 0.5, 2.1, 2.25, color);
        box.of(-1.6, -1.5, 0.45, 0, 2.1, GLASS);
        box.of(1.5, 1.6, 0.45, 0, 2.1, GLASS);
        box.of(2.2, 2.35, 0.08, 0, 2.9, 0x3B4048);
        box.of(2, 2.55, 0.1, 2.3, 2.9, color);
    }

    /** Cajas en las medidas del vehiculo: a lo largo, a lo ancho y desde el suelo. */
    record Box(VertexConsumer out, Vec3 at, Vec3 way, double slope) {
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
