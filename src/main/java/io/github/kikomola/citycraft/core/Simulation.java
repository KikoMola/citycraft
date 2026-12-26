package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Hace pasar el tiempo. Lo que cuesta calcular se guarda mientras no cambie lo construido, pero el resultado depende solo
 * de la ciudad: la misma ciudad da siempre la misma.
 */
public final class Simulation {
    /** Edificios que salen al dia por zona, en centesimas, con la demanda al maximo. */
    private static final int GROWTH = 60;
    /** Entre cuantos solares se elige. */
    private static final int CHOICES = 4;
    /** Lo que puede el capricho frente al valor del suelo. */
    private static final int WHIM = 25;
    /** Cada cuanto se vuelve a mirar el trafico. */
    private static final int TRAFFIC_DAYS = 5;
    /** El impuesto a partir del cual los vecinos empiezan a marcharse. */
    private static final int HIGH_TAX = 12;

    private final Terrain terrain;

    // Lo calculado para la ultima red.
    private RoadNetwork roads;
    private Utilities utilities;
    private PowerStatus power;
    private WaterStatus water;
    private RoadNetwork frontsOf;
    private Land land;
    private Coverage coverage;
    private Set<Integer> stuffed;
    private Set<Service> needed;
    private List<Zones.Front> fronts;

    public Simulation(Terrain terrain) {
        this.terrain = terrain;
    }

    public City advance(City city, int steps) {
        for (int i = 0; i < steps && !city.budget().broke(); i++) {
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
            coverage = null;
        }
        if (coverage == null || !needed.equals(city.needs()) || !stuffed.equals(city.stuffed())) {
            needed = city.needs();
            stuffed = city.stuffed();
            coverage = Coverage.of(roads, utilities, power, water, stuffed, needed);
        }
        if (city.roads() != frontsOf) {
            frontsOf = city.roads();
            fronts = Zones.fronts(frontsOf);
        }
    }

    private Land land(City city) {
        look(city);
        if (land == null || !land.fits(city, coverage)) {
            land = Land.of(city, coverage);
        }
        return land;
    }

    private City day(City city) {
        look(city);
        City next = books(grow(learn(collect(live(city)))));
        return Calendar.days(city.step()) % TRAFFIC_DAYS == 0 ? next.withJam(Traffic.of(next).jam()) : next;
    }

    /** Cobra y paga lo del dia. */
    private City books(City city) {
        long money = city.money() + Accounts.of(city, land(city)).today((int) (Math.floorMod(Calendar.days(city.step()) - 1, Calendar.DAYS_PER_MONTH)) + 1);
        if (!city.budget().isGrown() && money < -Budget.TOWN_DEBT) {
            money = Math.min(-Budget.TOWN_DEBT, Math.max(money, city.money()));
        }
        return city.with(city.step(), money, city.population(), city.budget().day(money, city.population()));
    }

    /** Los vecinos aprenden poco a poco lo que ensenan las escuelas a las que llegan, y mas despacio lo olvidan. */
    private City learn(City city) {
        int change = Math.clamp(Math.round(coverage.schooling() * City.EDUCATED) - city.studies(), -1, 2);
        return change == 0 ? city : city.withStudies(city.studies() + change);
    }

    /** Llena un poco mas los vertederos con lo que recogen. */
    private City collect(City city) {
        Map<Integer, Integer> fill = new HashMap<>();
        for (Building building : city.utilities().buildings()) {
            int store = building.kind().store();
            if (store > 0) {
                fill.put(building.key(), Math.min(store, city.fill().getOrDefault(building.key(), 0) + coverage.used(building.key())));
            }
        }
        return fill.equals(city.fill()) ? city : city.withFill(fill);
    }

    /** Los vecinos que admiten una vivienda: con impuestos muy altos se va parte de la gente. */
    private static int capacity(City city, BuildingKind kind) {
        return kind.room * Math.min(100, 100 - (city.budget().homes() - HIGH_TAX) * 10) / 100;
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
            int trash = Life.wait(Service.GARBAGE, now.trash(), coverage.lacks(Service.GARBAGE, building));
            int dead = Life.wait(Service.BURIAL, now.dead(), coverage.lacks(Service.BURIAL, building));
            boolean well = !building.abandoned() && trash <= Service.GARBAGE.patience(key) && dead <= Service.BURIAL.patience(key) && power.served().contains(key) && water.served().contains(key);
            int trouble = well ? Math.max(0, now.trouble() - 2) : now.trouble() + 1;
            int people = now.people();
            if (building.kind().zone.group == Zone.Group.HOMES) {
                int step = Math.max(1, building.kind().room / 10);
                int most = capacity(city, building.kind());
                people = trouble > Life.PATIENCE ? Math.max(0, people - step) : people > most ? Math.max(most, people - step) : well ? Math.min(most, people + step) : people;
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
            life.put(key, new Life(people, trouble, trash, dead));
        }
        Utilities next = changed.isEmpty() && fallen.isEmpty() ? city.utilities() : city.utilities().replace(changed, fallen);
        return city.with(next, life, population);
    }

    /** Levanta edificios donde haya zona, calle, luz, agua y demanda. */
    private City grow(City city) {
        Demand demand = Demand.of(city, coverage);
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
                // Entre unos cuantos solares al azar, las casas y las tiendas buscan el mejor suelo, y las fabricas el mas barato.
                Building building = null;
                double best = Double.NEGATIVE_INFINITY;
                for (int pick = 0; pick < CHOICES; pick++) {
                    Building other = plots.get((int) Math.floorMod(Noise.hash(roll, i, 3 + pick), (long) plots.size())).building();
                    double liking = land(city).value(other) * (group == Zone.Group.INDUSTRY ? -1 : 1) + WHIM * Noise.roll(roll, i, 31 + pick);
                    if (liking > best) {
                        best = liking;
                        building = other;
                    }
                }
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
