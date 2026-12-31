package io.github.kikomola.citycraft.core;

import java.util.Locale;

import javax.annotation.Nullable;

/**
 * Las clases de carretera. Todas ocupan un numero impar de celdas de ancho, asi que su eje va siempre por el centro de
 * una y se unen entre si sin escalones. Las medidas son bloques desde el eje. Se guardan por su orden: las nuevas, al
 * final.
 */
public enum RoadType {
    /** Un carril por sentido. */
    STREET(1, 1, true, true, 40, 0, 3, 4, 4, 2),
    /** Dos carriles por sentido, con mediana y arboles a los lados. */
    AVENUE(2, 2, true, true, 120, 1, 7, 9, 12, 2),
    /** Un carril de un solo sentido, con las aceras mas anchas. */
    ONE_WAY(1, 0, true, true, 30, 0, 2, 4, 4, 2),
    /** Dos carriles del mismo sentido. */
    ONE_WAY_DOUBLE(2, 0, true, true, 45, 0, 3, 4, 4, 2),
    /** Tres carriles por sentido. Una viene de fuera, y se puede alargar. No da a ella ningun edificio. */
    HIGHWAY(3, 3, false, true, 220, 2, 12, 12, 12, 1),
    /** Una calle con aparcamiento en bateria a los dos lados. Ya no se traza: queda para las ciudades de la 1.0. */
    STREET_PARKING(STREET, Extra.PARKING, 70, 3, 3, 8, 10, 12),
    /** Una avenida con aparcamiento en linea a los dos lados. */
    AVENUE_PARKING(AVENUE, Extra.PARKING, 140, 7, 7, 9, 12, 12),
    /** Una avenida con un carril bus por sentido, pegado a la acera. */
    AVENUE_BUS(AVENUE, Extra.BUS, 160, 7, 7, 10, 12, 12),
    /** Un carril con una fila de aparcamiento a la derecha. */
    ONE_WAY_PARKING(ONE_WAY, Extra.PARKING, 40, 3, 1, 3, 4, 4),
    /** Un carril para todos y otro, el de la derecha, para el autobus. */
    ONE_WAY_BUS(ONE_WAY_DOUBLE, Extra.BUS, 60, 3, 0, 3, 4, 4),
    /** El carril con el que se entra y se sale de la autopista. */
    RAMP(1, 0, false, true, 60, 0, 3, 3, 4, 2),
    /** Una avenida con dos vias de tranvia en medio. */
    AVENUE_TRAM(AVENUE, Extra.TRAM, 280, 0, 10, 0, 4, 12, 12),
    /** Una calle con una sola via de tranvia en medio. */
    STREET_TRAM(STREET, Extra.TRAM, 150, 0, 5, 0, 2, 9, 12),
    /** Una calle con una sola via a la derecha, segun se traza, y aparcamiento a la izquierda. */
    STREET_TRAM_SIDE(STREET, Extra.TRAM_SIDE, 160, 0, 3, 3, 6, 9, 12),
    /** Las rotondas prefabricadas: solo cambia lo que llevan en medio. Las grandes tienen dos carriles. */
    ROUNDABOUT_FLOWERS(2, 1, 150), ROUNDABOUT_OBELISK(2, 1, 200), ROUNDABOUT_FOUNTAIN(3, 2, 300), ROUNDABOUT_TREES(3, 2, 250),
    /** Un camino sin asfaltar: barato y lento. */
    DIRT_ROAD(1, 1, true, true, 15, 0, 3, 3, 4, 2),
    /** Solo para ir a pie. Se cruza en coche lo justo para llegar a una puerta. */
    PEDESTRIAN(1, 1, true, true, 60, 0, 0, 4, 4, 2),
    /** Tres carriles por sentido, con mediana. */
    BOULEVARD(3, 3, true, true, 190, 1, 10, 12, 12, 2),
    /** Dos carriles rapidos de un solo sentido, que caben en una celda. */
    HIGHWAY_ONE_WAY(2, 0, false, true, 110, 0, 4, 4, 4, 2),
    /** Una calle y una avenida con un carril bici por sentido, junto a la acera. */
    STREET_BIKE(STREET, Extra.BIKE, 60, 3, 3, 5, 9, 12),
    AVENUE_BIKE(AVENUE, Extra.BIKE, 150, 7, 7, 9, 12, 12),
    /** Una autopista que apenas se oye. */
    HIGHWAY_WALLS(HIGHWAY, Extra.WALLS, 300, 12, 11, 12, 12, 12),
    /** Una via de tren, siempre doble. No se junta con las carreteras: las cruza por encima o por debajo. */
    RAIL(1, 1, false, true, 130, 0, 4, 4, 4, 1),
    /** Una calle con una fila de aparcamiento en linea, a la derecha segun se traza. No ocupa mas que una calle. */
    STREET_KERB(STREET, Extra.PARKING, 55, 3, 1, 3, 4, 4);

