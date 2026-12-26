package io.github.kikomola.citycraft.client;

import java.util.Arrays;
import java.util.Locale;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.Service;

/** Las vistas que ensenan un dato sobre el mapa, en el orden de sus botones. */
public enum View {
    TRAFFIC((Tool) null), VALUE((Tool) null), POLLUTION((Tool) null), POWER(Tool.POWER), WATER(Tool.WATER), GARBAGE(Service.GARBAGE), POLICE(Service.POLICE),
    HEALTH(Service.HEALTH), BURIAL(Service.BURIAL);

    /** La herramienta con la que comparte capa, o {@code null} si tiene la suya. */
    @Nullable
    final Tool tool;

    /** El servicio que ensena, si es de alguno. */
    @Nullable
    public final Service service;

    View(@Nullable Tool tool) {
        this.tool = tool;
        this.service = null;
    }

    View(Service service) {
        this.tool = null;
        this.service = service;
    }

    static View of(Service service) {
        return Arrays.stream(values()).filter(view -> view.service == service).findFirst().orElseThrow();
    }

    public String key() {
        return "citycraft.view." + name().toLowerCase(Locale.ROOT);
    }
}
