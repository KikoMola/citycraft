package io.github.kikomola.citycraft.network;

import io.github.kikomola.citycraft.CityCraft;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.CitySetup;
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
}
