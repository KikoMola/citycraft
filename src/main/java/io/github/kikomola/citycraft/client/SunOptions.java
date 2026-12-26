package io.github.kikomola.citycraft.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Como quiere la luz quien juega. Es cosa de cada uno: no viaja ni va con la partida. */
public final class SunOptions {
    /** Por la espalda de la camara y algo a la derecha: asi se ven las fachadas, y las sombras caen hacia el fondo. */
    public static final double AZIMUTH = 140;
    public static final double HEIGHT = 46;
    public static final double LOWEST = -30;

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    /** Si el sol sigue la hora de la ciudad o se queda quieto. */
    public static final ModConfigSpec.BooleanValue MOVES = BUILDER.define("sun_moves", false);
    public static final ModConfigSpec.DoubleValue DIRECTION = BUILDER.defineInRange("sun_direction", AZIMUTH, 0, 360);
    public static final ModConfigSpec.DoubleValue ELEVATION = BUILDER.defineInRange("sun_height", HEIGHT, LOWEST, 90);
    public static final ModConfigSpec.BooleanValue SHADOWS = BUILDER.define("shadows", true);
    /** Las ventanas, las farolas y los faros encendidos cuando se hace de noche. */
    public static final ModConfigSpec.BooleanValue LIGHTS = BUILDER.define("night_lights", true);
    /** El volumen de lo que suena en la ciudad. No tiene que ver con el sol, pero va en el mismo archivo. */
    public static final ModConfigSpec.DoubleValue VOLUME = BUILDER.defineInRange("city_volume", 0.7, 0, 1);
    /** Si se ensenan los primeros pasos en las ciudades nuevas. */
    public static final ModConfigSpec.BooleanValue GUIDE = BUILDER.define("first_steps", true);
    static final ModConfigSpec SPEC = BUILDER.build();

    private SunOptions() {
    }

    public static void save() {
        SPEC.save();
    }

    /** Todo como al principio. */
    public static void reset() {
        MOVES.set(false);
        DIRECTION.set(AZIMUTH);
        ELEVATION.set(HEIGHT);
        SHADOWS.set(true);
        LIGHTS.set(true);
        save();
    }
}
