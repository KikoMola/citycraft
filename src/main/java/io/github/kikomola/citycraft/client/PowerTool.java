package io.github.kikomola.citycraft.client;

import java.util.Locale;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.BuildingDraft;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.LineDraft;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lo que se tiene entre manos con la electricidad: una central por colocar o un tendido a medias. */
public final class PowerTool {
    private static final int NONE = -1;

    /** Lo que se puede construir. */
    public enum Mode {
        WIND(BuildingKind.WIND), COAL(BuildingKind.COAL), LINE(null);

        @Nullable
        public final BuildingKind building;

        Mode(@Nullable BuildingKind building) {
            this.building = building;
        }

        public String key() {
            return "citycraft.power." + name().toLowerCase(Locale.ROOT);
        }

        public int cost() {
            return building == null ? LineDraft.PYLON_COST + LineDraft.SPAN_COST : building.cost;
        }
    }

    private final ClientCity city;
    private Mode mode = Mode.WIND;
    @Nullable
    private Vec3 point;
    private int hover = NONE;
    private int anchor = NONE;
    private boolean clicking;

    // Lo ultimo calculado y de que salio.
    @Nullable
    private Object draft;
    @Nullable
    private City draftCity;
    private long draftKey;

    PowerTool(ClientCity city) {
        this.city = city;
    }

    public Mode mode() {
        return mode;
    }

    public void setMode(Mode mode) {
        cancel();
        this.mode = mode;
    }

    public void hover(@Nullable Vec3 point) {
        this.point = point;
        hover = point == null ? NONE : Road.node(Grid.cell(point.x), Grid.cell(point.z));
    }

    int hover() {
        return hover;
    }

    /** La central que se colocaria ahora, con el raton en su centro. */
    @Nullable
    public BuildingDraft building() {
        if (mode.building == null || point == null) {
            return null;
        }
        int x = (int) Math.round(point.x / Grid.CELL - mode.building.width / 2.0);
        int z = (int) Math.round(point.z / Grid.CELL - mode.building.depth / 2.0);
        return (BuildingDraft) cached(Road.node(x, z), () -> BuildingDraft.of(city.terrain(), city.city(), mode.building, x, z));
    }

    /** El tendido que se construiria ahora. */
    @Nullable
    public LineDraft line() {
        return mode.building != null || anchor == NONE || hover == NONE ? null
                : (LineDraft) cached((long) anchor << 32 | hover, () -> LineDraft.of(city.terrain(), city.city(), anchor, hover));
    }

    private Object cached(long key, Supplier<Object> compute) {
        long whole = key * 4 + mode.ordinal();
        City now = city.city();
        if (draft == null || whole != draftKey || draftCity.money() != now.money() || draftCity.roads() != now.roads() || draftCity.utilities() != now.utilities()) {
            draft = compute.get();
            draftKey = whole;
            draftCity = now;
        }
        return draft;
    }

    public void press() {
        if (mode == Mode.LINE && anchor == NONE) {
            anchor = hover;
            clicking = false;
        }
    }

    public void release() {
        BuildingDraft site = building();
        if (site != null) {
            if (site.problem() == null) {
                PacketDistributor.sendToServer(new Payloads.Place(site.building().kind(), site.building().x(), site.building().z()));
            }
            return;
        }
        if (anchor == NONE || hover == NONE) {
            cancel();
        } else if (anchor == hover) {
            clicking = true;
        } else if (line().isValid()) {
            PacketDistributor.sendToServer(new Payloads.Wire(anchor, hover));
            anchor = clicking ? hover : NONE;
        } else if (!clicking) {
            cancel();
        }
    }

    /** Deja el tendido a medias. @return si lo habia */
    public boolean cancel() {
        boolean drawing = anchor != NONE;
        anchor = NONE;
        clicking = false;
        return drawing;
    }
}
