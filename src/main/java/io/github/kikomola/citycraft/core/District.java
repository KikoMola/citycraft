package io.github.kikomola.citycraft.core;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

import javax.annotation.Nullable;

/**
 * Un barrio: su nombre, que puede estar vacio, y sus normas.
 *
 * @param branch la especialidad de sus zonas industriales, o {@code null} si hacen de todo
 */
public record District(String name, Set<Rule> rules, @Nullable Branch branch) {
    public static final int NAME_LENGTH = 24;
    public static final District NEW = new District("", Set.of());

    /** Lo que se puede decidir en cada uno. */
    public enum Rule {
        /** No crecen bloques ni torres. Los que haya se quedan. */
        LOW_BUILDINGS(100, 0),
        /** Se paga menos y apetece mas, o al reves. Una quita la otra. */
        LOW_TAX(70, 5), HIGH_TAX(130, -9),
        /** Las fabricas ensucian la mitad, pero pagan menos. */
        CLEAN(100, 0),
        /** Jardineros y limpieza: cuesta dinero por cada edificio. */
        CARE(100, 10);

        /** Los impuestos que se pagan, en tanto por ciento de los normales. */
        public final int tax;
        /** Lo que sube o baja el valor del suelo. */
        public final int value;

        Rule(int tax, int value) {
            this.tax = tax;
            this.value = value;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Lo que paga de impuestos una fabrica limpia, en tanto por ciento, y lo que ensucia. */
    public static final int CLEAN_TAX = 75;
    public static final int CLEAN_DIRT = 50;
    /** Lo que cuesta cada dia cuidar cada edificio. */
    public static final int CARE_COST = 4;

    public District {
        rules = Set.copyOf(rules);
    }

    public District(String name, Set<Rule> rules) {
        this(name, rules, null);
    }

    public District specialised(@Nullable Branch now) {
        return new District(name, rules, now);
    }

    public boolean has(Rule rule) {
        return rules.contains(rule);
    }

    public District named(String now) {
        return new District(now, rules, branch);
    }

    /** Con una norma puesta o quitada. */
    public District toggle(Rule rule) {
        EnumSet<Rule> now = EnumSet.noneOf(Rule.class);
        now.addAll(rules);
        if (!now.remove(rule)) {
            now.add(rule);
            if (rule == Rule.LOW_TAX) {
                now.remove(Rule.HIGH_TAX);
            } else if (rule == Rule.HIGH_TAX) {
                now.remove(Rule.LOW_TAX);
            }
        }
        return new District(name, now, branch);
    }

    public boolean isValid() {
        return name.length() <= NAME_LENGTH && name.equals(name.strip()) && name.chars().noneMatch(Character::isISOControl) && !(has(Rule.LOW_TAX) && has(Rule.HIGH_TAX));
    }

    /** Si puede crecer algo en una zona suya. */
    boolean allows(Zone zone) {
        return !has(Rule.LOW_BUILDINGS) || !zone.dense;
    }

    /** Los impuestos de un edificio suyo, en tanto por ciento de los normales. */
    int tax(Zone zone) {
        int tax = zone == Zone.INDUSTRY && has(Rule.CLEAN) ? CLEAN_TAX : 100;
        for (Rule rule : rules) {
            tax = tax * rule.tax / 100;
        }
        return tax;
    }

    /** Lo que ensucia un edificio suyo, en tanto por ciento de lo normal. */
    int dirt(BuildingKind kind) {
        return kind.zone == Zone.INDUSTRY && has(Rule.CLEAN) ? CLEAN_DIRT : 100;
    }

    /** Lo que suma o resta al valor del suelo. */
    int value() {
        return rules.stream().mapToInt(rule -> rule.value).sum();
    }
}
