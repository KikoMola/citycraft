package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

/**
 * La forma del terreno virgen, calculada desde la semilla. Vale tambien fuera del mapa, para que alrededor de la
 * ciudad siga habiendo paisaje.
 */
public final class Terrain {
    /** El bloque de agua mas alto. */
    public static final int WATER_Y = 62;
    /** Altura mas baja y mas alta a la que puede quedar el suelo. */
    public static final int MIN_Y = 44;
    public static final int MAX_Y = 110;
    /** De que tamano son los cuadros en los que cabe, como mucho, un arbol. */
    public static final int GROVE = 5;
    /** De lo que mide el terreno con el que se empieza sale por donde van el rio, la laguna y la costa. */
    private static final double SIDE = Grid.HOME * Grid.CELL;

    public enum Surface {
        GRASS, SAND, ROCK, SEABED
    }

    public enum Species {
        OAK, BIRCH, SPRUCE
    }

    /** @param size de 0 a 2 */
    public record Tree(int x, int z, Species species, int size) {
    }

    private final MapKind kind;
    private final long seed;
    /** Hacia que lado mira el mapa: cuartos de vuelta. */
    private final int turn;
    private final Noise relief;
    private final Noise detail;
    private final Noise path;
    private final Noise woods;
    private final Noise breeze;
    private final double pondX;
    private final double pondZ;
    /** Alturas ya calculadas dentro del mapa; 0 es que aun no. Que dos hilos calculen la misma no hace dano. */
    private final byte[] known = new byte[Grid.BLOCKS * Grid.BLOCKS];

    /** La parte seca de cada casilla, mas uno; 0 es que aun no se ha mirado. */
    private final double[] dryness = new double[Parcels.COUNT];

    private final Waterway waterway = new Waterway(this);

    public Terrain(MapKind kind, long seed) {
        this.kind = kind;
        this.seed = Noise.mix(seed + 31L * kind.ordinal());
        this.turn = (int) (Noise.hash(this.seed, 1, 1) >>> 62);
        this.relief = new Noise(this.seed + 1);
        this.detail = new Noise(this.seed + 2);
        this.path = new Noise(this.seed + 3);
        this.woods = new Noise(this.seed + 4);
        this.breeze = new Noise(this.seed + 10);
        this.pondX = SIDE * (0.25 + 0.5 * Noise.roll(this.seed, 2, 2));
        this.pondZ = SIDE * (0.68 + 0.12 * Noise.roll(this.seed, 3, 3));
    }

    /** Por donde se navega. */
    public Waterway waterway() {
        return waterway;
    }

    /** La parte de una casilla en la que se puede edificar, de 0 a 1. */
    public double dry(int parcel) {
        if (dryness[parcel] == 0) {
            dryness[parcel] = 1 + Parcels.dry(this, parcel);
        }
        return dryness[parcel] - 1;
    }

    public MapKind kind() {
        return kind;
    }

    // --- Relieve ---

    /** Altura del bloque de suelo mas alto. */
    public int groundY(int x, int z) {
        if (!Grid.holds(x, z)) {
            return compute(x, z);
        }
        int index = (z - Grid.FROM) * Grid.BLOCKS + x - Grid.FROM;
        int y = known[index];
        if (y == 0) {
            y = compute(x, z);
            known[index] = (byte) y;
        }
        return y;
    }

    private int compute(int x, int z) {
        double px = x + 0.5;
        double pz = z + 0.5;
        double height = switch (turn) {
            case 0 -> height(px, pz);
            case 1 -> height(pz, SIDE - px);
            case 2 -> height(SIDE - px, SIDE - pz);
            default -> height(SIDE - pz, px);
        };
        return Math.clamp((int) Math.floor(height), MIN_Y, MAX_Y);
    }

    private double height(double u, double v) {
        return kind == MapKind.PLAINS ? plains(u, v) : bay(u, v);
    }

    /** El rio va a lo largo de u, por el tercio de arriba, y la laguna queda abajo. */
    private double plains(double u, double v) {
        double land = 65.4 + 2.2 * relief.fbm(u / 210, v / 210, 2) + 0.5 * detail.sample(u / 45, v / 45);
        double river = channelDistance(u, v, SIDE * 0.3, 130);
        double height = carve(land, river, 11, 16, 4);
        double pond = Math.sqrt((u - pondX) * (u - pondX) + (v - pondZ) * (v - pondZ) * 1.7) + 22 * detail.sample(u / 55 + 50, v / 55);
        return carve(height, pond, 44, 18, 5);
    }

