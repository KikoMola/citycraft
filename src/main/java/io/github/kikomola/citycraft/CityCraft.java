package io.github.kikomola.citycraft;

import java.util.function.Consumer;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import io.github.kikomola.citycraft.game.GameEvents;
import io.github.kikomola.citycraft.network.Payloads;
import io.github.kikomola.citycraft.world.CityWorld;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

// Punto de entrada comun: se carga tanto en cliente como en servidor dedicado.
// No importar aqui nada de net.minecraft.client: haria crashear el servidor.
@Mod(CityCraft.MOD_ID)
public class CityCraft {
    // Debe coincidir con mod_id en gradle.properties
    public static final String MOD_ID = "citycraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    /** Quien recibe en el cliente lo que cuenta el servidor. Lo pone el propio cliente al cargarse. */
    public static Consumer<CustomPacketPayload> clientReceiver = message -> {
    };

    public CityCraft(IEventBus modEventBus, ModContainer container) {
        CityWorld.register(modEventBus);
        modEventBus.addListener(this::registerPayloads);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("18");
        registrar.playToClient(Payloads.Welcome.TYPE, Payloads.Welcome.CODEC, (message, context) -> clientReceiver.accept(message));
        registrar.playToClient(Payloads.Pulse.TYPE, Payloads.Pulse.CODEC, (message, context) -> clientReceiver.accept(message));
        registrar.playToClient(Payloads.RoadChange.TYPE, Payloads.RoadChange.CODEC, (message, context) -> clientReceiver.accept(message));
        registrar.playToClient(Payloads.UtilityChange.TYPE, Payloads.UtilityChange.CODEC, (message, context) -> clientReceiver.accept(message));
        registrar.playToClient(Payloads.ZoneChange.TYPE, Payloads.ZoneChange.CODEC, (message, context) -> clientReceiver.accept(message));
        registrar.playToClient(Payloads.TransitChange.TYPE, Payloads.TransitChange.CODEC, (message, context) -> clientReceiver.accept(message));
        registrar.playToServer(Payloads.TransitWork.TYPE, Payloads.TransitWork.CODEC, GameEvents::handleTransitWork);
        registrar.playToServer(Payloads.SetFare.TYPE, Payloads.SetFare.CODEC, GameEvents::handleFare);
        registrar.playToServer(Payloads.ChangeLine.TYPE, Payloads.ChangeLine.CODEC, GameEvents::handleChangeLine);
        registrar.playToClient(Payloads.LineChange.TYPE, Payloads.LineChange.CODEC, (message, context) -> clientReceiver.accept(message));
        registrar.playToClient(Payloads.SlowChange.TYPE, Payloads.SlowChange.CODEC, (message, context) -> clientReceiver.accept(message));
        registrar.playToClient(Payloads.StationChange.TYPE, Payloads.StationChange.CODEC, (message, context) -> clientReceiver.accept(message));
        registrar.playToClient(Payloads.IndustryChange.TYPE, Payloads.IndustryChange.CODEC, (message, context) -> clientReceiver.accept(message));
        registrar.playToClient(Payloads.DistrictChange.TYPE, Payloads.DistrictChange.CODEC, (message, context) -> clientReceiver.accept(message));
        registrar.playToServer(Payloads.PaintDistrict.TYPE, Payloads.PaintDistrict.CODEC, GameEvents::handlePaintDistrict);
        registrar.playToServer(Payloads.SetDistrict.TYPE, Payloads.SetDistrict.CODEC, GameEvents::handleDistrict);
        registrar.playToServer(Payloads.RemoveDistrict.TYPE, Payloads.RemoveDistrict.CODEC, GameEvents::handleRemoveDistrict);
        registrar.playToServer(Payloads.SetStation.TYPE, Payloads.SetStation.CODEC, GameEvents::handleStation);
        registrar.playToServer(Payloads.AddLine.TYPE, Payloads.AddLine.CODEC, GameEvents::handleAddLine);
        registrar.playToServer(Payloads.RemoveLine.TYPE, Payloads.RemoveLine.CODEC, GameEvents::handleRemoveLine);
        registrar.playToServer(Payloads.SetTax.TYPE, Payloads.SetTax.CODEC, GameEvents::handleTax);
        registrar.playToServer(Payloads.BuyLand.TYPE, Payloads.BuyLand.CODEC, GameEvents::handleLand);
        registrar.playToServer(Payloads.Bank.TYPE, Payloads.Bank.CODEC, GameEvents::handleBank);
        registrar.playToServer(Payloads.Paint.TYPE, Payloads.Paint.CODEC, GameEvents::handlePaint);
        registrar.playToServer(Payloads.Place.TYPE, Payloads.Place.CODEC, GameEvents::handlePlace);
        registrar.playToServer(Payloads.Wire.TYPE, Payloads.Wire.CODEC, GameEvents::handleWire);
        registrar.playToServer(Payloads.Pipe.TYPE, Payloads.Pipe.CODEC, GameEvents::handlePipe);
        registrar.playToServer(Payloads.SetPlan.TYPE, Payloads.SetPlan.CODEC, GameEvents::handlePlan);
        registrar.playToServer(Payloads.Clear.TYPE, Payloads.Clear.CODEC, GameEvents::handleClear);
        registrar.playToServer(Payloads.PlaceRoundabout.TYPE, Payloads.PlaceRoundabout.CODEC, GameEvents::handleRoundabout);
        registrar.playToServer(Payloads.Build.TYPE, Payloads.Build.CODEC, GameEvents::handleBuild);
        registrar.playToServer(Payloads.PlaceInterchange.TYPE, Payloads.PlaceInterchange.CODEC, GameEvents::handleInterchange);
        registrar.playToServer(Payloads.Cross.TYPE, Payloads.Cross.CODEC, GameEvents::handleCross);
        registrar.playToServer(Payloads.Upgrade.TYPE, Payloads.Upgrade.CODEC, GameEvents::handleUpgrade);
        registrar.playToServer(Payloads.Demolish.TYPE, Payloads.Demolish.CODEC, GameEvents::handleDemolish);
        registrar.playToServer(Payloads.SetSpeed.TYPE, Payloads.SetSpeed.CODEC, GameEvents::handleSpeed);
    }
}
