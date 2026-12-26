package io.github.kikomola.citycraft.core;

/** Lo que entra y lo que sale cada mes tal como esta la ciudad ahora. No se guarda: sale de ella. */
public record Accounts(long homes, long shops, long industry, long power, long water, long services, long roads, long transport, long loan, long interest) {
    /** Centimos al mes que deja cada vecino y cada empleo ocupado por cada punto de impuesto. */
    private static final int PER_RESIDENT = 60;
    private static final int PER_JOB = 90;
    /** Cada mes se va en mantenimiento esta parte de lo que costo una carretera. Las autopistas las mantiene el estado. */
    private static final int ROAD_LIFE = 20;
    /** El tanto por ciento de mas que pagan los vecinos y los comercios cuando todos tienen estudios. */
    private static final int STUDIED_HOMES = 25;
    private static final int STUDIED_SHOPS = 30;
    /** Lo que se paga al mes por deber dinero, en tanto por ciento. */
    private static final int INTEREST = 5;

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
        long power = 0;
        long water = 0;
        long services = 0;
        for (Building building : city.utilities().buildings()) {
            BuildingKind kind = building.kind();
            if (kind.service != null) {
                services += kind.upkeep;
            } else if (kind.isPlant()) {
                power += kind.upkeep;
            } else if (kind.zone == null) {
                water += kind.upkeep;
            } else if (!building.abandoned() && kind.zone.group == Zone.Group.SHOPS) {
                shopJobs += building.room();
                shopsTaxed += (long) building.room() * land.taxed(building);
            } else if (!building.abandoned() && kind.zone.group == Zone.Group.INDUSTRY) {
                industryJobs += building.room();
                industryTaxed += (long) building.room() * land.taxed(building);
            } else if (!building.abandoned()) {
                rooms += building.room();
                homesTaxed += (long) building.room() * land.taxed(building);
            }
        }
        // Un empleo sin nadie que lo ocupe no da nada.
        long jobs = Math.max(1, shopJobs + industryJobs);
        long taken = Math.min(jobs, Demand.workers(city.population()));
        long roads = city.roads().roads().stream().filter(road -> road.type() != RoadType.HIGHWAY).mapToLong(road -> road.type().cost).sum() / ROAD_LIFE;
        Budget budget = city.budget();
        return new Accounts((long) city.population() * PER_RESIDENT * budget.homes() * homesTaxed / Math.max(1, rooms) / 10_000 * (100 + STUDIED_HOMES * city.studies() / City.EDUCATED) / 100,
                shopsTaxed * taken * PER_JOB * budget.shops() / jobs / 10_000 * (100 + STUDIED_SHOPS * city.studies() / City.EDUCATED) / 100,
                industryTaxed * taken * PER_JOB * budget.industry() / jobs / 10_000, power, water, services, roads, city.lines().stream().mapToLong(BusLine::upkeep).sum() + Trams.upkeep(city), budget.loan() == null ? 0 : budget.loan().payment,
                Math.max(0, -city.money()) * INTEREST / 100);
    }

    public long tax(Zone.Group group) {
        return switch (group) {
            case HOMES -> homes;
            case SHOPS -> shops;
            case INDUSTRY -> industry;
        };
    }

    public long balance() {
        return homes + shops + industry - power - water - services - roads - transport - loan - interest;
    }

    /** Lo que toca hoy del mes, repartido para que en treinta dias sume justo lo del mes. @param day el dia del mes, desde 1 */
    long today(int day) {
        long month = balance();
        return Math.floorDiv(month * day, Calendar.DAYS_PER_MONTH) - Math.floorDiv(month * (day - 1), Calendar.DAYS_PER_MONTH);
    }
}
