package io.github.kikomola.citycraft.client;

import java.util.Locale;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.Trams;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Las estaciones de tranvia. Las lineas salen solas al unir dos finales. */
public final class TramTool {
    private static final int NONE = -1;

    /** Lo que se hace al pulsar, en el orden de sus botones. */
    public enum Mode {
        END(Trams.END_COST), MIDDLE(Trams.STATION_COST), REMOVE(0);

        public final int cost;

        Mode(int cost) {
            this.cost = cost;
        }

        public String key() {
            return "citycraft.tram." + name().toLowerCase(Locale.ROOT);
        }
    }

    private final ClientCity city;
    private Mode mode = Mode.END;
    /** Si se esta con el tranvia y no con el autobus. */
    private boolean open;
    private int hover = NONE;
    /** Si el raton esta sobre una calle en la que no cabe una estacion. */
    private boolean wrong;

    TramTool(ClientCity city) {
        this.city = city;
    }

    public boolean isOpen() {
        return open && city.tool() == Tool.TRANSPORT;
    }

    public void setOpen(boolean wanted) {
        open = wanted;
    }

    public Mode mode() {
        return mode;
    }

    public void setMode(Mode wanted) {
        mode = wanted;
    }

    public void hover(@Nullable Vec3 point) {
        int node = point == null ? NONE : city.city().roads().snap(point.x, point.z);
        boolean road = node != NONE && city.city().roads().hasNode(node);
        boolean good = road && (mode == Mode.REMOVE ? city.city().stations().containsKey(node) : Trams.canStop(city.city().roads(), node));
        hover = good ? node : NONE;
        wrong = road && !good && mode != Mode.REMOVE;
    }

    /** La celda en la que se pondria o se quitaria una estacion, o -1. */
    public int hover() {
        return hover;
    }

    public boolean isWrong() {
        return wrong;
    }

    public void press() {
        if (hover != NONE) {
            PacketDistributor.sendToServer(new Payloads.SetStation(hover, mode == Mode.REMOVE ? Payloads.SetStation.NONE : mode == Mode.END ? Payloads.SetStation.END : Payloads.SetStation.MIDDLE));
        }
    }
}
