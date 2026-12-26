package io.github.kikomola.citycraft.client;

import java.util.List;
import java.util.stream.Stream;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.RoadDraft;
import io.github.kikomola.citycraft.core.RoadOrder;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.Roundabout;
import io.github.kikomola.citycraft.core.RoundaboutDraft;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lo que se tiene entre manos al trazar o demoler carreteras. Se puede trazar arrastrando o con dos clics. */
public final class RoadTool {
    public static final List<RoadType> TYPES = Stream.of(RoadType.values()).filter(type -> type.buildable && type.base == type).toList();
    /** Las rotondas ya hechas. */
    public static final List<RoadType> RINGS = Stream.of(RoadType.values()).filter(type -> type.ring > 0).toList();
    private static final int NONE = -1;
    /** Desde cuantas celdas se engancha una rotonda a un cruce. */
    private static final double HOOK = 1.6;

    private final ClientCity city;
    private RoadType type = RoadType.STREET;
    /** Si se estan colocando rotondas, y cual. */
    private boolean rings;
    private RoadType ring = RINGS.getFirst();
    @Nullable
    private RoundaboutDraft ringDraft;
    @Nullable
    private City ringCity;
    private boolean corner;
    /** Si pasa por encima de las carreteras que encuentre, en lugar de cruzarse con ellas. */
    private boolean over;
    /** La celda bajo el raton y aquella en la que se empezo a trazar. */
    private int hover = NONE;
    private int anchor = NONE;
    /** Si el boton se ha soltado donde se pulso: entonces se acaba con otro clic y se sigue desde ahi. */
    private boolean clicking;
    @Nullable
    private Road target;
    private int obstacle = NONE;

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

    public boolean rings() {
        return rings;
    }

    public void setRings(boolean wanted) {
        cancel();
        rings = wanted;
    }

    public RoadType ring() {
        return ring;
    }

    public void setRing(RoadType type) {
        ring = type;
    }

    /** La rotonda que se colocaria ahora, o {@code null}. */
    @Nullable
    public RoundaboutDraft ringDraft() {
        if (!rings || hover == NONE) {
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
    }

    public boolean corner() {
        return corner;
    }

    public void setCorner(boolean corner) {
        this.corner = corner;
    }

    /** Dice donde esta el raton. @param point el punto del terreno, o {@code null} si no esta sobre el mapa */
    public void hover(@Nullable Vec3 point) {
        hover = point == null ? NONE : rings && city.tool() == Tool.ROADS ? center(point) : city.city().roads().snap(point.x, point.z);
        int cell = point == null ? NONE : Road.node(Grid.cell(point.x), Grid.cell(point.z));
        obstacle = point == null || city.city().utilities().isFree(cell) ? NONE : cell;
        target = point == null || obstacle != NONE ? null : city.city().roads().roadAt(point.x, point.z);
        if (point != null && obstacle == NONE && target == null && city.city().utilities().hasPipe(cell)) {
            obstacle = cell;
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
        return anchor != NONE;
    }

    /** Lo que se construiria ahora mismo, o {@code null} si no se esta trazando nada. */
    @Nullable
    public RoadDraft draft() {
        if (rings || anchor == NONE || hover == NONE) {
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
        return new RoadOrder(type, Road.nodeX(anchor), Road.nodeZ(anchor), Road.nodeX(hover), Road.nodeZ(hover), corner, over);
    }

    public void press() {
        if (rings) {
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
        boolean drawing = anchor != NONE;
        anchor = NONE;
        clicking = false;
        return drawing;
    }

    /** Demuele lo que hay bajo el raton. */
    public void demolish() {
        if (obstacle != NONE) {
            PacketDistributor.sendToServer(new Payloads.Clear(obstacle));
            obstacle = NONE;
        }
        if (target() != null && City.canDemolish(target)) {
            PacketDistributor.sendToServer(new Payloads.Demolish(target.key()));
            target = null;
        }
    }
}
