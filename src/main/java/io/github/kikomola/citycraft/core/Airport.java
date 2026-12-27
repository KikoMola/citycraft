package io.github.kikomola.citycraft.core;

/** Los aeropuertos: edificios de una pieza, con su pista. Parte de los que viajan fuera de la ciudad va en avion. */
public final class Airport {
    /** Lo que se cobra por cada viajero y trayecto, en centesimas. */
    public static final int FEE = 200;
    /** De cada cien que viajan fuera, los que van en avion si hay sitio. */
    static final int FLYING = 35;
    /** Lo que puede cambiar el terreno de una punta a otra: se allana mas que para un edificio corriente. */
    static final int UNEVEN = 14;

    private Airport() {
    }

    /** Viajeros al dia que caben. */
    public static int room(BuildingKind kind) {
        return switch (kind) {
            case AIRFIELD -> 300;
            case AIRPORT -> 1_200;
            default -> 0;
        };
    }

    /** Si llega alguien: sin una calle delante no sale ningun avion. */
    public static boolean isOpen(City city, Building building) {
        return building.kind().isAirport() && Freight.hasStreet(city, building);
    }

    /** La entrada: a ella se va andando desde una parada, y no al centro de la pista. */
    static Building entrance(Building airport) {
        int x = airport.x() + airport.width() / 2 - 1;
        int z = airport.z() + airport.depth() / 2 - 1;
        BuildingKind kind = BuildingKind.APARTMENTS; // solo cuenta lo que mide: dos por dos
        return switch (airport.facing()) {
            case 0 -> new Building(kind, x, airport.z(), airport.level());
            case 1 -> new Building(kind, airport.x() + airport.width() - 2, z, airport.level());
            case 2 -> new Building(kind, x, airport.z() + airport.depth() - 2, airport.level());
            default -> new Building(kind, airport.x(), z, airport.level());
        };
    }
}
