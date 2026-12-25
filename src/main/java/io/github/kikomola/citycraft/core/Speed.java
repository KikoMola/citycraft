package io.github.kikomola.citycraft.core;

import java.util.Locale;

/** A que ritmo avanza la ciudad: cuantos pasos de la simulacion se dan en cada tick del servidor. */
public enum Speed {
    PAUSED(0), NORMAL(1), FAST(3), FASTEST(8);

    public final int stepsPerTick;

    Speed(int stepsPerTick) {
        this.stepsPerTick = stepsPerTick;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
