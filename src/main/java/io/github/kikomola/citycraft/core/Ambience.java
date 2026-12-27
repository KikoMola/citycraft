package io.github.kikomola.citycraft.core;

/**
 * Lo que se oye desde donde esta la camara, cada cosa de 0 a 1.
 *
 * @param traffic los coches que pasan
 * @param nature  el campo y los parques
 * @param water   el rio o el mar
 * @param fire    un incendio
 */
public record Ambience(double traffic, double nature, double water, double fire) {
    public static final Ambience SILENCE = new Ambience(0, 0, 0, 0);
    /** Desde que distancia de la camara se oye todo, y desde cual casi nada. */
    private static final double NEAR = 45;
    private static final double FAR = 330;
    /** Los viajes al dia por cada tramo cercano con los que el trafico ya se oye bien. */
    private static final double BUSY = 60;

    /**
     * @param x        el punto que se mira, en bloques
     * @param distance lo que esta lejos la camara
     */
    public static Ambience of(Terrain terrain, City city, Traffic traffic, double x, double z, double distance) {
        double close = Math.clamp(1 - (distance - NEAR) / (FAR - NEAR), 0.08, 1);
        double reach = 45 + distance * 0.35;
        double moving = 0;
        for (Road road : city.roads().roads()) {
            double away = Math.hypot(road.worldX(0.5) - x, road.worldZ(0.5) - z);
            if (away < reach && !road.isBuried()) {
                moving += (traffic.load(road, true) + traffic.load(road, false)) * (1 - away / reach);
            }
        }
        double cells = Math.PI * reach * reach / (Grid.CELL * Grid.CELL);
        double cars = 1 - Math.exp(-moving / (BUSY * Math.sqrt(cells)));
        int open = 0;
        int wet = 0;
        int all = 0;
        int steps = 6;
        for (int i = -steps; i <= steps; i++) {
            for (int j = -steps; j <= steps; j++) {
                double px = x + i * reach / steps;
                double pz = z + j * reach / steps;
                int cellX = Grid.cell(px);
                int cellZ = Grid.cell(pz);
                if (Math.hypot(i, j) > steps || !Grid.contains(cellX, cellZ)) {
                    continue;
                }
                all++;
                Building building = city.utilities().at(Road.node(cellX, cellZ));
                if (terrain.isWater((int) Math.floor(px), (int) Math.floor(pz))) {
                    wet++;
                } else if (building == null || building.kind().service == Service.LEISURE) {
                    open += building != null ? 3 : 1; // en un parque hay mas pajaros
                }
            }
        }
        double fire = city.fires().keySet().stream().map(city.utilities()::building).filter(building -> building != null)
                .mapToDouble(building -> Math.clamp(1 - Math.hypot(building.centerX() - x, building.centerZ() - z) / (reach * 1.6), 0, 1)).max().orElse(0);
        double nature = all == 0 ? 0 : Math.min(1, (double) open / all);
        return new Ambience(cars * close, nature * (1 - 0.7 * cars) * close, all == 0 ? 0 : Math.min(1, 2.5 * wet / all) * close, fire * Math.max(0.3, close));
    }
}