    /** El mar queda hacia v grande; las colinas, hacia v pequena; y el rio baja de unas a otro. */
    private double bay(double u, double v) {
        double shore = SIDE * 0.76 + 110 * path.sample(u / 260, 40.5) + 18 * path.sample(u / 60, 80.5) - v;
        double river = channelDistance(v, u, SIDE * 0.46, 85);
        double land = 64.2 + 1.6 * Noise.smooth(0, 60, shore) + 0.8 * detail.sample(u / 60, v / 60);
        double hills = Math.max(0, relief.fbm(u / 200, v / 200, 3) * 1.7 + 0.42);
        double slopes = Noise.smooth(50, 330, shore) * Noise.smooth(26, 170, river);
        land += Math.min(38, 36 * hills * slopes);
        double height = shore > 0 ? Noise.lerp(Noise.smooth(0, 16, shore), 61.6, land) : 61.6 - 14 * Noise.smooth(0, 130, -shore);
        double width = 9 + 13 * Noise.smooth(150, -20, shore);
        return Math.min(height, carve(height, river, width, 22, 5));
    }

    /** Distancia al centro de un cauce que serpentea a lo largo del primer eje. */
    private double channelDistance(double along, double across, double middle, double swing) {
        double here = course(along, middle, swing);
        double slope = (course(along + 1, middle, swing) - course(along - 1, middle, swing)) / 2;
        return Math.abs(across - here) / Math.sqrt(1 + slope * slope);
    }

    private double course(double along, double middle, double swing) {
        return middle + swing * 1.4 * path.sample(along / 230, 0.5) + swing * 0.25 * path.sample(along / 70, 20.5);
    }

    /** Excava agua hasta esa distancia del centro, con una orilla que sube poco a poco. */
    private static double carve(double land, double distance, double half, double bank, double depth) {
        if (distance < half) {
            double t = distance / half;
            return Math.min(land, 61.9 - depth * (1 - t * t));
        }
        return Noise.lerp(Noise.smooth(0, bank, distance - half), Math.min(land, 61.9), land);
    }

    // --- Viento ---

    /** Cuanto sopla en un sitio, de 0 a 1. Va por zonas amplias, que no tienen que ver con el relieve. */
    public double wind(double x, double z) {
        return Noise.smooth(-0.32, 0.36, breeze.fbm(x / 210, z / 210, 2));
    }

    // --- Superficie ---

    public boolean isWater(int x, int z) {
        return groundY(x, z) < WATER_Y;
    }

    /** Altura en la que apoya algo: la del suelo o la del agua. */
    public double standY(double x, double z) {
        int y = groundY((int) Math.floor(x), (int) Math.floor(z));
        return y < WATER_Y ? WATER_Y + 0.9 : y + 1;
    }

    public Surface surface(int x, int z) {
        int y = groundY(x, z);
        if (y < WATER_Y) {
            return Surface.SEABED;
        }
        if (y <= WATER_Y + (kind == MapKind.BAY ? 1 : 0)) {
            return Surface.SAND;
        }
        return steepness(x, z) >= 5 ? Surface.ROCK : Surface.GRASS;
    }

    /** Lo que sube el terreno de un lado a otro de un bloque, con dos a cada lado. */
    private int steepness(int x, int z) {
        return Math.max(Math.abs(groundY(x - 2, z) - groundY(x + 2, z)), Math.abs(groundY(x, z - 2) - groundY(x, z + 2)));
    }

    // --- Arboles ---

    /** Cuanto bosque hay en un sitio: 0 es prado y 1, bosque cerrado. */
    public double forest(double x, double z) {
        double threshold = kind == MapKind.PLAINS ? 0.16 : 0.02;
        return Noise.smooth(threshold, threshold + 0.22, woods.fbm(x / 130, z / 130, 3));
    }

    /** El arbol de un cuadro de {@link #GROVE} bloques, o {@code null} si no hay. */
    public Tree tree(int groveX, int groveZ) {
        int x = groveX * GROVE + 1 + (int) (Noise.roll(seed + 5, groveX, groveZ) * (GROVE - 1));
        int z = groveZ * GROVE + 1 + (int) (Noise.roll(seed + 6, groveX, groveZ) * (GROVE - 1));
        double density = 0.006 + 0.72 * forest(x, z);
        if (Noise.roll(seed + 7, groveX, groveZ) >= density || surface(x, z) != Surface.GRASS) {
            return null;
        }
        double kindRoll = Noise.roll(seed + 8, groveX, groveZ);
        double cold = Noise.smooth(74, 88, groundY(x, z));
        Species species = kindRoll < cold ? Species.SPRUCE : kindRoll > 0.82 ? Species.BIRCH : Species.OAK;
        return new Tree(x, z, species, (int) (Noise.roll(seed + 9, groveX, groveZ) * 3));
    }

