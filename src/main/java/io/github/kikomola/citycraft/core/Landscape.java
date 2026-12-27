package io.github.kikomola.citycraft.core;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.ArrayList;

import javax.annotation.Nullable;

/**
 * Como queda el terreno con lo que se ha construido encima: desmontes, terraplenes, puentes y calzadas, columna a
 * columna. De aqui salen los bloques, lo que se ve de lejos y por donde pasa el raton.
 */
public final class Landscape {
    /** Hasta donde se nota una carretera desde el borde, en bloques. */
    private static final int BANK = 10;
    /** Lo que se aparta un arbol del borde. */
    private static final double TREE_ROOM = 3;
    /** Lo mas lejos del eje que cambia algo. */
    public static final int REACH = 12 + BANK;
    /** Lo mismo desde un tramo de una rotonda, que llega hasta el centro. */
    private static final int RING_REACH = 30;
    /** Hasta donde se abre la mediana en un cruce. */
    private static final double OPENING = 9;
    private static final int REGION = 16;
    /** Lo que se despeja alrededor de un poste. */
    private static final int PYLON_ROOM = 4;

    public enum Paving {
        ASPHALT, TRAM, BUS, BIKE, PARKING, DIRT, RAIL, SIDEWALK, PLAZA, MEDIAN, VERGE,
        /** La pantalla que quita el ruido a una autopista. */
        WALL,
        /** El solar de un edificio. */
        LOT
    }

    /** La calzada de un paso elevado. */
    public record Deck(Paving paving, int deck, boolean edge) {
    }

    /**
     * Un tunel que pasa por debajo.
     *
     * @param paving lo que se pisa, o {@code null} si es la pared
     * @param top    el bloque de la calzada; por encima hay cuatro de aire y uno de techo
     * @param mouth  si es la boca, que lleva su fachada
     */
    public record Under(@Nullable Paving paving, int top, boolean mouth) {
    }

    /**
     * Una columna del mundo.
     *
     * @param ground  el bloque de suelo mas alto; bajo un puente, el del fondo
     * @param paving  lo que hay encima, o {@code null} si es campo
     * @param deck    altura de la calzada en medios bloques: el doble de donde se apoya algo
     * @param bridge  si por debajo de la calzada esta hueco
     * @param edge    si es el borde de un puente, con su pretil
     * @param over    el paso elevado que hay por encima, si lo hay
     * @param under   el tunel que hay por debajo, si lo hay
     */
    public record Column(int ground, @Nullable Paving paving, int deck, boolean bridge, boolean edge, @Nullable Deck over, @Nullable Under under) {
        Column(int ground, @Nullable Paving paving, int deck, boolean bridge, boolean edge, @Nullable Deck over) {
            this(ground, paving, deck, bridge, edge, over, null);
        }

        static Column field(int ground) {
            return new Column(ground, null, 0, false, false, null);
        }

        /** Altura en la que se apoya algo, que es lo de mas arriba. */
        public double standY() {
            return over != null ? over.deck / 2.0 : standBelow();
        }

        /** Lo mismo, por debajo del paso elevado. */
        double standBelow() {
            return paving != null ? deck / 2.0 : ground < Terrain.WATER_Y ? Terrain.WATER_Y + 0.9 : ground + 1;
        }
    }

    private final Terrain terrain;
    private final RoadNetwork network;
    private final Utilities utilities;
    private final PowerStatus power;
    private final WaterStatus water;
    private final City city;
    @Nullable
    private Coverage coverage;
    private final Map<Long, List<Road>> regions = new HashMap<>();
    private final Map<Long, List<Building>> lots = new HashMap<>();
    private final Map<Long, List<Integer>> pylons = new HashMap<>();

    /** El terreno sin nada construido. */
    public Landscape(Terrain terrain) {
        this(terrain, new City(0, 0, 0, RoadNetwork.EMPTY, Utilities.EMPTY));
    }

