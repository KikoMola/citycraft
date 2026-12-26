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
    /** Una calle con aparcamiento en bateria a los dos lados. */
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
    RAMP(1, 0, false, true, 60, 0, 3, 3, 4, 2);

    /** Lo que puede llevar una carretera junto a la acera. */
    public enum Extra {
        NONE, PARKING, BUS;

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
    /** De donde a donde va el aparcamiento o el carril bus: a los dos lados, o solo a la derecha si es de un sentido. */
    public final int extraFrom;
    public final int extraTo;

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
    }

    RoadType(RoadType base, Extra extra, int cost, int asphalt, int extraFrom, int extraTo, int sidewalk, int half) {
        this.ahead = base.ahead;
        this.back = base.back;
        this.street = true;
        this.buildable = true;
        this.cost = cost;
        this.median = base.median;
        this.asphalt = asphalt;
        this.sidewalk = sidewalk;
        this.half = half;
        this.maxRise = base.maxRise;
        this.base = base;
        this.extra = extra;
        this.extraFrom = extraFrom;
        this.extraTo = extraTo;
    }

    /** Esta carretera con otra cosa junto a la acera, o {@code null} si no la hay asi. */
    @Nullable
    public RoadType with(Extra wanted) {
        for (RoadType type : values()) {
            if (type.base == base && type.extra == wanted) {
                return type;
            }
        }
        return null;
    }

    /** Lo deprisa que se va, comparado con una calle. */
    public double speed() {
        return switch (base) {
            case HIGHWAY -> 2.6;
            case AVENUE -> 1.5;
            case RAMP -> 1.3;
            default -> 1;
        };
    }

    /** Viajes al dia que caben. @param along en el sentido del trazado, o en el contrario */
    public int capacity(boolean along) {
        int lanes = along ? ahead - (extra == Extra.BUS && isOneWay() ? 1 : 0) : back;
        return lanes * (base == HIGHWAY ? 260 : base == AVENUE ? 170 : base == RAMP ? 200 : 140);
    }

    private static final double[][] LANES = {{1.5}, {2.5, 5.5}, {0}, {-1.5, 1.5}, {4, 7, 10}};

    /** Por donde va el centro de cada carril de un sentido, a la derecha del eje segun se circula. */
    public double[] lanes() {
        return switch (this) {
            case ONE_WAY_PARKING -> new double[] {-1};
            case ONE_WAY_BUS -> new double[] {-1.5};
            case RAMP -> LANES[2];
            default -> LANES[base.ordinal()];
        };
    }

    /** Por donde va el autobus: por su carril si lo hay, y si no por el de la derecha. */
    public double busLane() {
        double[] lanes = lanes();
        return extra == Extra.BUS ? (extraFrom + extraTo) / 2.0 : lanes[lanes.length - 1];
    }

    public boolean isOneWay() {
        return back == 0;
    }

    /** Lo que hay que cruzar a pie en una esquina: alli no se aparca, y la acera avanza. */
    public int crossing() {
        return extra == Extra.BUS ? Math.max(asphalt, extraTo) : asphalt;
    }

    /** Si a cierta distancia del eje va el aparcamiento o el carril bus. @param side a la derecha del que circula; negativo, a la izquierda */
    boolean hasExtra(double side) {
        double from = isOneWay() ? side : Math.abs(side);
        return extra != Extra.NONE && from >= extraFrom && from < extraTo;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
