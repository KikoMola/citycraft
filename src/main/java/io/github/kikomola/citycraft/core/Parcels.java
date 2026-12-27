package io.github.kikomola.citycraft.core;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Las casillas del mapa que son de la ciudad. Se empieza con las nueve del centro, y las de alrededor se compran.
 *
 * @param owned un bit por casilla
 */
public record Parcels(int owned) {
    /** Lado de una casilla, en celdas, y casillas de cada fila. */
    public static final int SIDE = 32;
    public static final int ROW = Grid.SIZE / SIDE;
    public static final int COUNT = ROW * ROW;
    private static final int ALL = (1 << COUNT) - 1;

    /** Las que se tienen al fundar: las que quedan dentro de {@link Grid#HOME}. */
    public static final Parcels HOME = home();
    /** El mapa entero. */
    public static final Parcels WHOLE = new Parcels(ALL);

    /** Lo que cuesta la primera, lo que sube cada una despues, y lo menos que se paga por una que sea casi toda agua. */
    private static final int FIRST_PRICE = 12_000;
    private static final int RISE = 4_000;
    private static final double WET_SHARE = 0.35;
    /** Las celdas de un recurso que hacen falta para nombrarlo. */
    private static final int WORTH = 24;

    public Parcels {
        owned = owned & ALL | (HOME == null ? 0 : HOME.owned);
    }

    private static Parcels home() {
        int mask = 0;
        for (int parcel = 0; parcel < COUNT; parcel++) {
            if (cellX(parcel) >= 0 && cellZ(parcel) >= 0 && cellX(parcel) < Grid.HOME && cellZ(parcel) < Grid.HOME) {
                mask |= 1 << parcel;
            }
        }
        return new Parcels(mask);
    }

    /** La primera celda de una casilla. */
    public static int cellX(int parcel) {
        return Grid.MIN + parcel % ROW * SIDE;
    }

    public static int cellZ(int parcel) {
        return Grid.MIN + parcel / ROW * SIDE;
    }

    /** La casilla en la que cae una celda, o -1 fuera del mapa. */
    public static int at(int cellX, int cellZ) {
        return Grid.contains(cellX, cellZ) ? (cellZ - Grid.MIN) / SIDE * ROW + (cellX - Grid.MIN) / SIDE : -1;
    }

    /** Si una casilla es de la ciudad. */
    public boolean owns(int parcel) {
        return parcel >= 0 && parcel < COUNT && (owned >> parcel & 1) == 1;
    }

    /** Si una celda es de la ciudad. */
    public boolean contains(int cellX, int cellZ) {
        return owns(at(cellX, cellZ));
    }

    /** Si todas las de un rectangulo lo son. */
    public boolean contains(int cellX, int cellZ, int width, int depth) {
        if (!Grid.contains(cellX, cellZ) || !Grid.contains(cellX + width - 1, cellZ + depth - 1)) {
            return false;
        }
        for (int x = cellX; ; x = Math.min(x + SIDE, cellX + width - 1)) {
            for (int z = cellZ; ; z = Math.min(z + SIDE, cellZ + depth - 1)) {
                if (!contains(x, z)) {
                    return false;
                }
                if (z == cellZ + depth - 1) {
                    break;
                }
            }
            if (x == cellX + width - 1) {
                return true;
            }
        }
    }

    /** Las que se han comprado. */
    public int bought() {
        return Integer.bitCount(owned) - Integer.bitCount(HOME.owned);
    }

    /** Si una casilla se puede comprar: no es de la ciudad, y tiene al lado una que si. */
    public boolean canReach(int parcel) {
        if (parcel < 0 || parcel >= COUNT || owns(parcel)) {
            return false;
        }
        int x = cellX(parcel);
        int z = cellZ(parcel);
        return contains(x - 1, z) || contains(x + SIDE, z) || contains(x, z - 1) || contains(x, z + SIDE);
    }

    public Parcels with(int parcel) {
        return new Parcels(owned | 1 << parcel);
    }

    /** Lo que cuesta una casilla: mas cuantas mas se tienen, y menos si es de agua. */
    public int price(Terrain terrain, int parcel) {
        double share = WET_SHARE + (1 - WET_SHARE) * terrain.dry(parcel);
        return (int) Math.round((FIRST_PRICE + RISE * bought()) * share / 500) * 500;
    }

    /** La parte de una casilla en la que se puede edificar, de 0 a 1. */
    static double dry(Terrain terrain, int parcel) {
        int dry = 0;
        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                dry += terrain.isDry(cellX(parcel) + x, cellZ(parcel) + z) ? 1 : 0;
            }
        }
        return (double) dry / (SIDE * SIDE);
    }

    /** Lo que hay en una casilla para sacar, de mas a menos. */
    public static List<Resource> resources(Terrain terrain, int parcel) {
        Map<Resource, Integer> cells = new EnumMap<>(Resource.class);
        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                Resource here = terrain.richest(cellX(parcel) + x, cellZ(parcel) + z);
                if (here != null) {
                    cells.merge(here, 1, Integer::sum);
                }
            }
        }
        return cells.keySet().stream().filter(resource -> cells.get(resource) >= WORTH).sorted(Comparator.comparingInt(resource -> -cells.get(resource))).toList();
    }
}
