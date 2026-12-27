package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Hace pasar el tiempo. Lo que cuesta calcular se guarda mientras no cambie lo construido, pero el resultado depende solo
 * de la ciudad: la misma ciudad da siempre la misma.
 */
public final class Simulation {
    /** Edificios que salen por turno en cada zona, en centesimas, con la demanda al maximo. */
    private static final int GROWTH = 60;
    /** Entre cuantos solares se elige. */
    private static final int CHOICES = 4;
    /** Lo que puede el capricho frente al valor del suelo. */
    private static final int WHIM = 25;
    /** Cada cuanto se vuelve a mirar el trafico. */
    private static final int TRAFFIC_TURNS = 5;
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
            if (city.step() % Calendar.STEPS_PER_TURN == 0) {
                city = turn(city);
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

    private City turn(City city) {
        look(city);
        City next = store(books(specialise(grade(grow(learn(collect(Fires.turn(live(city), coverage))))))));
        Traffic traffic = Calendar.turns(city.step()) % TRAFFIC_TURNS == 0 ? Traffic.of(next, coverage) : null;
        next = traffic == null ? next : next.with(traffic);
        Feats feats = Feats.turn(city, next, coverage, land(next), traffic, TRAFFIC_TURNS);
        return feats == next.budget().feats() ? next : next.with(next.step(), next.money(), next.population(), next.budget().with(feats));
    }

    /** Mete y saca de los almacenes lo del turno. */
    private City store(City city) {
        look(city);
        return city.with(Trade.of(city, coverage).turn(city.industry()));
    }

    /** De cada cuanto se cambia una fabrica por otra de lo que toca en su barrio. */
    private static final int REFIT = 4;

    /**
     * Lo que toca levantar en un solar industrial: lo de la especialidad de su barrio. Encima de un yacimiento se saca lo que
     * hay, hasta que las fabricas de la rama tienen bastante con lo que no se exporta; a partir de ahi, mas fabricas.
     */
    private Building specialised(City city, Trade trade, Building building) {
        Branch branch = city.districts().in(building).branch();
        if (branch == null || !city.budget().reached(branch.from)) {
            return building.kind() == BuildingKind.FACTORY ? building : building.as(BuildingKind.FACTORY);
        }
        boolean rich = branch.resource != null && terrain.deposit(branch.resource, building) >= Resource.LEAST;
        boolean digs = false;
        if (rich) {
            long spare = (long) trade.digging(branch) * (100 - city.industry().plan(branch.raw())) / 100;
            int plants = trade.plants(branch);
            boolean already = building.kind().branch() == branch;
            // Lo que ya esta en marcha solo cambia si la cosa esta muy descompensada.
            digs = already ? building.kind().extracts() ? spare <= plants * 1.6 + 2_500 : spare < plants * 0.5 : spare <= plants;
        }
        BuildingKind kind = BuildingKind.of(branch, digs);
        return building.kind() == kind ? building : building.as(kind);
    }

    /** Las fabricas que ya habia se van pasando a la especialidad de su barrio, una de vez en cuando. */
    private City specialise(City city) {
        if (Calendar.turns(city.step()) % REFIT != 0) {
            return city;
        }
        look(city);
        List<Building> factories = city.utilities().buildings().stream().filter(building -> building.kind().zone == Zone.INDUSTRY && !building.abandoned() && !city.fires().containsKey(building.key()))
                .sorted(Comparator.comparingLong(building -> Noise.hash(city.step(), building.key(), 77))).toList();
        if (factories.stream().noneMatch(building -> building.kind().branch() != city.districts().in(building).branch() || building.kind().branch() != null)) {
            return city;
        }
        Trade trade = Trade.of(city, coverage);
        for (Building building : factories) {
            Building now = specialised(city, trade, building);
            if (now != building) {
                return city.with(city.utilities().replace(List.of(now), List.of()), city.life(), city.population());
            }
        }
        return city;
    }

    /** Cobra y paga lo del turno. */
    private City books(City city) {
        long money = city.money() + Accounts.of(city, land(city)).now((int) (Math.floorMod(Calendar.turns(city.step()) - 1, Calendar.TURNS_PER_DAY)) + 1);
        if (!city.budget().isGrown() && money < -Budget.TOWN_DEBT) {
            money = Math.min(-Budget.TOWN_DEBT, Math.max(money, city.money()));
        }
        money += Milestone.prizes(city.budget().peak(), city.population());
        return city.with(city.step(), money, city.population(), city.budget().turn(money, city.population()));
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
    private static int capacity(City city, Building building) {
        return building.room() * Math.min(100, 100 - (city.budget().homes() - HIGH_TAX) * 10) / 100;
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
            if (people < 0) {
                people++; // en obras
            } else if (building.kind().zone.group == Zone.Group.HOMES) {
                int step = Math.max(1, building.room() / 10);
                int most = capacity(city, building);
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
            population += Math.max(0, people);
            life.put(key, new Life(people, trouble, trash, dead));
        }
        Utilities next = changed.isEmpty() && fallen.isEmpty() ? city.utilities() : city.utilities().replace(changed, fallen);
        return city.with(next, life, population);
    }

    /**
     * Levanta edificios donde haya zona, calle, luz, agua y demanda. Tiene que sobrar para el nuevo: si no, se quedaria a
     * secas otro que ya estaba, y acabaria abandonado.
     */
    private City grow(City city) {
        Demand demand = Demand.of(city, coverage);
        List<Building> built = new ArrayList<>();
        Map<Integer, Life> life = new HashMap<>(city.life());
        Utilities now = city.utilities();
        Trade trade = Trade.of(city, coverage);
        int usedPower = 0;
        int usedWater = 0;
        for (Zone.Group group : Zone.Group.values()) {
            long roll = Noise.hash(city.step(), group.ordinal(), 17);
            int chance = demand.of(group) * GROWTH / 100;
            int count = chance / 100 + (Math.floorMod(roll, 100) < chance % 100 ? 1 : 0);
            for (int i = 0; i < count; i++) {
                int kilowatts = usedPower;
                int litres = usedWater;
                List<Zones.Plot> plots = city.zones().plots(terrain, city.roads(), now, fronts, group).stream()
                        .filter(this::hasServices).filter(plot -> plot.building().load() <= power.spare(plot.node()) - kilowatts && plot.building().water() <= water.spare(plot.node()) - litres).filter(plot -> city.districts().in(plot.building()).allows(plot.building().kind().zone)).toList();
                if (plots.isEmpty()) {
                    break;
                }
                // Entre unos cuantos solares al azar, las casas y las tiendas buscan el mejor suelo, y las fabricas el mas barato.
                Building building = null;
                int street = 0;
                double best = Double.NEGATIVE_INFINITY;
                for (int pick = 0; pick < CHOICES; pick++) {
                    Zones.Plot plot = plots.get((int) Math.floorMod(Noise.hash(roll, i, 3 + pick), (long) plots.size()));
                    Building other = plot.building();
                    double liking = land(city).value(other) * (group == Zone.Group.INDUSTRY ? -1 : 1) + WHIM * Noise.roll(roll, i, 31 + pick);
                    if (liking > best) {
                        best = liking;
                        building = other;
                        street = plot.node();
                    }
                }
                if (group == Zone.Group.INDUSTRY) {
                    building = specialised(city, trade, building);
                    if (building.load() > power.spare(street) - usedPower || building.water() > water.spare(street) - usedWater) {
                        break; // una aceria gasta mas del doble que una fabrica corriente
                    }
                }
                built.add(building);
                usedPower += building.load();
                usedWater += building.water();
                life.put(building.key(), group == Zone.Group.HOMES ? Life.rising(building) : Life.NEW);
                now = now.with(building);
            }
        }
        return built.isEmpty() ? city : city.with(now, life, city.population());
    }

    /** De cada mil edificios que pueden cambiar de nivel, los que lo hacen cada turno. */
    private static final int CHANGE = 25;

    /**
     * Sube de nivel lo que esta en buen sitio, y baja lo que ha dejado de estarlo. Las casas suben si alguien quiere venir, y
     * las tiendas y las fabricas, si hay gente para sus empleos: son ellas las que tiran de la ciudad. Hace falta que sobren luz
     * y agua, que una ciudad no se puede quedar a oscuras por ir bien.
     */
    private City grade(City city) {
        Land ground = land(city);
        Demand demand = Demand.of(city, coverage);
        int jobs = demand.jobs();
        int mostJobs = Demand.workers(city.population()) * 5 / 4;
        int usedPower = 0;
        int usedWater = 0;
        List<Building> changed = new ArrayList<>();
        for (Building building : city.utilities().buildings().stream().sorted(Comparator.comparingInt(Building::key)).toList()) {
            if (building.kind().zone == null || building.abandoned() || city.fires().containsKey(building.key()) || Math.floorMod(Noise.hash(city.step(), building.key(), 53), 1_000) >= CHANGE) {
                continue;
            }
            double value = ground.value(building);
            Life life = city.life().getOrDefault(building.key(), Life.NEW);
            Zone.Group group = building.kind().zone.group;
            boolean home = group == Zone.Group.HOMES;
            // El ocio, la cultura y las oficinas crecen con lo que se pide de cada uno, sobren o no empleos.
            boolean own = group == Zone.Group.LEISURE || group == Zone.Group.CULTURE || group == Zone.Group.OFFICES;
            Building better = building.graded(Math.min(building.kind().grades(), building.grade() + 1));
            if (Grade.falls(building, value, city.studies())) {
                changed.add(building.graded(building.grade() - 1));
            } else if (Grade.rises(building, value, city.studies()) && life.trouble() == 0
                    && (home ? demand.homes() > 0 && life.people() >= capacity(city, building) : own ? demand.of(group) > 0 : jobs + better.room() - building.room() <= mostJobs) && power.served().contains(building.key()) && water.served().contains(building.key())
                    && better.load() - building.load() <= power.spare(building.key()) - usedPower && better.water() - building.water() <= water.spare(building.key()) - usedWater) {
                usedPower += better.load() - building.load();
                usedWater += better.water() - building.water();
                jobs += home ? 0 : better.room() - building.room();
                changed.add(better);
            }
        }
        return changed.isEmpty() ? city : city.with(city.utilities().replace(changed, List.of()), city.life(), city.population());
    }

    /** Con agua y luz en la calle, y un poste que alcance el solar. */
    private boolean hasServices(Zones.Plot plot) {
        Building building = plot.building();
        return power.reaches(building, plot.node()) && water.served().contains(plot.node());
    }
}
