package io.github.kikomola.citycraft.client;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.BuildingDraft;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Coverage;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.LineDraft;
import io.github.kikomola.citycraft.core.PipeDraft;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.Service;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lo que se tiene entre manos con la electricidad: con el agua: un edificio por colocar, o un tendido o una tuberia a medias. */
public final class UtilityTool {
    private static final int NONE = -1;

    /** Lo que se puede construir. */
    public enum Mode {
        WIND(Tool.POWER, BuildingKind.WIND), COAL(Tool.POWER, BuildingKind.COAL), LINE(Tool.POWER, null),
        TOWER(Tool.WATER, BuildingKind.TOWER), PUMP(Tool.WATER, BuildingKind.PUMP), DRAIN(Tool.WATER, BuildingKind.DRAIN), FOUNTAIN(Tool.WATER, BuildingKind.FOUNTAIN), PIPE(Tool.WATER, null),
        LANDFILL(BuildingKind.LANDFILL), INCINERATOR(BuildingKind.INCINERATOR), RECYCLER(BuildingKind.RECYCLER),
        STATION(BuildingKind.STATION), HEADQUARTERS(BuildingKind.HEADQUARTERS), PRISON(BuildingKind.PRISON),
        CLINIC(BuildingKind.CLINIC), HEALTH_CENTRE(BuildingKind.HEALTH_CENTRE), HOSPITAL(BuildingKind.HOSPITAL),
        CEMETERY(BuildingKind.CEMETERY), CREMATORIUM(BuildingKind.CREMATORIUM),
        NURSERY(BuildingKind.NURSERY), PRIMARY_SCHOOL(BuildingKind.PRIMARY_SCHOOL), SECONDARY_SCHOOL(BuildingKind.SECONDARY_SCHOOL), UNIVERSITY(BuildingKind.UNIVERSITY),
        FIRE_STATION(BuildingKind.FIRE_STATION), FIRE_HEADQUARTERS(BuildingKind.FIRE_HEADQUARTERS),
        PLAYGROUND(BuildingKind.PLAYGROUND), PARK(BuildingKind.PARK), SQUARE(BuildingKind.SQUARE), ROSE_GARDEN(BuildingKind.ROSE_GARDEN), DOG_PARK(BuildingKind.DOG_PARK),
        POND(BuildingKind.POND), ZEN_GARDEN(BuildingKind.ZEN_GARDEN), BOTANIC(BuildingKind.BOTANIC),
        BASKETBALL(BuildingKind.BASKETBALL), SPORTS(BuildingKind.SPORTS), TENNIS(BuildingKind.TENNIS), SKATE_PARK(BuildingKind.SKATE_PARK), CLIMBING(BuildingKind.CLIMBING),
        SWIMMING_POOL(BuildingKind.SWIMMING_POOL), GYMNASIUM(BuildingKind.GYMNASIUM), STADIUM(BuildingKind.STADIUM),
        STATUE(BuildingKind.STATUE), OBELISK(BuildingKind.OBELISK), CLOCK_TOWER(BuildingKind.CLOCK_TOWER), OLD_MILL(BuildingKind.OLD_MILL), LIGHTHOUSE(BuildingKind.LIGHTHOUSE),
        ARCH(BuildingKind.ARCH), CASTLE(BuildingKind.CASTLE), COLOSSUS(BuildingKind.COLOSSUS);

        public final Tool tool;
        @Nullable
        public final BuildingKind building;

        Mode(Tool tool, @Nullable BuildingKind building) {
            this.tool = tool;
            this.building = building;
        }

        Mode(BuildingKind building) {
            this(Tool.SERVICES, building);
        }

        /** La pestana en la que esta, si tiene. */
        @Nullable
        public Service.Group group() {
            return building == null ? null : building.group();
        }

        public String key() {
            return "citycraft.build." + name().toLowerCase(Locale.ROOT);
        }

        public int cost() {
            return building != null ? building.cost : this == PIPE ? PipeDraft.COST : LineDraft.PYLON_COST + LineDraft.SPAN_COST;
        }
    }

    private final ClientCity city;
    /** Lo ultimo elegido en cada herramienta. */
    private final Map<Tool, Mode> modes = new EnumMap<>(Map.of(Tool.POWER, Mode.WIND, Tool.WATER, Mode.TOWER, Tool.SERVICES, Mode.LANDFILL));
    private final Map<Service.Group, Mode> lastOf = new EnumMap<>(Service.Group.class);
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
    @Nullable
    private BuildingDraft reachedBy;
    private List<Road> reached = List.of();

