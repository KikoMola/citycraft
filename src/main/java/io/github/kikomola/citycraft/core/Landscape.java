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
    /** Hasta donde se abre la mediana en un cruce. */
    private static final double OPENING = 9;
    private static final int REGION = 16;

    public enum Paving {
        ASPHALT, SIDEWALK, MEDIAN, VERGE
    }

    /**
     * Una columna del mundo.
     *
     * @param ground  el bloque de suelo mas alto; bajo un puente, el del fondo
     * @param paving  lo que hay encima, o {@code null} si es campo
     * @param deck    altura de la calzada en medios bloques: el doble de donde se apoya algo
     * @param bridge  si por debajo de la calzada esta hueco
     * @param edge    si es el borde de un puente, con su pretil
     */
    public record Column(int ground, @Nullable Paving paving, int deck, boolean bridge, boolean edge) {
        /** Altura en la que se apoya algo. */
        public double standY() {
            return paving != null ? deck / 2.0 : ground < Terrain.WATER_Y ? Terrain.WATER_Y + 0.9 : ground + 1;
        }
    }

    private final Terrain terrain;
    private final RoadNetwork network;
    private final Map<Long, List<Road>> regions = new HashMap<>();

    public Landscape(Terrain terrain, RoadNetwork network) {
        this.terrain = terrain;
        this.network = network;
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

    private static long region(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    /** Los cuadros de 16 bloques, que son los chunks, en los que un tramo puede cambiar algo. */
    public static Set<Long> regions(Road road) {
        Set<Long> all = new HashSet<>();
        double fromX = Math.min(road.worldX(0), road.worldX(1)) - REACH;
        double toX = Math.max(road.worldX(0), road.worldX(1)) + REACH;
        double fromZ = Math.min(road.worldZ(0), road.worldZ(1)) - REACH;
        double toZ = Math.max(road.worldZ(0), road.worldZ(1)) + REACH;
        for (int x = Math.floorDiv((int) fromX, REGION); x <= Math.floorDiv((int) toX, REGION); x++) {
            for (int z = Math.floorDiv((int) fromZ, REGION); z <= Math.floorDiv((int) toZ, REGION); z++) {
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
        return regions.containsKey(region(chunkX, chunkZ));
    }

    public double standY(double x, double z) {
        return column((int) Math.floor(x), (int) Math.floor(z)).standY();
    }

    public Column column(int x, int z) {
        int virgin = terrain.groundY(x, z);
        List<Road> roads = near(x, z);
        if (roads.isEmpty()) {
            return new Column(virgin, null, 0, false, false);
        }
        double px = x + 0.5;
        double pz = z + 0.5;
        Paving paving = null;
        double outside = Double.MAX_VALUE;
        double sum = 0;
        double weights = 0;
        for (Road road : roads) {
            RoadType type = road.type();
            double t = road.nearest(px, pz);
            double distance = Math.hypot(px - road.worldX(t), pz - road.worldZ(t));
            if (distance > type.half + BANK) {
                continue;
            }
            outside = Math.min(outside, distance - type.half);
            // La altura es una media en la que manda lo mas cercano, asi no hay escalones entre las ramas de un cruce.
            double weight = 1 / (distance * distance * distance + 0.02);
            sum += weight * network.height(road, t);
            weights += weight;
            Paving here = beyond(road, t, px, pz) ? null : paving(road, distance, px, pz);
            if (here != null && (paving == null || here.compareTo(paving) < 0)) {
                paving = here;
            }
        }
        if (weights == 0) {
            return new Column(virgin, null, 0, false, false);
        }
        double height = sum / weights;
        if (paving == null) {
            return new Column(bank(virgin, height, Math.max(0, outside)), null, 0, false, false);
        }
        int deck = (int) Math.round((height + 1) * 2);
        int top = (deck - 1) / 2;
        boolean bridge = virgin < Terrain.WATER_Y || top - virgin >= RoadDraft.BRIDGE_HEIGHT;
        return new Column(bridge ? virgin : top, paving, deck, bridge, bridge && outside > -1);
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
        return distance < type.asphalt ? Paving.ASPHALT : distance < type.sidewalk ? Paving.SIDEWALK : distance < type.half ? Paving.VERGE : null;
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
        int x = groveX * Terrain.GROVE + 2;
        int z = groveZ * Terrain.GROVE + 2;
        List<Road> roads = near(x, z);
        Terrain.Tree tree = terrain.tree(groveX, groveZ);
        if (tree == null || roads.isEmpty() && near(tree.x(), tree.z()).isEmpty()) {
            return tree;
        }
        for (Road road : near(tree.x(), tree.z())) {
            if (road.distance(tree.x() + 0.5, tree.z() + 0.5) < road.type().half + TREE_ROOM) {
                return null;
            }
        }
        return column(tree.x(), tree.z()).ground() == terrain.groundY(tree.x(), tree.z()) ? tree : null;
    }

    /** Los arboles que se plantan en los lados de una avenida, uno por tramo a cada lado. */
    public List<Terrain.Tree> plantedBy(Road road) {
        if (road.type() != RoadType.AVENUE || (road.x() + road.z()) % 2 != 0) {
            return List.of();
        }
        double dx = (road.worldX(1) - road.worldX(0)) / road.length();
        double dz = (road.worldZ(1) - road.worldZ(0)) / road.length();
        List<Terrain.Tree> trees = new ArrayList<>(2);
        for (int side = -1; side <= 1; side += 2) {
            int x = (int) Math.floor(road.worldX(0.5) - dz * side * 10.5);
            int z = (int) Math.floor(road.worldZ(0.5) + dx * side * 10.5);
            Column column = column(x, z);
            if (column.paving() == Paving.VERGE && !column.bridge()) {
                trees.add(new Terrain.Tree(x, z, Terrain.Species.OAK, 0));
            }
        }
        return trees;
    }

    /** Las carreteras cercanas a un chunk, con el margen de una copa de arbol. */
    public Set<Road> roadsNear(int chunkX, int chunkZ) {
        return new HashSet<>(regions.getOrDefault(region(chunkX, chunkZ), List.of()));
    }
}