    /** Azar entre 0 y 1 fijo por bloque, para la hierba y las flores. */
    public double scatter(int x, int z, int salt) {
        return Noise.roll(seed + 100 + salt, x, z);
    }

    // --- Yacimientos ---

    /** Cuantas manchas hay de cada cosa en el terreno del principio y en el resto, y lo que miden, en celdas. */
    private static final int PATCHES = 4;
    private static final int OUTER_PATCHES = 6;
    private static final double PATCH = 6;
    /** Lo lejos que quedan unas de otras, y lo mas que queda la primera de donde se empieza. */
    private static final int APART = 16;
    private static final int NEAREST = 30;

    /** Una mancha de un recurso, en celdas. */
    private record Patch(double x, double z, double radius, double stretch, double turn) {
        /** Lo dentro que queda un punto: 1 en el centro y 0 en el borde. */
        double at(double px, double pz) {
            double u = (px - x) * Math.cos(turn) + (pz - z) * Math.sin(turn);
            double v = (pz - z) * Math.cos(turn) - (px - x) * Math.sin(turn);
            return 1 - Math.hypot(u / stretch, v * stretch) / radius;
        }
    }

    private final Map<Resource, List<Patch>> patches = new ConcurrentHashMap<>();
    private final Map<Resource, float[]> deposits = new ConcurrentHashMap<>();

    /**
     * Lo rico que es un sitio en algo, de 0 a 1. Sale de la semilla y no toca el terreno, asi que vale tambien para las ciudades
     * que ya existian.
     */
    public double deposit(Resource resource, int cellX, int cellZ) {
        return Grid.contains(cellX, cellZ) ? deposits.computeIfAbsent(resource, this::survey)[Grid.index(cellX, cellZ)] : 0;
    }

    /** La media de lo que hay bajo un edificio. */
    public double deposit(Resource resource, Building building) {
        double sum = 0;
        for (int x = 0; x < building.width(); x++) {
            for (int z = 0; z < building.depth(); z++) {
                sum += deposit(resource, building.x() + x, building.z() + z);
            }
        }
        return sum / (building.width() * building.depth());
    }

    /** El recurso que mas hay en una celda, o {@code null} si no hay nada que merezca la pena. */
    @Nullable
    public Resource richest(int cellX, int cellZ) {
        Resource best = null;
        double most = Resource.LEAST;
        for (Resource resource : Resource.values()) {
            double here = deposit(resource, cellX, cellZ);
            if (here >= most) {
                best = resource;
                most = here;
            }
        }
        return best;
    }

    private float[] survey(Resource resource) {
        float[] all = new float[Grid.SIZE * Grid.SIZE];
        for (int x = Grid.MIN; x < Grid.MAX; x++) {
            for (int z = Grid.MIN; z < Grid.MAX; z++) {
                all[Grid.index(x, z)] = (float) (isDry(x, z) ? resource == Resource.SHOALS ? shoals(x, z) : patch(resource, x, z) : 0);
            }
        }
        return all;
    }

