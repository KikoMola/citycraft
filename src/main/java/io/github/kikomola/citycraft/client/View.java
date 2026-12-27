package io.github.kikomola.citycraft.client;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.Service;

/** Las vistas que ensenan un dato sobre el mapa, en el orden de sus botones. */
public enum View {
    TRAFFIC, TRANSIT, VALUE, POLLUTION, POWER(Tool.POWER), WATER(Tool.WATER), GARBAGE(Service.GARBAGE), POLICE(Service.POLICE),
    HEALTH(Service.HEALTH), BURIAL(Service.BURIAL),
    EDUCATION(Service.NURSERY, Service.PRIMARY, Service.SECONDARY, Service.UNIVERSITY), FIRE(Service.FIRE), LEISURE(Service.LEISURE), RESOURCES, UNDERGROUND;

    /** La herramienta con la que comparte capa, o {@code null} si tiene la suya. */
    @Nullable
    final Tool tool;

    /** Los servicios que ensena, si es de alguno. */
    public final List<Service> services;

    View(Tool tool) {
        this.tool = tool;
        this.services = List.of();
    }

    View(Service... services) {
        this.tool = null;
        this.services = List.of(services);
    }

    static View of(Service service) {
        return Arrays.stream(values()).filter(view -> view.services.contains(service)).findFirst().orElseThrow();
    }

    public String key() {
        return "citycraft.view." + name().toLowerCase(Locale.ROOT);
    }
}
