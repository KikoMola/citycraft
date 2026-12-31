package io.github.kikomola.citycraft.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.Crossing;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Lanes;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** El cruce que se tiene entre manos: se elige uno, luego un carril de los que llegan, y luego a donde lleva. */
public final class JunctionTool {
    static final int NONE = -1;
    /** Los colores de los carriles que llegan. */
    private static final int[] COLORS = {0xE8352E, 0x46D13A, 0x3A6BF0, 0xF2C230, 0xB04BE0, 0x35C8D8, 0xF2853A, 0xF08AC8, 0x2F8F4E, 0x8FA8F5, 0xA6C93C, 0xB06A3A};
    /** Lo que se aparta del borde del cruce la punta de un carril, y lo cerca que hay que estar para cogerla. */
    private static final double BACK = 2.2;
    private static final double GRAB = 1.9;
    private static final double SIGN_GRAB = 2.4;

    private final ClientCity city;
    private int hover = NONE;
    private int node = NONE;
    @Nullable
    private Tip source;
    @Nullable
    private Tip over;
    private int signOver = NONE;

    /**
     * La punta de un carril en el borde del cruce.
     *
     * @param in si llega, o si sale
     */
    record Tip(int arm, int lane, boolean in, Vec3 at, Vec3 way) {
        boolean is(@Nullable Tip other) {
            return other != null && arm == other.arm && lane == other.lane && in == other.in;
        }
    }

    JunctionTool(ClientCity city) {
        this.city = city;
    }

    private RoadNetwork network() {
        return city.city().roads();
    }

    /** El cruce elegido, o -1. */
    public int node() {
        return node != NONE && Lanes.isOpen(network(), node) ? node : NONE;
    }

    int hovered() {
        return hover;
    }

    @Nullable
    Tip source() {
        return source;
    }

    @Nullable
    Tip over() {
        return over;
    }

    int signOver() {
        return signOver;
    }

    public boolean hasSource() {
        return source != null;
    }

    public Crossing crossing() {
        return network().crossing(node);
    }

    static int color(int index) {
        return COLORS[index % COLORS.length];
    }

    // --- Donde esta cada cosa ---

    /** Lo que mide un cruce desde su centro por un brazo. */
    static double span(RoadNetwork network, int node, Road road) {
        return network.at(node).stream().filter(other -> other.direction() != road.direction()).mapToDouble(other -> other.type().crossing() * (other.isDiagonal() != road.isDiagonal() ? 1.4 : 1)).max().orElse(4);
    }

    private static Vec3 outward(int arm) {
        return new Vec3(Lanes.dx(arm), 0, Lanes.dz(arm)).normalize();
    }

    private Vec3 at(Road road, Vec3 out, double away, double side, boolean in) {
        Vec3 way = in ? out.scale(-1) : out;
        double x = Grid.center(Road.nodeX(node)) + out.x * away - way.z * side;
        double z = Grid.center(Road.nodeZ(node)) + out.z * away + way.x * side;
        return new Vec3(x, city.landscape().standY(road, x, z), z);
    }

    /** Las puntas de todos los carriles del cruce elegido. Primero las de los que llegan, en orden. */
    List<Tip> tips() {
        List<Tip> tips = new ArrayList<>();
        for (int pass = 0; pass < 2; pass++) {
            boolean in = pass == 0;
            for (int arm = 0; arm < Lanes.ARMS; arm++) {
                Road road = Lanes.road(network(), node, arm);
                if (road == null || !road.type().hasCars()) {
                    continue;
                }
                int count = in ? Lanes.arriving(road, node) : Lanes.leaving(road, node);
                Vec3 out = outward(arm);
                for (int lane = 0; lane < count; lane++) {
                    tips.add(new Tip(arm, lane, in, at(road, out, span(network(), node, road) + BACK, road.type().lanes((road.end() == node) == in != road.reversed())[lane], in), in ? out.scale(-1) : out));
                }
            }
        }
        return tips;
    }

    /** Donde va la senal de un brazo por el que se llega, o {@code null}. */
    @Nullable
    Vec3 sign(int arm) {
        Road road = Lanes.road(network(), node, arm);
        if (road == null || Lanes.arriving(road, node) == 0 || network().hasLights(node) || !road.type().hasCars()) {
            return null;
        }
        return at(road, outward(arm), span(network(), node, road) + BACK + 1.5, road.type().sidewalk + 2.2, true);
    }

    // --- El raton ---

