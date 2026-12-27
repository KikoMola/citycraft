package io.github.kikomola.citycraft.core;

import java.util.Comparator;
import java.util.List;

/** Los visitantes: gente de fuera que viene a pasar el dia. Cuantos quieren venir sale de lo que hay que ver, y cuantos pueden, de por donde se llega. */
public final class Tourism {
    /** Lo que deja cada uno en la ciudad, sin contar el billete. */
    public static final int SPENDING = 4;
    /** De cada cien que querrian venir, los que lo hacen de cada forma si la hay. */
    static final int BY_ROAD = 20;
    /** Lo que ocupan de la autopista, en tanto por ciento: como mucho, como poco, y hasta donde la llenan con lo que ya va por ella. */
    static final int ROAD_MOST = 40;
    static final int ROAD_LEAST = 10;
    static final int ROAD_FULL = 80;
    static final int BY_TRAIN = 30;
    static final int BY_BOAT = 20;
    static final int BY_PROPELLER = 20;
    static final int BY_JET = 45;
    /** Los que vienen de mas con la gran noria, en tanto por ciento. */
    static final int WHEEL = 50;
    /** Entre cuantos sitios se reparten. */
    private static final int SIGHTS = 6;

    private Tourism() {
    }

    /** Los que atrae un edificio al dia. */
    public static int appeal(Building building) {
        BuildingKind kind = building.kind();
        if (building.abandoned()) {
            return 0;
        }
        if (kind == BuildingKind.STADIUM) {
            return 260;
        }
        if (kind.isWonder()) {
            return kind == BuildingKind.OLYMPIC_STADIUM ? 1_200 : kind == BuildingKind.GREAT_WHEEL ? 700 : kind.cost / 500;
        }
        if (kind.group() == Service.Group.MONUMENTS) {
            return kind.cost / 130;
        }
        if (kind.service == Service.LEISURE) {
            return kind.cost / 500;
        }
        return kind.zone == null ? 0 : switch (kind.zone.group) {
            case CULTURE -> building.room() * 2;
            case LEISURE -> building.room() * 3 / 2;
            case SHOPS -> building.room() / 6;
            default -> 0;
        };
    }

    /** Los que atrae una ciudad. */
    public static int appeal(City city) {
        return city.utilities().buildings().stream().mapToInt(Tourism::appeal).sum();
    }

    /** Lo que mas se visita. */
    static List<Building> sights(City city) {
        return city.utilities().buildings().stream().filter(building -> appeal(building) > 0).sorted(Comparator.comparingInt((Building building) -> -appeal(building)).thenComparingInt(Building::key)).limit(SIGHTS).toList();
    }

    /** Los que van a un edificio, de todos los que vienen. */
    public static int visiting(City city, Building building, int visitors) {
        return (int) ((long) visitors * appeal(building) / Math.max(1, appeal(city)));
    }
}
