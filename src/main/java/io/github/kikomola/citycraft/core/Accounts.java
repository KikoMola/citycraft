package io.github.kikomola.citycraft.core;

/** Lo que entra y lo que sale cada dia tal como esta la ciudad ahora. No se guarda: sale de ella. */
public record Accounts(long homes, long shops, long industry, long offices, long power, long water, long services, long roads, long transport, long loan, long interest, long trade, long tickets, long visitors) {
    /** Centimos al dia que deja cada vecino y cada empleo ocupado por cada punto de impuesto. */
    private static final int PER_RESIDENT = 30;
    private static final int PER_JOB = 45;
    /** Cada dia se va en mantenimiento esta parte de lo que costo una carretera. Las autopistas las mantiene el estado. */
    private static final int ROAD_LIFE = 40;
    /** El tanto por ciento de mas que pagan los vecinos y los comercios cuando todos tienen estudios. */
    private static final int STUDIED_HOMES = 25;
    private static final int STUDIED_SHOPS = 30;
    /** Lo que se paga al dia por deber dinero, en tanto por mil. */
    private static final int INTEREST = 25;

    public static Accounts of(City city) {
        return of(city, Land.of(city));
    }

    /** @param land la de esta ciudad: donde el suelo vale mas se paga mas */
    public static Accounts of(City city, Land land) {
        long rooms = 0;
        long homesTaxed = 0;
        long shopsTaxed = 0;
        long industryTaxed = 0;
        long shopJobs = 0;
        long industryJobs = 0;
        long officeJobs = 0;
        long officesTaxed = 0;
        long power = 0;
        long water = 0;
        long services = 0;
        long transport = 0;
        for (Building building : city.utilities().buildings()) {
            BuildingKind kind = building.kind();
            services += kind.zone != null && !building.abandoned() && city.districts().in(building).has(District.Rule.CARE) ? District.CARE_COST : 0;
            if (kind.isTrade()) {
                continue; // va con las mercancias
            }
            if (kind.isTransport()) {
                transport += kind.upkeep;
                continue;
            }
            if (kind.service != null || kind.isWonder()) {
                services += kind.upkeep;
            } else if (kind.isPlant()) {
                power += kind.upkeep;
            } else if (kind.zone == null) {
                water += kind.upkeep;
            } else if (!building.abandoned() && kind.zone.group.isTrade()) {
                shopJobs += building.room();
                shopsTaxed += (long) building.room() * land.taxed(building);
            } else if (!building.abandoned() && kind.zone.group == Zone.Group.INDUSTRY) {
                industryJobs += building.room();
                industryTaxed += (long) building.room() * land.taxed(building);
            } else if (!building.abandoned() && kind.zone.group == Zone.Group.OFFICES) {
                officeJobs += building.room();
                officesTaxed += (long) building.room() * land.taxed(building);
            } else if (!building.abandoned()) {
                rooms += building.room();
                homesTaxed += (long) building.room() * land.taxed(building);
            }
        }
        // Un empleo sin nadie que lo ocupe no da nada.
        long jobs = Math.max(1, shopJobs + industryJobs + officeJobs);
        long taken = Math.min(jobs, Demand.workers(city.population()));
        long roads = city.roads().roads().stream().filter(road -> road.type().base != RoadType.HIGHWAY).mapToLong(road -> road.type().cost).sum() / ROAD_LIFE;
        Budget budget = city.budget();
        return new Accounts((long) city.population() * PER_RESIDENT * budget.homes() * homesTaxed / Math.max(1, rooms) / 10_000 * (100 + STUDIED_HOMES * city.studies() / City.EDUCATED) / 100,
                shopsTaxed * taken * PER_JOB * budget.shops() / jobs / 10_000 * (100 + STUDIED_SHOPS * city.studies() / City.EDUCATED) / 100,
                industryTaxed * taken * PER_JOB * budget.industry() / jobs / 10_000,
                officesTaxed * taken * PER_JOB * budget.offices() / jobs / 10_000 * (100 + STUDIED_SHOPS * city.studies() / City.EDUCATED) / 100, power, water, services, roads, transport + city.lines().stream().mapToLong(BusLine::upkeep).sum() + Trams.upkeep(city) + city.metro().upkeep() + city.rail().upkeep() + city.boats().upkeep(), budget.loan() == null ? 0 : budget.loan().payment,
                Math.max(0, -city.money()) * INTEREST / 1_000, Trade.of(city, land.coverage()).balance(), city.transit().income(), (long) city.transit().visitors() * Tourism.SPENDING);
    }

    public long tax(Zone.Group group) {
        return switch (group) {
            case HOMES -> homes;
            case SHOPS -> shops;
            case INDUSTRY -> industry;
            case OFFICES -> offices;
            case LEISURE, CULTURE -> 0; // van con las tiendas
        };
    }

    public long balance() {
        return homes + shops + industry + offices - power - water - services - roads - transport - loan - interest + trade + tickets + visitors;
    }

    /** Lo que toca en un turno, repartido para que entre todos sumen justo lo del dia. @param turn el del dia, desde 1 */
    long now(int turn) {
        long day = balance();
        return Math.floorDiv(day * turn, Calendar.TURNS_PER_DAY) - Math.floorDiv(day * (turn - 1), Calendar.TURNS_PER_DAY);
    }
}