    void hover(@Nullable Vec3 point) {
        over = null;
        signOver = NONE;
        hover = NONE;
        if (point == null) {
            return;
        }
        if (node() == NONE) {
            node = NONE;
            source = null;
        } else {
            double least = GRAB;
            for (Tip tip : tips()) {
                double away = Math.hypot(tip.at.x - point.x, tip.at.z - point.z);
                // Con un carril elegido se buscan los de salida, pero se puede cambiar a otro.
                if (away < least && (tip.in || source != null && canLink(source, tip))) {
                    least = away;
                    over = tip;
                }
            }
            for (int arm = 0; arm < Lanes.ARMS && over == null; arm++) {
                Vec3 sign = sign(arm);
                if (sign != null && Math.hypot(sign.x - point.x, sign.z - point.z) < SIGN_GRAB) {
                    signOver = arm;
                }
            }
            if (over != null || signOver != NONE) {
                return;
            }
        }
        int cell = Road.node(Grid.cell(point.x), Grid.cell(point.z));
        double least = 1.8 * Grid.CELL;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int other = Road.node(Road.nodeX(cell) + dx, Road.nodeZ(cell) + dz);
                double away = Math.hypot(Grid.center(Road.nodeX(other)) - point.x, Grid.center(Road.nodeZ(other)) - point.z);
                if (away < least && Lanes.isOpen(network(), other)) {
                    least = away;
                    hover = other;
                }
            }
        }
    }

    boolean canLink(Tip from, Tip to) {
        return !to.in && Lanes.possible(network(), node).contains(Lanes.link(from.arm, from.lane, to.arm, to.lane));
    }

    void press() {
        if (signOver != NONE) {
            Road road = Lanes.road(network(), node, signOver);
            send(crossing().with(signOver, network().sign(node, road).next()));
        } else if (over != null && over.in) {
            source = over.is(source) ? null : over;
        } else if (over != null) {
            Set<Integer> links = new HashSet<>(network().links(node));
            int link = Lanes.link(source.arm, source.lane, over.arm, over.lane);
            if (!links.remove(link)) {
                links.add(link);
            }
            send(crossing().withLinks(links));
        } else if (hover != NONE && hover != node) {
            node = hover;
            source = null;
        } else {
            source = null;
        }
    }

    /** Da un paso atras. @return si habia algo elegido */
    boolean cancel() {
        boolean busy = source != null || node() != NONE;
        node = source == null ? NONE : node;
        source = null;
        return busy;
    }

    // --- Los botones ---

    private void send(Crossing wanted) {
        PacketDistributor.sendToServer(new Payloads.Cross(wanted.pack(node)));
    }

    public void setControl(Crossing.Control control) {
        send(crossing().with(control));
    }

    public void normal() {
        source = null;
        send(crossing().withLinks(null));
    }

    public void apart() {
        source = null;
        send(crossing().withLinks(Lanes.apart(network(), node)));
    }

    /** Quita las uniones del carril elegido, o todas. */
    public void clear() {
        Tip lane = source;
        Set<Integer> links = new HashSet<>(network().links(node));
        links.removeIf(link -> lane == null || Lanes.fromArm(link) == lane.arm && Lanes.fromLane(link) == lane.lane);
        send(crossing().withLinks(links));
    }

    /** Da la preferencia a la via por la que mas gente cabe y va, y a los demas les pone una senal. */
    public void favour(Crossing.Sign sign) {
        List<Road> roads = network().at(node);
        int first = NONE;
        double most = -1;
        for (Road one : roads) {
            for (Road other : roads) {
                int arm = Lanes.arm(one, node);
                if (one != other) {
                    double straight = Lanes.turn(arm, Lanes.arm(other, node)) == 0 ? 1000 : 0;
                    double weight = straight + weight(one) + weight(other);
                    if (weight > most) {
                        most = weight;
                        first = 1 << arm | 1 << Lanes.arm(other, node);
                    }
                }
            }
        }
        Crossing now = crossing().with(Crossing.Control.AUTO).with(Crossing.Control.SIGNS);
        for (Road road : roads) {
            int arm = Lanes.arm(road, node);
            if ((first >> arm & 1) == 0 && Lanes.arriving(road, node) > 0) {
                now = now.with(arm, sign);
            }
        }
        send(now);
    }

    private double weight(Road road) {
        return road.type().capacity(true) + road.type().capacity(false) + 0.2 * (city.traffic().load(road, true) + city.traffic().load(road, false));
    }
}
