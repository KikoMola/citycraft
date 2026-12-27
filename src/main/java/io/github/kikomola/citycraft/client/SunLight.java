package io.github.kikomola.citycraft.client;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import javax.annotation.Nullable;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.Calendar;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.Parcels;
import io.github.kikomola.citycraft.core.Speed;
import io.github.kikomola.citycraft.core.Sun;
import io.github.kikomola.citycraft.core.Zone;
import io.github.kikomola.citycraft.world.CitySurvey;
import io.github.kikomola.citycraft.world.Rise;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;

/**
 * El sol, las sombras y las luces de la noche. No toca como dibuja Minecraft: cuando la escena esta hecha, un repaso oscurece
 * o tine cada pixel segun donde este en el mundo. Asi vale igual para los bloques, los coches y lo que queda lejos.
 */
public final class SunLight implements AutoCloseable {
    /** Lo que se ve alrededor del terreno de la ciudad y tambien lleva sombras, en bloques. */
    private static final int MARGIN = 64;

    /** El primer bloque de lo que se alumbra, y lo que mide: el cuadrado en el que cabe todo el terreno de la ciudad. */
    private final int fromX;
    private final int fromZ;
    private final int side;
    /** Los chunks de cada lado. */
    private final int row;
    /** Los grados que tiene que moverse el sol para rehacer las sombras. */
    private static final double STEP = 0.4;
    /** Hasta donde alumbra una farola, en bloques. */
    private static final int GLOW = 13;
    /** Lo que dura un dia para el sol, en segundos: aunque la ciudad vaya mas deprisa, el no, que seria un parpadeo. */
    private static final double DAY = (double) Calendar.STEPS_PER_DAY / 20;

    @Nullable
    static ShaderInstance shader;

    private final ClientCity city;
    private final float[] heights;
    private final Map<Integer, CitySurvey> surveys = new HashMap<>();
    private final Set<Integer> dirty = new HashSet<>();
    @Nullable
    private CompletableFuture<Map<Integer, CitySurvey>> surveying;
    @Nullable
    private CompletableFuture<Void> shading;
    private boolean stale = true;
    private double shadedDirection = Double.NaN;
    private double shadedHeight;
    private double askedDirection;
    private double askedHeight;

    private int shadeTexture = -1;
    private int glowTexture = -1;
    @Nullable
    private RenderTarget near;
    @Nullable
    private RenderTarget far;
    @Nullable
    private TiledMesh windows;
    private final FloatBuffer pixels;
    private final IntBuffer glow;

    /** La hora que marca el sol cuando se mueve, de 0 a 24. */
    private double hour;
    private long lastFrame = Util.getMillis();
    private Sun sun = Sun.at(SunOptions.AZIMUTH, SunOptions.HEIGHT);

    SunLight(ClientCity city) {
        this.city = city;
        int[] least = {Grid.TO, Grid.TO};
        int[] most = {Grid.FROM, Grid.FROM};
        for (int parcel = 0; parcel < Parcels.COUNT; parcel++) {
            if (city.city().parcels().owns(parcel)) {
                int[] at = {Parcels.cellX(parcel) * Grid.CELL, Parcels.cellZ(parcel) * Grid.CELL};
                for (int i = 0; i < 2; i++) {
                    least[i] = Math.min(least[i], Math.max(Grid.FROM, at[i] - MARGIN));
                    most[i] = Math.max(most[i], Math.min(Grid.TO, at[i] + Parcels.SIDE * Grid.CELL + MARGIN));
                }
            }
        }
        side = Math.max(most[0] - least[0], most[1] - least[1]);
        fromX = Math.min(least[0], Grid.TO - side);
        fromZ = Math.min(least[1], Grid.TO - side);
        row = side / 16;
        heights = new float[side * side];
        pixels = BufferUtils.createFloatBuffer(side * side * 2);
        glow = BufferUtils.createIntBuffer(side * side);
        hour = cityHour();
        for (int chunk = 0; chunk < row * row; chunk++) {
            dirty.add(chunk);
        }
    }

    /** La hora de la ciudad. Los pasos llegan cada dos segundos, asi que va a saltos: el sol la sigue poco a poco. */
    double cityHour() {
        return Calendar.dayProgress(city.city().step()) * 24;
    }

