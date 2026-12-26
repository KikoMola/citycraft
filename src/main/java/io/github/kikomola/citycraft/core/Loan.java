package io.github.kikomola.citycraft.core;

import java.util.Locale;

/** Los prestamos que da el banco. Los grandes, solo a ciudades que ya tienen vecinos. */
public enum Loan {
    SMALL(10_000, 24, 460, Milestone.HAMLET), MEDIUM(30_000, 48, 720, Milestone.VILLAGE), LARGE(60_000, 72, 1_000, Milestone.CITY);

    public final int amount;
    public final int days;
    /** Lo que se paga cada dia. */
    public final int payment;
    /** Lo que tiene que haber llegado a ser la ciudad para que lo den. */
    public final Milestone from;

    Loan(int amount, int days, int payment, Milestone from) {
        this.amount = amount;
        this.days = days;
        this.payment = payment;
        this.from = from;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
