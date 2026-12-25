package io.github.kikomola.citycraft.core;

/**
 * El estado de la ciudad: la unica fuente de verdad. Es inmutable y avanza a pasos fijos, asi que da lo mismo a que
 * velocidad se juegue: el mismo paso trae siempre el mismo resultado.
 *
 * @param step       pasos de la simulacion desde la fundacion
 * @param money      dinero en caja
 * @param population vecinos
 */
public record City(long step, long money, int population) {
    public static final long STARTING_MONEY = 70_000;

    public static City found() {
        return new City(0, STARTING_MONEY, 0);
    }

    public Calendar date() {
        return Calendar.at(step);
    }

    /** Un paso de la simulacion. */
    public City advance() {
        return new City(step + 1, money, population);
    }

    public City advance(int steps) {
        City city = this;
        for (int i = 0; i < steps; i++) {
            city = city.advance();
        }
        return city;
    }
}
