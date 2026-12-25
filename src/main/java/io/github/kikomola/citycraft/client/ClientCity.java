package io.github.kikomola.citycraft.client;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.CitySetup;
import io.github.kikomola.citycraft.core.Speed;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lo que sabe este cliente de la ciudad en la que esta. Solo pide cosas al servidor y dibuja lo que le cuenta. */
public final class ClientCity {
    @Nullable
    private static ClientCity current;

    private final CitySetup setup;
    private final Terrain terrain;
    private final CityCamera camera;
    private final FarLand farLand;
    private City city;
    private Speed speed;
    /** A que velocidad se vuelve al quitar la pausa. */
    private Speed pace = Speed.NORMAL;
    @Nullable
    private Tool tool;
    private boolean showHelp;

    private ClientCity(Payloads.Welcome welcome) {
        setup = welcome.setup();
        terrain = new Terrain(setup.map(), setup.seed());
        city = welcome.city();
        speed = welcome.speed();
        showHelp = city.step() == 0;
        camera = new CityCamera(terrain);
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            camera.restore(player.getEyePosition(), player.getYRot(), player.getXRot());
        }
        farLand = new FarLand(terrain);
    }

    @Nullable
    public static ClientCity current() {
        return current;
    }

    static void receive(CustomPacketPayload message) {
        if (message instanceof Payloads.Welcome welcome) {
            clear();
            current = new ClientCity(welcome);
        } else if (message instanceof Payloads.Pulse pulse && current != null) {
            current.city = new City(pulse.step(), pulse.money(), pulse.population());
            current.speed = pulse.speed();
        }
    }

    static void clear() {
        if (current != null) {
            current.farLand.close();
            current = null;
        }
    }

    public CitySetup setup() {
        return setup;
    }

    public Terrain terrain() {
        return terrain;
    }

    public CityCamera camera() {
        return camera;
    }

    FarLand farLand() {
        return farLand;
    }

    public City city() {
        return city;
    }

    public Speed speed() {
        return speed;
    }

    public void setSpeed(Speed wanted) {
        if (wanted != Speed.PAUSED) {
            pace = wanted;
        }
        PacketDistributor.sendToServer(new Payloads.SetSpeed(wanted));
    }

    public void togglePause() {
        setSpeed(speed == Speed.PAUSED ? pace : Speed.PAUSED);
    }

    @Nullable
    public Tool tool() {
        return tool;
    }

    /** Coge una herramienta, o la suelta si ya se tenia. */
    public void toggleTool(Tool wanted) {
        tool = tool == wanted ? null : wanted;
    }

    public void dropTool() {
        tool = null;
    }

    public boolean showHelp() {
        return showHelp;
    }

    public void toggleHelp() {
        showHelp = !showHelp;
    }
}
