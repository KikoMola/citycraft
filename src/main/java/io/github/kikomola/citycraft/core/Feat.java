package io.github.kikomola.citycraft.core;

import java.util.Locale;

/** Los logros de una ciudad. Cada uno abre una maravilla. */
public enum Feat {
    /** Vecinos enterrados o incinerados. */
    BURIALS(Kind.SUM, 2_000),
    /** Sitios donde hacer deporte, con el estadio entre ellos. */
    SPORTS(Kind.NOW, 12),
    /** Vecinos que acaban los estudios en un instituto o en la universidad. */
    GRADUATES(Kind.SUM, 3_000),
    /** Incendios apagados a tiempo. */
    FIRES(Kind.SUM, 15),
    /** Dias seguidos con policia en casi toda la ciudad. */
    SAFETY(Kind.STREAK, 60),
    /** Viajeros del transporte publico. */
    RIDERS(Kind.SUM, 50_000),
    /** Mercancias exportadas. */
    EXPORTS(Kind.SUM, 20_000),
    /** Parques y jardines, con el aire limpio. */
    GREEN(Kind.NOW, 30),
    /** Dias seguidos sin quemar carbon. */
    CLEAN(Kind.STREAK, 60),
    /** Visitantes de fuera. */
    VISITORS(Kind.SUM, 50_000);

    /** Lo que se va sumando, lo que se cuenta en dias seguidos, y lo que se tiene ahora mismo. */
    enum Kind {
        SUM, STREAK, NOW
    }

    /** En cuanto se parte cada unidad de lo que se suma: lo de cada turno es una parte pequena de lo de un dia. */
    static final int UNIT = 100 * Calendar.TURNS_PER_DAY;

    final Kind kind;
    public final int goal;

    Feat(Kind kind, int goal) {
        this.kind = kind;
        this.goal = goal;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** La maravilla que abre. */
    public BuildingKind wonder() {
        return switch (this) {
            case BURIALS -> BuildingKind.LIFE_INSTITUTE;
            case SPORTS -> BuildingKind.OLYMPIC_STADIUM;
            case GRADUATES -> BuildingKind.GREAT_LIBRARY;
            case FIRES -> BuildingKind.WATCHTOWER;
            case SAFETY -> BuildingKind.PALACE_OF_JUSTICE;
            case RIDERS -> BuildingKind.TRANSIT_HUB;
            case EXPORTS -> BuildingKind.EXPO_PALACE;
            case GREEN -> BuildingKind.ANCIENT_TREE;
            case CLEAN -> BuildingKind.SOLAR_CROWN;
            case VISITORS -> BuildingKind.GREAT_WHEEL;
        };
    }

    /** Si se cuenta en dias seguidos. */
    public boolean isStreak() {
        return kind == Kind.STREAK;
    }

    /** Las partes que tiene cada unidad de lo que se cuenta. */
    int unit() {
        return switch (kind) {
            case SUM -> UNIT;
            case STREAK -> Calendar.TURNS_PER_DAY;
            case NOW -> 1;
        };
    }

    int full() {
        return goal * unit();
    }
}
