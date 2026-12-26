package io.github.kikomola.citycraft.core;

/**
 * La luz que cae sobre la ciudad segun donde este el sol. De noche alumbra la luna, desde el otro lado.
 *
 * @param x       hacia donde esta lo que alumbra, con largo 1: al este
 * @param y       hacia arriba
 * @param z       al sur
 * @param direct  el color de la luz directa, en rojo, verde y azul
 * @param ambient el de la que llega a la sombra
 * @param night   cuanto de noche es, de 0 a 1
 */
public record Sun(double x, double y, double z, float[] direct, float[] ambient, float night) {
    public static final double NOON_HEIGHT = 62;
    /** Lo mas bajo que se calcula una sombra, en grados: mas abajo serian infinitas. */
    private static final double LOWEST = 5;
    private static final double MOON = 42;

    private static final float[] HIGH = {0.66F, 0.63F, 0.56F};
    private static final float[] LOW = {0.86F, 0.42F, 0.16F};
    private static final float[] MOONLIGHT = {0.14F, 0.18F, 0.27F};
    private static final float[] DAY_SHADE = {0.50F, 0.55F, 0.66F};
    private static final float[] DUSK_SHADE = {0.44F, 0.40F, 0.52F};
    private static final float[] NIGHT_SHADE = {0.19F, 0.23F, 0.39F};

    /** @param azimuth grados desde el norte hacia el este; @param height sobre el horizonte, o por debajo si es de noche */
    public static Sun at(double azimuth, double height) {
        float night = (float) smooth(2, -8, height);
        double low = smooth(38, 4, height);
        boolean moon = height < -3;
        double up = Math.toRadians(moon ? MOON : Math.max(LOWEST, height));
        double around = Math.toRadians(moon ? azimuth + 180 : azimuth);
        // Al ponerse el sol se va apagando, y la luna tarda un poco en encenderse.
        double strength = moon ? smooth(-3, -10, height) : smooth(-2, 6, height);
        return new Sun(Math.sin(around) * Math.cos(up), Math.sin(up), -Math.cos(around) * Math.cos(up),
                scale(moon ? MOONLIGHT : mix(HIGH, LOW, low), strength), mix(mix(DAY_SHADE, DUSK_SHADE, low), NIGHT_SHADE, night), night);
    }

    /** El sol a una hora del dia, de 0 a 24: sale por el este a las seis y se pone por el oeste a las seis de la tarde. */
    public static Sun atHour(double hour) {
        return at(azimuth(hour), height(hour));
    }

    public static double azimuth(double hour) {
        return (hour - 12) * 15 + 180;
    }

    public static double height(double hour) {
        return NOON_HEIGHT * Math.sin((hour - 6) * Math.PI / 12);
    }

    private static double smooth(double from, double to, double value) {
        double t = Math.clamp((value - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static float[] mix(float[] one, float[] other, double part) {
        float[] mixed = new float[3];
        for (int i = 0; i < 3; i++) {
            mixed[i] = (float) Noise.lerp(part, one[i], other[i]);
        }
        return mixed;
    }

    private static float[] scale(float[] color, double by) {
        return new float[] {(float) (color[0] * by), (float) (color[1] * by), (float) (color[2] * by)};
    }

    /**
     * Hasta que altura queda en sombra cada columna de un mapa de alturas. En lugar de buscar desde cada una hacia el sol, se
     * barre el mapa desde el lado del que viene la luz: cada columna hereda la sombra de la anterior, un poco mas baja.
     *
     * @param heights la altura de cada columna, por filas
     * @param side    lo que mide el mapa
     */
    public float[] shade(float[] heights, int side) {
        float[] shade = new float[heights.length];
        double flat = Math.hypot(x, z);
        if (flat < 1e-3) {
            return shade; // justo encima no hay sombras
        }
        boolean alongX = Math.abs(x) >= Math.abs(z);
        double major = alongX ? x : z;
        double minor = (alongX ? z : x) / Math.abs(major);
        int step = major > 0 ? 1 : -1;
        float drop = (float) (y / flat * Math.hypot(1, minor));
        int whole = (int) Math.floor(minor);
        float part = (float) (minor - whole);
        // La primera fila es la que tiene el sol detras.
        for (int i = 1; i < side; i++) {
            int row = step > 0 ? side - 1 - i : i;
            int before = row + step;
            for (int j = 0; j < side; j++) {
                float one = top(heights, shade, side, alongX, before, j + whole);
                float two = top(heights, shade, side, alongX, before, j + whole + 1);
                shade[alongX ? j * side + row : row * side + j] = Math.max(0, one + (two - one) * part - drop);
            }
        }
        return shade;
    }

    private static float top(float[] heights, float[] shade, int side, boolean alongX, int major, int minor) {
        if (minor < 0 || minor >= side) {
            return 0;
        }
        int index = alongX ? minor * side + major : major * side + minor;
        return Math.max(heights[index], shade[index]);
    }
}