    public Landscape(Terrain terrain, City city) {
        this.terrain = terrain;
        this.city = city;
        this.network = city.roads();
        this.utilities = city.utilities();
        this.power = PowerStatus.of(terrain, network, utilities);
        this.water = WaterStatus.of(network, utilities, power);
        for (Building building : utilities.buildings()) {
            regions(building).forEach(region -> lots.computeIfAbsent(region, key -> new ArrayList<>()).add(building));
        }
        for (int node : utilities.pylons()) {
            regions(node).forEach(region -> pylons.computeIfAbsent(region, key -> new ArrayList<>()).add(node));
        }
        for (Road road : network.roads()) {
            for (long region : regions(road)) {
                regions.computeIfAbsent(region, key -> new ArrayList<>()).add(road);
            }
        }
    }

    public Terrain terrain() {
        return terrain;
    }

    public RoadNetwork network() {
        return network;
    }

    public Utilities utilities() {
        return utilities;
    }

    public PowerStatus power() {
        return power;
    }

    public WaterStatus water() {
        return water;
    }

    /** A quien llegan los servicios. Solo se calcula si alguien pregunta. */
    public Coverage coverage() {
        if (coverage == null) {
            coverage = Coverage.of(network, utilities, power, water, city.stuffed(), city.needs());
        }
        return coverage;
    }

    /** En cuantos escalones se ve subir lo que se llena. */
    private static final int STAGES = 6;

    /** Por que escalon va un edificio que se llena, de 0 a {@link #STAGES}. */
    public int stage(Building building) {
        return stage(city, building);
    }

    public static int stage(City city, Building building) {
        return (int) Math.ceil(city.full(building) * STAGES);
    }

    /** Si con otras cifras se ve y se atiende igual. */
    public boolean fits(City now) {
        return now.needs().equals(city.needs()) && now.stuffed().equals(city.stuffed())
                && now.fill().keySet().stream().map(utilities::building).allMatch(building -> building == null || stage(now, building) == stage(city, building));
    }

