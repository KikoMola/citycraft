package io.github.kikomola.citycraft.core;

/**
 * Lo que pide la ciudad de cada zona, de 0 a 100. Los vecinos vienen si hay empleo y las tiendas y las fabricas, si hay
 * vecinos: ninguna crece sola.
 *
 * @param jobs empleos que hay
 */
public record Demand(int homes, int shops, int industry, int leisure, int culture, int offices, int jobs) {
    public static final Demand NONE = new Demand(0, 0, 0, 0, 0, 0, 0);

    /** Los primeros vecinos vienen aunque no haya trabajo. */
    private static final int PIONEERS = 60;
    /** Cuantos empleos hacen falta por cada cien vecinos, y cuantos sostienen en tiendas y en fabricas. */
    private static final int WORKERS = 50;
    /** Lo que quita o pone cada punto de impuesto, y lo que quita estar en numeros rojos. */
    private static final int TAX = 5;
    /** Lo que baja la demanda de vivienda si no llega ningun servicio. */
    private static final int LACK = 25;
    private static final int RED = 30;
    private static final int SHOP_JOBS = 22;
    private static final int INDUSTRY_JOBS = 34;
    /** Los que sostiene de mas una ciudad con industria especializada, que tambien vende fuera. */
    private static final int SPECIAL_JOBS = 12;
    private static final int LEISURE_JOBS = 7;
    /** Los de cultura crecen con lo que se ha estudiado: estos sin nada, y estos mas si todos tienen carrera. */
    private static final int CULTURE_JOBS = 2;
    private static final int STUDIED_CULTURE = 5;
    private static final int OFFICE_JOBS = 3;
    private static final int STUDIED_OFFICES = 17;

    /** Sale solo de los edificios y de los vecinos que hay. */
    public static Demand of(City city) {
        return of(city, Coverage.NONE);
    }

    /** @param coverage la de esta ciudad: donde faltan servicios viene menos gente */
    public static Demand of(City city, Coverage coverage) {
        int housing = 0;
        int shopJobs = 0;
        int industryJobs = 0;
        int leisureJobs = 0;
        int cultureJobs = 0;
        int officeJobs = 0;
        boolean special = city.districts().all().values().stream().anyMatch(district -> district.branch() != null);
        for (Building building : city.utilities().buildings()) {
            Zone zone = building.kind().zone;
            if (zone != null && !building.abandoned()) {
                switch (zone.group) {
                    case HOMES -> housing += building.room();
                    case SHOPS -> shopJobs += building.room();
                    case INDUSTRY -> industryJobs += building.room();
                    case LEISURE -> leisureJobs += building.room();
                    case CULTURE -> cultureJobs += building.room();
                    case OFFICES -> officeJobs += building.room();
                }
            }
        }
        int population = city.population();
        int workers = workers(population);
        int jobs = shopJobs + industryJobs + leisureJobs + cultureJobs + officeJobs;
        int empty = housing - population;
        int homes = Math.max(0, PIONEERS - population / 4) + (jobs - workers) * 150 / (30 + workers) - empty * 120 / (30 + population) + mood(city, Zone.Group.HOMES)
                - (int) Math.round(LACK * coverage.lack());
        int shops = missing(population * SHOP_JOBS / 100, shopJobs, mood(city, Zone.Group.SHOPS));
        // Donde hay oficinas hacen falta menos fabricas.
        int industry = missing(Math.max(0, 12 + population * (INDUSTRY_JOBS + (special ? SPECIAL_JOBS : 0)) / 100 - officeJobs / 2), industryJobs, mood(city, Zone.Group.INDUSTRY));
        int leisure = missing(population * LEISURE_JOBS / 100, leisureJobs, mood(city, Zone.Group.LEISURE));
        int culture = missing(population * (CULTURE_JOBS * City.EDUCATED + STUDIED_CULTURE * city.studies()) / (100 * City.EDUCATED), cultureJobs, mood(city, Zone.Group.CULTURE));
        int offices = missing(population * (OFFICE_JOBS * City.EDUCATED + STUDIED_OFFICES * city.studies()) / (100 * City.EDUCATED), officeJobs, mood(city, Zone.Group.OFFICES));
        return new Demand(Math.clamp(homes, 0, 100), shops, industry, leisure, culture, offices, jobs);
    }

    private static int missing(int wanted, int have, int mood) {
        // Un impuesto bajo no levanta tiendas donde no hacen falta.
        return wanted <= have ? 0 : Math.clamp((wanted - have) * 200L / (12 + wanted) + mood, 0, 100);
    }

    static int workers(int population) {
        return population * WORKERS / 100;
    }

    /** Lo que animan o desaniman los impuestos, las cuentas y los atascos. */
    private static int mood(City city, Zone.Group group) {
        return (Budget.FAIR_TAX - city.budget().tax(group)) * TAX - (city.budget().redTurns() > 0 ? RED : 0) - city.jam() / 3;
    }

    public int of(Zone.Group group) {
        return switch (group) {
            case HOMES -> homes;
            case SHOPS -> shops;
            case INDUSTRY -> industry;
            case LEISURE -> leisure;
            case CULTURE -> culture;
            case OFFICES -> offices;
        };
    }
}
