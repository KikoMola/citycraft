package io.github.kikomola.citycraft.core;

/** Los niveles de lo que crece en las zonas, y lo que pide cada uno. */
public final class Grade {
    /** El ultimo de casi todo, y el de las oficinas. */
    public static final int MOST = 3;
    public static final int HIGHEST = 5;
    /** Lo que tiene que valer el suelo de las casas y las tiendas para estar en cada nivel. */
    private static final int[] VALUE = {0, 55, 70};
    /** Lo que tienen que haber estudiado los vecinos, en tanto por ciento. */
    private static final int[] STUDIES = {0, 0, 40};
    /** Las fabricas no miran el suelo: necesitan gente preparada. */
    private static final int[] FACTORY_STUDIES = {0, 25, 60};
    /** Las oficinas quieren las dos cosas, cada vez mas. */
    private static final int[] OFFICE_VALUE = {0, 50, 58, 66, 74};
    private static final int[] OFFICE_STUDIES = {0, 15, 30, 50, 70};
    /** Lo que se puede perder de cada cosa antes de bajar, para que un edificio no suba y baje sin parar. */
    private static final int SLACK = 12;

    private Grade() {
    }

    /** Lo que crece una cifra del primer nivel: la mitad mas en cada uno. */
    static int grown(int first, int grade) {
        return first * (grade + 1) / 2;
    }

    /** El valor del suelo que pide un nivel, o 0 si da igual. */
    public static int value(Zone zone, int grade) {
        return switch (zone.group) {
            case INDUSTRY -> 0;
            case OFFICES -> OFFICE_VALUE[grade - 1];
            default -> VALUE[grade - 1];
        };
    }

    /** Los estudios que pide un nivel, en tanto por ciento. */
    public static int studies(Zone zone, int grade) {
        return switch (zone.group) {
            case INDUSTRY -> FACTORY_STUDIES[grade - 1];
            case OFFICES -> OFFICE_STUDIES[grade - 1];
            default -> STUDIES[grade - 1];
        };
    }

    /** Si un edificio puede subir. */
    static boolean rises(Building building, double value, int studies) {
        Zone zone = building.kind().zone;
        return building.grade() < building.kind().grades() && value >= value(zone, building.grade() + 1) && studies * 100 >= studies(zone, building.grade() + 1) * City.EDUCATED;
    }

    /** Si no se merece ya el nivel que tiene. */
    static boolean falls(Building building, double value, int studies) {
        Zone zone = building.kind().zone;
        return building.grade() > 1 && (value < value(zone, building.grade()) - SLACK || studies * 100 < (studies(zone, building.grade()) - SLACK) * City.EDUCATED);
    }
}
