package io.github.kikomola.citycraft.client;

import java.io.IOException;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import org.joml.Matrix4f;

import io.github.kikomola.citycraft.CityCraft;
import io.github.kikomola.citycraft.client.screen.CityScreen;
import io.github.kikomola.citycraft.client.screen.TitleButtons;
import net.minecraft.Util;
import io.github.kikomola.citycraft.core.Service;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ToastAddEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.level.ChunkEvent;

/** Engancha la ciudad al bucle del cliente. */
@EventBusSubscriber(modid = CityCraft.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    /** Lo que elige cada jugador, para que se guarde en su equipo. */
    public static final ModConfigSpec OPTIONS = SunOptions.SPEC;
    private static long lastFrame;

    private ClientEvents() {
    }

    public static void register(IEventBus modEventBus) {
        CityCraft.clientReceiver = ClientCity::receive;
        modEventBus.addListener((RegisterDimensionSpecialEffectsEvent event) -> event.register(CityCraft.id("city"), new CityEffects()));
        modEventBus.addListener((RegisterShadersEvent event) -> {
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(), CityCraft.id("sun"), DefaultVertexFormat.POSITION), loaded -> SunLight.shader = loaded);
            } catch (IOException e) {
                CityCraft.LOGGER.error("Sin sombras: no se puede cargar su sombreador", e);
            }
        });
    }

    /** Sin nubes ni cielo, que taparian la ciudad vista desde arriba. */
    private static final class CityEffects extends DimensionSpecialEffects {
        private static final Vec3 HAZE = new Vec3(0.60, 0.73, 0.84);

        CityEffects() {
            super(Float.NaN, true, SkyType.NONE, false, false);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
            return HAZE;
        }

        @Override
        public boolean isFoggyAt(int x, int y) {
            return false;
        }
    }

    @SubscribeEvent
    static void onTitleScreen(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof TitleScreen title) {
            TitleButtons.add(event, title);
        }
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (ClientCity.current() != null && mc.player != null && mc.screen == null && mc.getOverlay() == null) {
            mc.setScreen(new CityScreen());
        }
    }

    /** "Muevete con WASD": aqui no se anda, asi que ese aviso no se quitaria nunca, y tapa los botones de arriba. */
    @SubscribeEvent
    static void onToast(ToastAddEvent event) {
        if (ClientCity.current() != null && event.getToast() instanceof TutorialToast) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void beforeTick(ClientTickEvent.Pre event) {
        if (ClientCity.current() != null) {
            if (Minecraft.getInstance().level != null && !Minecraft.getInstance().isPaused()) {
                ClientCity.current().sites().tick();
                ClientCity.current().scenery().tick(Minecraft.getInstance().level);
                ClientCity.current().people().tick(Minecraft.getInstance().level);
                ClientCity.current().sounds().tick();
            }
        }
    }

    /** Los bloques los dibuja {@link BlockLand}, vengan o no del servidor. Los que manda se vacian, para que no salgan dos veces. */
    @SubscribeEvent
    static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ClientLevel level && level.effects() instanceof CityEffects && event.getChunk() instanceof LevelChunk chunk) {
            Registry<Biome> biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
            LevelChunkSection[] sections = chunk.getSections();
            for (int i = 0; i < sections.length; i++) {
                if (!sections[i].hasOnlyAir()) {
                    sections[i] = new LevelChunkSection(biomes);
                }
            }
        }
    }

    /** De cerca no hay nada pegado a la camara, y de lejos se ve mucho mas que la distancia de renderizado. */
    private static final float NEAR = 1;
    private static final float FAR = 3_000;

    /** Cambia hasta donde se dibuja en este fotograma. La matriz es la misma que usa Minecraft despues para todo lo demas. */
    private static void reach(Matrix4f projection) {
        projection.m22((FAR + NEAR) / (NEAR - FAR)).m32(2 * FAR * NEAR / (NEAR - FAR));
        RenderSystem.setProjectionMatrix(projection, RenderSystem.getVertexSorting());
    }

    /** Un espectador ve a los demas jugadores, y aqui no pintan nada. */
    @SubscribeEvent
    static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (ClientCity.current() != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientCity.clear();
    }

    /** La posicion se fija en cada fotograma, no en cada tick, para que el desplazamiento sea fluido. */
    @SubscribeEvent
    static void onFrame(RenderFrameEvent.Pre event) {
        long now = Util.getMillis();
        double seconds = Math.min(0.1, (now - lastFrame) / 1000.0);
        lastFrame = now;
        ClientCity city = ClientCity.current();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (city == null || player == null) {
            return;
        }
        city.read();
        if (!mc.isPaused()) {
            city.camera().update(seconds);
        }
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        Vec3 eye = city.camera().position();
        player.setDeltaMovement(Vec3.ZERO);
        player.moveTo(eye.x, eye.y - player.getEyeHeight(), eye.z, city.camera().yaw(), city.camera().pitch());
        player.setOldPosAndRot();
        player.yHeadRot = player.yHeadRotO = city.camera().yaw();
    }

    @SubscribeEvent
    static void onFov(ViewportEvent.ComputeFov event) {
        if (ClientCity.current() != null) {
            event.setFOV(CityCamera.FOV);
        }
    }

    /** La niebla de vanilla difumina el borde de lo cargado, pero aqui detras sigue el paisaje. */
    @SubscribeEvent
    static void onFog(ViewportEvent.RenderFog event) {
        if (ClientCity.current() != null) {
            event.setNearPlaneDistance(4000);
            event.setFarPlaneDistance(5000);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onHud(RenderGuiEvent.Pre event) {
        if (ClientCity.current() != null) {
            event.setCanceled(true); // sin mira, barra de objetos ni corazones
        }
    }

    @SubscribeEvent
    static void onRenderLevel(RenderLevelStageEvent event) {
        ClientCity city = ClientCity.current();
        if (city == null) {
            return;
        }
        Vec3 eye = event.getCamera().getPosition();
        if (city.landTool().isOpen()) {
            // Desde tan arriba no hace falta un solo bloque: con la malla sencilla se ve igual y no cuesta nada.
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
                reach(event.getProjectionMatrix());
                city.farLand().draw(eye, event.getModelViewMatrix(), event.getProjectionMatrix(), true);
            } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
                city.landTool().draw(eye, event.getModelViewMatrix(), event.getProjectionMatrix());
            }
            return;
        }
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            reach(event.getProjectionMatrix());
            city.blocks().prepare(eye, event.getModelViewMatrix(), event.getProjectionMatrix());
            city.farLand().draw(eye, event.getModelViewMatrix(), event.getProjectionMatrix(), false);
            city.blocks().drawSolid(eye, event.getModelViewMatrix(), event.getProjectionMatrix());
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            city.marks().draw(eye, event.getModelViewMatrix(), event.getProjectionMatrix());
            city.scenery().draw(eye, event.getModelViewMatrix(), event.getProjectionMatrix());
            city.people().draw(eye, event.getPartialTick().getGameTimeDeltaPartialTick(false));
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            city.blocks().drawClear(eye, event.getModelViewMatrix(), event.getProjectionMatrix());
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            // Antes que las vistas y las herramientas, que se tienen que leer igual de noche.
            city.sun().draw(eye, event.getModelViewMatrix(), event.getProjectionMatrix());
            if (city.showsDeposits()) {
                city.heat(View.RESOURCES, null).draw(eye, event.getModelViewMatrix(), event.getProjectionMatrix());
            }
            if (city.tool() == Tool.POWER || city.tool() == Tool.WATER || city.tool() == Tool.ZONES) {
                city.scenery().drawLayer(city.tool(), eye, event.getModelViewMatrix(), event.getProjectionMatrix());
            }
            View view = city.view();
            boolean busy = city.tool() == Tool.POWER || city.tool() == Tool.WATER || city.tool() == Tool.ZONES;
            Service only = null;
            if (city.tool() == Tool.SERVICES) {
                only = city.utilityTool().mode().building.service; // el del edificio que se va a poner
                view = only == null ? null : View.of(only); // una maravilla no es de ninguna vista
            }
            if (view == View.TRAFFIC && !busy) {
                city.people().drawLayer(eye, event.getModelViewMatrix(), event.getProjectionMatrix());
            } else if (view != null && view.tool != null && !busy) {
                city.scenery().drawLayer(view.tool, eye, event.getModelViewMatrix(), event.getProjectionMatrix());
            } else if (view != null && view != View.UNDERGROUND && view != View.TRANSIT && !busy) {
                city.heat(view, only).draw(eye, event.getModelViewMatrix(), event.getProjectionMatrix());
            }
            if (city.showsUnderground()) {
                Underground.draw(city, eye, event.getModelViewMatrix(), event.getProjectionMatrix());
            }
            if (city.tool() == Tool.ROADS && city.roadTool().page() == RoadTool.Page.JUNCTIONS) {
                JunctionLines.draw(city, eye, event.getModelViewMatrix(), event.getProjectionMatrix());
            }
            // Con la escena completa, agua incluida en cualquier calidad de graficos.
            RenderSystem.getModelViewStack().pushMatrix().mul(event.getModelViewMatrix());
            RenderSystem.applyModelViewMatrix();
            if (city.sun().lights()) {
                city.people().drawLights(eye, city.sun().night());
            }
            CityRenderer.border(city, eye);
            CityRenderer.tool(city, eye);
            RenderSystem.getModelViewStack().popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }
}
