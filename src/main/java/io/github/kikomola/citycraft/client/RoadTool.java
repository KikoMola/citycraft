package io.github.kikomola.citycraft.client;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Interchange;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.RoadDraft;
import io.github.kikomola.citycraft.core.RoadOrder;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.RoadUpgrade;
import io.github.kikomola.citycraft.core.Roundabout;
import io.github.kikomola.citycraft.core.RoundaboutDraft;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lo que se tiene entre manos al trazar o demoler carreteras. Se puede trazar arrastrando o con dos clics. */
public final class RoadTool {
    /** Las que se pueden trazar, de menos a mas. */
    public static final List<RoadType> TYPES = List.of(RoadType.DIRT_ROAD, RoadType.PEDESTRIAN, RoadType.ONE_WAY, RoadType.ONE_WAY_DOUBLE, RoadType.STREET, RoadType.AVENUE, RoadType.BOULEVARD,
            RoadType.HIGHWAY, RoadType.HIGHWAY_ONE_WAY, RoadType.RAMP, RoadType.RAIL);
    /** Las rotondas ya hechas. */
    public static final List<RoadType> RINGS = Stream.of(RoadType.values()).filter(type -> type.ring > 0).toList();
    private static final int NONE = -1;
    /** Desde cuantas celdas se engancha una rotonda a un cruce. */
    private static final double HOOK = 1.6;

    /** Trazar, cambiar lo hecho o colocar rotondas. */
    public enum Page {
        TRACE, UPGRADE, JUNCTIONS, RINGS;

        /** Si en ella se elige una carretera. */
        public boolean lays() {
            return this == TRACE || this == UPGRADE;
        }

        public String key() {
            return "citycraft.roads." + name().toLowerCase(Locale.ROOT);
        }
    }

    private final ClientCity city;
    private RoadType type = RoadType.STREET;
    private Page page = Page.TRACE;
    private RoadType ring = RINGS.getFirst();
    /** El enlace que se coloca en lugar de una rotonda, o {@code null}, y sus cuartos de vuelta. */
    @Nullable
    private Interchange interchange;
    private int turn;
    @Nullable
    private Interchange.Draft interchangeDraft;
    private int interchangeAt;
    @Nullable
    private RoundaboutDraft ringDraft;
    @Nullable
    private City ringCity;
    private boolean corner;
    /** Si pasa por encima de las carreteras que encuentre, en lugar de cruzarse con ellas. */
    private boolean over;
    /** Si va por un tunel. */
    private boolean under;
    /** La celda bajo el raton y aquella en la que se empezo a trazar. */
    private int hover = NONE;
    private int anchor = NONE;
    /** Si el boton se ha soltado donde se pulso: entonces se acaba con otro clic y se sigue desde ahi. */
    private boolean clicking;
    @Nullable
    private Road target;
    private int obstacle = NONE;

    // Lo que se cambiaria de clase, y lo que ya se ha cambiado sin soltar el boton.
    @Nullable
    private RoadUpgrade upgrade;
    @Nullable
    private RoadUpgrade.Order upgradeOrder;
    @Nullable
    private City upgradeCity;
    private final Set<Integer> brushed = new HashSet<>();
    private boolean brushing;
    @Nullable
    private Vec3 last;
    private boolean onward;

    // El ultimo trazado calculado y de que salio.
    @Nullable
    private RoadDraft draft;
    @Nullable
    private RoadOrder draftOrder;
    @Nullable
    private City draftCity;

    RoadTool(ClientCity city) {
        this.city = city;
    }

    public RoadType type() {
        return type;
    }

    /** Elige la carretera, y conserva lo que llevaba al lado si la nueva tambien lo tiene. */
    public void setType(RoadType base) {
        RoadType same = base.with(type.extra);
        type = same == null ? base : same;
    }

    public void setExtra(RoadType.Extra extra) {
        type = type.with(extra) == null ? type : type.with(extra);
    }

    public Page page() {
        return page;
    }

    public void setPage(Page wanted) {
        cancel();
        page = wanted;
    }

    /** Lo que se cambiaria de clase ahora, o {@code null} si no hay nada bajo el raton o ya es asi. */
    @Nullable
    public RoadUpgrade upgrade() {
        Road road = target();
        if (page != Page.UPGRADE || road == null) {
            return null;
        }
        RoadUpgrade.Order order = new RoadUpgrade.Order(road.key(), type, onward);
        if (!order.equals(upgradeOrder) || upgradeCity == null || upgradeCity.roads() != city.city().roads() || upgradeCity.utilities() != city.city().utilities() || upgradeCity.money() != city.city().money()) {
            upgradeOrder = order;
            upgradeCity = city.city();
            upgrade = RoadUpgrade.of(city.terrain(), upgradeCity, order);
        }
        return upgrade;
    }

