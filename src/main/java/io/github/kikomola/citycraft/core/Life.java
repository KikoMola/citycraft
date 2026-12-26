package io.github.kikomola.citycraft.core;

/**
 * Lo que pasa dentro de un edificio de una zona.
 *
 * @param people  vecinos que viven en el
 * @param trouble dias que lleva sin algo que necesita; baja cuando lo tiene
 * @param trash   dias que lleva sin que le recojan la basura; baja mas deprisa de lo que sube
 */
public record Life(int people, int trouble, int trash) {
    static final Life NEW = new Life(0, 0, 0);
    /** Dias sin luz o sin agua que aguanta antes de empezar a vaciarse, de quedar abandonado y de venirse abajo. */
    static final int PATIENCE = 8;
    static final int ABANDON = 30;
    static final int COLLAPSE = 75;
    /** Los dias de basura en la puerta que se aguantan antes de que sea un problema, y los que se quitan cada dia al volver a recogerla. */
    static final int TRASH = 60;
    static final int CLEAN = 4;
}
