package io.github.kikomola.citycraft.core;

import java.util.Collection;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

/**
 * Lo que lleva hecho una ciudad de cada logro.
 *
 * @param progress en partes de unidad, como dice {@link Feat#unit}; lo que esta a cero no va
 * @param done     los conseguidos, que ya no se pierden
 */
public record Feats(Map<Feat, Integer> progress, Set<Feat> done) {
    public static final Feats NONE = new Feats(Map.of(), Set.of());

    /** De cada cien vecinos, los que se mueren y los que acaban los estudios cada dia. */
    private static final int A_DAY = 1;
    /** Los vecinos con los que empiezan a contar los dias seguidos: antes no tiene merito. */
    public static final int FROM = Milestone.CITY.population;
    /** De cada cien que necesitan policia, los que tienen que tenerla. */
    private static final int SAFE = 95;
    /** La contaminacion media que se perdona, de 0 a 100. */
    static final int CLEAN_AIR = 12;

    public Feats {
        progress = Map.copyOf(progress);
        done = Set.copyOf(done);
    }

    public boolean has(Feat feat) {
        return done.contains(feat);
    }

    /** Por donde va, en las mismas unidades que su meta. */
    public int count(Feat feat) {
        return has(feat) ? feat.goal : progress.getOrDefault(feat, 0) / feat.unit();
    }

    /** Lo mismo, de 0 a 1. */
    public double part(Feat feat) {
        return has(feat) ? 1 : (double) progress.getOrDefault(feat, 0) / feat.full();
    }

    /**
     * Pasa un turno.
     *
     * @param before  la ciudad al empezarlo, para saber que incendios se han apagado
     * @param traffic el trafico, los turnos en que se vuelve a mirar
     * @param span    los turnos que pasan entre una vez y otra
     */
    static Feats turn(City before, City city, Coverage coverage, Land land, @Nullable Traffic traffic, int span) {
        Feats feats = city.budget().feats();
        if (feats.done.size() == Feat.values().length) {
            return feats;
        }
        Collection<Building> buildings = city.utilities().buildings();
        boolean grown = city.population() >= FROM;
        long saved = before.fires().keySet().stream().filter(key -> !city.fires().containsKey(key) && city.utilities().building(key) != null).count();
        Map<Feat, Integer> next = new EnumMap<>(Feat.class);
        for (Feat feat : Feat.values()) {
            if (feats.has(feat)) {
                continue;
            }
            int now = feats.progress.getOrDefault(feat, 0);
            long value = switch (feat) {
                case BURIALS -> now + (long) coverage.given(Service.BURIAL) * A_DAY;
                case GRADUATES -> now + (long) (coverage.given(Service.SECONDARY) + coverage.given(Service.UNIVERSITY)) * A_DAY;
                case FIRES -> now + saved * Feat.UNIT;
                case RIDERS -> traffic == null ? now : now + 100L * traffic.riders() * span;
                case EXPORTS -> now + Trade.of(city, coverage).sent();
                case VISITORS -> now + 100L * city.transit().visitors();
                case SAFETY -> grown && coverage.asked(Service.POLICE) > 0 && 100L * coverage.given(Service.POLICE) >= (long) SAFE * coverage.asked(Service.POLICE) ? now + 1 : 0;
                case CLEAN -> grown && buildings.stream().noneMatch(building -> building.kind() == BuildingKind.COAL) ? now + 1 : 0;
                case SPORTS -> sports(buildings);
                case GREEN -> green(buildings, land);
            };
            if (value > 0) {
                next.put(feat, (int) Math.min(value, feat.full()));
            }
        }
        Set<Feat> reached = new HashSet<>(feats.done);
        next.forEach((feat, value) -> {
            if (value >= feat.full()) {
                reached.add(feat);
            }
        });
        reached.forEach(next::remove);
        Feats now = new Feats(next, reached);
        return now.equals(feats) ? feats : now;
    }

    /** Los sitios de deporte. Sin el estadio, falta siempre uno. */
    private static int sports(Collection<Building> buildings) {
        int count = (int) buildings.stream().filter(building -> building.kind().group() == Service.Group.SPORT).count();
        return buildings.stream().anyMatch(building -> building.kind() == BuildingKind.STADIUM) ? count : Math.min(count, Feat.SPORTS.goal - 1);
    }

    /** Los parques y jardines. Con el aire sucio, falta siempre uno. */
    private static int green(Collection<Building> buildings, Land land) {
        int count = (int) buildings.stream().filter(building -> building.kind().group() == Service.Group.LEISURE).count();
        return land.averagePollution() <= CLEAN_AIR ? count : Math.min(count, Feat.GREEN.goal - 1);
    }
}
