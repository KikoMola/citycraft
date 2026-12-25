package io.github.kikomola.citycraft.core;

import java.util.Locale;

/** Los mapas que hay para fundar una ciudad. */
public enum MapKind {
    /** Llanura casi lisa con un rio y una laguna. */
    PLAINS,
    /** Colinas, un rio que las parte y costa. */
    BAY;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
