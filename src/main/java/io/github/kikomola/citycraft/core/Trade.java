package io.github.kikomola.citycraft.core;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Lo que se mueve en un dia de cada mercancia tal como esta la ciudad ahora. No se guarda: sale de ella.
 * <p>
 * Lo de casa va siempre primero: lo que se fabrica se usa en las fabricas que lo necesitan, luego se vende en las tiendas, y
 * solo lo que sobra se guarda o se exporta. Lo que falta sale de los almacenes, y si no hay, se importa. Todo va en
 * centesimas de unidad, y el dinero, en esmeraldas.
 */
public final class Trade {
    /** Lo que se gana de mas vendiendo en una tienda de la ciudad, en tanto por ciento del precio. */
    public static final int RETAIL = 150;
    /** Lo que se saca de mas por lo que se exporta con el palacio de exposiciones, en tanto por ciento. */
    static final int SHOWN = 30;

    /**
     * Lo de una mercancia.
     *
     * @param made   lo que se saca o se fabrica
     * @param used   lo que gastan las fabricas
     * @param sold   lo que se vende en las tiendas
     * @param bought lo que se importa
     * @param sent   lo que se exporta
     * @param kept   lo que entra en los almacenes, o sale si es menos de cero
     * @param wanted lo que comprarian los vecinos si hubiera tiendas para todos
     */
    public record Flow(int made, int used, int sold, int bought, int sent, int kept, int wanted) {
        static final Flow NONE = new Flow(0, 0, 0, 0, 0, 0, 0);
    }

    public static final Trade NONE = new Trade();

    private final Map<Good, Flow> flows = new EnumMap<>(Good.class);
    private final Map<Good, Integer> room = new EnumMap<>(Good.class);
    private final Map<Branch, Integer> digging = new EnumMap<>(Branch.class);
    private final Map<Branch, Integer> plants = new EnumMap<>(Branch.class);
    /** Los vecinos a los que pueden vender cada cosa todas las tiendas juntas. */
    private final Map<Good, Integer> shelves = new EnumMap<>(Good.class);
    private long earned;
    private long spent;
    private long upkeep;
    private final Map<Freight.Way, Long> moved = new EnumMap<>(Freight.Way.class);
    private int importing = Freight.Way.ROAD.price;

    private Trade() {
    }

    /** @param coverage la de esta ciudad: quien no tiene luz ni agua no trabaja */
    public static Trade of(City city, Coverage coverage) {
        boolean any = false;
        long jobs = 0;
        for (Building building : city.utilities().buildings()) {
            any |= building.kind().isTrade() || building.kind().branch() != null;
            jobs += building.kind().zone != null && building.kind().zone.group != Zone.Group.HOMES && !building.abandoned() ? building.room() : 0;
        }
        if (!any) {
            return NONE;
        }
        Trade trade = new Trade();
        long taken = Math.min(jobs, Demand.workers(city.population()));
        Map<Good, Integer> special = new EnumMap<>(Good.class);
        int generic = 0;
        for (Building building : city.utilities().buildings()) {
            BuildingKind kind = building.kind();
            trade.upkeep += kind.isTrade() ? kind.upkeep : 0;
            if (building.abandoned() || !coverage.works(building)) {
                continue;
            }
            if (kind.branch() != null) {
                // Un empleo sin nadie que lo ocupe no produce.
                (kind.extracts() ? trade.digging : trade.plants).merge(kind.branch(), (int) (100L * building.room() * taken / Math.max(1, jobs)), Integer::sum);
            } else if (kind.holds > 0 && kind.only != null) {
                special.merge(kind.only, 100 * kind.holds, Integer::sum);
            } else if (kind.holds > 0) {
                generic += 100 * kind.holds;
            }
            kind.sells.forEach(good -> trade.shelves.merge(good, kind.serves, Integer::sum));
        }
        trade.settle(city, special, generic, coverage.has(BuildingKind.EXPO_PALACE) ? 100 + SHOWN : 100);
        trade.ship(Freight.gates(city));
        return trade;
    }

    /** @param abroad lo que pagan fuera, en tanto por ciento de lo normal */
    private void settle(City city, Map<Good, Integer> special, int generic, int abroad) {
        Industry industry = city.industry();
        Map<Good, Integer> made = new EnumMap<>(Good.class);
        Map<Good, Integer> used = new EnumMap<>(Good.class);
        for (Branch branch : Branch.values()) {
            if (branch.raw() != null) {
                made.put(branch.raw(), digging.getOrDefault(branch, 0));
            }
            int capacity = plants.getOrDefault(branch, 0);
            int effort = branch.products().stream().mapToInt(industry::plan).sum();
            for (Good good : branch.products()) {
                made.put(good, effort == 0 ? 0 : (int) ((long) capacity * industry.plan(good) / effort));
                good.needs.forEach(need -> used.merge(need, made.get(good), Integer::sum));
            }
        }
        // Lo que ya no cabe en lo suyo ocupa los almacenes de todo.
        int crowded = Arrays.stream(Good.values()).mapToInt(good -> Math.max(0, industry.stock(good) - special.getOrDefault(good, 0))).sum();
        long day = Calendar.days(city.step());
        for (Good good : Good.values()) {
            int stock = industry.stock(good);
            int own = Math.max(0, special.getOrDefault(good, 0) - stock);
            int free = own + Math.max(0, generic - crowded);
            room.put(good, special.getOrDefault(good, 0) + generic);
            int market = good.market(day);
            int here = made.getOrDefault(good, 0);
            int need = used.getOrDefault(good, 0);
            int wanted = (int) ((long) city.population() * good.appetite() / 10);
            int buyers = (int) ((long) Math.min(city.population(), shelves.getOrDefault(good, 0)) * good.appetite() / 10);
            // De una materia prima, primero se aparta lo que se ha decidido exportar.
            int away = good.isRaw() ? (int) ((long) here * industry.plan(good) / 100) : 0;
            int left = here - away;
            int asked = need + buyers;
            int draw = Math.min(Math.max(0, asked - left), stock);
            int bought = Math.max(0, asked - left - draw);
            int over = Math.max(0, left - asked);
            int kept = -draw;
            if (over > 0 && market < 100) {
                kept += Math.min(over, free); // esta barato: se espera
            } else if (market > 105 && draw < stock) {
                kept -= Math.min(stock - draw, Math.max(100, room.get(good) / 5));
            }
            // Si se ha quitado un almacen, lo que ya no cabe se vende.
            kept = Math.min(kept, room.get(good) - stock);
            crowded += Math.max(0, kept - own);
            int sent = away + over + Math.max(0, -kept - draw) - Math.max(0, kept);
            flows.put(good, new Flow(here, need, buyers, bought, sent, kept, wanted));
            earned += (long) sent * good.price * market / 100 * abroad / 100 + (long) buyers * good.price * RETAIL / 100;
            spent += (long) bought * good.price * market / 100;
        }
        earned /= 10_000;
    }