    /** Cambia lo que hay bajo el raton. Al arrastrar, cada carretera una sola vez, y sin dar la vuelta a las que ya son de esa clase. */
    private void brush(boolean first) {
        RoadUpgrade wanted = upgrade();
        if (wanted == null || wanted.problem() != null || wanted.roads().stream().anyMatch(road -> brushed.contains(road.key())) || !first && target.type() == type) {
            return;
        }
        wanted.roads().forEach(road -> brushed.add(road.key()));
        PacketDistributor.sendToServer(new Payloads.Upgrade(upgradeOrder));
    }

    public RoadType ring() {
        return ring;
    }

    public void setRing(RoadType type) {
        ring = type;
        interchange = null;
    }

    @Nullable
    public Interchange interchange() {
        return interchange;
    }

    public void setInterchange(Interchange kind) {
        interchange = kind;
        interchangeDraft = null;
    }

    /** Gira el enlace un cuarto de vuelta, o cambia entre recta y angulo si se esta trazando. */
    public void turn() {
        if (page == Page.RINGS) {
            turn = (turn + 1) % 4;
        } else {
            corner = !corner;
        }
    }

    /** El enlace que se colocaria ahora, o {@code null}. */
    @Nullable
    public Interchange.Draft interchangeDraft() {
        if (page != Page.RINGS || interchange == null || hover == NONE) {
            return null;
        }
        int x = Road.nodeX(hover);
        int z = Road.nodeZ(hover);
        int key = hover << 2 | facing();
        if (interchangeDraft == null || interchangeAt != key || interchangeDraft.kind() != interchange || ringCity == null || ringCity.roads() != city.city().roads()
                || ringCity.utilities() != city.city().utilities() || ringCity.money() != city.city().money()) {
            ringCity = city.city();
            interchangeAt = key;
            interchangeDraft = interchange.at(city.terrain(), ringCity, x, z, facing());
        }
        return interchangeDraft;
    }

    private int facing() {
        return Interchange.fit(city.city().roads(), Road.nodeX(hover), Road.nodeZ(hover), turn);
    }

    /** La rotonda que se colocaria ahora, o {@code null}. */
    @Nullable
    public RoundaboutDraft ringDraft() {
        if (page != Page.RINGS || interchange != null || hover == NONE) {
            return null;
        }
        int x = Road.nodeX(hover);
        int z = Road.nodeZ(hover);
        if (ringDraft == null || ringCity == null || !ringDraft.roundabout().equals(new Roundabout(x, z, ring)) || ringCity.roads() != city.city().roads() || ringCity.utilities() != city.city().utilities()
                || ringCity.money() != city.city().money()) {
            ringCity = city.city();
            ringDraft = RoundaboutDraft.of(city.terrain(), ringCity, ring, x, z);
        }
        return ringDraft;
    }