    /** La hora que marca el sol. */
    public double hour() {
        return hour;
    }

    /** Cuanto de noche es, de 0 a 1. */
    float night() {
        return sun.night();
    }

    boolean lights() {
        return SunOptions.LIGHTS.get() && sun.night() > 0.02;
    }

    /** Hasta donde llega lo mas alto de una columna del mapa, o 0 si aun no se sabe. */
    float top(int x, int z) {
        return x < fromX || z < fromZ || x >= fromX + side || z >= fromZ + side ? 0 : heights[(z - fromZ) * side + x - fromX];
    }

    void rebuild(Collection<Long> regions) {
        for (long region : regions) {
            int x = Landscape.regionX(region) - fromX / 16;
            int z = Landscape.regionZ(region) - fromZ / 16;
            if (x >= 0 && z >= 0 && x < row && z < row) {
                dirty.add(z * row + x);
            }
        }
    }

    // --- El calculo, en otro hilo ---

    private void work() {
        if (surveying != null && surveying.isDone()) {
            if (!surveying.isCompletedExceptionally()) {
                Map<Integer, CitySurvey> fresh = surveying.join();
                fresh.forEach((chunk, survey) -> {
                    surveys.put(chunk, survey);
                    for (int line = 0; line < 16; line++) {
                        System.arraycopy(survey.heights(), line * 16, heights, (chunk / row * 16 + line) * side + chunk % row * 16, 16);
                    }
                });
                stale = true;
                city.scenery().refresh(); // los edificios se colorean por el tejado, y ya se sabe donde queda
                uploadGlow();
                if (windows != null) {
                    windows.rebuild(fresh.keySet().stream().map(chunk -> (long) (fromX / 16 + chunk % row) << 32 | fromZ / 16 + chunk / row & 0xFFFFFFFFL).toList());
                }
            }
            surveying = null;
        }
        if (surveying == null && !dirty.isEmpty()) {
            List<Integer> chunks = List.copyOf(dirty);
            dirty.clear();
            Landscape landscape = city.landscape();
            Map<Integer, Rise.Stage> rising = city.sites().stages();
            surveying = CompletableFuture.supplyAsync(() -> {
                Map<Integer, CitySurvey> fresh = new HashMap<>();
                chunks.forEach(chunk -> fresh.put(chunk, CitySurvey.of(landscape, rising, fromX / 16 + chunk % row, fromZ / 16 + chunk / row)));
                return fresh;
            }, Util.backgroundExecutor());
        }
        if (shading != null && shading.isDone()) {
            uploadShade();
            shadedDirection = askedDirection;
            shadedHeight = askedHeight;
            shading = null;
        }
        double direction = Math.toDegrees(Math.atan2(sun.x(), -sun.z()));
        double height = Math.toDegrees(Math.asin(sun.y()));
        double turned = Math.abs(Math.IEEEremainder(direction - shadedDirection, 360));
        if (shading == null && SunOptions.SHADOWS.get() && (stale || Double.isNaN(shadedDirection) || turned > STEP || Math.abs(height - shadedHeight) > STEP)) {
            stale = false;
            askedDirection = direction;
            askedHeight = height;
            Sun now = sun;
            float[] copy = heights.clone();
            shading = CompletableFuture.runAsync(() -> {
                float[] shade = now.shade(copy, side);
                pixels.clear();
                for (int i = 0; i < shade.length; i++) {
                    pixels.put(shade[i]).put(copy[i]);
                }
                pixels.flip();
            }, Util.backgroundExecutor());
        }
    }

    private int texture(int format, int layout, int type) {
        int id = TextureUtil.generateTextureId();
        GlStateManager._bindTexture(id);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GlStateManager._texImage2D(GL11.GL_TEXTURE_2D, 0, format, side, side, 0, layout, type, null);
        return id;
    }

    /** Lo que haya dejado puesto Minecraft al subir sus texturas estropearia estas. */
    private static void straight() {
        GlStateManager._pixelStore(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_ALIGNMENT, 4);
    }

