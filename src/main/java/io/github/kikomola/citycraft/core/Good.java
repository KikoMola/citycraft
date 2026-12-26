package io.github.kikomola.citycraft.core;

import java.util.List;
import java.util.Locale;

/**
 * Lo que se saca, se fabrica y se vende. Van en orden: lo que hace falta para fabricar algo esta siempre antes, asi que basta
 * con recorrerlos una vez.
 */
public enum Good {
    // Materias primas: lo que da un empleo en un dia
    LOGS(Branch.LOGGING, 130), CROPS(Branch.FARMING, 120), FISH(Branch.FISHING, 150), ORE(Branch.MINING, 170), STONE(Branch.QUARRYING, 110), CRUDE(Branch.OIL, 240),
    // Lo que hace cada una con lo suyo
    PLANKS(Branch.LOGGING, 330, LOGS), FIREWOOD(Branch.LOGGING, 270, LOGS),
    FLOUR(Branch.FARMING, 290, CROPS), CLOTH(Branch.FARMING, 340, CROPS),
    FROZEN(Branch.FISHING, 340, FISH), FISHMEAL(Branch.FISHING, 300, FISH),
    COAL(Branch.MINING, 340, ORE), COPPER(Branch.MINING, 390, ORE),
    CONCRETE(Branch.QUARRYING, 280, STONE), GLASS(Branch.QUARRYING, 310, STONE),
    PETROL(Branch.OIL, 500, CRUDE), DIESEL(Branch.OIL, 470, CRUDE),
    // Y lo que necesita de varias
    STEEL(Branch.METAL, 820, ORE, COAL), CANS(Branch.METAL, 1_150, STEEL),
    PLASTIC(Branch.CHEMICAL, 530, CRUDE), FERTILIZER(Branch.CHEMICAL, 830, CRUDE, FISHMEAL),
    MACHINES(Branch.MACHINERY, 2_450, STEEL, COPPER, PLASTIC), VEHICLES(Branch.MACHINERY, 2_400, STEEL, GLASS, PLASTIC),
    BREAD(Branch.FOOD, 540, FLOUR), CANNED(Branch.FOOD, 1_800, FISH, CANS), MEALS(Branch.FOOD, 1_450, CROPS, FROZEN, PLASTIC),
    PAPER(Branch.PAPER, 350, LOGS), FURNITURE(Branch.PAPER, 1_060, PLANKS, CLOTH);

    public final Branch branch;
    /** Lo que vale una unidad fuera de la ciudad, en centimos. */
    public final int price;
    /** Lo que se gasta para hacer una: una de cada. */
    public final List<Good> needs;

    Good(Branch branch, int price, Good... needs) {
        this.branch = branch;
        this.price = price;
        this.needs = List.of(needs);
    }

    public boolean isRaw() {
        return needs.isEmpty();
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Lo que compran cada dia mil vecinos, en unidades, o 0 si no es para ellos. */
    public int appetite() {
        return switch (this) {
            case BREAD, PETROL -> 40;
            case FROZEN, DIESEL -> 30;
            case CROPS, FIREWOOD, CLOTH, PAPER, CONCRETE -> 20;
            case PLANKS -> 15;
            case CANNED, MEALS, GLASS, FURNITURE -> 10;
            case FERTILIZER -> 6;
            case MACHINES, VEHICLES -> 3;
            default -> 0;
        };
    }

    /** A cuanto esta hoy fuera, en tanto por ciento de lo normal: sube y baja despacio, cada cosa a su aire. */
    public int market(long day) {
        double turn = Math.PI * 2 * (day / (18.0 + ordinal() % 7) + Noise.roll(ordinal(), 3, 71));
        return 100 + (int) Math.round(18 * Math.sin(turn));
    }
}
