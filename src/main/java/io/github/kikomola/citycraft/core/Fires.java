package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Los incendios. Son pocos: con bomberos cerca se quedan en un susto, y sin ellos se pierde el edificio y puede arder el de al lado. */
public final class Fires {
    /** De cada millon de edificios, los que se incendian cada turno. Las fabricas, el triple; con bomberos, la mitad. */
    private static final int CHANCE = 100;
    /** Lo mas que arde a la vez por azar. Lo que se propaga no cuenta. */
    private static final int MOST = 2;
    /** Los turnos que tarda en apagarse con bomberos, y en quemarse del todo sin ellos. */
    static final int PUT_OUT = 4;
    static final int BURNT = 14;
    /** De cada cien vecinos de un edificio en llamas, los que prenden cada turno, y a cuantas celdas alcanza. */
    private static final int SPREAD = 1;
    private static final double NEAR = 1.5;

    private Fires() {
    }

    /** Pasa un turno. @return la misma ciudad si no arde nada */
    static City turn(City city, Coverage coverage) {
        if (city.fires().isEmpty() && !city.needs().contains(Service.FIRE)) {
            return city;
        }
        Map<Integer, Integer> fires = new HashMap<>();
        List<Integer> burnt = new ArrayList<>();
        List<Building> buildings = city.utilities().buildings().stream().filter(building -> building.kind().zone != null).sorted(Comparator.comparingInt(Building::key)).toList();
        for (Building building : buildings) {
            Integer turns = city.fires().get(building.key());
            if (turns == null) {
                continue;
            }
            // Si los bomberos llegan tarde porque se acaban de construir, apagan lo que quede.
            boolean helped = coverage.serves(Service.FIRE, building.key()) || building.abandoned() && coverage.given(Service.FIRE) > 0;
            if (helped && turns + 1 >= (coverage.has(BuildingKind.WATCHTOWER) ? PUT_OUT / 2 : PUT_OUT)) {
                continue;
            }
            if (turns + 1 >= BURNT) {
                burnt.add(building.key());
            } else {
                fires.put(building.key(), turns + 1);
            }
            for (Building other : helped ? List.<Building>of() : buildings) {
                if (!city.fires().containsKey(other.key()) && gap(building, other) <= NEAR
                        && Math.floorMod(Noise.hash(city.step(), building.key() * 31 + other.key(), 71), 100) < SPREAD) {
                    fires.putIfAbsent(other.key(), 0);
                }
            }
        }
        if (city.needs().contains(Service.FIRE) && fires.size() < MOST) {
            for (Building building : buildings) {
                int chance = CHANCE * (building.kind().zone == Zone.INDUSTRY ? 3 : 1) / (coverage.serves(Service.FIRE, building.key()) ? 2 : 1) / (coverage.has(BuildingKind.WATCHTOWER) ? 4 : 1);
                if (!city.fires().containsKey(building.key()) && Math.floorMod(Noise.hash(city.step(), building.key(), 67), 1_000_000) < chance && fires.size() < MOST) {
                    fires.putIfAbsent(building.key(), 0);
                }
            }
        }
        City next = fires.equals(city.fires()) ? city : city.withFires(fires);
        if (burnt.isEmpty()) {
            return next;
        }
        Map<Integer, Life> life = new HashMap<>(city.life());
        burnt.forEach(life::remove);
        return next.with(city.utilities().replace(List.of(), burnt), life, life.values().stream().mapToInt(Life::people).sum());
    }

    /** Las celdas que hay entre dos edificios. */
    private static double gap(Building one, Building other) {
        int dx = Math.max(0, Math.max(one.x() - other.x() - other.width(), other.x() - one.x() - one.width()));
        int dz = Math.max(0, Math.max(one.z() - other.z() - other.depth(), other.z() - one.z() - one.depth()));
        return Math.hypot(dx, dz);
    }
}
