package io.github.kikomola.citycraft.core;

import java.util.EnumMap;
import java.util.Map;

/**
 * Lo que se decide sobre las mercancias y lo que hay guardado de cada una.
 *
 * @param plan  de una materia prima, el tanto por ciento que se exporta sin tocarla; de lo demas, el empeno que se pone en
 *              fabricarlo, de 0 a 100, frente a lo otro que hace su rama. Solo lo que no es lo normal
 * @param stock lo que hay en los almacenes, en centesimas de unidad
 */
public record Industry(Map<Good, Integer> plan, Map<Good, Integer> stock) {
    public static final Industry NONE = new Industry(Map.of(), Map.of());
    /** De entrada, todo para las fabricas de casa. Lo que sobra se exporta igual. */
    public static final int EXPORT = 0;
    public static final int EFFORT = 50;
    /** De cuanto en cuanto se cambia. */
    public static final int STEP = 10;

    public Industry {
        plan = Map.copyOf(plan);
        stock = Map.copyOf(stock);
    }

    public int plan(Good good) {
        return plan.getOrDefault(good, good.isRaw() ? EXPORT : EFFORT);
    }

    public int stock(Good good) {
        return stock.getOrDefault(good, 0);
    }

    Industry plan(Good good, int amount) {
        Map<Good, Integer> next = new EnumMap<>(Good.class);
        next.putAll(plan);
        next.put(good, amount);
        return new Industry(next, stock);
    }

    public Industry withStock(Map<Good, Integer> now) {
        return now.equals(stock) ? this : new Industry(plan, now);
    }
}
