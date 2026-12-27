package io.github.kikomola.citycraft.client;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.BusLine;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.core.Traffic;
import io.github.kikomola.citycraft.core.Transit;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** La linea de autobus que se esta trazando, o la que se mira. */
public final class BusTool implements LineEditor {
    private static final int NONE = -1;
    /** Los colores de las lineas, en su orden. */
    public static final int[] COLORS = {0xE8604C, 0x3F9BE8, 0xF2C230, 0x9B6BE0, 0x46C27A, 0xF08A3C, 0xE86AB0, 0x3CC8C8,
            0xB23A2E, 0x2C5FA8, 0xA8842A, 0x5E3FA0, 0x2F7D4A, 0xA9D25A, 0x9A5A3A, 0xC9D3DE};

    /** El color de una linea: el que se le ha puesto, o el que le toca. */
    public static int color(City city, int line) {
        int chosen = line < city.lines().size() ? city.lines().get(line).color() : -1;
        return COLORS[chosen < 0 ? line % COLORS.length : chosen];
    }

    private final ClientCity city;
    /** La linea elegida, o -1 si se esta trazando una nueva. */
    private int chosen = NONE;
    private final List<Integer> stops = new ArrayList<>();
    private int hover = NONE;

    // La vuelta de lo que se traza, y de que salio.
    @Nullable
    private Traffic.Route route;
    private List<Integer> routeStops = List.of();
    @Nullable
    private RoadNetwork routeRoads;

    BusTool(ClientCity city) {
        this.city = city;
    }

    @Override
    public int chosen() {
        if (chosen >= city.city().lines().size()) {
            chosen = NONE;
        }
        return chosen;
    }

    public void choose(int line) {
        stops.clear();
        chosen = line;
    }

    public List<Integer> stops() {
        return stops;
    }

    public void hover(@Nullable Vec3 point) {
        int node = point == null ? NONE : city.city().roads().snap(point.x, point.z);
        hover = node != NONE && BusLine.canStop(city.city().roads(), node) ? node : NONE;
    }

    /** La celda de calle bajo el raton, o -1. */
    int hover() {
        return hover;
    }

    /** Lo que recorreria la linea que se esta trazando. */
    @Nullable
    public Traffic.Route route() {
        if (routeRoads != city.city().roads() || !routeStops.equals(stops)) {
            routeRoads = city.city().roads();
            routeStops = List.copyOf(stops);
            route = stops.size() < 2 ? null : Traffic.route(routeRoads, routeStops);
        }
        return route;
    }

    @Override
    public boolean canFinish() {
        return stops.size() >= 2 && city.city().lines().size() < BusLine.MOST_LINES && BusLine.cost(stops.size()) <= city.city().money() && route() != null;
    }

    public void press() {
        if (hover == NONE) {
            return;
        }
        chosen = NONE;
        if (stops.size() >= 2 && hover == stops.getFirst()) {
            finish();
        } else if (!stops.contains(hover) && stops.size() < BusLine.MOST_STOPS) {
            stops.add(hover);
        }
    }

    @Override
    public void finish() {
        if (canFinish()) {
            PacketDistributor.sendToServer(new Payloads.AddLine(List.copyOf(stops)));
            stops.clear();
        }
    }

    private void change(String name, int color, int buses) {
        if (chosen() != NONE) {
            PacketDistributor.sendToServer(new Payloads.ChangeLine(Transit.Mode.BUS, chosen, name, color, buses));
        }
    }

    @Override
    public void recolor() {
        if (chosen() != NONE) {
            BusLine line = city.city().lines().get(chosen);
            change(line.name(), ((line.color() < 0 ? chosen : line.color()) + 1) % COLORS.length, line.buses());
        }
    }

    @Override
    public String name() {
        return city.city().lines().get(chosen).name();
    }

    @Override
    public int paint() {
        return color(city.city(), Math.max(0, chosen()));
    }

    @Override
    public int vehicles() {
        return city.city().lines().get(chosen).buses();
    }

    @Override
    public int mostVehicles() {
        return BusLine.MOST_BUSES;
    }

    @Override
    public void rename(String name) {
        BusLine line = city.city().lines().get(chosen);
        change(name, line.color(), line.buses());
    }

    @Override
    public void add(int change) {
        if (chosen() != NONE) {
            BusLine line = city.city().lines().get(chosen);
            change(line.name(), line.color(), Math.clamp(line.buses() + change, 1, BusLine.MOST_BUSES));
        }
    }

    @Override
    public void removeChosen() {
        if (chosen() != NONE) {
            PacketDistributor.sendToServer(new Payloads.RemoveLine(chosen));
            chosen = NONE;
        }
    }

    /** Quita la ultima parada. @return si habia alguna */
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
}
