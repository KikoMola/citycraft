package io.github.kikomola.citycraft.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Metro;
import io.github.kikomola.citycraft.core.Rail;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.Transit;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** El tren: sus estaciones y sus lineas. Las vias se trazan con las carreteras. */
public final class TrainTool implements LineEditor {
    private static final int NONE = -1;
    /** Desde cuantas celdas se engancha a la via, o a una estacion. */
    private static final int HOOK = 4;

    /** Lo que se hace al pulsar, en el orden de sus botones. */
    public enum Mode {
        /** No se queda puesto: abre las carreteras con la via elegida. */
        TRACK(RoadType.RAIL.cost), HALT(Rail.Kind.HALT.cost), TERMINAL(Rail.Kind.TERMINAL.cost), CARGO(Rail.Kind.CARGO.cost), LINE(0);

        public final int cost;

        Mode(int cost) {
            this.cost = cost;
        }

        public String key() {
            return "citycraft.rail." + name().toLowerCase(Locale.ROOT);
        }
    }

    private final ClientCity city;
    private Mode mode = Mode.HALT;
    private int hover = NONE;
    private int side = 1;
    private int chosen = NONE;
    private final List<Integer> stops = new ArrayList<>();
    /** Si el raton esta sobre el campo, lejos de una via recta. */
    private boolean wrong;

    @Nullable
    private Rail.Draft draft;
    @Nullable
    private City draftCity;

    TrainTool(ClientCity city) {
        this.city = city;
    }

    public boolean isOpen() {
        return city.transitTool().isOpen(TransitTool.Page.TRAIN);
    }

    public Mode mode() {
        return mode;
    }

    public void setMode(Mode wanted) {
        drop();
        chosen = NONE;
        if (wanted == Mode.TRACK) {
            city.roadTool().setPage(RoadTool.Page.TRACE);
            city.roadTool().setType(RoadType.RAIL);
            city.toggleTool(Tool.ROADS);
            return;
        }
        mode = wanted;
    }

    private Rail rail() {
        return city.city().rail();
    }

    /** @param point el punto del terreno bajo el raton */
    public void hover(@Nullable Vec3 point) {
        hover = NONE;
        wrong = false;
        if (point == null) {
            return;
        }
        int best = NONE;
        double least = HOOK * Grid.CELL;
        if (mode == Mode.LINE) {
            for (int station : rail().stations().keySet().stream().filter(rail()::takesPeople).toList()) {
                double away = Math.hypot(Grid.center(Road.nodeX(station)) - point.x, Grid.center(Road.nodeZ(station)) - point.z);
                if (away < least) {
                    least = away;
                    best = station;
                }
            }
            hover = best;
            return;
        }
        for (int dx = -HOOK; dx <= HOOK; dx++) {
            for (int dz = -HOOK; dz <= HOOK; dz++) {
                int node = Road.node(Grid.cell(point.x) + dx, Grid.cell(point.z) + dz);
                double away = Math.hypot(Grid.center(Road.nodeX(node)) - point.x, Grid.center(Road.nodeZ(node)) - point.z);
                if (away < least && Rail.straight(city.city().roads(), node) >= 0) {
                    least = away;
                    best = node;
                }
            }
        }
        hover = best;
        wrong = best == NONE;
        if (best != NONE) {
            // El edificio va al lado en el que esta el raton.
            double across = Rail.straight(city.city().roads(), best) == 0 ? point.z - Grid.center(Road.nodeZ(best)) : point.x - Grid.center(Road.nodeX(best));
            side = across < 0 ? -1 : 1;
        }
    }

    public int hover() {
        return hover;
    }

    public boolean isWrong() {
        return wrong;
    }

    public List<Integer> stops() {
        return stops;
    }

