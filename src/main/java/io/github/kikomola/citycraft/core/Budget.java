package io.github.kikomola.citycraft.core;

import javax.annotation.Nullable;

/**
 * Lo que decide quien gobierna sobre el dinero, y como de mal va.
 *
 * @param homes    impuesto a la vivienda, en tanto por ciento
 * @param shops    impuesto al comercio
 * @param industry impuesto a la industria
 * @param offices  impuesto a las oficinas
 * @param loan     el prestamo que se esta pagando
 * @param loanTurns turnos que faltan para acabar de pagarlo
 * @param redTurns turnos seguidos en numeros rojos
 * @param peak     los vecinos que ha llegado a tener la ciudad
 * @param broke    si ha quebrado: la partida se ha perdido
 * @param creative si se juega sin cuentas: el dinero no se acaba, no se quiebra y todo esta abierto
 * @param feats    lo que lleva hecho de cada logro
 */
public record Budget(int homes, int shops, int industry, int offices, @Nullable Loan loan, int loanTurns, int redTurns, int peak, boolean broke, boolean creative, Feats feats) {
    public Budget(int homes, int shops, int industry, int offices, @Nullable Loan loan, int loanTurns, int redTurns, int peak, boolean broke, boolean creative) {
        this(homes, shops, industry, offices, loan, loanTurns, redTurns, peak, broke, creative, Feats.NONE);
    }

    public static final int MAX_TAX = 20;
    /** El impuesto que ni atrae ni espanta. */
    public static final int FAIR_TAX = 9;
    public static final Budget START = new Budget(FAIR_TAX, FAIR_TAX, FAIR_TAX, FAIR_TAX, null, 0, 0, 0, false, false);
    /** El de una ciudad creativa, y lo que hay siempre en su caja. */
    public static final Budget CREATIVE = new Budget(FAIR_TAX, FAIR_TAX, FAIR_TAX, FAIR_TAX, null, 0, 0, 0, false, true);
    public static final long ENDLESS = 1_000_000_000;

    /** Los vecinos con los que una ciudad ya no es un pueblo: desde ahi se puede perder. */
    public static final int GROWN = Milestone.CITY.population;
    /** Dias seguidos en numeros rojos que aguanta. */
    public static final int RED_DAYS = 12;
    /** Lo mas que puede deber un pueblo: del resto se hace cargo el estado. */
    public static final int TOWN_DEBT = 10_000;

    public int tax(Zone.Group group) {
        return switch (group) {
            case HOMES -> homes;
            case SHOPS, LEISURE, CULTURE -> shops;
            case INDUSTRY -> industry;
            case OFFICES -> offices;
        };
    }

    /** Lo que ha llegado a ser la ciudad. */
    public Milestone milestone() {
        return Milestone.at(peak);
    }

    /** Si ya se puede construir lo de un puesto. */
    public boolean reached(Milestone milestone) {
        return creative || peak >= milestone.population;
    }

    /** Si ya se puede construir algo: por los vecinos o, si es una maravilla, por su logro. */
    public boolean allows(BuildingKind kind) {
        Feat feat = kind.feat();
        return creative || (feat == null ? reached(kind.from) : feats.has(feat));
    }

    /** Si la ciudad ya se puede perder. */
    public boolean isGrown() {
        return peak >= GROWN && !creative;
    }

    /** Dias que quedan para la quiebra, o -1 si no la hay a la vista. */
    public int daysLeft() {
        return isGrown() && redTurns > 0 && !broke ? RED_DAYS - redTurns / Calendar.TURNS_PER_DAY : -1;
    }

    /** Lo que costaria acabar ya con el prestamo. */
    public long owed() {
        return loan == null ? 0 : Math.ceilDiv((long) loan.amount * loanTurns, loan.days * Calendar.TURNS_PER_DAY);
    }

    Budget tax(Zone.Group group, int percent) {
        return new Budget(group == Zone.Group.HOMES ? percent : homes, group == Zone.Group.SHOPS ? percent : shops,
                group == Zone.Group.INDUSTRY ? percent : industry, group == Zone.Group.OFFICES ? percent : offices, loan, loanTurns, redTurns, peak, broke, creative, feats);
    }

    Budget borrow(@Nullable Loan taken) {
        return new Budget(homes, shops, industry, offices, taken, taken == null ? 0 : taken.days * Calendar.TURNS_PER_DAY, redTurns, peak, broke, creative, feats);
    }

    Budget with(Feats now) {
        return now == feats ? this : new Budget(homes, shops, industry, offices, loan, loanTurns, redTurns, peak, broke, creative, now);
    }

    /** Pasa un turno. @param money lo que queda en caja al acabarlo */
    Budget turn(long money, int population) {
        int left = Math.max(0, loanTurns - 1);
        int red = money < 0 ? redTurns + 1 : 0;
        int most = Math.max(peak, population);
        return new Budget(homes, shops, industry, offices, left == 0 ? null : loan, left, red, most, broke || !creative && most >= GROWN && red >= RED_DAYS * Calendar.TURNS_PER_DAY, creative, feats);
    }
}
