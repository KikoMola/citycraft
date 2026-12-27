package io.github.kikomola.citycraft.client;

import java.util.Locale;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingDraft;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Los aeropuertos, que se ponen de una pieza con la terminal hacia la calle. */
public final class PlaneTool {
    /** Los que hay, en el orden de sus botones. */
    public enum Mode {
        AIRFIELD(BuildingKind.AIRFIELD), AIRPORT(BuildingKind.AIRPORT);

        public final BuildingKind building;

        Mode(BuildingKind building) {
            this.building = building;
        }

        public String key() {
            return "citycraft.build." + name().toLowerCase(Locale.ROOT);
        }
    }

    private final ClientCity city;
    private Mode mode = Mode.AIRFIELD;
    @Nullable
    private Vec3 point;

    @Nullable
    private BuildingDraft draft;
    @Nullable
    private City draftCity;
    private long draftKey;

    PlaneTool(ClientCity city) {
        this.city = city;
    }

    public boolean isOpen() {
        return city.transitTool().isOpen(TransitTool.Page.PLANE);
    }

    public Mode mode() {
        return mode;
    }

    public void setMode(Mode wanted) {
        mode = wanted;
    }

    /** @param point el punto del terreno bajo el raton */
    public void hover(@Nullable Vec3 point) {
        this.point = point;
    }

    /** Lo que se pondria ahora, o {@code null}. */
    @Nullable
    public BuildingDraft draft() {
        if (point == null) {
            return null;
        }
        City now = city.city();
        long key = (long) Road.node((int) point.x / 4, (int) point.z / 4) * 2 + mode.ordinal();
        if (draft == null || key != draftKey || draftCity == null || draftCity.roads() != now.roads() || draftCity.utilities() != now.utilities() || draftCity.money() != now.money()) {
            draft = BuildingDraft.hooked(city.terrain(), now, mode.building, point.x, point.z);
            draftKey = key;
            draftCity = now;
        }
        return draft;
    }

    public void press() {
        BuildingDraft wanted = draft();
        if (wanted != null && wanted.problem() == null) {
            Building building = wanted.building();
            PacketDistributor.sendToServer(new Payloads.Place(building.kind(), building.x(), building.z(), building.facing()));
        }
    }
}
