package io.github.kikomola.citycraft.core;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

/** Las especialidades de la industria. Se le da una a un barrio, y sus zonas industriales se dedican a ella. */
public enum Branch {
    LOGGING(Resource.FOREST, Milestone.VILLAGE), FARMING(Resource.FERTILE, Milestone.VILLAGE), FISHING(Resource.SHOALS, Milestone.VILLAGE),
    MINING(Resource.ORE, Milestone.TOWN), QUARRYING(Resource.STONE, Milestone.TOWN), OIL(Resource.OIL, Milestone.CITY),
    METAL(null, Milestone.CITY), CHEMICAL(null, Milestone.BIG_CITY), MACHINERY(null, Milestone.BIG_CITY),
    FOOD(null, Milestone.TOWN), PAPER(null, Milestone.TOWN);

    /** Lo que saca del terreno, o {@code null} si solo transforma. */
    @Nullable
    public final Resource resource;
    /** Lo que tiene que haber llegado a ser la ciudad. Antes, lo suyo hay que importarlo. */
    public final Milestone from;

    Branch(@Nullable Resource resource, Milestone from) {
        this.resource = resource;
        this.from = from;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** La materia prima que saca, o {@code null}. */
    @Nullable
    public Good raw() {
        return Arrays.stream(Good.values()).filter(good -> good.branch == this && good.isRaw()).findFirst().orElse(null);
    }

    /** Lo que sabe fabricar. */
    public List<Good> products() {
        return Arrays.stream(Good.values()).filter(good -> good.branch == this && !good.isRaw()).toList();
    }
}