    /** La celda en la que iria una rotonda: si hay un cruce al lado, ese. */
    private int center(Vec3 point) {
        int cell = Road.node(Grid.cell(point.x), Grid.cell(point.z));
        double least = HOOK * Grid.CELL;
        int best = cell;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int node = Road.node(Road.nodeX(cell) + dx, Road.nodeZ(cell) + dz);
                double away = Math.hypot(Grid.center(Road.nodeX(node)) - point.x, Grid.center(Road.nodeZ(node)) - point.z);
                if (away < least && city.city().roads().at(node).size() > 2 && city.city().roads().roundaboutAt(Grid.center(Road.nodeX(node)), Grid.center(Road.nodeZ(node)), 0) == null) {
                    least = away;
                    best = node;
                }
            }
        }
        return best;
    }

    public boolean over() {
        return over;
    }

    public void setOver(boolean over) {
        this.over = over;
        under &= !over;
    }

    public boolean under() {
        return under;
    }

    public void setUnder(boolean under) {
        this.under = under;
        over &= !under;
    }

    /** Si se esta trazando un tunel: entonces se ve lo que hay bajo tierra. */
    boolean digs() {
        return page == Page.TRACE && under;
    }

    public boolean corner() {
        return corner;
    }

    public void setCorner(boolean corner) {
        this.corner = corner;
    }

    /** Dice donde esta el raton. @param point el punto del terreno, o {@code null} si no esta sobre el mapa */
    public void hover(@Nullable Vec3 point) {
        city.junctionTool().hover(page == Page.JUNCTIONS && city.tool() == Tool.ROADS ? point : null);
        hover = point == null ? NONE : page == Page.RINGS && interchange == null && city.tool() == Tool.ROADS ? center(point) : city.city().roads().snap(point.x, point.z);
        int cell = point == null ? NONE : Road.node(Grid.cell(point.x), Grid.cell(point.z));
        obstacle = point == null || city.city().utilities().isFree(cell) ? NONE : cell;
        if (point != null && city.view() == View.UNDERGROUND && city.tool() == Tool.BULLDOZE) {
            obstacle = NONE;
            target = city.city().roads().tunnelAt(point.x, point.z);
            return;
        }
        target = point == null || obstacle != NONE ? null : city.city().roads().roadAt(point.x, point.z);
        if (point != null && obstacle == NONE && target == null && city.city().utilities().hasPipe(cell)) {
            obstacle = cell;
        }
        if (target != null && page == Page.UPGRADE) {
            aim(point);
            if (brushing) {
                brush(false);
            }
        }
        last = point;
    }

    /** Hacia donde se circularia: al arrastrar, hacia donde se va; si no, hacia el extremo que queda mas cerca. */
    private void aim(Vec3 point) {
        if (!brushing) {
            onward = target.nearest(point.x, point.z) >= 0.5;
        } else if (last != null) {
            double along = (point.x - last.x) * (target.worldX(1) - target.worldX(0)) + (point.z - last.z) * (target.worldZ(1) - target.worldZ(0));
            onward = along == 0 ? onward : along > 0;
        }
    }

    int hover() {
        return hover;
    }

    /** El tramo bajo el raton, que es el que se demoleria. */
    @Nullable
    public Road target() {
        // Puede haber desaparecido desde el ultimo movimiento del raton.
        return target != null && target.equals(city.city().roads().road(target.key())) ? target : null;
    }

    /** La celda bajo el raton si hay en ella algo que demoler y no es una carretera, o -1. */
    public int obstacle() {
        return obstacle;
    }

    public boolean isDrawing() {
        return anchor != NONE || brushing;
    }

    /** Lo que se construiria ahora mismo, o {@code null} si no se esta trazando nada. */
    @Nullable
    public RoadDraft draft() {
        if (page != Page.TRACE || anchor == NONE || hover == NONE) {
            return null;
        }
        RoadOrder order = order();
        if (!order.equals(draftOrder) || draftCity == null || draftCity.roads() != city.city().roads() || draftCity.utilities() != city.city().utilities() || draftCity.money() != city.city().money()) {
            draftOrder = order;
            draftCity = city.city();
            draft = RoadDraft.of(city.terrain(), draftCity, order);
        }
        return draft;
    }

    private RoadOrder order() {
        return new RoadOrder(type, Road.nodeX(anchor), Road.nodeZ(anchor), Road.nodeX(hover), Road.nodeZ(hover), corner, over, under);
    }

    public void press() {
        if (page == Page.JUNCTIONS) {
            city.junctionTool().press();
            return;
        }
        if (page == Page.UPGRADE) {
            brushed.clear();
            brushing = true;
            brush(true);
            return;
        }
        if (page == Page.RINGS && interchange != null) {
            Interchange.Draft wanted = interchangeDraft();
            if (wanted != null && wanted.problem() == null) {
                PacketDistributor.sendToServer(new Payloads.PlaceInterchange(interchange, Road.nodeX(hover), Road.nodeZ(hover), facing()));
            }
            return;
        }
        if (page == Page.RINGS) {
            RoundaboutDraft wanted = ringDraft();
            if (wanted != null && wanted.problem() == null) {
                PacketDistributor.sendToServer(new Payloads.PlaceRoundabout(ring, wanted.roundabout().x(), wanted.roundabout().z()));
            }
            return;
        }
        if (anchor == NONE) {
            anchor = hover;
            clicking = false;
        }
    }

    public void release() {
        if (brushing) {
            brushing = false;
            return;
        }
        if (anchor == NONE || hover == NONE) {
            cancel();
            return;
        }
        if (anchor == hover) {
            clicking = true;
            return;
        }
        RoadDraft wanted = draft();
        if (wanted == null || !wanted.isValid()) {
            if (!clicking) {
                cancel();
            }
            return;
        }
        PacketDistributor.sendToServer(new Payloads.Build(order()));
        // El trazado de una rampa puede ir al reves de como se ha dibujado.
        anchor = !clicking ? NONE : wanted.path().getLast() == anchor ? wanted.path().getFirst() : wanted.path().getLast();
    }

    /** Deja de trazar. @return si se estaba trazando */
    public boolean cancel() {
        if (page == Page.JUNCTIONS && city.junctionTool().cancel()) {
            return true;
        }
        boolean drawing = anchor != NONE;
        anchor = NONE;
        clicking = false;
        brushing = false;
        return drawing;
    }

    /** Demuele lo que hay bajo el raton. */
    public void demolish() {
        if (obstacle != NONE) {
            PacketDistributor.sendToServer(new Payloads.Clear(obstacle));
            obstacle = NONE;
        }
        if (target() != null && city.city().canDemolish(target)) {
            PacketDistributor.sendToServer(new Payloads.Demolish(target.key()));
            target = null;
        }
    }
}
