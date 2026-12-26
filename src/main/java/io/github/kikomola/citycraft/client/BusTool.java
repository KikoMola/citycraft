package io.github.kikomola.citycraft.client;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.BusLine;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.core.Traffic;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** La linea de autobus que se esta trazando, o la que se mira. */
public final class BusTool {
    private static final int NONE = -1;
    /** Los colores de las lineas, en su orden. */
    public static final int[] COLORS = {0xE8604C, 0x3F9BE8, 0xF2C230, 0x9B6BE0, 0x46C27A, 0xF08A3C, 0xE86AB0, 0x3CC8C8};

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

    /** @return el indice de la linea elegida, o -1 */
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

    /** Si se puede acabar ya la linea. */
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

    public void finish() {
        if (canFinish()) {
            PacketDistributor.sendToServer(new Payloads.AddLine(List.copyOf(stops)));
            stops.clear();
        }
    }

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
