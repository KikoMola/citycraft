package io.github.kikomola.citycraft.core;

import java.util.Locale;

/** Lo que hay en el terreno y se puede sacar. No se agota. */
public enum Resource {
    FOREST(0x2F8F3A), FERTILE(0xD9A93A), SHOALS(0x3FA9F5), ORE(0xC4643A), STONE(0xA7AFB8), OIL(0x7A4FB5);

    /** Lo que tiene que haber en un solar, de 0 a 1, para que merezca la pena sacarlo. */
    public static final double LEAST = 0.3;

    /** El color con el que se ensena. */
    public final int color;

    Resource(int color) {
        this.color = color;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
