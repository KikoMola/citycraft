package io.github.kikomola.citycraft.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Metro;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.Transit;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** El metro: sus tuneles, sus estaciones y sus lineas. */
public final class MetroTool implements LineEditor {
    private static final int NONE = -1;

    /** Lo que se hace al pulsar, en el orden de sus botones. */
    public enum Mode {
        TUNNEL(Metro.TRACK_COST), STATION(Metro.STATION_COST), LINE(0), REMOVE(0);

        public final int cost;

        Mode(int cost) {
            this.cost = cost;
        }

        public String key() {
            return "citycraft.metro." + name().toLowerCase(Locale.ROOT);
        }
    }

    private final ClientCity city;
    private Mode mode = Mode.TUNNEL;
    /** La celda bajo el raton, si en ella se puede hacer algo, y donde se empezo un tunel. */
    private int hover = NONE;
    private int anchor = NONE;
    private boolean clicking;
    private boolean wrong;
    private int chosen = NONE;
    private final List<Integer> stops = new ArrayList<>();

    @Nullable
    private Metro.Draft draft;
    private long draftKey;
    @Nullable
    private City draftCity;

    MetroTool(ClientCity city) {
        this.city = city;
    }

    public boolean isOpen() {
        return city.transitTool().isOpen(TransitTool.Page.METRO);
    }

    public Mode mode() {
        return mode;
    }

    public void setMode(Mode wanted) {
        drop();
        chosen = NONE;
        mode = wanted;
    }

    private Metro metro() {
        return city.city().metro();
    }

    /** @param point el punto del terreno bajo el raton */
    public void hover(@Nullable Vec3 point) {
        hover = NONE;
        wrong = false;
        if (point == null) {
            return;
        }
        if (mode == Mode.STATION) {
            // Las bocas van en la calle, asi que se apunta a ella y no a lo de debajo.
            int node = city.city().roads().snap(point.x, point.z);
            wrong = !Metro.canStop(city.city().roads(), node) || metro().stations().contains(node);
            hover = wrong ? NONE : node;
            return;
        }
        // Lo demas se apunta donde se ve, que es mas abajo que el terreno.
        Vec3 eye = city.camera().position();
        double far = (Metro.LEVEL + 1 - eye.y) / (point.y - eye.y);
        double x = eye.x + (point.x - eye.x) * far;
        double z = eye.z + (point.z - eye.z) * far;
        int cell = Road.node(Grid.cell(x), Grid.cell(z));
        int near = station(x, z, mode == Mode.LINE ? 3 : 1.6);
        switch (mode) {
            case TUNNEL -> hover = near != NONE ? near : city.city().roads().owns(cell) ? cell : NONE;
            case LINE -> hover = near;
            default -> hover = near != NONE ? near : track(x, z);
        }
    }

    /** La estacion mas cercana a un punto. @param reach hasta cuantas celdas */
    private int station(double x, double z, double reach) {
        int best = NONE;
        double least = reach * Grid.CELL;
        for (int station : metro().stations()) {
            double away = Math.hypot(Grid.center(Road.nodeX(station)) - x, Grid.center(Road.nodeZ(station)) - z);
            if (away < least) {
                least = away;
                best = station;
            }
        }
        return best;
    }

    /** La celda con tunel mas cercana a un punto. */
    private int track(double x, double z) {
        int best = NONE;
        double least = 1.2 * Grid.CELL;
        for (var track : metro().tracks()) {
            for (int cell : new int[] {track.from(), track.to()}) {
                double away = Math.hypot(Grid.center(Road.nodeX(cell)) - x, Grid.center(Road.nodeZ(cell)) - z);
                if (away < least) {
                    least = away;
                    best = cell;
                }
            }
        }
        return best;
    }

    public int hover() {
        return hover;
    }

    /** Si aqui no se puede poner una estacion. */
    public boolean isWrong() {
        return wrong;
    }

    public List<Integer> stops() {
        return stops;
    }

    /** El tunel que se haria ahora, o {@code null}. */
    @Nullable
    public Metro.Draft draft() {
        if (mode != Mode.TUNNEL || anchor == NONE || hover == NONE) {
            return null;
        }
        long key = (long) anchor << 32 | hover;
        if (draft == null || key != draftKey || draftCity == null || draftCity.metro() != metro() || draftCity.money() != city.city().money()) {
            draftKey = key;
            draftCity = city.city();
            draft = metro().draft(draftCity.parcels(), anchor, hover, draftCity.money());
        }
        return draft;
    }

