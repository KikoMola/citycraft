package io.github.kikomola.citycraft.client;

import java.util.Optional;
import java.util.Set;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.Calendar;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.core.Stall;
import io.github.kikomola.citycraft.core.Utilities;
import io.github.kikomola.citycraft.core.Zone;
import io.github.kikomola.citycraft.core.Zones;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** El rectangulo de zona que se esta marcando. */
public final class ZoneTool {
    private static final int NONE = -1;

    private final ClientCity city;
    /** La zona elegida, o {@code null} para quitarlas. */
    @Nullable
    private Zone zone = Zone.RES_LOW;
    private int hover = NONE;
    private int anchor = NONE;

    // Lo ultimo calculado y de que salio.
    private Set<Integer> available = Set.of();
    @Nullable
    private RoadNetwork roads;
    @Nullable
    private Utilities utilities;
    private int askedCell = NONE;
    private long askedTurn;
    @Nullable
    private Stall.Reason reason;

    ZoneTool(ClientCity city) {
        this.city = city;
    }

    @Nullable
    public Zone zone() {
        return zone;
    }

    public void setZone(@Nullable Zone zone) {
        cancel();
        this.zone = zone;
    }

    public void hover(@Nullable Vec3 point) {
        hover = point == null ? NONE : Road.node(Grid.cell(point.x), Grid.cell(point.z));
    }

    int hover() {
        return hover;
    }

    /** Las celdas que se pueden reservar ahora. */
    Set<Integer> available() {
        if (roads != city.city().roads() || utilities != city.city().utilities()) {
            roads = city.city().roads();
            utilities = city.city().utilities();
            available = Zones.available(city.terrain(), roads, utilities);
        }
        return available;
    }

    /** La zona ya marcada bajo el raton, si no se esta marcando otra, o {@code null}. */
    @Nullable
    public Zone hoverZone() {
        return hover == NONE || anchor != NONE ? null : city.city().zones().at(hover);
    }

    /** Por que no ha crecido nada en ella, o {@code null}. */
    @Nullable
    public Stall.Reason hoverReason() {
        if (hoverZone() == null) {
            return null;
        }
        long now = city.city().step() / Calendar.STEPS_PER_TURN;
        if (askedCell != hover || askedTurn != now) {
            askedCell = hover;
            askedTurn = now;
            reason = Stall.at(city.city(), city.landscape(), city.demand(), hover);
        }
        return reason;
    }

    /** Las celdas del rectangulo, o la que hay bajo el raton, que cambiarian. */
    public Set<Integer> chosen() {
        if (hover == NONE) {
            return Set.of();
        }
        return Zones.inside(zone == null ? city.city().zones().cells() : available(), anchor == NONE ? hover : anchor, hover);
    }

    public void press() {
        anchor = hover;
    }

    public void release() {
        if (anchor != NONE && hover != NONE && !chosen().isEmpty()) {
            PacketDistributor.sendToServer(new Payloads.Paint(Optional.ofNullable(zone), anchor, hover));
        }
        cancel();
    }

    /** Deja lo que este a medias. @return si lo habia */
    public boolean cancel() {
        boolean drawing = anchor != NONE;
        anchor = NONE;
        return drawing;
    }
}
