package io.github.kikomola.citycraft.client;

import java.util.Locale;

import javax.annotation.Nullable;

/** Las vistas que ensenan un dato sobre el mapa, en el orden de sus botones. */
public enum View {
    TRAFFIC(null), VALUE(null), POLLUTION(null), POWER(Tool.POWER), WATER(Tool.WATER);

    /** La herramienta con la que comparte capa, o {@code null} si tiene la suya. */
    @Nullable
    final Tool tool;

    View(@Nullable Tool tool) {
        this.tool = tool;
    }

    public String key() {
        return "citycraft.view." + name().toLowerCase(Locale.ROOT);
    }
}