    /** Lo que se recuperaria al quitar lo que hay bajo el raton. */
    public long refund() {
        return city.city().metroRefund(hover);
    }

    private static void dig(int what, List<Integer> cells) {
        PacketDistributor.sendToServer(new Payloads.TransitWork(what, cells));
    }

    public void press() {
        if (hover == NONE) {
            return;
        }
        switch (mode) {
            case TUNNEL -> {
                if (anchor == NONE) {
                    anchor = hover;
                    clicking = false;
                }
            }
            case STATION -> dig(Payloads.TransitWork.STATION, List.of(hover));
            case REMOVE -> dig(Payloads.TransitWork.REMOVE, List.of(hover));
            case LINE -> {
                chosen = NONE;
                if (stops.size() >= 2 && hover == stops.getLast()) {
                    finish();
                } else if (!stops.contains(hover) && stops.size() < Metro.MOST_STOPS) {
                    stops.add(hover);
                }
            }
        }
    }

    public void release() {
        if (mode != Mode.TUNNEL || anchor == NONE || hover == NONE) {
            return;
        }
        if (anchor == hover) {
            clicking = true;
            return;
        }
        Metro.Draft wanted = draft();
        if (wanted == null || wanted.problem() != null || wanted.tracks().isEmpty()) {
            anchor = clicking ? anchor : NONE;
            return;
        }
        dig(Payloads.TransitWork.TUNNEL, List.of(anchor, hover));
        anchor = clicking ? hover : NONE;
    }

    /** Da un paso atras. @return si habia algo a medias */
    public boolean cancel() {
        if (anchor != NONE) {
            anchor = NONE;
            return true;
        }
        if (stops.isEmpty()) {
            return false;
        }
        stops.removeLast();
        return true;
    }

    void drop() {
        anchor = NONE;
        stops.clear();
    }

    // --- Las lineas ---

    public static int color(Metro metro, int line) {
        int color = line < metro.lines().size() ? metro.lines().get(line).color() : -1;
        return BusTool.COLORS[color < 0 ? (line + 4) % BusTool.COLORS.length : color];
    }

    @Override
    public int chosen() {
        if (chosen >= metro().lines().size()) {
            chosen = NONE;
        }
        return chosen;
    }

    /** @param line la que se mira, o -1 para hacer una nueva */
    public void choose(int line) {
        drop();
        mode = Mode.LINE;
        chosen = line;
    }

    @Override
    public String name() {
        return metro().lines().get(chosen).name();
    }

    @Override
    public int paint() {
        return color(metro(), Math.max(0, chosen()));
    }

    @Override
    public int vehicles() {
        return metro().lines().get(chosen).trains();
    }

    @Override
    public int mostVehicles() {
        return Metro.MOST_TRAINS;
    }

    private void change(String name, int color, int trains) {
        if (chosen() != NONE) {
            PacketDistributor.sendToServer(new Payloads.ChangeLine(Transit.Mode.METRO, chosen, name, color, trains));
        }
    }

    @Override
    public void rename(String name) {
        change(name, metro().lines().get(chosen).color(), vehicles());
    }

    @Override
    public void recolor() {
        int color = metro().lines().get(chosen).color();
        change(name(), ((color < 0 ? chosen + 4 : color) + 1) % BusTool.COLORS.length, vehicles());
    }

    @Override
    public void add(int more) {
        change(name(), metro().lines().get(chosen).color(), Math.clamp(vehicles() + more, 1, Metro.MOST_TRAINS));
    }

    @Override
    public boolean canFinish() {
        return stops.size() >= 2 && metro().lines().size() < Metro.MOST_LINES && metro().route(stops) != null;
    }

    @Override
    public void finish() {
        if (canFinish()) {
            dig(Payloads.TransitWork.LINE, List.copyOf(stops));
            stops.clear();
        }
    }

    @Override
    public void removeChosen() {
        if (chosen() != NONE) {
            dig(Payloads.TransitWork.REMOVE_LINE, List.of(chosen));
            chosen = NONE;
        }
    }
}