    /** Lo que puede llevar una carretera ademas de sus carriles. */
    public enum Extra {
        NONE, PARKING, BUS, TRAM, TRAM_SIDE, BIKE, WALLS;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Carriles en el sentido del trazado y en el contrario, sin contar el del autobus en las avenidas. */
    public final int ahead;
    public final int back;
    /** Si es una calle: da a ella lo que se construye, lleva farolas y tuberias. */
    public final boolean street;
    public final boolean buildable;
    /** Lo que cuesta cada tramo de una celda a la siguiente. */
    public final int cost;
    /** Donde acaba la mediana, el asfalto, la acera y todo lo que es de la carretera. */
    public final int median;
    public final int asphalt;
    public final int sidewalk;
    public final int half;
    /** Bloques que puede subir en un tramo. */
    public final int maxRise;
    /** La misma carretera sin nada de mas, y lo que lleva. */
    public final RoadType base;
    public final Extra extra;
    /** De donde a donde va el aparcamiento, el carril bus o la via: a los dos lados, o solo a la derecha si los tiene distintos. */
    public final int extraFrom;
    public final int extraTo;
    /** Si es el anillo de una rotonda, a cuantas celdas del centro va; si no, 0. */
    public final int ring;

    RoadType(int ahead, int back, boolean street, boolean buildable, int cost, int median, int asphalt, int sidewalk, int half, int maxRise) {
        this.ahead = ahead;
        this.back = back;
        this.street = street;
        this.buildable = buildable;
        this.cost = cost;
        this.median = median;
        this.asphalt = asphalt;
        this.sidewalk = sidewalk;
        this.half = half;
        this.maxRise = maxRise;
        this.base = this;
        this.extra = Extra.NONE;
        this.extraFrom = 0;
        this.extraTo = 0;
        this.ring = 0;
    }

    /** Una rotonda: es una calle, pero se coloca entera. */
    RoadType(int ring, int lanes, int cost) {
        this.ahead = lanes;
        this.back = 0;
        this.street = true;
        this.buildable = false;
        this.cost = cost;
        this.median = 0;
        this.asphalt = 4;
        this.sidewalk = 5;
        this.half = 6;
        this.maxRise = 2;
        this.base = this;
        this.extra = Extra.NONE;
        this.extraFrom = 0;
        this.extraTo = 0;
        this.ring = ring;
    }

    RoadType(RoadType base, Extra extra, int cost, int asphalt, int extraFrom, int extraTo, int sidewalk, int half) {
        this(base, extra, cost, base.median, asphalt, extraFrom, extraTo, sidewalk, half);
    }

    RoadType(RoadType base, Extra extra, int cost, int median, int asphalt, int extraFrom, int extraTo, int sidewalk, int half) {
        this.ahead = base.ahead;
        this.back = base.back;
        this.street = base.street;
        this.buildable = true;
        this.cost = cost;
        this.median = median;
        this.asphalt = asphalt;
        this.sidewalk = sidewalk;
        this.half = half;
        this.maxRise = base.maxRise;
        this.base = base;
        this.extra = extra;
        this.extraFrom = extraFrom;
        this.extraTo = extraTo;
        this.ring = 0;
    }

    /** Esta carretera con otra cosa junto a la acera, o {@code null} si no la hay asi. */
    @Nullable
    public RoadType with(Extra wanted) {
        for (RoadType type : values()) {
            if (type.base == base && type.extra == wanted && !type.isOld()) {
                return type;
            }
        }
        return null;
    }

    /** Si solo queda en las ciudades de antes. */
    public boolean isOld() {
        return this == STREET_PARKING;
    }

    /** Lo deprisa que se va, comparado con una calle. */
    public double speed() {
        if (ring > 0) {
            return 1.1;
        }
        return switch (base) {
            case HIGHWAY, HIGHWAY_ONE_WAY -> 2.6;
            case AVENUE, BOULEVARD -> 1.5;
            case DIRT_ROAD -> 0.65;
            case PEDESTRIAN -> 0.2;
            case RAMP -> 1.3;
            default -> 1;
        };
    }

