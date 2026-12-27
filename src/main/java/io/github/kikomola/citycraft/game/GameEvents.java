package io.github.kikomola.citycraft.game;

import java.util.function.Predicate;

import io.github.kikomola.citycraft.CityCraft;
import io.github.kikomola.citycraft.core.BusLine;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.network.Payloads;
import io.github.kikomola.citycraft.world.CityChunkGenerator;
import io.github.kikomola.citycraft.world.CityWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Conecta la ciudad con el ciclo de vida del servidor y con las ordenes de quien la gobierna. */
@EventBusSubscriber(modid = CityCraft.MOD_ID)
public final class GameEvents {
    private GameEvents() {
    }

    /** Aparecer donde empieza la camara, sin la busqueda de spawn de vanilla. */
    @SubscribeEvent
    static void onCreateSpawn(LevelEvent.CreateSpawnPosition event) {
        if (event.getLevel() instanceof ServerLevel level
                && level.getChunkSource().getGenerator() instanceof CityChunkGenerator generator) {
            Terrain terrain = generator.terrain();
            int start = terrain.start();
            double x = Grid.center(Grid.cellX(start));
            double z = Grid.center(Grid.cellZ(start));
            event.getSettings().setSpawn(BlockPos.containing(x, terrain.standY(x, z), z), 0);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        CityGame game = CityGame.get(server);
        if (game == null) {
            return;
        }
        // Evita que vanilla avise de "ajustes experimentales" cada vez que se carga la partida.
        if (server.getWorldData() instanceof PrimaryLevelData data) {
            data.withConfirmedWarning(true);
        }
        if (game.isFresh()) {
            server.getGameRules().assignFrom(CityWorld.gameRules(), server);
        }
    }

    @SubscribeEvent
    static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && CityGame.get(player.server) instanceof CityGame game) {
            player.setGameMode(GameType.SPECTATOR);
            PacketDistributor.sendToPlayer(player, new Payloads.Welcome(game.setup(), game.city(), game.speed()));
        }
    }

    /** Con el menu de pausa de Minecraft abierto el servidor no da ticks, asi que la ciudad tambien espera. */
    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        CityGame game = CityGame.get(event.getServer());
        if (game == null) {
            return;
        }
        City before = game.city();
        if (game.tick()) {
            tell(before, game, false);
        }
    }

    public static void handleSpeed(Payloads.SetSpeed message, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && CityGame.get(player.server) instanceof CityGame game
                && game.setSpeed(message.speed())) {
            pulse(game);
        }
    }

    public static void handleBuild(Payloads.Build message, IPayloadContext context) {
        change(context, game -> game.build(message.order()));
    }

    public static void handleInterchange(Payloads.PlaceInterchange message, IPayloadContext context) {
        change(context, game -> game.interchange(message.kind(), message.x(), message.z(), message.turn()));
    }

    public static void handleCross(Payloads.Cross message, IPayloadContext context) {
        change(context, game -> game.cross(message.crossing()));
    }

    public static void handleUpgrade(Payloads.Upgrade message, IPayloadContext context) {
        change(context, game -> game.upgrade(message.order()));
    }

    public static void handleRoundabout(Payloads.PlaceRoundabout message, IPayloadContext context) {
        change(context, game -> game.roundabout(message.kind(), message.x(), message.z()));
    }

    public static void handleDemolish(Payloads.Demolish message, IPayloadContext context) {
        change(context, game -> game.demolish(message.road()));
    }

    public static void handlePlace(Payloads.Place message, IPayloadContext context) {
        change(context, game -> game.place(message.kind(), message.x(), message.z(), Math.floorMod(message.facing(), 4)));
    }

    public static void handleWire(Payloads.Wire message, IPayloadContext context) {
        change(context, game -> game.wire(message.from(), message.to()));
    }

    public static void handlePipe(Payloads.Pipe message, IPayloadContext context) {
        change(context, game -> game.pipe(message.from(), message.to()));
    }

    public static void handleTax(Payloads.SetTax message, IPayloadContext context) {
        change(context, game -> game.tax(message.group(), message.percent()));
    }

    public static void handleLand(Payloads.BuyLand message, IPayloadContext context) {
        change(context, game -> game.buy(message.parcel()));
    }

    public static void handleBank(Payloads.Bank message, IPayloadContext context) {
        change(context, game -> game.bank(message.loan().orElse(null)));
    }

    public static void handleTransitWork(Payloads.TransitWork message, IPayloadContext context) {
        change(context, game -> game.transitWork(message.what(), message.cells()));
    }

    public static void handleFare(Payloads.SetFare message, IPayloadContext context) {
        change(context, game -> game.fare(message.mode(), message.fare()));
    }

    public static void handleChangeLine(Payloads.ChangeLine message, IPayloadContext context) {
        change(context, game -> game.changeLine(message.mode(), message.index(), message.name(), message.color(), message.buses()));
    }

    public static void handleAddLine(Payloads.AddLine message, IPayloadContext context) {
        change(context, game -> game.addLine(new BusLine(message.stops())));
    }

    public static void handleStation(Payloads.SetStation message, IPayloadContext context) {
        change(context, game -> message.what() == Payloads.SetStation.NONE ? game.removeStation(message.node())
                : game.addStation(message.node(), message.what() == Payloads.SetStation.END));
    }

    public static void handleRemoveLine(Payloads.RemoveLine message, IPayloadContext context) {
        change(context, game -> game.removeLine(message.index()));
    }

    public static void handlePaint(Payloads.Paint message, IPayloadContext context) {
        change(context, game -> game.paint(message.zone().orElse(null), message.from(), message.to()));
    }

    public static void handlePaintDistrict(Payloads.PaintDistrict message, IPayloadContext context) {
        change(context, game -> game.paintDistrict(message.id(), message.from(), message.to()));
    }

    public static void handleDistrict(Payloads.SetDistrict message, IPayloadContext context) {
        change(context, game -> game.setDistrict(message.id(), message.district()));
    }

    public static void handleRemoveDistrict(Payloads.RemoveDistrict message, IPayloadContext context) {
        change(context, game -> game.removeDistrict(message.id()));
    }

    public static void handlePlan(Payloads.SetPlan message, IPayloadContext context) {
        change(context, game -> game.plan(message.good(), message.amount()));
    }

    public static void handleClear(Payloads.Clear message, IPayloadContext context) {
        change(context, game -> game.clear(message.cell()));
    }

    /** Hace una obra y, si se ha podido, lo cuenta. */
    private static void change(IPayloadContext context, Predicate<CityGame> work) {
        if (context.player() instanceof ServerPlayer player && CityGame.get(player.server) instanceof CityGame game) {
            City before = game.city();
            if (work.test(game)) {
                tell(before, game, true);
            }
        }
    }

    /** Manda solo lo que ha cambiado. */
    private static void tell(City before, CityGame game, boolean ordered) {
        City now = game.city();
        if (before.roads() != now.roads()) {
            PacketDistributor.sendToAllPlayers(new Payloads.RoadChange(before.roads().patchTo(now.roads())));
        }
        if (before.zones() != now.zones()) {
            PacketDistributor.sendToAllPlayers(new Payloads.ZoneChange(before.zones().patchTo(now.zones())));
        }
        if (before.districts() != now.districts()) {
            PacketDistributor.sendToAllPlayers(new Payloads.DistrictChange(before.districts().patchTo(now.districts()), now.districts().all()));
        }
        if (before.utilities() != now.utilities()) {
            PacketDistributor.sendToAllPlayers(new Payloads.UtilityChange(before.utilities().patchTo(now.utilities()), ordered));
        }
        if (!before.stations().equals(now.stations())) {
            PacketDistributor.sendToAllPlayers(new Payloads.StationChange(now.stations()));
        }
        if (before.lines() != now.lines()) {
            PacketDistributor.sendToAllPlayers(new Payloads.LineChange(now.lines()));
        }
        if (!before.transit().equals(now.transit())) {
            PacketDistributor.sendToAllPlayers(new Payloads.TransitChange(now.transit()));
        }
        if (!before.industry().equals(now.industry())) {
            PacketDistributor.sendToAllPlayers(new Payloads.IndustryChange(now.industry()));
        }
        if (before.studies() != now.studies() || !before.fires().equals(now.fires()) || !before.fill().equals(now.fill())) {
            PacketDistributor.sendToAllPlayers(new Payloads.SlowChange(now.fill(), now.studies(), now.fires()));
        }
        pulse(game);
    }

    private static void pulse(CityGame game) {
        PacketDistributor.sendToAllPlayers(new Payloads.Pulse(game.city().step(), game.city().money(), game.city().population(), game.city().budget(), game.city().jam(), game.speed()));
    }
}
