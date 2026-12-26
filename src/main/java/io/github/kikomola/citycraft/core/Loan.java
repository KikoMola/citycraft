package io.github.kikomola.citycraft.core;

import java.util.Locale;

/** Los prestamos que da el banco. Los grandes, solo a ciudades que ya tienen vecinos. */
public enum Loan {
    SMALL(10_000, 24, 460, 0), MEDIUM(30_000, 48, 720, 100), LARGE(60_000, 72, 1_000, 400);

    public final int amount;
    public final int days;
    /** Lo que se paga cada dia. */
    public final int payment;
    /** Vecinos que hacen falta para que lo den. */
    public final int population;

    Loan(int amount, int days, int payment, int population) {
        this.amount = amount;
        this.days = days;
        this.payment = payment;
        this.population = population;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
