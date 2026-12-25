package io.github.kikomola.citycraft.core;

/**
 * Ruido de gradiente 2D determinista. Solo usa aritmetica basica, para que cliente y servidor calculen el mismo
 * terreno aunque corran en maquinas distintas.
 */
final class Noise {
    private static final double DIAGONAL = Math.sqrt(0.5);

    private final long seed;

    Noise(long seed) {
        this.seed = seed;
    }

    static long mix(long h) {
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        h *= 0xc4ceb9fe1a85ec53L;
        return h ^ (h >>> 33);
    }

    static long hash(long seed, long x, long z) {
        return mix(mix(seed + x * 0x9E3779B97F4A7C15L) + z * 0xC2B2AE3D27D4EB4FL);
    }

    /** Azar entre 0 y 1 fijo por posicion. */
    static double roll(long seed, long x, long z) {
        return (hash(seed, x, z) >>> 11) * 0x1.0p-53;
    }

    private double grad(int ix, int iz, double dx, double dz) {
        return switch ((int) (hash(seed, ix, iz) >>> 61)) {
            case 0 -> dx;
            case 1 -> -dx;
            case 2 -> dz;
            case 3 -> -dz;
            case 4 -> (dx + dz) * DIAGONAL;
            case 5 -> (dx - dz) * DIAGONAL;
            case 6 -> (dz - dx) * DIAGONAL;
            default -> -(dx + dz) * DIAGONAL;
        };
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    static double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }

    /** De 0 a 1 con entrada y salida suaves entre dos valores. */
    static double smooth(double from, double to, double value) {
        double t = Math.clamp((value - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Entre -1 y 1, aunque casi nunca pasa de 0,7. */
    double sample(double x, double z) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        double fx = x - ix;
        double fz = z - iz;
        double u = fade(fx);
        return lerp(fade(fz),
                lerp(u, grad(ix, iz, fx, fz), grad(ix + 1, iz, fx - 1, fz)),
                lerp(u, grad(ix, iz + 1, fx, fz - 1), grad(ix + 1, iz + 1, fx - 1, fz - 1)));
    }

    double fbm(double x, double z, int octaves) {
        double sum = 0;
        double amplitude = 1;
        double total = 0;
        for (int i = 0; i < octaves; i++) {
            sum += amplitude * sample(x, z);
            total += amplitude;
            amplitude *= 0.5;
            x = x * 2 + 17.3;
            z = z * 2 + 9.7;
        }
        return sum / total;
    }
}
