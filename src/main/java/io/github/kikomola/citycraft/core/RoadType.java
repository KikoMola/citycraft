package io.github.kikomola.citycraft.core;

import java.util.Locale;

/**
 * Las clases de carretera. Todas ocupan un numero impar de celdas, asi el eje va siempre por el centro de una y se
 * pueden empalmar unas con otras. Las medidas van desde el eje, en bloques.
 */
public enum RoadType {
    /** Un carril por sentido. */
    STREET(1, 1, true, 40, 0, 3, 4, 4, 2),
    /** Dos carriles por sentido, con mediana y arboles a los lados. */
    AVENUE(2, 2, true, 120, 1, 7, 9, 12, 2),
    /** Un carril de un solo sentido, con las aceras mas anchas. */
    ONE_WAY(1, 0, true, 30, 0, 2, 4, 4, 2),
    /** Dos carriles del mismo sentido. */
    ONE_WAY_DOUBLE(2, 0, true, 45, 0, 3, 4, 4, 2),
    /** Tres carriles por sentido. Viene de fuera y no se construye. */
    HIGHWAY(3, 3, false, 0, 2, 12, 12, 12, 1);

    /** Carriles en el sentido del trazado y en el contrario. */
    public final int ahead;
    public final int back;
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

    RoadType(int ahead, int back, boolean buildable, int cost, int median, int asphalt, int sidewalk, int half, int maxRise) {
        this.ahead = ahead;
        this.back = back;
        this.buildable = buildable;
        this.cost = cost;
        this.median = median;
        this.asphalt = asphalt;
        this.sidewalk = sidewalk;
        this.half = half;
        this.maxRise = maxRise;
    }

    public boolean isOneWay() {
        return back == 0;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