    /** Se pesca desde la orilla, donde hay bastante agua cerca. */
    private double shoals(int cellX, int cellZ) {
        int wet = 0;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                wet += isWater((int) Grid.center(cellX + dx), (int) Grid.center(cellZ + dz)) ? 1 : 0;
            }
        }
        return Math.min(1, wet / 24.0);
    }

    private double patch(Resource resource, int cellX, int cellZ) {
        double edge = 0.35 * detail.sample(cellX / 5.0 + resource.ordinal() * 40, cellZ / 5.0);
        double most = patches.computeIfAbsent(resource, this::scatterPatches).stream().mapToDouble(patch -> patch.at(cellX, cellZ)).max().orElse(0) + edge;
        double here = Noise.smooth(0, 0.5, most);
        // Los bosques que ya se ven tambien valen.
        return resource == Resource.FOREST ? Math.max(here, Noise.smooth(0.3, 0.8, forest(Grid.center(cellX), Grid.center(cellZ)))) : here;
    }

    /** Reparte las manchas por donde se puede edificar, con la primera no muy lejos del principio. */
    private List<Patch> scatterPatches(Resource resource) {
        List<Patch> found = new ArrayList<>();
        int from = start();
        int salt = 200 + resource.ordinal() * 10;
        for (int i = 0; i < 400 && found.size() < PATCHES; i++) {
            int x = 6 + (int) (Noise.roll(seed + salt, i, 1) * (Grid.HOME - 12));
            int z = 6 + (int) (Noise.roll(seed + salt, i, 2) * (Grid.HOME - 12));
            double away = Math.hypot(x - Grid.cellX(from), z - Grid.cellZ(from));
            boolean lone = found.stream().allMatch(patch -> Math.hypot(patch.x - x, patch.z - z) >= APART);
            if (isBuildable(x, z) && lone && (!found.isEmpty() || away < NEAREST && away > 8)) {
                found.add(patch(salt, i, x, z));
            }
        }
        // Y otras tantas por lo que se puede comprar.
        int home = found.size();
        for (int i = 400; i < 1_200 && found.size() < home + OUTER_PATCHES; i++) {
            int x = Grid.MIN + 4 + (int) (Noise.roll(seed + salt, i, 1) * (Grid.SIZE - 8));
            int z = Grid.MIN + 4 + (int) (Noise.roll(seed + salt, i, 2) * (Grid.SIZE - 8));
            if (!Parcels.HOME.contains(x, z) && isBuildable(x, z) && found.stream().allMatch(patch -> Math.hypot(patch.x - x, patch.z - z) >= APART)) {
                found.add(patch(salt, i, x, z));
            }
        }
        return List.copyOf(found);
    }

    private Patch patch(int salt, int i, int x, int z) {
        return new Patch(x, z, PATCH + 2.5 * Noise.roll(seed + salt, i, 3), 1 + 0.35 * Noise.roll(seed + salt, i, 4), Math.PI * Noise.roll(seed + salt, i, 5));
    }

    // --- Resumen ---

    /** Lo que se cuenta de un mapa antes de jugarlo. @param buildable y @param water en tanto por uno */
    public record Survey(double buildable, double water, int lowest, int highest) {
    }

    /** Cuanto sube el terreno dentro de una celda. */
    public int unevenness(int cellX, int cellZ) {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int i = 0; i <= 1; i++) {
            for (int j = 0; j <= 1; j++) {
                int y = groundY(cellX * Grid.CELL + i * (Grid.CELL - 1), cellZ * Grid.CELL + j * (Grid.CELL - 1));
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
        }
        return high - low;
    }

    /** Si una celda esta entera en tierra. */
    public boolean isDry(int cellX, int cellZ) {
        for (int i = 0; i <= 2; i++) {
            for (int j = 0; j <= 2; j++) {
                if (isWater(cellX * Grid.CELL + i * (Grid.CELL - 1) / 2, cellZ * Grid.CELL + j * (Grid.CELL - 1) / 2)) {
                    return false;
                }
            }
        }
        return true;
    }

    public boolean isBuildable(int cellX, int cellZ) {
        return isDry(cellX, cellZ) && unevenness(cellX, cellZ) <= 3;
    }

    /** Lo que hay en el terreno con el que se empieza. */
    public Survey survey() {
        int buildable = 0;
        int water = 0;
        int lowest = Integer.MAX_VALUE;
        int highest = 0;
        for (int cz = 0; cz < Grid.HOME; cz++) {
            for (int cx = 0; cx < Grid.HOME; cx++) {
                int x = cx * Grid.CELL + Grid.CELL / 2;
                int z = cz * Grid.CELL + Grid.CELL / 2;
                if (isWater(x, z)) {
                    water++;
                } else {
                    lowest = Math.min(lowest, groundY(x, z));
                }
                highest = Math.max(highest, groundY(x, z));
                if (isBuildable(cx, cz)) {
                    buildable++;
                }
            }
        }
        double cells = Grid.HOME * Grid.HOME;
        return new Survey(buildable / cells, water / cells, lowest, highest);
    }

    /** La celda por la que se empieza a mirar: la llanura mas amplia que haya cerca del centro. */
    public int start() {
        int best = Grid.index(Grid.HOME / 2, Grid.HOME / 2);
        double bestScore = Double.NEGATIVE_INFINITY;
        int reach = 6;
        for (int cz = 16; cz < Grid.HOME - 16; cz += 4) {
            for (int cx = 16; cx < Grid.HOME - 16; cx += 4) {
                int good = 0;
                for (int dz = -reach; dz <= reach; dz += 2) {
                    for (int dx = -reach; dx <= reach; dx += 2) {
                        good += isBuildable(cx + dx, cz + dz) ? 1 : 0;
                    }
                }
                double away = Math.hypot(cx - Grid.HOME / 2.0, cz - Grid.HOME / 2.0);
                double score = good - away * 0.6;
                if (score > bestScore) {
                    bestScore = score;
                    best = Grid.index(cx, cz);
                }
            }
        }
        return best;
    }
}
