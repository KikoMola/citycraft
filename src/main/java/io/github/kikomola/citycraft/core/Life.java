package io.github.kikomola.citycraft.core;

/**
 * Lo que pasa dentro de un edificio de una zona.
 *
 * @param people  vecinos que viven en el; si es menos de cero, los turnos que faltan para que se pueda entrar a vivir
 * @param trouble turnos que lleva sin algo que necesita; baja cuando lo tiene
 * @param trash   turnos que lleva sin que le recojan la basura; baja mas deprisa de lo que sube
 * @param dead    lo mismo, sin que nadie se lleve a los muertos
 */
public record Life(int people, int trouble, int trash, int dead) {
    static final Life NEW = new Life(0, 0, 0, 0);

    /** Una casa en obras. */
    static Life rising(Building building) {
        return new Life(-Math.max(1, building.effort() * 20 / Calendar.STEPS_PER_TURN), 0, 0, 0);
    }

    /** Turnos sin luz o sin agua que aguanta antes de empezar a vaciarse, de quedar abandonado y de venirse abajo. */
    static final int PATIENCE = 8;
    static final int ABANDON = 30;
    static final int COLLAPSE = 75;
    /** Los turnos de espera que se quitan cada dia al volver a tener un servicio. */
    private static final int RELIEF = 4;

    /** Los turnos que se llevan esperando un servicio que vacia edificios, tras uno mas. */
    static int wait(Service service, int before, boolean lacks) {
        return lacks ? Math.min(before + 1, service.patience + Service.SPREAD) : Math.max(0, before - RELIEF);
    }
}
