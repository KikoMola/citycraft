package io.github.kikomola.citycraft.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.Boats;
import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingDraft;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Metro;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.Transit;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Los barcos: los muelles, las lineas de ferry y los puertos de mercancias. */
public final class BoatTool implements LineEditor {
    private static final int NONE = -1;
    /** Desde cuantos bloques se engancha a un muelle. */
    private static final double HOOK = 34;

    /** Lo que se hace al pulsar, en el orden de sus botones. */
    public enum Mode {
        PIER(BuildingKind.FERRY_PIER), LINE(null), PORT(BuildingKind.CARGO_PORT);

        @Nullable
        public final BuildingKind building;

        Mode(@Nullable BuildingKind building) {
            this.building = building;
        }

        public String key() {
            return "citycraft.boat." + name().toLowerCase(Locale.ROOT);
        }
    }

    private final ClientCity city;
    private Mode mode = Mode.PIER;
    @Nullable
    private Vec3 point;
    /** El muelle bajo el raton, al hacer una linea. */
    private int hover = NONE;
    private int chosen = NONE;
    private final List<Integer> stops = new ArrayList<>();

    @Nullable
    private BuildingDraft draft;
    @Nullable
    private City draftCity;
    private long draftKey;
    /** El camino de lo que se esta marcando, y de que paradas sale. */
    @Nullable
    private Metro.Route plotted;
    private List<Integer> plottedFor = List.of();

    BoatTool(ClientCity city) {
        this.city = city;
    }

    public boolean isOpen() {
        return city.transitTool().isOpen(TransitTool.Page.FERRY);
    }

    public Mode mode() {
        return mode;
    }

    public void setMode(Mode wanted) {
        drop();
        chosen = NONE;
        mode = wanted;
    }

    private Boats boats() {
        return city.city().boats();
    }

    /** @param point el punto del terreno bajo el raton */
    public void hover(@Nullable Vec3 point) {
        this.point = point;
        hover = NONE;
        if (point == null || mode != Mode.LINE) {
            return;
        }
        double least = HOOK;
        for (Building building : city.city().utilities().buildings()) {
            double away = building.kind() == BuildingKind.FERRY_PIER ? Math.hypot(building.centerX() - point.x, building.centerZ() - point.z) : least;
            if (away < least) {
                least = away;
                hover = building.key();
            }
        }
    }

    public int hover() {
        return hover;
    }

    public List<Integer> stops() {
        return stops;
    }

    /** Lo que se pondria ahora, o {@code null}. */
    @Nullable
    public BuildingDraft draft() {
        if (point == null || mode.building == null) {
            return null;
        }
        City now = city.city();
        long key = (long) Road.node((int) point.x / 4, (int) point.z / 4) * 4 + mode.ordinal();
        if (draft == null || key != draftKey || draftCity == null || draftCity.roads() != now.roads() || draftCity.utilities() != now.utilities() || draftCity.money() != now.money()) {
            draft = BuildingDraft.ashore(city.terrain(), now, mode.building, point.x, point.z);
            draftKey = key;
            draftCity = now;
        }
        return draft;
    }

    /** El recorrido de lo que se esta marcando, o {@code null}. */
    @Nullable
    public Metro.Route plotted() {
        if (!plottedFor.equals(stops)) {
            plottedFor = List.copyOf(stops);
            plotted = Boats.plot(city.terrain(), city.city().utilities(), plottedFor);
        }
        return plotted;
    }

    public void press() {
        if (mode == Mode.LINE) {
            if (hover == NONE) {
                return;
            }
            chosen = NONE;
            if (stops.size() >= 2 && hover == stops.getLast()) {
                finish();
            } else if (!stops.contains(hover) && stops.size() < Metro.MOST_STOPS) {
                stops.add(hover);
            }
            return;
        }
        BuildingDraft wanted = draft();
        if (wanted != null && wanted.problem() == null) {
            Building building = wanted.building();
            PacketDistributor.sendToServer(new Payloads.Place(building.kind(), building.x(), building.z(), building.facing()));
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

    public static int color(Boats boats, int line) {
        int color = line < boats.lines().size() ? boats.lines().get(line).plan().color() : -1;
        return BusTool.COLORS[color < 0 ? (line + 6) % BusTool.COLORS.length : color];
    }

    private Metro.Line line() {
        return boats().lines().get(chosen).plan();
    }

    @Override
    public int chosen() {
        if (chosen >= boats().lines().size()) {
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
        return line().name();
    }

    @Override
    public int paint() {
        return color(boats(), Math.max(0, chosen()));
    }

    @Override
    public int vehicles() {
        return line().trains();
    }

    @Override
    public int mostVehicles() {
        return Metro.MOST_TRAINS;
    }

    private void change(String name, int color, int ferries) {
        if (chosen() != NONE) {
            PacketDistributor.sendToServer(new Payloads.ChangeLine(Transit.Mode.FERRY, chosen, name, color, ferries));
        }
    }

    @Override
    public void rename(String name) {
        change(name, line().color(), vehicles());
    }

    @Override
    public void recolor() {
        int color = line().color();
        change(name(), ((color < 0 ? chosen + 6 : color) + 1) % BusTool.COLORS.length, vehicles());
    }

    @Override
    public void add(int more) {
        change(name(), line().color(), Math.clamp(vehicles() + more, 1, Metro.MOST_TRAINS));
    }

    @Override
    public boolean canFinish() {
        return stops.size() >= 2 && boats().lines().size() < Boats.MOST_LINES && plotted() != null;
    }

    @Override
    public void finish() {
        if (canFinish()) {
            PacketDistributor.sendToServer(new Payloads.TransitWork(Payloads.TransitWork.FERRY_LINE, List.copyOf(stops)));
            stops.clear();
        }
    }

    @Override
    public void removeChosen() {
        if (chosen() != NONE) {
            PacketDistributor.sendToServer(new Payloads.TransitWork(Payloads.TransitWork.REMOVE_FERRY_LINE, List.of(chosen)));
            chosen = NONE;
        }
    }
}
