package io.github.kikomola.citycraft.core;

/** Lo que se elige al fundar la ciudad, y no cambia nunca. Del mapa y la semilla sale todo el terreno. */
public record CitySetup(String name, MapKind map, long seed) {
    public static final int NAME_LENGTH = 32;

    public CitySetup {
        name = name.strip();
        if (name.isEmpty() || name.length() > NAME_LENGTH) {
            throw new IllegalArgumentException("Nombre de ciudad no valido: " + name);
        }
    }
}