    /** Viajes al dia que caben. @param along en el sentido del trazado, o en el contrario */
    public int capacity(boolean along) {
        int lanes = along ? ahead - (extra == Extra.BUS && isOneWay() ? 1 : 0) : back;
        return lanes * (ring > 0 ? 300 : switch (base) {
            case HIGHWAY, HIGHWAY_ONE_WAY -> 260;
            case RAMP -> 200;
            case AVENUE, BOULEVARD -> 170;
            case DIRT_ROAD -> 70;
            default -> 140;
        });
    }

    private static final double[][] LANES = {{1.5}, {2.5, 5.5}, {0}, {-1.5, 1.5}, {4, 7, 10}};

    /** Donde va la raya que separa los dos sentidos de una calle con coches a un solo lado. */
    public static final double KERB_AXIS = -1.05;

    /** Por donde va el centro de cada carril de un sentido, a la derecha del eje segun se circula. @param along en el sentido del trazado, o en el contrario */
    public double[] lanes(boolean along) {
        return this == STREET_KERB && !along ? new double[] {2.1} : lanes();
    }

    /** Los del sentido del trazado, que casi siempre son iguales que los del contrario. */
    public double[] lanes() {
        if (ring > 0) {
            return ring == 2 ? new double[] {0} : new double[] {-2, 2};
        }
        return switch (this) {
            case ONE_WAY_PARKING -> new double[] {-1};
            case STREET_KERB -> new double[] {0};
            case ONE_WAY_BUS -> new double[] {-1.5};
            case RAMP -> LANES[2];
            case AVENUE_TRAM -> new double[] {5.5, 8.5};
            case STREET_TRAM -> new double[] {3.5};
            case DIRT_ROAD, PEDESTRIAN -> LANES[0];
            case BOULEVARD -> new double[] {2.5, 5.5, 8.5};
            case HIGHWAY_ONE_WAY -> new double[] {-1.8, 1.8};
            case RAIL -> new double[] {2};
            default -> LANES[base.ordinal()];
        };
    }

    /** Por donde va el autobus: por su carril si lo hay, y si no por el de la derecha. */
    public double busLane(boolean along) {
        double[] lanes = lanes(along);
        return extra == Extra.BUS ? (extraFrom + extraTo) / 2.0 : lanes[lanes.length - 1];
    }

    public boolean isOneWay() {
        return back == 0;
    }

    /** Si por ella se va deprisa y sin cruces: las autopistas, pero no sus rampas. */
    public boolean isHighway() {
        return base == HIGHWAY || this == HIGHWAY_ONE_WAY;
    }

    /** Si es ancha y con mediana: donde se le une otra calle hay semaforos. */
    public boolean isAvenue() {
        return base == AVENUE || this == BOULEVARD;
    }

    /** Si circulan coches y autobuses. */
    public boolean hasCars() {
        return this != PEDESTRIAN && this != RAIL;
    }

    /** Si para quien circula es la misma carretera que otra, y donde se unen no hay un cruce. */
    boolean continues(RoadType other) {
        return this == other || base == HIGHWAY && other.base == HIGHWAY;
    }

    /** Lo que hay que cruzar a pie en una esquina: alli no se aparca, y la acera avanza. */
    public int crossing() {
        return extra == Extra.BUS || extra == Extra.TRAM_SIDE || extra == Extra.BIKE ? Math.max(asphalt, extraTo) : asphalt;
    }

    /** Si por ella pasa el tranvia. */
    public boolean hasTram() {
        return extra == Extra.TRAM || extra == Extra.TRAM_SIDE;
    }

    /** Si no es igual por los dos lados, y entonces cuenta en que sentido se trazo. */
    public boolean hasSides() {
        return isOneWay() || extra == Extra.TRAM_SIDE || this == STREET_KERB;
    }

    /** Si a cierta distancia del eje va el aparcamiento, el carril bus o la via. @param side a la derecha del que circula; negativo, a la izquierda */
    boolean hasExtra(double side) {
        return at(side) != Extra.NONE;
    }

    /** Lo que hay a cierta distancia del eje, ademas de carriles y aceras. */
    Extra at(double side) {
        if (extra == Extra.TRAM_SIDE && side < 0) {
            return -side > extraFrom && -side <= extraTo ? Extra.PARKING : Extra.NONE;
        }
        double from = hasSides() ? side : Math.abs(side);
        return extra == Extra.NONE || from < extraFrom || from >= extraTo ? Extra.NONE : extra == Extra.TRAM_SIDE ? Extra.TRAM : extra;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