    /** Reparte lo de fuera entre los caminos que hay: primero se importa por el mas barato, y donde aun quepa, se exporta. */
    private void ship(List<Freight.Gate> gates) {
        long bought = flows.values().stream().mapToLong(Flow::bought).sum();
        long sent = flows.values().stream().mapToLong(Flow::sent).sum();
        long left = bought;
        long paid = 0;
        for (Freight.Way way : Freight.Way.values()) {
            long room = way == Freight.Way.ROAD ? Long.MAX_VALUE : gates.stream().filter(gate -> gate.way() == way).mapToLong(gate -> (long) gate.trucks() * Freight.LOAD).sum();
            long in = Math.min(left, room);
            long out = Math.min(sent, room - in);
            left -= in;
            sent -= out;
            paid += in * way.price;
            moved.put(way, in + out);
        }
        importing = bought == 0 ? Freight.Way.ROAD.price : (int) Math.round((double) paid / bought);
        spent = (long) (bought == 0 ? 0 : (double) spent * paid / bought / 1_000_000);
    }

    /** Todo lo que se exporta, en centesimas. */
    public long sent() {
        return flows.values().stream().mapToLong(Flow::sent).sum();
    }

    public Flow of(Good good) {
        return flows.getOrDefault(good, Flow.NONE);
    }

    /** Lo que cabe en los almacenes de una mercancia, contando los de todo, en centesimas. */
    public int room(Good good) {
        return room.getOrDefault(good, 0);
    }

    /** Lo que puede sacar una rama, y lo que puede fabricar. */
    public int digging(Branch branch) {
        return digging.getOrDefault(branch, 0);
    }

    public int plants(Branch branch) {
        return plants.getOrDefault(branch, 0);
    }

    /** Lo que entra por vender, dentro y fuera. */
    public long earned() {
        return earned;
    }

    /** Lo que se va en importar. */
    public long spent() {
        return spent;
    }

    /** Lo que cuesta hoy lo que se importa, contando por donde viene, en tanto por ciento de su precio. */
    public int importing() {
        return importing;
    }

    /** Lo que entra y sale de la ciudad por un camino, en centesimas. */
    public long moved(Freight.Way way) {
        return moved.getOrDefault(way, 0L);
    }

    /** Lo que cuestan los almacenes y las tiendas. */
    public long upkeep() {
        return upkeep;
    }

    public long balance() {
        return earned - spent - upkeep;
    }

    /** Lo que se trae de fuera para una tienda, en centesimas. */
    long delivered(Building shop) {
        long all = 0;
        for (Good good : shop.kind().sells) {
            Flow flow = of(good);
            all += flow.bought == 0 ? 0 : (long) flow.sold * flow.bought / (flow.used + flow.sold) * shop.kind().serves / Math.max(1, shelves.getOrDefault(good, 0));
        }
        return all;
    }

    /** De lo que mueve una rama, lo que entra o sale de la ciudad, en tanto por ciento. */
    int abroad(Branch branch) {
        long all = 0;
        long out = 0;
        for (Good good : Good.values()) {
            Flow flow = of(good);
            if (good.branch == branch) {
                all += flow.made;
                out += Math.min(flow.made, flow.sent);
            }
            if (branch.products().stream().anyMatch(product -> product.needs.contains(good)) && flow.used > 0) {
                all += flow.used;
                out += Math.min(flow.used, flow.bought);
            }
        }
        return all == 0 ? 100 : (int) (100 * out / all);
    }

    /** Los almacenes al acabar un turno. */
    Industry turn(Industry industry) {
        if (flows.isEmpty()) {
            return industry;
        }
        Map<Good, Integer> stock = new EnumMap<>(Good.class);
        for (Good good : Good.values()) {
            int kept = of(good).kept;
            int now = industry.stock(good) + (kept < 0 ? Math.floorDiv(kept, Calendar.TURNS_PER_DAY) : kept / Calendar.TURNS_PER_DAY);
            if (now > 0) {
                stock.put(good, now);
            }
        }
        return industry.withStock(stock);
    }
}
