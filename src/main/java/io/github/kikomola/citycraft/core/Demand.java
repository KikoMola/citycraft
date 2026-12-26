package io.github.kikomola.citycraft.core;

/**
 * Lo que pide la ciudad de cada zona, de 0 a 100. Los vecinos vienen si hay empleo y las tiendas y las fabricas, si hay
 * vecinos: ninguna crece sola.
 *
 * @param jobs empleos que hay
 */
public record Demand(int homes, int shops, int industry, int jobs) {
    public static final Demand NONE = new Demand(0, 0, 0, 0);

    /** Los primeros vecinos vienen aunque no haya trabajo. */
    private static final int PIONEERS = 60;
    /** Cuantos empleos hacen falta por cada cien vecinos, y cuantos sostienen en tiendas y en fabricas. */
    private static final int WORKERS = 50;
    private static final int SHOP_JOBS = 22;
    private static final int INDUSTRY_JOBS = 34;

    /** Sale solo de los edificios y de los vecinos que hay. */
    public static Demand of(City city) {
        int housing = 0;
        int shopJobs = 0;
        int industryJobs = 0;
        for (Building building : city.utilities().buildings()) {
            Zone zone = building.kind().zone;
            if (zone != null && !building.abandoned()) {
                switch (zone.group) {
                    case HOMES -> housing += building.kind().room;
                    case SHOPS -> shopJobs += building.kind().room;
                    case INDUSTRY -> industryJobs += building.kind().room;
                }
            }
        }
        int population = city.population();
        int workers = population * WORKERS / 100;
        int jobs = shopJobs + industryJobs;
        int empty = housing - population;
        int homes = Math.max(0, PIONEERS - population / 4) + (jobs - workers) * 150 / (30 + workers) - empty * 120 / (30 + population);
        int shops = missing(population * SHOP_JOBS / 100, shopJobs);
        int industry = missing(12 + population * INDUSTRY_JOBS / 100, industryJobs);
        return new Demand(Math.clamp(homes, 0, 100), shops, industry, jobs);
    }

    private static int missing(int wanted, int have) {
        return Math.clamp((wanted - have) * 200L / (12 + wanted), 0, 100);
    }

    public int of(Zone.Group group) {
        return switch (group) {
            case HOMES -> homes;
            case SHOPS -> shops;
            case INDUSTRY -> industry;
        };
    }
}