    /** La estacion que se pondria ahora, o {@code null}. */
    @Nullable
    public Rail.Draft draft() {
        if (hover == NONE || kind() == null) {
            return null;
        }
        Rail.Station station = new Rail.Station(kind(), side);
        if (draft == null || draft.node() != hover || !draft.station().equals(station) || draftCity == null || draftCity.roads() != city.city().roads()
                || draftCity.utilities() != city.city().utilities() || draftCity.money() != city.city().money()) {
            draftCity = city.city();
            draft = Rail.draft(city.terrain(), draftCity, hover, station);
        }
        return draft;
    }

    /** La clase de estacion que se esta poniendo, o {@code null}. */
    @Nullable
    private Rail.Kind kind() {
        return switch (mode) {
            case HALT -> Rail.Kind.HALT;
            case TERMINAL -> Rail.Kind.TERMINAL;
            case CARGO -> Rail.Kind.CARGO;
            default -> null;
        };
    }

    private static void work(int what, List<Integer> cells) {
        PacketDistributor.sendToServer(new Payloads.TransitWork(what, cells));
    }

    public void press() {
        if (hover == NONE) {
            return;
        }
        if (mode == Mode.LINE) {
            chosen = NONE;
            if (stops.size() >= 2 && hover == stops.getLast()) {
                finish();
            } else if (!stops.contains(hover) && stops.size() < Metro.MOST_STOPS) {
                stops.add(hover);
            }
            return;
        }
        Rail.Draft wanted = draft();
        if (wanted != null && wanted.isValid()) {
            work(switch (wanted.station().kind()) {
                case HALT -> Payloads.TransitWork.RAIL_HALT;
                case TERMINAL -> Payloads.TransitWork.RAIL_TERMINAL;
                case CARGO -> Payloads.TransitWork.RAIL_CARGO;
            }, List.of(hover, side));
        }
    }

    /** Da un paso atras. @return si habia algo a medias */
    public boolean cancel() {
        if (stops.isEmpty()) {
            return false;
        }
        stops.removeLast();
        return true;
    }

    void drop() {
        stops.clear();
    }

    // --- Las lineas ---

    public static int color(Rail rail, int line) {
        int color = line < rail.lines().size() ? rail.lines().get(line).color() : -1;
        return BusTool.COLORS[color < 0 ? (line + 9) % BusTool.COLORS.length : color];
    }

    @Override
    public int chosen() {
        if (chosen >= rail().lines().size()) {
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
        return rail().lines().get(chosen).name();
    }

    @Override
    public int paint() {
        return color(rail(), Math.max(0, chosen()));
    }

    @Override
    public int vehicles() {
        return rail().lines().get(chosen).trains();
    }

    @Override
    public int mostVehicles() {
        return Metro.MOST_TRAINS;
    }

    private void change(String name, int color, int trains) {
        if (chosen() != NONE) {
            PacketDistributor.sendToServer(new Payloads.ChangeLine(Transit.Mode.TRAIN, chosen, name, color, trains));
        }
    }

    @Override
    public void rename(String name) {
        change(name, rail().lines().get(chosen).color(), vehicles());
    }

    @Override
    public void recolor() {
        int color = rail().lines().get(chosen).color();
        change(name(), ((color < 0 ? chosen + 9 : color) + 1) % BusTool.COLORS.length, vehicles());
    }

    @Override
    public void add(int more) {
        change(name(), rail().lines().get(chosen).color(), Math.clamp(vehicles() + more, 1, Metro.MOST_TRAINS));
    }

    @Override
    public boolean canFinish() {
        return stops.size() >= 2 && rail().lines().size() < Rail.MOST_LINES && rail().route(city.city().roads(), stops) != null;
    }

    @Override
    public void finish() {
        if (canFinish()) {
            work(Payloads.TransitWork.RAIL_LINE, List.copyOf(stops));
            stops.clear();
        }
    }

    @Override
    public void removeChosen() {
        if (chosen() != NONE) {
            work(Payloads.TransitWork.REMOVE_RAIL_LINE, List.of(chosen));
            chosen = NONE;
        }
    }
}