    private static long region(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    /** Los cuadros de 16 bloques, que son los chunks, en los que un tramo puede cambiar algo. */
    public static Set<Long> regions(Road road) {
        return regions(Math.min(road.worldX(0), road.worldX(1)), Math.min(road.worldZ(0), road.worldZ(1)),
                Math.max(road.worldX(0), road.worldX(1)), Math.max(road.worldZ(0), road.worldZ(1)), road.type().ring > 0 ? RING_REACH : REACH);
    }

    public static Set<Long> regions(Building building) {
        return regions(building.x() * Grid.CELL, building.z() * Grid.CELL, (building.x() + building.width()) * Grid.CELL,
                (building.z() + building.depth()) * Grid.CELL, BANK + 1);
    }

    /** Solo los que pisa un edificio: para cuando cambia el, pero no el terreno de alrededor. */
    public static Set<Long> under(Building building) {
        return regions(building.x() * Grid.CELL, building.z() * Grid.CELL, (building.x() + building.width()) * Grid.CELL - 1, (building.z() + building.depth()) * Grid.CELL - 1, 0);
    }

    /** Los que toca un poste, con los arboles que quita. */
    public static Set<Long> regions(int pylon) {
        double x = Grid.center(Road.nodeX(pylon));
        double z = Grid.center(Road.nodeZ(pylon));
        return regions(x, z, x, z, PYLON_ROOM + 4);
    }

    private static Set<Long> regions(double west, double north, double east, double south, double margin) {
        Set<Long> all = new HashSet<>();
        double fromX = west - margin;
        double toX = east + margin;
        double fromZ = north - margin;
        double toZ = south + margin;
        for (int x = Math.floorDiv((int) Math.floor(fromX), REGION); x <= Math.floorDiv((int) Math.floor(toX), REGION); x++) {
            for (int z = Math.floorDiv((int) Math.floor(fromZ), REGION); z <= Math.floorDiv((int) Math.floor(toZ), REGION); z++) {
                all.add(region(x, z));
            }
        }
        return all;
    }

    public static int regionX(long region) {
        return (int) (region >> 32);
    }

    public static int regionZ(long region) {
        return (int) region;
    }

    private List<Road> near(int x, int z) {
        return regions.isEmpty() ? List.of()
                : regions.getOrDefault(region(Math.floorDiv(x, REGION), Math.floorDiv(z, REGION)), List.of());
    }

    /** Si en un chunk hay algo que no sea el terreno virgen. */
    public boolean touches(int chunkX, int chunkZ) {
        long region = region(chunkX, chunkZ);
        return regions.containsKey(region) || lots.containsKey(region) || pylons.containsKey(region);
    }

    public double standY(double x, double z) {
        return column((int) Math.floor(x), (int) Math.floor(z)).standY();
    }

    /** La altura de la calzada de un tramo en un punto, que puede tener otra encima o debajo. */
    public double standY(Road road, double x, double z) {
        Column column = column((int) Math.floor(x), (int) Math.floor(z));
        return road.isBuried() ? network.height(road, road.nearest(x, z)) + 1 : road.isOver() ? column.standY() : column.standBelow();
    }

    public Column column(int x, int z) {
        List<Road> roads = near(x, z);
        Mix above = roads.stream().anyMatch(Road::isOver) ? new Mix(roads, x + 0.5, z + 0.5, true) : null;
        Column column = ground(roads, x, z);
        if (roads.stream().anyMatch(Road::isBuried)) {
            Under under = under(roads, x + 0.5, z + 0.5);
            // Solo donde le cabe el techo: en la zanja de la entrada ya no es un tunel.
            if (under != null && column.ground >= under.top + RoadDraft.COVER - 1) {
                column = new Column(column.ground, column.paving, column.deck, column.bridge, column.edge, null, under);
            }
        }
        if (above == null || above.paving == null) {
            return column;
        }
        // Los terraplenes de los accesos no llegan a tocar el tablero.
        int ground = column.paving == null ? Math.min(column.ground, (above.deck() - 1) / 2 - 2) : column.ground;
        return new Column(ground, column.paving, column.deck, column.bridge, column.edge, new Deck(above.paving, above.deck(), above.outside > -1), column.under);
    }

    /** El tunel que pasa por debajo de un punto. */
    @Nullable
    private Under under(List<Road> roads, double px, double pz) {
        Road best = null;
        double least = Double.MAX_VALUE;
        for (Road road : roads) {
            if (road.isBuried() && !passes(road, px, pz)) {
                double distance = road.distance(px, pz);
                if (distance < road.type().half + 1 && distance < least) {
                    least = distance;
                    best = road;
                }
            }
        }
        if (best == null) {
            return null;
        }
        double t = best.nearest(px, pz);
        int top = (int) Math.round(network.height(best, t));
        boolean mouth = t * best.length() < 1.3 && isMouth(best.start()) || (1 - t) * best.length() < 1.3 && isMouth(best.end());
        Paving paving = least >= best.type().half ? null : paving(best, least, px, pz);
        return new Under(paving == Paving.VERGE || paving == Paving.MEDIAN || paving == Paving.WALL ? Paving.SIDEWALK : paving, top, mouth);
    }

    /** Si en un nodo un tunel sale a su zanja. */
    private boolean isMouth(int node) {
        return Road.isDown(node) && network.at(node).stream().anyMatch(road -> !road.isBuried());
    }

    /** Si un punto cae mas alla de la boca de un tunel, por el lado al que no llega el tramo. */
    private boolean passes(Road road, double px, double pz) {
        if (!road.isUnder()) {
            return false;
        }
        double along = ((px - road.worldX(0)) * (road.worldX(1) - road.worldX(0)) + (pz - road.worldZ(0)) * (road.worldZ(1) - road.worldZ(0))) / (road.length() * road.length());
        return along < 0 && isMouth(road.start()) || along > 1 && isMouth(road.end());
    }

    /** Lo que hay sin contar los pasos elevados. */
    private Column ground(List<Road> roads, int x, int z) {
        int virgin = terrain.groundY(x, z);
        List<Building> sites = lotsNear(x, z);
        if (roads.isEmpty() && sites.isEmpty()) {
            return Column.field(virgin);
        }
        double px = x + 0.5;
        double pz = z + 0.5;
        for (Building site : sites) {
            if (site.distance(px, pz) == 0) {
                return new Column(site.level(), Paving.LOT, (site.level() + 1) * 2, false, false, null);
            }
        }
        Mix mix = new Mix(roads, px, pz, false);
        if (mix.paving == null) {
            // El campo se adapta tambien a los solares; la calzada, no, para que no tenga bultos.
            for (Building site : sites) {
                double distance = site.distance(px, pz);
                if (distance <= BANK) {
                    mix.add(distance, distance, site.level());
                }
            }
        }
        if (mix.weights == 0) {
            return Column.field(virgin);
        }
        if (mix.paving == null) {
            return Column.field(bank(virgin, mix.height(), Math.max(0, mix.outside)));
        }
        int top = (mix.deck() - 1) / 2;
        boolean bridge = virgin < Terrain.WATER_Y || top - virgin >= RoadDraft.BRIDGE_HEIGHT;
        return new Column(bridge ? virgin : top, mix.paving, mix.deck(), bridge, bridge && mix.outside > -1, null);
    }

    /** La rotonda que cambia algo en un punto. */
    @Nullable
    private Roundabout ringNear(double px, double pz) {
        return network.roundabouts().isEmpty() ? null : network.roundaboutAt(px, pz, BANK);
    }

    /** La altura del anillo donde mas cerca queda de un punto. */
    private double ringHeight(List<Road> roads, Roundabout ring, double px, double pz) {
        double least = Double.MAX_VALUE;
        double height = network.level(ring.nodes().getFirst());
        for (Road road : roads) {
            if (road.type() == ring.type()) {
                double t = road.nearest(px, pz);
                double away = Math.hypot(px - road.worldX(t), pz - road.worldZ(t));
                if (away < least) {
                    least = away;
                    height = network.height(road, t);
                }
            }
        }
        // Hacia el centro se va igualando, para que la isla no tenga pliegues.
        double middle = ring.nodes().stream().mapToInt(network::level).average().orElse(height);
        double near = Math.clamp((ring.inner() - ring.distance(px, pz)) / 6, 0, 1);
        return height + (middle - height) * near;
    }

    /** Las rotondas que tocan un chunk. */
    public List<Roundabout> roundaboutsNear(int chunkX, int chunkZ) {
        return network.roundabouts().stream().filter(ring -> Math.abs(ring.centerX() - chunkX * REGION - REGION / 2.0) < ring.edge() + REGION
                && Math.abs(ring.centerZ() - chunkZ * REGION - REGION / 2.0) < ring.edge() + REGION).toList();
    }

    /** Lo que hacen entre todas las carreteras cercanas a un punto. */
    private final class Mix {
        @Nullable
        private Paving paving;
        /** Lo que dista del borde mas cercano; negativo, dentro. */
        private double outside = Double.MAX_VALUE;
        private double sum;
        private double weights;

        /** @param over si cuentan los pasos elevados o lo que va a ras */
        Mix(List<Road> roads, double px, double pz, boolean over) {
            // Una rampa no corta la mediana de la autopista de la que sale.
            Paving main = null;
            Road owner = null;
            double nearest = Double.MAX_VALUE;
            Road above = null;
            Roundabout ring = over ? null : ringNear(px, pz);
            List<Road> mouths = roads.stream().filter(road -> !road.isBuried() && passes(road, px, pz)).toList();
            double fromCenter = ring == null ? 0 : ring.distance(px, pz);
            for (Road road : roads) {
                if (road.type().ring > 0 || road.isBuried() || behind(mouths, road)) {
                    continue;
                }
                above = road.isOver() ? road : above;
                double t = road.nearest(px, pz);
                double distance = Math.hypot(px - road.worldX(t), pz - road.worldZ(t));
                if (road.isOver() != over || distance >= road.type().half) {
                    continue;
                }
                Paving here = beyond(road, t, px, pz) ? null : paving(road, distance, px, pz);
                if (here != null) {
                    paving = paving == null || here.compareTo(paving) < 0 ? here : paving;
                    main = road.type() != RoadType.RAMP && (main == null || here.compareTo(main) < 0) ? here : main;
                    if (distance < nearest) {
                        nearest = distance;
                        owner = road;
                    }
                }
            }
            paving = main == Paving.MEDIAN ? main : paving;
            if (ring != null) {
                // Una rotonda manda sobre las calles que llegan a ella, menos en la acera, que la cortan.
                Paving round = fromCenter < ring.inner() - 1 ? Paving.VERGE : fromCenter < ring.inner() ? Paving.SIDEWALK : fromCenter < ring.outer() ? Paving.ASPHALT
                        : fromCenter < ring.edge() ? Paving.SIDEWALK : null;
                if (fromCenter < ring.outer() || round != null && (paving == null || paving == Paving.MEDIAN || round.compareTo(paving) < 0)) {
                    paving = round;
                }
                add(Math.abs(fromCenter - ring.radius()), fromCenter - ring.edge(), ringHeight(roads, ring, px, pz));
            }
            for (Road road : roads) {
                double t = road.nearest(px, pz);
                double distance = Math.hypot(px - road.worldX(t), pz - road.worldZ(t));
                if (road.type().ring > 0 || road.isBuried() || distance > road.type().half + BANK || behind(mouths, road)) {
                    continue;
                }
                if (road.isOver() == over) {
                    // La cuesta de un paso elevado no levanta la carretera por encima de la que pasa.
                    if (owner == null || above == null || !follows(road, above) || follows(owner, above) || meets(road, owner)) {
                        add(distance, distance - road.type().half, network.height(road, t));
                    }
                } else if (owner != null && follows(road, owner)) {
                    // Donde la cuesta pasa a ser paso elevado, cada mitad cuenta con la otra para que no quede un escalon.
                    add(distance, Double.MAX_VALUE, network.height(road, t));
                }
            }
        }

        /** Si un tramo es de la zanja que acaba en alguna de esas bocas: por detras de ellas el terreno no se toca. */
        private static boolean behind(List<Road> mouths, Road road) {
            for (Road mouth : mouths) {
                double turn = Road.isDown(mouth.end()) ? 1 : -1;
                double x = mouth.worldX(turn > 0 ? 1 : 0);
                double z = mouth.worldZ(turn > 0 ? 1 : 0);
                if (follows(road, mouth) && turn * ((road.worldX(0.5) - x) * (mouth.worldX(1) - mouth.worldX(0)) + (road.worldZ(0.5) - z) * (mouth.worldZ(1) - mouth.worldZ(0))) < 0) {
                    return true;
                }
            }
            return false;
        }

        /** Si dos tramos son de la misma carretera recta. */
        private static boolean follows(Road road, Road other) {
            return road.type() == other.type() && road.direction() == other.direction();
        }

        private static boolean meets(Road road, Road other) {
            return road.start() == other.start() || road.start() == other.end() || road.end() == other.start() || road.end() == other.end();
        }

        /** La altura es una media en la que manda lo mas cercano, asi no hay escalones entre las ramas de un cruce. */
        void add(double distance, double edge, double height) {
            double weight = 1 / (distance * distance * distance + 0.02);
            outside = Math.min(outside, edge);
            sum += weight * height;
            weights += weight;
        }

        double height() {
            return sum / weights;
        }

        int deck() {
            // Un camino de tierra no tiene losas: sube de bloque en bloque.
            return paving == Paving.DIRT ? 2 * (int) Math.round(height() + 1) : (int) Math.round((height() + 1) * 2);
        }
    }

    /** Si un punto cae mas alla de un extremo por el que la carretera sigue recta: ahi manda el tramo siguiente, sin redondeo. */
    private boolean beyond(Road road, double t, double px, double pz) {
        if (t > 0 && t < 1) {
            return false;
        }
        double ahead = (px - road.worldX(t)) * (road.worldX(1) - road.worldX(0)) + (pz - road.worldZ(t)) * (road.worldZ(1) - road.worldZ(0));
        return Math.abs(ahead) > 1e-6 && network.isThrough(t == 0 ? road.start() : road.end());
    }

    /** Lo que es una columna de un tramo segun lo que dista del eje. */
    @Nullable
    private Paving paving(Road road, double distance, double px, double pz) {
        RoadType type = road.type();
        if (distance < type.median && !opens(road.start(), px, pz) && !opens(road.end(), px, pz)) {
            return Paving.MEDIAN;
        }
        if (type.extra != RoadType.Extra.NONE && distance < type.sidewalk) {
            double side = ((pz - road.worldZ(0)) * (road.worldX(1) - road.worldX(0)) - (px - road.worldX(0)) * (road.worldZ(1) - road.worldZ(0))) / road.length();
            RoadType.Extra here = type.at(road.reversed() ? -side : side);
            if (here == RoadType.Extra.WALLS) {
                return opens(road.start(), px, pz) || opens(road.end(), px, pz) ? Paving.ASPHALT : Paving.WALL;
            }
            if (here != RoadType.Extra.NONE) {
                return here == RoadType.Extra.BIKE ? Paving.BIKE : here == RoadType.Extra.BUS ? Paving.BUS : here == RoadType.Extra.TRAM ? Paving.TRAM : hasParking(road) ? Paving.PARKING : Paving.SIDEWALK;
            }
        }
        if (type == RoadType.RAIL) {
            return Paving.RAIL;
        }
        if (type == RoadType.PEDESTRIAN) {
            return Paving.PLAZA;
        }
        return distance < type.asphalt ? type == RoadType.DIRT_ROAD ? Paving.DIRT : Paving.ASPHALT : distance < type.sidewalk ? Paving.SIDEWALK : distance < type.half ? Paving.VERGE : null;
    }

    /** Junto a un cruce no se aparca. */
    public boolean hasParking(Road road) {
        return (road.type().extra == RoadType.Extra.PARKING || road.type().extra == RoadType.Extra.TRAM_SIDE) && !network.isJunction(road.start()) && !network.isJunction(road.end());
    }

    private boolean opens(int node, double px, double pz) {
        return Math.hypot(px - Grid.center(Road.nodeX(node)), pz - Grid.center(Road.nodeZ(node))) < OPENING && network.isJunction(node);
    }

    /** Recorta o rellena el campo junto a una carretera para que baje o suba hasta ella poco a poco. */
    private static int bank(int virgin, double height, double away) {
        if (virgin < Terrain.WATER_Y) {
            return virgin;
        }
        int highest = (int) Math.floor(height + away * 0.8);
        int lowest = (int) Math.floor(height - away * 0.8);
        if (virgin > highest) {
            return away >= BANK - 1 ? virgin : Math.max(highest, Terrain.WATER_Y);
        }
        return virgin < lowest && height - virgin < RoadDraft.BRIDGE_HEIGHT ? lowest : virgin;
    }

    /** El arbol de un cuadro del terreno, si no lo han quitado las obras. */
    @Nullable
    public Terrain.Tree tree(int groveX, int groveZ) {
        Terrain.Tree tree = terrain.tree(groveX, groveZ);
        if (tree == null || !touches(Math.floorDiv(tree.x(), REGION), Math.floorDiv(tree.z(), REGION))) {
            return tree;
        }
        for (Building site : lotsNear(tree.x(), tree.z())) {
            if (site.distance(tree.x() + 0.5, tree.z() + 0.5) < TREE_ROOM) {
                return null;
            }
        }
        for (int node : pylonsNear(Math.floorDiv(tree.x(), REGION), Math.floorDiv(tree.z(), REGION))) {
            if (Math.hypot(tree.x() + 0.5 - Grid.center(Road.nodeX(node)), tree.z() + 0.5 - Grid.center(Road.nodeZ(node))) < PYLON_ROOM) {
                return null;
            }
        }
        if (network.roundaboutAt(tree.x() + 0.5, tree.z() + 0.5, TREE_ROOM) != null) {
            return null;
        }
        for (Road road : near(tree.x(), tree.z())) {
            if (!road.isBuried() && road.distance(tree.x() + 0.5, tree.z() + 0.5) < road.type().half + TREE_ROOM) {
                return null;
            }
        }
        return column(tree.x(), tree.z()).ground() == terrain.groundY(tree.x(), tree.z()) ? tree : null;
    }

    /** Los arboles que se plantan donde queda hierba a los lados, uno por tramo a cada lado. */
    public List<Terrain.Tree> plantedBy(Road road) {
        if (road.isOver() || road.isUnder() || road.type().ring > 0 || road.type().half - road.type().sidewalk < 2 || (road.x() + road.z()) % 2 == 0) {
            return List.of();
        }
        double dx = (road.worldX(1) - road.worldX(0)) / road.length();
        double dz = (road.worldZ(1) - road.worldZ(0)) / road.length();
        List<Terrain.Tree> trees = new ArrayList<>(2);
        for (int side = -1; side <= 1; side += 2) {
            int x = (int) Math.floor(road.worldX(0.5) - dz * side * 10.5);
            int z = (int) Math.floor(road.worldZ(0.5) + dx * side * 10.5);
            Column column = column(x, z);
            if (column.paving() == Paving.VERGE && !column.bridge() && column.over() == null) {
                trees.add(new Terrain.Tree(x, z, Terrain.Species.OAK, 0));
            }
        }
        return trees;
    }

    /** Las carreteras cercanas a un chunk, con el margen de una copa de arbol. */
    public Set<Road> roadsNear(int chunkX, int chunkZ) {
        return new HashSet<>(regions.getOrDefault(region(chunkX, chunkZ), List.of()));
    }

    /** El macetero de una calle peatonal, en el lado que no lleva farola, o {@code null}. */
    @Nullable
    public Lamp planter(Road road) {
        if (road.type() != RoadType.PEDESTRIAN || road.isOver() || road.isUnder() || road.isDiagonal() || (road.x() + road.z()) % 2 == 0 || network.isJunction(road.start()) || network.isJunction(road.end())) {
            return null;
        }
        double side = Math.floorDiv(road.x() + road.z(), 2) % 2 == 0 ? 3.5 : -3.5;
        double dx = (road.worldX(1) - road.worldX(0)) / road.length();
        double dz = (road.worldZ(1) - road.worldZ(0)) / road.length();
        int x = (int) Math.floor(road.worldX(0.5) - dz * side);
        int z = (int) Math.floor(road.worldZ(0.5) + dx * side);
        Column column = column(x, z);
        return column.paving() != Paving.PLAZA || column.bridge() || column.deck() % 2 != 0 ? null : new Lamp(x, z, false);
    }

    private List<Building> lotsNear(int x, int z) {
        return lots.isEmpty() ? List.of() : buildingsNear(Math.floorDiv(x, REGION), Math.floorDiv(z, REGION));
    }

    /** Los edificios que pueden caer en un chunk. */
    public List<Building> buildingsNear(int chunkX, int chunkZ) {
        return lots.getOrDefault(region(chunkX, chunkZ), List.of());
    }

    public List<Integer> pylonsNear(int chunkX, int chunkZ) {
        return pylons.getOrDefault(region(chunkX, chunkZ), List.of());
    }

    /** Hacia donde se abre el brazo de un poste: atravesado a su primer cable. */
    public boolean isArmAlongX(int node) {
        return utilities.spans().stream().filter(span -> span.touches(node)).mapToInt(span -> span.other(node)).min().stream()
                .anyMatch(other -> Math.abs(Road.nodeX(other) - Road.nodeX(node)) < Math.abs(Road.nodeZ(other) - Road.nodeZ(node)));
    }

    /**
     * La farola de un tramo.
     *
     * @param lit si le llega la corriente
     */
    public record Lamp(int x, int z, boolean lit) {
    }

    /** La farola de un tramo, en la acera de un lado y de otro, o {@code null} si no lleva. */
    @Nullable
    public Lamp lamp(Road road) {
        int turn = road.isDiagonal() ? road.x() : road.x() + road.z();
        if (!road.type().street || road.isOver() || road.isUnder() || turn % 2 != 0) {
            return null;
        }
        double dx = (road.worldX(1) - road.worldX(0)) / road.length();
        double dz = (road.worldZ(1) - road.worldZ(0)) / road.length();
        double side = (road.type().sidewalk - 0.5) * (Math.floorDiv(turn, 2) % 2 == 0 ? 1 : -1);
        int x = (int) Math.floor(road.worldX(0.5) - dz * side);
        int z = (int) Math.floor(road.worldZ(0.5) + dx * side);
        Roundabout ring = network.roundabout(road);
        if (ring != null) {
            double away = (ring.edge() - 0.8) / ring.distance(road.worldX(0.5), road.worldZ(0.5));
            x = (int) Math.floor(ring.centerX() + (road.worldX(0.5) - ring.centerX()) * away);
            z = (int) Math.floor(ring.centerZ() + (road.worldZ(0.5) - ring.centerZ()) * away);
        }
        Column column = column(x, z);
        return column.paving() != Paving.SIDEWALK && column.paving() != Paving.PLAZA || column.edge() ? null : new Lamp(x, z, power.served().contains(road.start()));
    }
}
