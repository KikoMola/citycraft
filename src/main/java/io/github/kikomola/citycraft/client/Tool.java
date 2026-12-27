package io.github.kikomola.citycraft.client;

import java.util.Locale;

/** Las herramientas de la barra de abajo, en su orden. */
public enum Tool {
    ROADS, ZONES, POWER, WATER, SERVICES, INDUSTRY, TRANSPORT, LAND, BULLDOZE;

    public String key() {
        return "citycraft.tool." + name().toLowerCase(Locale.ROOT);
    }
}
