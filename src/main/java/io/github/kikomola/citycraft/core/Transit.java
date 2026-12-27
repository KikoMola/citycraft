package io.github.kikomola.citycraft.core;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Los billetes del transporte publico.
 *
 * @param fares  lo que cuesta subir a cada uno, en centesimas
 * @param income lo que se saca al dia, segun la ultima vez que se conto a los viajeros
 * @param visitors los que vienen de fuera a pasar el dia, segun esa misma vez
 * @param metro  lo que hay de metro
 * @param rail   las estaciones y las lineas de tren
 * @param boats  las lineas de ferry y los puertos
 */
public record Transit(Map<Mode, Integer> fares, int income, int visitors, Metro metro, Rail rail, Boats boats) {
    /** Las partidas de antes: gratis. */
    public static final Transit FREE = new Transit(Map.of(), 0, 0, Metro.NONE, Rail.NONE, Boats.NONE);
    /** Una ciudad nueva. */
    public static final Transit START = new Transit(Map.of(Mode.BUS, 50, Mode.TRAM, 50, Mode.METRO, 75, Mode.TRAIN, 100, Mode.FERRY, 75), 0, 0, Metro.NONE, Rail.NONE, Boats.NONE);
    public static final int MOST_FARE = 200;
    public static final int FARE_STEP = 25;

    public enum Mode {
        /** De cada cien a los que les va bien, los que lo cogen: ver {@link Passengers}. */
        BUS(30), TRAM(68), METRO(78), TRAIN(74), FERRY(64);

        final int share;

        Mode(int share) {
            this.share = share;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public Transit {
        fares = Map.copyOf(fares);
    }

    public int fare(Mode mode) {
        return fares.getOrDefault(mode, 0);
    }

    /** Cambia un precio. Devuelve lo mismo si no vale. */
    Transit with(Mode mode, int fare) {
        if (fare < 0 || fare > MOST_FARE || fare == fare(mode)) {
            return this;
        }
        Map<Mode, Integer> now = new EnumMap<>(Mode.class);
        now.putAll(fares);
        now.put(mode, fare);
        return new Transit(now, income, visitors, metro, rail, boats);
    }

    Transit with(Metro now) {
        return now.equals(metro) ? this : new Transit(fares, income, visitors, now, rail, boats);
    }

    Transit with(Rail now) {
        return now.equals(rail) ? this : new Transit(fares, income, visitors, metro, now, boats);
    }

    Transit with(Boats now) {
        return now.equals(boats) ? this : new Transit(fares, income, visitors, metro, rail, now);
    }

    Transit with(int nowIncome, int nowVisitors) {
        return nowIncome == income && nowVisitors == visitors ? this : new Transit(fares, nowIncome, nowVisitors, metro, rail, boats);
    }
}
