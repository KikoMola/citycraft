package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hace pasar el tiempo. Lo que cuesta calcular se guarda mientras no cambie lo construido, pero el resultado depende solo
 * de la ciudad: la misma ciudad da siempre la misma.
 */
public final class Simulation {
    /** Edificios que salen al dia por zona, en centesimas, con la demanda al maximo. */
    private static final int GROWTH = 60;

    private final Terrain terrain;

    // Lo calculado para la ultima red.
    private RoadNetwork roads;
    private Utilities utilities;
    private PowerStatus power;
    private WaterStatus water;
    private RoadNetwork frontsOf;
    private List<Zones.Front> fronts;

    public Simulation(Terrain terrain) {
        this.terrain = terrain;
    }

    public City advance(City city, int steps) {
        for (int i = 0; i < steps; i++) {
            city = city.next();
            if (city.step() % Calendar.STEPS_PER_DAY == 0) {
                city = day(city);
            }
        }
        return city;
    }

    private void look(City city) {
        if (city.roads() != roads || city.utilities() != utilities) {
            roads = city.roads();
            utilities = city.utilities();
            power = PowerStatus.of(terrain, roads, utilities);
            water = WaterStatus.of(roads, utilities, power);
        }
        if (city.roads() != frontsOf) {
            frontsOf = city.roads();
            fronts = Zones.fronts(frontsOf);
        }
    }

    private City day(City city) {
        look(city);
        return grow(live(city));
    }

    /** Los vecinos entran y salen, y lo que lleva mucho tiempo sin algo se abandona. */
    private City live(City city) {
        Map<Integer, Life> life = new HashMap<>();
        Collection<Building> changed = new ArrayList<>();
        Collection<Integer> fallen = new ArrayList<>();
        int population = 0;
        for (Building building : city.utilities().buildings()) {
            if (building.kind().zone == null) {
                continue;
            }
            int key = building.key();
            Life now = city.life().getOrDefault(key, Life.NEW);
            boolean well = !building.abandoned() && power.served().contains(key) && water.served().contains(key);
            int trouble = well ? Math.max(0, now.trouble() - 2) : now.trouble() + 1;
            int people = now.people();
            if (building.kind().zone.group == Zone.Group.HOMES) {
                int step = Math.max(1, building.kind().room / 10);
                people = trouble > Life.PATIENCE ? Math.max(0, people - step) : well ? Math.min(building.kind().room, people + step) : people;
            }
            if (building.abandoned() && trouble > Life.COLLAPSE) {
                fallen.add(key);
                continue;
            }
            if (!building.abandoned() && trouble > Life.ABANDON) {
                changed.add(building.abandon());
                people = 0;
            }
            population += people;
            life.put(key, new Life(people, trouble));
        }
        Utilities next = changed.isEmpty() && fallen.isEmpty() ? city.utilities() : city.utilities().replace(changed, fallen);
        return city.with(next, life, population);
    }

    /** Levanta edificios donde haya zona, calle, luz, agua y demanda. */
    private City grow(City city) {
        Demand demand = Demand.of(city);
        List<Building> built = new ArrayList<>();
        Utilities now = city.utilities();
        for (Zone.Group group : Zone.Group.values()) {
            long roll = Noise.hash(city.step(), group.ordinal(), 17);
            int chance = demand.of(group) * GROWTH / 100;
            int count = chance / 100 + (Math.floorMod(roll, 100) < chance % 100 ? 1 : 0);
            for (int i = 0; i < count; i++) {
                List<Zones.Plot> plots = city.zones().plots(terrain, city.roads(), now, fronts, group).stream()
                        .filter(this::hasServices).toList();
                if (plots.isEmpty()) {
                    break;
                }
                Building building = plots.get((int) Math.floorMod(Noise.hash(roll, i, 3), (long) plots.size())).building();
                built.add(building);
                now = now.with(building);
            }
        }
        return built.isEmpty() ? city : city.with(now, city.life(), city.population());
    }

    /** Con agua y luz en la calle, y un poste que alcance el solar. */
    private boolean hasServices(Zones.Plot plot) {
        Building building = plot.building();
        if (!power.served().contains(plot.node()) || !water.served().contains(plot.node())) {
            return false;
        }
        for (int x = 0; x < building.width(); x++) {
            for (int z = 0; z < building.depth(); z++) {
                if (power.covered().contains(Road.node(building.x() + x, building.z() + z))) {
                    return true;
                }
            }
        }
        return false;
    }
}
