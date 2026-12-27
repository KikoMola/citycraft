package io.github.kikomola.citycraft.network;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.kikomola.citycraft.CityCraft;
import io.github.kikomola.citycraft.core.Budget;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.BusLine;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.CitySetup;
import io.github.kikomola.citycraft.core.District;
import io.github.kikomola.citycraft.core.Good;
import io.github.kikomola.citycraft.core.Industry;
import io.github.kikomola.citycraft.core.Loan;
import io.github.kikomola.citycraft.core.Interchange;
import io.github.kikomola.citycraft.core.Metro;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.core.RoadOrder;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.RoadUpgrade;
import io.github.kikomola.citycraft.core.Speed;
import io.github.kikomola.citycraft.core.Utilities;
import io.github.kikomola.citycraft.core.Transit;
import io.github.kikomola.citycraft.core.Zone;
import io.github.kikomola.citycraft.game.GameCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class Payloads {
    private static final StreamCodec<ByteBuf, Speed> SPEED = ByteBufCodecs.fromCodec(GameCodecs.SPEED);
    private static final StreamCodec<ByteBuf, List<Integer>> NUMBERS = ByteBufCodecs.INT.apply(ByteBufCodecs.list());

    private Payloads() {
    }

    /** Servidor a cliente, al entrar: la ciudad entera. El terreno no viaja, el cliente lo calcula con la semilla. */
    public record Welcome(CitySetup setup, City city, Speed speed) implements CustomPacketPayload {
        public static final Type<Welcome> TYPE = new Type<>(CityCraft.id("welcome"));
        public static final StreamCodec<ByteBuf, Welcome> CODEC = StreamCodec.composite(
                ByteBufCodecs.fromCodec(GameCodecs.SETUP), Welcome::setup,
                ByteBufCodecs.fromCodec(GameCodecs.CITY), Welcome::city,
                SPEED, Welcome::speed,
                Welcome::new);

        @Override
        public Type<Welcome> type() {
            return TYPE;
        }
    }

    /** Servidor a cliente: las cifras que cambian con el tiempo. */
    public record Pulse(long step, long money, int population, Budget budget, int jam, Speed speed) implements CustomPacketPayload {
        public static final Type<Pulse> TYPE = new Type<>(CityCraft.id("pulse"));
        public static final StreamCodec<ByteBuf, Pulse> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, Pulse::step,
                ByteBufCodecs.VAR_LONG, Pulse::money,
                ByteBufCodecs.VAR_INT, Pulse::population,
                ByteBufCodecs.fromCodec(GameCodecs.BUDGET), Pulse::budget,
                ByteBufCodecs.VAR_INT, Pulse::jam,
                SPEED, Pulse::speed,
                Pulse::new);

        @Override
        public Type<Pulse> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: pausar o cambiar de velocidad. */
    public record SetSpeed(Speed speed) implements CustomPacketPayload {
        public static final Type<SetSpeed> TYPE = new Type<>(CityCraft.id("set_speed"));
        public static final StreamCodec<ByteBuf, SetSpeed> CODEC = SPEED.map(SetSpeed::new, SetSpeed::speed);

        @Override
        public Type<SetSpeed> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: cambiar un impuesto. */
    public record SetTax(Zone.Group group, int percent) implements CustomPacketPayload {
        public static final Type<SetTax> TYPE = new Type<>(CityCraft.id("set_tax"));
        public static final StreamCodec<ByteBuf, SetTax> CODEC = StreamCodec.composite(
                ByteBufCodecs.fromCodec(GameCodecs.ZONE_GROUP), SetTax::group,
                ByteBufCodecs.VAR_INT, SetTax::percent,
                SetTax::new);

        @Override
        public Type<SetTax> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: comprar una casilla de terreno. */
    public record BuyLand(int parcel) implements CustomPacketPayload {
        public static final Type<BuyLand> TYPE = new Type<>(CityCraft.id("buy_land"));
        public static final StreamCodec<ByteBuf, BuyLand> CODEC = ByteBufCodecs.VAR_INT.map(BuyLand::new, BuyLand::parcel);

        @Override
        public Type<BuyLand> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: pedir un prestamo, o acabar de pagar el que hay si no se dice cual. */
    public record Bank(Optional<Loan> loan) implements CustomPacketPayload {
        public static final Type<Bank> TYPE = new Type<>(CityCraft.id("bank"));
        public static final StreamCodec<ByteBuf, Bank> CODEC = ByteBufCodecs.optional(ByteBufCodecs.fromCodec(GameCodecs.LOAN)).map(Bank::new, Bank::loan);

        @Override
        public Type<Bank> type() {
            return TYPE;
        }
    }

    /** Servidor a cliente: las lineas de autobus, enteras. */
    public record LineChange(List<BusLine> lines) implements CustomPacketPayload {
        public static final Type<LineChange> TYPE = new Type<>(CityCraft.id("line_change"));
        public static final StreamCodec<ByteBuf, LineChange> CODEC = ByteBufCodecs.fromCodec(GameCodecs.BUS_LINES).map(LineChange::new, LineChange::lines);

        @Override
        public Type<LineChange> type() {
            return TYPE;
        }
    }

    /** Servidor a cliente: los billetes. */
    public record TransitChange(Transit transit) implements CustomPacketPayload {
        public static final Type<TransitChange> TYPE = new Type<>(CityCraft.id("transit_change"));
        public static final StreamCodec<ByteBuf, TransitChange> CODEC = ByteBufCodecs.fromCodec(GameCodecs.TRANSIT).map(TransitChange::new, TransitChange::transit);

        @Override
        public Type<TransitChange> type() {
            return TYPE;
        }
    }

    /**
     * Cliente a servidor: una obra de metro o de tren.
     *
     * @param what una de las de abajo
     * @param cells un tunel, de celda a celda; una estacion o lo que se quita, su celda; una linea, sus estaciones.
     *              De tren, una estacion lleva detras a que lado esta
     */
    public record TransitWork(int what, List<Integer> cells) implements CustomPacketPayload {
        public static final int TUNNEL = 0;
        public static final int STATION = 1;
        public static final int REMOVE = 2;
        public static final int LINE = 3;
        /** Quitar una linea: en lugar de celdas, cual es. */
        public static final int REMOVE_LINE = 4;
        public static final int RAIL_HALT = 5;
        public static final int RAIL_TERMINAL = 6;
        public static final int RAIL_LINE = 7;
        public static final int REMOVE_RAIL_LINE = 8;
        public static final int RAIL_CARGO = 9;
        /** Las paradas de un ferry son los edificios de sus muelles. */
        public static final int FERRY_LINE = 10;
        public static final int REMOVE_FERRY_LINE = 11;
        public static final Type<TransitWork> TYPE = new Type<>(CityCraft.id("transit_work"));
        public static final StreamCodec<ByteBuf, TransitWork> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, TransitWork::what,
                ByteBufCodecs.INT.apply(ByteBufCodecs.list(Metro.MOST_STOPS)), TransitWork::cells,
                TransitWork::new);

        @Override
        public Type<TransitWork> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: cambiar lo que cuesta un billete. */
    public record SetFare(Transit.Mode mode, int fare) implements CustomPacketPayload {
        public static final Type<SetFare> TYPE = new Type<>(CityCraft.id("set_fare"));
        public static final StreamCodec<ByteBuf, SetFare> CODEC = StreamCodec.composite(
                ByteBufCodecs.fromCodec(GameCodecs.RIDE), SetFare::mode,
                ByteBufCodecs.VAR_INT, SetFare::fare,
                SetFare::new);

        @Override
        public Type<SetFare> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: cambiar el nombre, el color o los autobuses de una linea. */
    public record ChangeLine(Transit.Mode mode, int index, String name, int color, int buses) implements CustomPacketPayload {
        public static final Type<ChangeLine> TYPE = new Type<>(CityCraft.id("change_line"));
        public static final StreamCodec<ByteBuf, ChangeLine> CODEC = StreamCodec.composite(
                ByteBufCodecs.fromCodec(GameCodecs.RIDE), ChangeLine::mode,
                ByteBufCodecs.VAR_INT, ChangeLine::index,
                ByteBufCodecs.stringUtf8(BusLine.NAME_LENGTH), ChangeLine::name,
                ByteBufCodecs.INT, ChangeLine::color,
                ByteBufCodecs.VAR_INT, ChangeLine::buses,
                ChangeLine::new);

        @Override
        public Type<ChangeLine> type() {
            return TYPE;
        }
    }

    /** Servidor a cliente: lo que cambia despacio: lo que llevan dentro los edificios que se llenan, los estudios de los vecinos y los incendios. */
    public record SlowChange(Map<Integer, Integer> fill, int studies, Map<Integer, Integer> fires) implements CustomPacketPayload {
        public static final Type<SlowChange> TYPE = new Type<>(CityCraft.id("slow_change"));
        public static final StreamCodec<ByteBuf, SlowChange> CODEC = StreamCodec.composite(
                ByteBufCodecs.fromCodec(GameCodecs.FILL), SlowChange::fill,
                ByteBufCodecs.VAR_INT, SlowChange::studies,
                ByteBufCodecs.fromCodec(GameCodecs.FILL), SlowChange::fires,
                SlowChange::new);

        @Override
        public Type<SlowChange> type() {
            return TYPE;
        }
    }

    /** Servidor a cliente: lo que se ha decidido de las mercancias y lo que hay guardado. */
    public record IndustryChange(Industry industry) implements CustomPacketPayload {
        public static final Type<IndustryChange> TYPE = new Type<>(CityCraft.id("industry_change"));
        public static final StreamCodec<ByteBuf, IndustryChange> CODEC = ByteBufCodecs.fromCodec(GameCodecs.INDUSTRY).map(IndustryChange::new, IndustryChange::industry);

        @Override
        public Type<IndustryChange> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: que parte de una materia prima se exporta, o el empeno que se pone en fabricar algo. */
    public record SetPlan(Good good, int amount) implements CustomPacketPayload {
        public static final Type<SetPlan> TYPE = new Type<>(CityCraft.id("set_plan"));
        public static final StreamCodec<ByteBuf, SetPlan> CODEC = StreamCodec.composite(
                ByteBufCodecs.fromCodec(GameCodecs.GOOD), SetPlan::good,
                ByteBufCodecs.VAR_INT, SetPlan::amount,
                SetPlan::new);

        @Override
        public Type<SetPlan> type() {
            return TYPE;
        }
    }

    /** Servidor a cliente: las estaciones de tranvia, enteras. */
    public record StationChange(Map<Integer, Boolean> stations) implements CustomPacketPayload {
        public static final Type<StationChange> TYPE = new Type<>(CityCraft.id("station_change"));
        public static final StreamCodec<ByteBuf, StationChange> CODEC = ByteBufCodecs.fromCodec(GameCodecs.STATIONS).map(StationChange::new, StationChange::stations);

        @Override
        public Type<StationChange> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: poner, cambiar o quitar una estacion de tranvia. @param what {@link #NONE}, {@link #MIDDLE} o {@link #END} */
    public record SetStation(int node, int what) implements CustomPacketPayload {
        public static final int NONE = 0;
        public static final int MIDDLE = 1;
        public static final int END = 2;
        public static final Type<SetStation> TYPE = new Type<>(CityCraft.id("set_station"));
        public static final StreamCodec<ByteBuf, SetStation> CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, SetStation::node,
                ByteBufCodecs.VAR_INT, SetStation::what,
                SetStation::new);

        @Override
        public Type<SetStation> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: poner una linea de autobus. */
    public record AddLine(List<Integer> stops) implements CustomPacketPayload {
        public static final Type<AddLine> TYPE = new Type<>(CityCraft.id("add_line"));
        public static final StreamCodec<ByteBuf, AddLine> CODEC = ByteBufCodecs.INT.apply(ByteBufCodecs.list(BusLine.MOST_STOPS)).map(AddLine::new, AddLine::stops);

        @Override
        public Type<AddLine> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: quitar una linea. */
    public record RemoveLine(int index) implements CustomPacketPayload {
        public static final Type<RemoveLine> TYPE = new Type<>(CityCraft.id("remove_line"));
        public static final StreamCodec<ByteBuf, RemoveLine> CODEC = ByteBufCodecs.VAR_INT.map(RemoveLine::new, RemoveLine::index);

        @Override
        public Type<RemoveLine> type() {
            return TYPE;
        }
    }

    /** Servidor a cliente: los tramos que cambian con una obra. */
    public record RoadChange(RoadNetwork.Patch patch) implements CustomPacketPayload {
        public static final Type<RoadChange> TYPE = new Type<>(CityCraft.id("road_change"));
        public static final StreamCodec<ByteBuf, RoadChange> CODEC = StreamCodec.composite(
                NUMBERS, change -> change.patch.removed(),
                NUMBERS, change -> change.patch.roads(),
                NUMBERS, change -> change.patch.levels(),
                ByteBufCodecs.BOOL, change -> change.patch.crossed(),
                NUMBERS, change -> change.patch.crossings(),
                ByteBufCodecs.VAR_INT, change -> change.patch.parcels(),
                (removed, roads, levels, crossed, crossings, parcels) -> new RoadChange(new RoadNetwork.Patch(removed, roads, levels, crossed, crossings, parcels)));

        @Override
        public Type<RoadChange> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: construir una carretera. */
    public record Build(RoadOrder order) implements CustomPacketPayload {
        public static final Type<Build> TYPE = new Type<>(CityCraft.id("build"));
        public static final StreamCodec<ByteBuf, Build> CODEC = StreamCodec.composite(
                ByteBufCodecs.fromCodec(GameCodecs.ROAD_TYPE), RoadOrder::type,
                ByteBufCodecs.VAR_INT, RoadOrder::fromX,
                ByteBufCodecs.VAR_INT, RoadOrder::fromZ,
                ByteBufCodecs.VAR_INT, RoadOrder::toX,
                ByteBufCodecs.VAR_INT, RoadOrder::toZ,
                ByteBufCodecs.BYTE, order -> (byte) ((order.corner() ? 1 : 0) | (order.over() ? 2 : 0) | (order.under() ? 4 : 0)),
                (type, fromX, fromZ, toX, toZ, how) -> new RoadOrder(type, fromX, fromZ, toX, toZ, (how & 1) != 0, (how & 2) != 0, (how & 4) != 0)).map(Build::new, Build::order);

        @Override
        public Type<Build> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: cambiar de clase una carretera. */
    public record Upgrade(RoadUpgrade.Order order) implements CustomPacketPayload {
        public static final Type<Upgrade> TYPE = new Type<>(CityCraft.id("upgrade"));
        public static final StreamCodec<ByteBuf, Upgrade> CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, RoadUpgrade.Order::road,
                ByteBufCodecs.fromCodec(GameCodecs.ROAD_TYPE), RoadUpgrade.Order::type,
                ByteBufCodecs.BOOL, RoadUpgrade.Order::onward,
                RoadUpgrade.Order::new).map(Upgrade::new, Upgrade::order);

        @Override
        public Type<Upgrade> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: decidir lo que se hace en un cruce. @param crossing empaquetado con su nodo */
    public record Cross(List<Integer> crossing) implements CustomPacketPayload {
        /** Lo mas que ocupa: ocho brazos con tres carriles, cada uno a todos los demas. */
        private static final int MOST_LINKS = 3 + 8 * 3 * 7 * 3;
        public static final Type<Cross> TYPE = new Type<>(CityCraft.id("cross"));
        public static final StreamCodec<ByteBuf, Cross> CODEC = ByteBufCodecs.INT.apply(ByteBufCodecs.list(MOST_LINKS)).map(Cross::new, Cross::crossing);

        @Override
        public Type<Cross> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: demoler un tramo. */
    public record Demolish(int road) implements CustomPacketPayload {
        public static final Type<Demolish> TYPE = new Type<>(CityCraft.id("demolish"));
        public static final StreamCodec<ByteBuf, Demolish> CODEC = ByteBufCodecs.INT.map(Demolish::new, Demolish::road);

        @Override
        public Type<Demolish> type() {
            return TYPE;
        }
    }

    /**
     * Servidor a cliente: los edificios, los cables y las tuberias que cambian.
     *
     * @param ordered si es una obra de quien gobierna, y no algo que ha crecido o se ha caido solo
     */
    public record UtilityChange(Utilities.Patch patch, boolean ordered) implements CustomPacketPayload {
        public static final Type<UtilityChange> TYPE = new Type<>(CityCraft.id("utility_change"));
        public static final StreamCodec<ByteBuf, UtilityChange> CODEC = StreamCodec.composite(
                NUMBERS, change -> change.patch.removed(),
                NUMBERS, change -> change.patch.buildings(),
                ByteBufCodecs.BOOL, change -> change.patch.lines(),
                NUMBERS, change -> change.patch.spans(),
                NUMBERS, change -> change.patch.pipes(),
                ByteBufCodecs.BOOL, UtilityChange::ordered,
                (removed, buildings, lines, spans, pipes, ordered) -> new UtilityChange(new Utilities.Patch(removed, buildings, lines, spans, pipes), ordered));

        @Override
        public Type<UtilityChange> type() {
            return TYPE;
        }
    }

    /** Servidor a cliente: las celdas que cambian de zona. */
    public record ZoneChange(List<Integer> patch) implements CustomPacketPayload {
        public static final Type<ZoneChange> TYPE = new Type<>(CityCraft.id("zone_change"));
        public static final StreamCodec<ByteBuf, ZoneChange> CODEC = NUMBERS.map(ZoneChange::new, ZoneChange::patch);

        @Override
        public Type<ZoneChange> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: reservar las celdas de un rectangulo, o liberarlas si no se dice la zona. */
    public record Paint(Optional<Zone> zone, int from, int to) implements CustomPacketPayload {
        public static final Type<Paint> TYPE = new Type<>(CityCraft.id("paint"));
        public static final StreamCodec<ByteBuf, Paint> CODEC = StreamCodec.composite(
                ByteBufCodecs.optional(ByteBufCodecs.fromCodec(GameCodecs.ZONE)), Paint::zone,
                ByteBufCodecs.INT, Paint::from,
                ByteBufCodecs.INT, Paint::to,
                Paint::new);

        @Override
        public Type<Paint> type() {
            return TYPE;
        }
    }

    /** Servidor a cliente: las celdas que cambian de barrio, y todos los barrios. */
    public record DistrictChange(List<Integer> patch, Map<Integer, District> all) implements CustomPacketPayload {
        public static final Type<DistrictChange> TYPE = new Type<>(CityCraft.id("district_change"));
        public static final StreamCodec<ByteBuf, DistrictChange> CODEC = StreamCodec.composite(
                NUMBERS, DistrictChange::patch,
                ByteBufCodecs.fromCodec(GameCodecs.DISTRICT_LIST), DistrictChange::all,
                DistrictChange::new);

        @Override
        public Type<DistrictChange> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: pintar un barrio en un rectangulo, o quitar los que haya. */
    public record PaintDistrict(int id, int from, int to) implements CustomPacketPayload {
        public static final Type<PaintDistrict> TYPE = new Type<>(CityCraft.id("paint_district"));
        public static final StreamCodec<ByteBuf, PaintDistrict> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, PaintDistrict::id,
                ByteBufCodecs.INT, PaintDistrict::from,
                ByteBufCodecs.INT, PaintDistrict::to,
                PaintDistrict::new);

        @Override
        public Type<PaintDistrict> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: el nombre y las normas de un barrio. */
    public record SetDistrict(int id, District district) implements CustomPacketPayload {
        public static final Type<SetDistrict> TYPE = new Type<>(CityCraft.id("set_district"));
        public static final StreamCodec<ByteBuf, SetDistrict> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, SetDistrict::id,
                ByteBufCodecs.fromCodec(GameCodecs.DISTRICT), SetDistrict::district,
                SetDistrict::new);

        @Override
        public Type<SetDistrict> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: borrar un barrio. */
    public record RemoveDistrict(int id) implements CustomPacketPayload {
        public static final Type<RemoveDistrict> TYPE = new Type<>(CityCraft.id("remove_district"));
        public static final StreamCodec<ByteBuf, RemoveDistrict> CODEC = ByteBufCodecs.VAR_INT.map(RemoveDistrict::new, RemoveDistrict::id);

        @Override
        public Type<RemoveDistrict> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: colocar una rotonda. */
    public record PlaceRoundabout(RoadType kind, int x, int z) implements CustomPacketPayload {
        public static final Type<PlaceRoundabout> TYPE = new Type<>(CityCraft.id("place_roundabout"));
        public static final StreamCodec<ByteBuf, PlaceRoundabout> CODEC = StreamCodec.composite(
                ByteBufCodecs.fromCodec(GameCodecs.ROAD_TYPE), PlaceRoundabout::kind,
                ByteBufCodecs.VAR_INT, PlaceRoundabout::x,
                ByteBufCodecs.VAR_INT, PlaceRoundabout::z,
                PlaceRoundabout::new);

        @Override
        public Type<PlaceRoundabout> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: colocar un enlace de autopista. @param turn cuartos de vuelta */
    public record PlaceInterchange(Interchange kind, int x, int z, int turn) implements CustomPacketPayload {
        public static final Type<PlaceInterchange> TYPE = new Type<>(CityCraft.id("place_interchange"));
        public static final StreamCodec<ByteBuf, PlaceInterchange> CODEC = StreamCodec.composite(
                ByteBufCodecs.fromCodec(GameCodecs.INTERCHANGE), PlaceInterchange::kind,
                ByteBufCodecs.VAR_INT, PlaceInterchange::x,
                ByteBufCodecs.VAR_INT, PlaceInterchange::z,
                ByteBufCodecs.VAR_INT, PlaceInterchange::turn,
                PlaceInterchange::new);

        @Override
        public Type<PlaceInterchange> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: colocar un edificio. */
    public record Place(BuildingKind kind, int x, int z, int facing) implements CustomPacketPayload {
        public static final Type<Place> TYPE = new Type<>(CityCraft.id("place"));
        public static final StreamCodec<ByteBuf, Place> CODEC = StreamCodec.composite(
                ByteBufCodecs.fromCodec(GameCodecs.BUILDING_KIND), Place::kind,
                ByteBufCodecs.VAR_INT, Place::x,
                ByteBufCodecs.VAR_INT, Place::z,
                ByteBufCodecs.VAR_INT, Place::facing,
                Place::new);

        @Override
        public Type<Place> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: tender un cable entre dos celdas. */
    public record Wire(int from, int to) implements CustomPacketPayload {
        public static final Type<Wire> TYPE = new Type<>(CityCraft.id("wire"));
        public static final StreamCodec<ByteBuf, Wire> CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, Wire::from,
                ByteBufCodecs.INT, Wire::to,
                Wire::new);

        @Override
        public Type<Wire> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: enterrar una tuberia entre dos celdas. */
    public record Pipe(int from, int to) implements CustomPacketPayload {
        public static final Type<Pipe> TYPE = new Type<>(CityCraft.id("pipe"));
        public static final StreamCodec<ByteBuf, Pipe> CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, Pipe::from,
                ByteBufCodecs.INT, Pipe::to,
                Pipe::new);

        @Override
        public Type<Pipe> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: quitar el edificio, el poste o las tuberias de una celda. */
    public record Clear(int cell) implements CustomPacketPayload {
        public static final Type<Clear> TYPE = new Type<>(CityCraft.id("clear"));
        public static final StreamCodec<ByteBuf, Clear> CODEC = ByteBufCodecs.INT.map(Clear::new, Clear::cell);

        @Override
        public Type<Clear> type() {
            return TYPE;
        }
    }
}