    private void uploadShade() {
        if (shadeTexture < 0) {
            shadeTexture = texture(GL30.GL_RG16F, GL30.GL_RG, GL11.GL_FLOAT);
        }
        GlStateManager._bindTexture(shadeTexture);
        straight();
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, side, side, GL30.GL_RG, GL11.GL_FLOAT, pixels);
    }

    /** Un cerco de luz alrededor de cada farola. Donde se juntan dos, manda la mas cercana. */
    private void uploadGlow() {
        if (glowTexture < 0) {
            glowTexture = texture(GL11.GL_RGBA8, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE);
        }
        float[] power = new float[side * side];
        int[] colors = new int[side * side];
        for (CitySurvey survey : surveys.values()) {
            for (CitySurvey.Lamp lamp : survey.lamps()) {
                int lampX = lamp.x() - fromX;
                int lampZ = lamp.z() - fromZ;
                for (int x = Math.max(0, lampX - GLOW); x <= Math.min(side - 1, lampX + GLOW); x++) {
                    for (int z = Math.max(0, lampZ - GLOW); z <= Math.min(side - 1, lampZ + GLOW); z++) {
                        float near = 1 - (float) Math.hypot(x - lampX, z - lampZ) / GLOW;
                        int index = z * side + x;
                        if (near > power[index]) {
                            power[index] = near;
                            float strong = near * near * (3 - 2 * near);
                            colors[index] = Math.min(255, lamp.y() * 255 / 160) << 24 | (int) (110 * strong) << 16 | (int) (190 * strong) << 8 | (int) (255 * strong);
                        }
                    }
                }
            }
        }
        glow.clear();
        glow.put(colors).flip();
        GlStateManager._bindTexture(glowTexture);
        straight();
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, side, side, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, glow);
    }

    // --- En cada fotograma ---

    private void move() {
        long now = Util.getMillis();
        double seconds = Math.min(0.1, (now - lastFrame) / 1000.0);
        lastFrame = now;
        if (!SunOptions.MOVES.get()) {
            hour = cityHour();
            sun = Sun.at(SunOptions.DIRECTION.get(), SunOptions.ELEVATION.get());
            return;
        }
        if (city.speed() != Speed.PAUSED && !Minecraft.getInstance().isPaused()) {
            hour += seconds / DAY * 24;
        }
        if (city.speed() == Speed.NORMAL || city.speed() == Speed.PAUSED) {
            // Se va poniendo en hora sin saltos.
            hour += Math.IEEEremainder(cityHour() + 0.8 - hour, 24) * Math.min(1, seconds * 0.6);
        }
        hour = (hour % 24 + 24) % 24;
        sun = Sun.atHour(hour);
    }

    /** Guarda la profundidad de lo lejano, que se borra antes de dibujar los bloques. */
    void keepFar() {
        far = copy(far);
    }

    private static RenderTarget copy(@Nullable RenderTarget old) {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        RenderTarget target = old;
        if (target == null || target.width != main.width || target.height != main.height) {
            if (target != null) {
                target.destroyBuffers();
            }
            target = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            if (main.isStencilEnabled()) {
                target.enableStencil();
            }
        }
        target.copyDepthFrom(main);
        main.bindWrite(false);
        return target;
    }

    /** Alumbra lo que se ha dibujado hasta ahora. */
    void draw(Vec3 eye, Matrix4f modelView, Matrix4f projection) {
        move();
        work();
        if (shader == null || shadeTexture < 0 || glowTexture < 0 || far == null) {
            return; // aun no hay sombras calculadas: se ve como siempre
        }
        near = copy(near);
        shader.setSampler("Near", near.getDepthTextureId());
        shader.setSampler("Far", far.getDepthTextureId());
        shader.setSampler("Shade", shadeTexture);
        shader.setSampler("Glow", glowTexture);
        shader.safeGetUniform("Inverse").set(new Matrix4f(projection).mul(modelView).invert());
        shader.safeGetUniform("Eye").set((float) eye.x, (float) eye.y, (float) eye.z);
        shader.safeGetUniform("Toward").set((float) sun.x(), (float) sun.y(), (float) sun.z());
        shader.safeGetUniform("Direct").set(sun.direct()[0], sun.direct()[1], sun.direct()[2]);
        shader.safeGetUniform("Ambient").set(sun.ambient()[0], sun.ambient()[1], sun.ambient()[2]);
        shader.safeGetUniform("Texel").set(1F / near.width, 1F / near.height);
        shader.safeGetUniform("Side").set((float) side);
        shader.safeGetUniform("Corner").set((float) fromX, (float) fromZ);
        shader.safeGetUniform("Shadows").set(SunOptions.SHADOWS.get() ? 1F : 0F);
        shader.safeGetUniform("Lamps").set(lights() ? sun.night() : 0F);
        RenderSystem.setShader(() -> shader);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        // Dos veces lo que hay por lo que diga el sombreador: 0,5 no cambia nada, y se puede aclarar.
        RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.SRC_COLOR);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        out.addVertex(-1, -1, 0).addVertex(1, -1, 0).addVertex(1, 1, 0).addVertex(-1, 1, 0);
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();
        if (lights()) {
            if (windows == null) {
                windows = new TiledMesh(this::windows);
            }
            RenderSystem.setShaderColor(1, 1, 1, Math.min(1, sun.night() * 1.2F));
            windows.draw(new Matrix4f(modelView).scale(0.9995F).translate((float) -eye.x, (float) -eye.y, (float) -eye.z), projection);
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    // --- Las ventanas ---

    private static final int[] WARM = {0xFFD98A, 0xFFC76B, 0xFFE7B0, 0xFFF1D2, 0xE6EEFF};

    private void windows(BufferBuilder out, int tile) {
        if (tile == TiledMesh.OUTER) {
            return;
        }
        for (int cx = TiledMesh.tileX(tile) / 16; cx < (TiledMesh.tileX(tile) + TiledMesh.SIDE) / 16; cx++) {
            for (int cz = TiledMesh.tileZ(tile) / 16; cz < (TiledMesh.tileZ(tile) + TiledMesh.SIDE) / 16; cz++) {
                int x = cx - fromX / 16;
                int z = cz - fromZ / 16;
                CitySurvey survey = x < 0 || z < 0 || x >= row || z >= row ? null : surveys.get(z * row + x);
                if (survey != null) {
                    survey.windows().forEach(window -> window(out, window));
                }
            }
        }
    }

    /** Las ventanas de un mismo cuarto se encienden juntas; de noche, en una casa hay mas gente que en una fabrica. */
    private static void window(BufferBuilder out, CitySurvey.Window window) {
        Building building = window.building();
        int along = (window.side() % 2 == 0 ? window.x() - building.x() * Grid.CELL : window.z() - building.z() * Grid.CELL) / 3;
        int floor = (window.y() - building.level()) / 4;
        int room = Math.floorMod((building.key() * 31 + along * 7919 + floor * 104_729 + window.side() * 1_299_709) * 0x5BD1E995 >>> 11, 100);
        Zone zone = building.kind().zone;
        int lit = zone == null ? 55 : switch (zone.group) {
            case HOMES -> 58;
            case SHOPS -> 45;
            case INDUSTRY -> 25;
            case LEISURE -> 85; // de noche es cuando abren
            case CULTURE -> 30;
            case OFFICES -> 40;
        };
        if (room >= lit) {
            return;
        }
        int color = 0xF0000000 | WARM[room % WARM.length];
        float x = window.x();
        float y = window.y();
        float z = window.z();
        float gap = 0.02F;
        switch (window.side()) {
            case 0 -> face(out, x, y, z - gap, 1, 0, color);
            case 1 -> face(out, x + 1 + gap, y, z, 0, 1, color);
            case 2 -> face(out, x, y, z + 1 + gap, 1, 0, color);
            default -> face(out, x - gap, y, z, 0, 1, color);
        }
    }

    private static void face(BufferBuilder out, float x, float y, float z, int dx, int dz, int color) {
        out.addVertex(x, y, z).setColor(color).addVertex(x + dx, y, z + dz).setColor(color)
                .addVertex(x + dx, y + 1, z + dz).setColor(color).addVertex(x, y + 1, z).setColor(color);
    }

    @Override
    public void close() {
        for (int id : new int[] {shadeTexture, glowTexture}) {
            if (id >= 0) {
                TextureUtil.releaseTextureId(id);
            }
        }
        for (RenderTarget target : Arrays.asList(near, far)) {
            if (target != null) {
                target.destroyBuffers();
            }
        }
        if (windows != null) {
            windows.close();
        }
    }
}
