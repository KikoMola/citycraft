package io.github.kikomola.citycraft.core;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

/** Lo que va siendo la ciudad segun los vecinos que ha llegado a tener. Una vez que se alcanza un puesto ya no se pierde. */
public enum Milestone {
    HAMLET(0, 0), VILLAGE(100, 5_000), TOWN(300, 10_000), CITY(500, 15_000), BIG_CITY(1_000, 30_000), CAPITAL(2_000, 50_000), METROPOLIS(4_000, 100_000),
    MEGALOPOLIS(8_000, 200_000);

    /** Los vecinos que hacen falta. */
    public final int population;
    /** El dinero que se recibe al llegar. */
    public final int prize;

    Milestone(int population, int prize) {
        this.population = population;
        this.prize = prize;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** @param peak los vecinos que ha llegado a tener */
    public static Milestone at(int peak) {
        return Arrays.stream(values()).filter(milestone -> peak >= milestone.population).reduce(HAMLET, (last, next) -> next);
    }

    @Nullable
    public Milestone next() {
        return this == MEGALOPOLIS ? null : values()[ordinal() + 1];
    }

    /** Lo que se gana al pasar de un maximo de vecinos a otro, aunque se salte alguno. */
    static long prizes(int before, int now) {
        return Arrays.stream(values()).filter(milestone -> before < milestone.population && now >= milestone.population).mapToLong(milestone -> milestone.prize).sum();
    }

    /** Lo que se puede construir desde aqui. */
    public List<BuildingKind> buildings() {
        return Arrays.stream(BuildingKind.values()).filter(kind -> kind.zone == null && !kind.isTransport() && !kind.isWonder() && kind.from == this).toList();
    }

    public List<Loan> loans() {
        return Arrays.stream(Loan.values()).filter(loan -> loan.from == this).toList();
    }
}
