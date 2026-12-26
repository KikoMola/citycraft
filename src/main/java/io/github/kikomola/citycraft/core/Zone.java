package io.github.kikomola.citycraft.core;

import java.util.List;
import java.util.Locale;

/** Para que se reserva una celda. */
public enum Zone {
    RES_LOW(Group.HOMES, false), RES_HIGH(Group.HOMES, true), COM_LOW(Group.SHOPS, false), COM_HIGH(Group.SHOPS, true), INDUSTRY(Group.INDUSTRY, false),
    LEISURE_LOW(Group.LEISURE, false), LEISURE_HIGH(Group.LEISURE, true), CULTURE_LOW(Group.CULTURE, false), CULTURE_HIGH(Group.CULTURE, true),
    /** No tiene densidades: empieza siendo un edificio pequeno y acaba en rascacielos. */
    OFFICES(Group.OFFICES, true);

    /** Lo que comparte demanda. El ocio y la cultura son comercios: pagan su mismo impuesto. */
    public enum Group {
        HOMES(100), SHOPS(100), INDUSTRY(100),
        /** Deja mas dinero, pero hace ruido. */
        LEISURE(135),
        /** Deja menos, pero mejora el barrio. */
        CULTURE(70),
        /** Piden gente con estudios, y le quitan sitio a la industria. */
        OFFICES(110);

        /** En el orden en el que se ensenan. */
        public static final List<Group> SHOWN = List.of(HOMES, SHOPS, LEISURE, CULTURE, INDUSTRY, OFFICES);
        /** Los que tienen un impuesto propio. */
        public static final List<Group> TAXED = List.of(HOMES, SHOPS, INDUSTRY, OFFICES);

        /** Los impuestos que paga, en tanto por ciento de los normales. */
        public final int pays;

        Group(int pays) {
            this.pays = pays;
        }

        /** Si es de los que venden algo. */
        public boolean isTrade() {
            return this == SHOPS || this == LEISURE || this == CULTURE;
        }
    }

    /** En el orden en el que se ensenan. */
    public static final List<Zone> SHOWN = List.of(RES_LOW, RES_HIGH, COM_LOW, COM_HIGH, LEISURE_LOW, LEISURE_HIGH, CULTURE_LOW, CULTURE_HIGH, INDUSTRY, OFFICES);

    public final Group group;
    /** Si crecen bloques y torres. */
    public final boolean dense;

    Zone(Group group, boolean dense) {
        this.group = group;
        this.dense = dense;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
