package io.github.kikomola.citycraft.network;

import java.util.List;

import io.github.kikomola.citycraft.CityCraft;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.CitySetup;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.core.RoadOrder;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.Speed;
import io.github.kikomola.citycraft.game.GameCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class Payloads {
    private static final StreamCodec<ByteBuf, Speed> SPEED = ByteBufCodecs.fromCodec(GameCodecs.SPEED);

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
    public record Pulse(long step, long money, int population, Speed speed) implements CustomPacketPayload {
        public static final Type<Pulse> TYPE = new Type<>(CityCraft.id("pulse"));
        public static final StreamCodec<ByteBuf, Pulse> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, Pulse::step,
                ByteBufCodecs.VAR_LONG, Pulse::money,
                ByteBufCodecs.VAR_INT, Pulse::population,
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

    /** Servidor a cliente: los tramos que cambian con una obra. */
    public record RoadChange(RoadNetwork.Patch patch) implements CustomPacketPayload {
        public static final Type<RoadChange> TYPE = new Type<>(CityCraft.id("road_change"));
        private static final StreamCodec<ByteBuf, List<Integer>> NUMBERS = ByteBufCodecs.INT.apply(ByteBufCodecs.list());
        public static final StreamCodec<ByteBuf, RoadChange> CODEC = StreamCodec.composite(
                NUMBERS, change -> change.patch.removed(),
                NUMBERS, change -> change.patch.roads(),
                NUMBERS, change -> change.patch.levels(),
                (removed, roads, levels) -> new RoadChange(new RoadNetwork.Patch(removed, roads, levels)));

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
                ByteBufCodecs.BOOL, RoadOrder::corner,
                RoadOrder::new).map(Build::new, Build::order);

        @Override
        public Type<Build> type() {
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
}