    UtilityTool(ClientCity city) {
        this.city = city;
    }

    public Mode mode() {
        return modes.getOrDefault(city.tool(), Mode.WIND);
    }

    public void setMode(Mode mode) {
        cancel();
        modes.put(mode.tool, mode);
        if (mode.group() != null) {
            lastOf.put(mode.group(), mode);
        }
    }

    /** Cambia de pestana y vuelve a lo ultimo que se eligio en ella. */
    public void setGroup(Service.Group group) {
        setMode(lastOf.getOrDefault(group, Arrays.stream(Mode.values()).filter(mode -> mode.group() == group).findFirst().orElseThrow()));
    }

    public void hover(@Nullable Vec3 point) {
        this.point = point;
        hover = point == null ? NONE : Road.node(Grid.cell(point.x), Grid.cell(point.z));
    }

    int hover() {
        return hover;
    }

    /** El edificio que se colocaria ahora, con el raton en su centro. */
    @Nullable
    public BuildingDraft building() {
        Mode mode = mode();
        if (mode.building == null || point == null) {
            return null;
        }
        if (mode.building.service != null) {
            return (BuildingDraft) cached(Road.node((int) point.x / 2, (int) point.z / 2),
                    () -> BuildingDraft.towardsStreet(city.terrain(), city.city(), mode.building, point.x, point.z));
        }
        int x = (int) Math.round(point.x / Grid.CELL - mode.building.width / 2.0);
        int z = (int) Math.round(point.z / Grid.CELL - mode.building.depth / 2.0);
        return (BuildingDraft) cached(Road.node(x, z), () -> BuildingDraft.near(city.terrain(), city.city(), mode.building, x, z));
    }

    /** Las calles a las que llegaria el edificio publico que se va a colocar. */
    public List<Road> reached() {
        BuildingDraft site = building();
        if (site == null || site.building().kind().service == null) {
            return List.of();
        }
        if (site != reachedBy) {
            reachedBy = site;
            reached = Coverage.reached(city.city().roads(), site.building());
        }
        return reached;
    }

    /** Si se esta buscando sitio para un aerogenerador: entonces se ensena el viento. */
    public boolean showsWind() {
        return city.tool() == Tool.POWER && mode() == Mode.WIND;
    }

    /** El tendido que se construiria ahora. */
    @Nullable
    public LineDraft line() {
        return mode() != Mode.LINE || anchor == NONE || hover == NONE ? null
                : (LineDraft) cached((long) anchor << 32 | hover, () -> LineDraft.of(city.terrain(), city.city(), anchor, hover));
    }

    /** La tuberia que se enterraria ahora. */
    @Nullable
    public PipeDraft pipe() {
        return mode() != Mode.PIPE || anchor == NONE || hover == NONE ? null
                : (PipeDraft) cached((long) anchor << 32 | hover, () -> PipeDraft.of(city.city(), anchor, hover));
    }

    private Object cached(long key, Supplier<Object> compute) {
        long whole = key * 64 + mode().ordinal();
        City now = city.city();
        if (draft == null || whole != draftKey || draftCity.budget().peak() != now.budget().peak() || draftCity.money() != now.money() || draftCity.roads() != now.roads() || draftCity.utilities() != now.utilities()) {
            draft = compute.get();
            draftKey = whole;
            draftCity = now;
        }
        return draft;
    }

    public void press() {
        if (mode().building == null && anchor == NONE) {
            anchor = hover;
            clicking = false;
        }
    }

    public void release() {
        BuildingDraft site = building();
        if (site != null) {
            if (site.problem() == null) {
                PacketDistributor.sendToServer(new Payloads.Place(site.building().kind(), site.building().x(), site.building().z(), site.building().facing()));
            }
            return;
        }
        if (anchor == NONE || hover == NONE) {
            cancel();
        } else if (anchor == hover) {
            clicking = true;
        } else if (mode() == Mode.LINE ? line().isValid() : pipe().isValid()) {
            PacketDistributor.sendToServer(mode() == Mode.LINE ? new Payloads.Wire(anchor, hover) : new Payloads.Pipe(anchor, hover));
            anchor = clicking ? hover : NONE;
        } else if (!clicking) {
            cancel();
        }
    }

    /** Deja lo que este a medias. @return si lo habia */
    public boolean cancel() {
        boolean drawing = anchor != NONE;
        anchor = NONE;
        clicking = false;
        return drawing;
    }
}
