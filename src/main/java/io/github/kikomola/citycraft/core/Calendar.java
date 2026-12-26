package io.github.kikomola.citycraft.core;

/**
 * La fecha de la ciudad. Meses de 30 dias.
 *
 * @param day   de 1 a 30
 * @param month de 1 a 12
 * @param year  desde 1
 */
public record Calendar(int day, int month, int year) {
    /**
     * Pasos de la simulacion que dura un turno, que es cada cuanto se mueve la ciudad: los vecinos, las obras y las cuentas.
     * Dos segundos a velocidad normal.
     */
    public static final int STEPS_PER_TURN = 40;
    /** Un dia son treinta segundos a velocidad normal, para que de tiempo a verlo pasar. */
    public static final int TURNS_PER_DAY = 15;
    public static final int STEPS_PER_DAY = TURNS_PER_DAY * STEPS_PER_TURN;
    public static final int DAYS_PER_MONTH = 30;
    public static final int MONTHS_PER_YEAR = 12;

    public static long turns(long step) {
        return step / STEPS_PER_TURN;
    }

    public static long days(long step) {
        return step / STEPS_PER_DAY;
    }

    public static Calendar at(long step) {
        long days = days(step);
        long months = days / DAYS_PER_MONTH;
        return new Calendar((int) (days % DAYS_PER_MONTH) + 1, (int) (months % MONTHS_PER_YEAR) + 1,
                (int) (months / MONTHS_PER_YEAR) + 1);
    }

    /** Lo que se lleva de dia, de 0 a 1. */
    public static double dayProgress(long step) {
        return (double) (step % STEPS_PER_DAY) / STEPS_PER_DAY;
    }
}
