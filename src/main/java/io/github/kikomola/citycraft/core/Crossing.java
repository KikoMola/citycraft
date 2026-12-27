package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import javax.annotation.Nullable;

/**
 * Lo que el jugador ha decidido en un cruce. Lo que no toca lo pone el juego.
 *
 * @param signs lo que se encuentra quien llega por cada brazo, si no es preferencia
 * @param links a donde lleva cada carril (ver {@link Lanes#link}), o {@code null} si es lo normal
 */
public record Crossing(Control control, Map<Integer, Sign> signs, @Nullable Set<Integer> links) {
    public static final Crossing NORMAL = new Crossing(Control.AUTO, Map.of(), null);

    /** Quien manda en el cruce. */
    public enum Control {
        /** Semaforo donde se une una avenida, y si no, nada. */
        AUTO, LIGHTS, SIGNS;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Sign {
        PRIORITY, YIELD, STOP;

        public Sign next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    public Crossing {
        signs = Map.copyOf(signs);
        links = links == null ? null : Set.copyOf(links);
    }

    public Crossing with(Control wanted) {
        return new Crossing(wanted, wanted == Control.SIGNS ? signs : Map.of(), links);
    }

    public Crossing with(int arm, Sign sign) {
        Map<Integer, Sign> now = new HashMap<>(signs);
        now.remove(arm);
        if (sign != Sign.PRIORITY) {
            now.put(arm, sign);
        }
        return new Crossing(Control.SIGNS, now, links);
    }

    public Crossing withLinks(@Nullable Set<Integer> wanted) {
        return new Crossing(control, signs, wanted);
    }

    // --- Para guardarlo ---

    /** El nodo; quien manda y las senales; cuantas uniones hay, o -1 si son las normales, y las uniones. */
    void pack(int node, List<Integer> out) {
        int head = control.ordinal();
        for (Map.Entry<Integer, Sign> sign : signs.entrySet()) {
            head |= sign.getValue().ordinal() << 2 + 2 * sign.getKey();
        }
        out.add(node);
        out.add(head);
        out.add(links == null ? -1 : links.size());
        if (links != null) {
            out.addAll(new TreeSet<>(links));
        }
    }

    public List<Integer> pack(int node) {
        List<Integer> out = new ArrayList<>();
        pack(node, out);
        return out;
    }

    /** Todos los de una lista. Lo que no se entiende, se salta. */
    public static Map<Integer, Crossing> unpack(List<Integer> numbers) {
        Map<Integer, Crossing> all = new HashMap<>();
        int at = 0;
        while (at + 2 < numbers.size()) {
            int node = numbers.get(at);
            int head = numbers.get(at + 1);
            int count = numbers.get(at + 2);
            at += 3;
            if (count > numbers.size() - at) {
                break;
            }
            Map<Integer, Sign> signs = new HashMap<>();
            for (int arm = 0; arm < Lanes.ARMS; arm++) {
                int sign = head >> 2 + 2 * arm & 3;
                if (sign > 0 && sign < Sign.values().length) {
                    signs.put(arm, Sign.values()[sign]);
                }
            }
            Set<Integer> links = count < 0 ? null : new HashSet<>(numbers.subList(at, at + count));
            at += Math.max(0, count);
            all.put(node, new Crossing(Control.values()[Math.min(head & 3, Control.values().length - 1)], signs, links));
        }
        return all;
    }
}
