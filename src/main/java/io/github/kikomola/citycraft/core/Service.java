package io.github.kikomola.citycraft.core;

import java.util.Locale;

/** Lo que los edificios publicos dan a los demas, yendo por las calles. */
public enum Service {
    GARBAGE(Group.GARBAGE, false, 5);

    /** Las pestanas en las que se agrupan sus edificios. */
    public enum Group {
        GARBAGE;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public final Group group;
    /** Si solo lo necesita quien vive alli, y no las tiendas ni las fabricas. */
    public final boolean onlyHomes;
    /** Lo que sube el valor del suelo donde llega. */
    public final int comfort;

    Service(Group group, boolean onlyHomes, int comfort) {
        this.group = group;
        this.onlyHomes = onlyHomes;
        this.comfort = comfort;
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
