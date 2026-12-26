package io.github.kikomola.citycraft.core;

import java.util.Locale;

/** Los prestamos que da el banco. Los grandes, solo a ciudades que ya tienen vecinos. */
public enum Loan {
    SMALL(10_000, 12, 920, 0), MEDIUM(30_000, 24, 1_440, 100), LARGE(60_000, 36, 2_000, 400);

    public final int amount;
    public final int months;
    /** Lo que se paga cada mes. */
    public final int payment;
    /** Vecinos que hacen falta para que lo den. */
    public final int population;

    Loan(int amount, int months, int payment, int population) {
        this.amount = amount;
        this.months = months;
        this.payment = payment;
        this.population = population;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
