package io.github.kikomola.citycraft.core;

import java.util.Locale;

/** Para que se reserva una celda. */
public enum Zone {
    RES_LOW(Group.HOMES), RES_HIGH(Group.HOMES), COM_LOW(Group.SHOPS), COM_HIGH(Group.SHOPS), INDUSTRY(Group.INDUSTRY);

    /** Lo que comparte demanda. */
    public enum Group {
        HOMES, SHOPS, INDUSTRY
    }

    public final Group group;

    Zone(Group group) {
        this.group = group;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
