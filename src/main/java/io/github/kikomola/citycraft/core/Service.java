package io.github.kikomola.citycraft.core;

import java.util.Locale;

/** Lo que los edificios publicos dan a los demas, yendo por las calles. */
public enum Service {
    GARBAGE(Group.GARBAGE, false, 200, 5, 7, 60),
    POLICE(Group.POLICE, false, 200, 7, 5, 0),
    HEALTH(Group.HEALTH, true, 200, 8, 4, 0),
    BURIAL(Group.HEALTH, true, 300, 0, 4, 90),
    NURSERY(Group.EDUCATION, true, 200, 2, 1, 0),
    PRIMARY(Group.EDUCATION, true, 200, 3, 1, 0),
    SECONDARY(Group.EDUCATION, true, 300, 3, 1, 0),
    UNIVERSITY(Group.EDUCATION, true, 1_000, 3, 1, 0),
    FIRE(Group.FIRE, false, 200, 4, 3, 0),
    LEISURE(Group.LEISURE, true, 300, 7, 2, 0);

    /** Las pestanas en las que se agrupan sus edificios. */
    public enum Group {
        GARBAGE, POLICE, HEALTH, EDUCATION, FIRE, LEISURE,
        /** Las dos primeras son tambien del ocio, pero no caben en una sola pestana. Las maravillas son de todo un poco. */
        SPORT, MONUMENTS, WONDERS;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Los turnos que pasan entre que se vacia el primer edificio y el ultimo. */
    static final int SPREAD = 90;

    public final Group group;
    /** Si solo lo necesita quien vive alli, y no las tiendas ni las fabricas. */
    public final boolean onlyHomes;
    /** Los vecinos que ha tenido que tener la ciudad para que se eche en falta. */
    public final int from;
    /** Lo que sube el valor del suelo donde llega, y lo que baja donde falta. */
    public final int comfort;
    public final int lack;
    /** Los turnos que se aguanta como poco sin el antes de que la gente se vaya, o 0 si no se va por eso. */
    public final int patience;

    Service(Group group, boolean onlyHomes, int from, int comfort, int lack, int patience) {
        this.group = group;
        this.onlyHomes = onlyHomes;
        this.from = from;
        this.comfort = comfort;
        this.lack = lack;
        this.patience = patience;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Los turnos que aguanta sin el un edificio: cada uno los suyos, para que un barrio se vacie poco a poco y de tiempo a arreglarlo. */
    int patience(int building) {
        return patience + (int) Math.floorMod(Noise.hash(building, ordinal(), 41), (long) SPREAD);
    }

    /** Si un edificio lo necesita. */
    public boolean isFor(Building building) {
        Zone zone = building.kind().zone;
        return zone != null && !building.abandoned() && (!onlyHomes || zone.group == Zone.Group.HOMES);
    }
}
