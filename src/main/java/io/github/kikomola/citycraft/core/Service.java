package io.github.kikomola.citycraft.core;

import java.util.Locale;

/** Lo que los edificios publicos dan a los demas, yendo por las calles. */
public enum Service {
    GARBAGE(Group.GARBAGE, false, 200, 5, 7),
    POLICE(Group.POLICE, false, 200, 7, 5);

    /** Las pestanas en las que se agrupan sus edificios. */
    public enum Group {
        GARBAGE, POLICE;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public final Group group;
    /** Si solo lo necesita quien vive alli, y no las tiendas ni las fabricas. */
    public final boolean onlyHomes;
    /** Los vecinos que ha tenido que tener la ciudad para que se eche en falta. */
    public final int from;
    /** Lo que sube el valor del suelo donde llega, y lo que baja donde falta. */
    public final int comfort;
    public final int lack;

    Service(Group group, boolean onlyHomes, int from, int comfort, int lack) {
        this.group = group;
        this.onlyHomes = onlyHomes;
        this.from = from;
        this.comfort = comfort;
        this.lack = lack;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Si un edificio lo necesita. */
    public boolean isFor(Building building) {
        Zone zone = building.kind().zone;
        return zone != null && !building.abandoned() && (!onlyHomes || zone.group == Zone.Group.HOMES);
    }
}
