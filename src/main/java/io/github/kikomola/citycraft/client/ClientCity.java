package io.github.kikomola.citycraft.client;

import java.util.HashSet;
import java.util.Set;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.CitySetup;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.core.Speed;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lo que sabe este cliente de la ciudad en la que esta. Solo pide cosas al servidor y dibuja lo que le cuenta. */
public final class ClientCity {
    @Nullable
    private static ClientCity current;

    private final CitySetup setup;
    private final Terrain terrain;
    private final CityCamera camera;
    private final FarLand farLand;
    private final RoadMarks marks;
    private final CityWorks works;
    private final RoadTool roadTool;
    private City city;
    private Landscape landscape;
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
        landscape = new Landscape(terrain, city.roads());
        camera = new CityCamera(landscape);
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            camera.restore(player.getEyePosition(), player.getYRot(), player.getXRot());
        }
        farLand = new FarLand(this);
        marks = new RoadMarks(this);
        works = new CityWorks(this);
        roadTool = new RoadTool(this);
        // Los chunks que ya hubieran llegado estan sin vestir.
        city.roads().roads().forEach(road -> works.rebuild(Landscape.regions(road)));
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
            current.city = new City(pulse.step(), pulse.money(), pulse.population(), current.city.roads());
            current.speed = pulse.speed();
        } else if (message instanceof Payloads.RoadChange change && current != null) {
            current.change(change.patch());
        }
    }

    static void clear() {
        if (current != null) {
            current.farLand.close();
            current.marks.close();
            current = null;
        }
    }

    /** Pone al dia todo lo que se dibuja alrededor de los tramos que cambian. */
    private void change(RoadNetwork.Patch patch) {
        RoadNetwork before = city.roads();
        RoadNetwork now = before.apply(patch);
        city = new City(city.step(), city.money(), city.population(), now);
        landscape = new Landscape(terrain, now);
        camera.setLandscape(landscape);
        Set<Long> regions = new HashSet<>();
        before.changed(now).forEach(road -> regions.addAll(Landscape.regions(road)));
        works.rebuild(regions);
        farLand.rebuild(regions);
        marks.rebuild(regions);
        boolean demolished = !patch.removed().isEmpty();
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                demolished ? SoundEvents.DEEPSLATE_TILES_BREAK : SoundEvents.DEEPSLATE_TILES_PLACE, 0.8F, 0.6F));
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

    /** El terreno con todo lo construido. */
    public Landscape landscape() {
        return landscape;
    }

    FarLand farLand() {
        return farLand;
    }

    RoadMarks marks() {
        return marks;
    }

    CityWorks works() {
        return works;
    }

    public RoadTool roadTool() {
        return roadTool;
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
        roadTool.cancel();
        tool = tool == wanted ? null : wanted;
    }

    public void dropTool() {
        roadTool.cancel();
        tool = null;
    }

    public boolean showHelp() {
        return showHelp;
    }

    public void toggleHelp() {
        showHelp = !showHelp;
    }
}
