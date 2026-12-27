package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import javax.annotation.Nullable;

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

    /**
     * Lo que se sabe de una ciudad al empezar un turno. Todo el turno se hace con ello: lo que se levanta en uno no cuenta
     * hasta el siguiente, y asi se puede calcular antes de que toque.
     *
     * @param traffic el trafico, si en ese turno toca mirarlo
     */
    private record Look(City city, PowerStatus power, WaterStatus water, Coverage coverage, Land land, List<Zones.Front> fronts, @Nullable Traffic traffic) {
        /** Si vale para un turno de una ciudad. El trafico depende de todo, asi que no puede haber cambiado nada mas que la hora. */
        boolean fits(City now, long turn) {
            return land.fits(now, coverage) && city.needs().equals(now.needs()) && city.stuffed().equals(now.stuffed())
                    && (!watches(turn) || traffic != null && city.equals(now.with(city.step(), now.money(), now.population(), now.budget())));
        }
    }

    private Look last;
    /** La que se esta preparando para el turno que viene. */
    @Nullable
    private CompletableFuture<Look> ahead;
    // Lo que gasta de mas lo levantado en este turno.
    private int usedPower;
    private int usedWater;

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

    /** Si en un turno toca mirar el trafico. */
    private static boolean watches(long turn) {
        return turn % TRAFFIC_TURNS == 0;
    }

    /** @param old lo ultimo que se miro, para no repetir lo que no ha cambiado */
    private Look look(City city, long turn, @Nullable Look old) {
        if (old != null && old.fits(city, turn)) {
            return old;
        }
        boolean same = old != null && old.city.roads() == city.roads() && old.city.utilities() == city.utilities();
        PowerStatus power = same ? old.power : PowerStatus.of(terrain, city.roads(), city.utilities());
        WaterStatus water = same ? old.water : WaterStatus.of(city.roads(), city.utilities(), power);
        Coverage coverage = same && old.city.needs().equals(city.needs()) && old.city.stuffed().equals(city.stuffed()) ? old.coverage
                : Coverage.of(city.roads(), city.utilities(), power, water, city.stuffed(), city.needs());
        Land land = old != null && old.land.fits(city, coverage) ? old.land : Land.of(city, coverage);
        List<Zones.Front> fronts = old != null && old.city.roads() == city.roads() ? old.fronts : Zones.fronts(city.roads());
        return new Look(city, power, water, coverage, land, fronts, watches(turn) ? Traffic.of(city, coverage) : null);
    }

    /**
     * Va calculando aparte lo que hara falta en el turno que viene, para que al llegar no se pare el juego. Si no se llama, o
     * no da tiempo, sale lo mismo: solo tarda mas.
     */
    public void prepare(City city) {
        if (ahead != null) {
            if (!ahead.isDone()) {
                return;
            }
            last = ahead.join();
            ahead = null;
        }
        long turn = Calendar.turns(city.step()) + 1;
        City then = city.with(turn * Calendar.STEPS_PER_TURN, city.money(), city.population(), city.budget());
        Look old = last;
        if (old == null || !old.fits(then, turn)) {
            ahead = CompletableFuture.supplyAsync(() -> look(then, turn, old));
        }
    }

    private City turn(City city) {
        if (ahead != null) {
            last = ahead.join();
            ahead = null;
        }
        last = look(city, Calendar.turns(city.step()), last);
        usedPower = 0;
        usedWater = 0;
        City next = store(books(specialise(grade(grow(learn(collect(Fires.turn(live(city), last.coverage))))))));
        Traffic traffic = watches(Calendar.turns(city.step())) ? last.traffic : null;
        next = traffic == null ? next : next.with(traffic);
        Feats feats = Feats.turn(city, next, last.coverage, last.land, traffic, TRAFFIC_TURNS);
        return feats == next.budget().feats() ? next : next.with(next.step(), next.money(), next.population(), next.budget().with(feats));
    }

    /** Mete y saca de los almacenes lo del turno. */
    private City store(City city) {
        return city.with(Trade.of(city, last.coverage).turn(city.industry()));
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
        List<Building> factories = city.utilities().buildings().stream().filter(building -> building.kind().zone == Zone.INDUSTRY && !building.abandoned() && !city.fires().containsKey(building.key()))
                .sorted(Comparator.comparingLong(building -> Noise.hash(city.step(), building.key(), 77))).toList();
        if (factories.stream().noneMatch(building -> building.kind().branch() != city.districts().in(building).branch() || building.kind().branch() != null)) {
            return city;
        }
        Trade trade = Trade.of(city, last.coverage);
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
        long money = city.money() + Accounts.of(city, last.land).now((int) (Math.floorMod(Calendar.turns(city.step()) - 1, Calendar.TURNS_PER_DAY)) + 1);
        if (!city.budget().isGrown() && money < -Budget.TOWN_DEBT) {
            money = Math.min(-Budget.TOWN_DEBT, Math.max(money, city.money()));
        }
        money += Milestone.prizes(city.budget().peak(), city.population());
        return city.with(city.step(), money, city.population(), city.budget().turn(money, city.population()));
    }

    /** Los vecinos aprenden poco a poco lo que ensenan las escuelas a las que llegan, y mas despacio lo olvidan. */
    private City learn(City city) {
        int change = Math.clamp(Math.round(last.coverage.schooling() * City.EDUCATED) - city.studies(), -1, 2);
        return change == 0 ? city : city.withStudies(city.studies() + change);
    }

    /** Llena un poco mas los vertederos con lo que recogen. */
    private City collect(City city) {
        Map<Integer, Integer> fill = new HashMap<>();
        for (Building building : city.utilities().buildings()) {
            int store = building.kind().store();
            if (store > 0) {
                fill.put(building.key(), Math.min(store, city.fill().getOrDefault(building.key(), 0) + last.coverage.used(building.key())));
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
            int trash = Life.wait(Service.GARBAGE, now.trash(), last.coverage.lacks(Service.GARBAGE, building));
            int dead = Life.wait(Service.BURIAL, now.dead(), last.coverage.lacks(Service.BURIAL, building));
            boolean well = !building.abandoned() && trash <= Service.GARBAGE.patience(key) && dead <= Service.BURIAL.patience(key) && last.power.served().contains(key) && last.water.served().contains(key);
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
        Demand demand = Demand.of(city, last.coverage);
        List<Building> built = new ArrayList<>();
        Map<Integer, Life> life = new HashMap<>(city.life());
        Utilities now = city.utilities();
        Trade trade = Trade.of(city, last.coverage);
        for (Zone.Group group : Zone.Group.values()) {
            long roll = Noise.hash(city.step(), group.ordinal(), 17);
            int chance = demand.of(group) * GROWTH / 100;
            int count = chance / 100 + (Math.floorMod(roll, 100) < chance % 100 ? 1 : 0);
            for (int i = 0; i < count; i++) {
                int kilowatts = usedPower;
                int litres = usedWater;
                List<Zones.Plot> plots = city.zones().plots(terrain, city.roads(), now, last.fronts, group).stream()
                        .filter(this::hasServices).filter(plot -> plot.building().load() <= last.power.spare(plot.node()) - kilowatts && plot.building().water() <= last.water.spare(plot.node()) - litres).filter(plot -> city.districts().in(plot.building()).allows(plot.building().kind().zone)).toList();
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
                    double liking = last.land.value(other) * (group == Zone.Group.INDUSTRY ? -1 : 1) + WHIM * Noise.roll(roll, i, 31 + pick);
                    if (liking > best) {
                        best = liking;
                        building = other;
                        street = plot.node();
                    }
                }
                if (group == Zone.Group.INDUSTRY) {
                    building = specialised(city, trade, building);
                    if (building.load() > last.power.spare(street) - usedPower || building.water() > last.water.spare(street) - usedWater) {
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
        Land ground = last.land;
        Demand demand = Demand.of(city, last.coverage);
        int jobs = demand.jobs();
        int mostJobs = Demand.workers(city.population()) * 5 / 4;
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
                    && (home ? demand.homes() > 0 && life.people() >= capacity(city, building) : own ? demand.of(group) > 0 : jobs + better.room() - building.room() <= mostJobs) && last.power.served().contains(building.key()) && last.water.served().contains(building.key())
                    && better.load() - building.load() <= last.power.spare(building.key()) - usedPower && better.water() - building.water() <= last.water.spare(building.key()) - usedWater) {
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
        return last.power.reaches(building, plot.node()) && last.water.served().contains(plot.node());
    }
}
