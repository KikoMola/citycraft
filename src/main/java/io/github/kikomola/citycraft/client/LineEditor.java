package io.github.kikomola.citycraft.client;

/** Lo que se puede cambiar de una linea, sea de autobus o de metro. */
public interface LineEditor {
    /** Cual es la elegida, o -1. */
    int chosen();

    /** El nombre que se le ha puesto a la elegida, o nada. */
    String name();

    /** El color con el que se ve. */
    int paint();

    int vehicles();

    int mostVehicles();

    void rename(String name);

    /** Le pone el color siguiente. */
    void recolor();

    /** Le pone o le quita vehiculos. */
    void add(int change);

    boolean canFinish();

    void finish();

    void removeChosen();
}
