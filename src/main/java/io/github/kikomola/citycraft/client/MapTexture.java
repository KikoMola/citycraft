package io.github.kikomola.citycraft.client;

import java.util.concurrent.atomic.AtomicInteger;

import com.mojang.blaze3d.platform.NativeImage;

import io.github.kikomola.citycraft.CityCraft;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.MapColors;
import io.github.kikomola.citycraft.core.Resource;
import io.github.kikomola.citycraft.core.Terrain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Imagen de un mapa visto desde arriba, con el norte arriba. */
public final class MapTexture implements AutoCloseable {
    private static final AtomicInteger NEXT_ID = new AtomicInteger();

    private final ResourceLocation location = CityCraft.id("map/" + NEXT_ID.getAndIncrement());
    private final int side;

    /** @param step bloques por pixel */
    public MapTexture(Terrain terrain, int step) {
        this(terrain, step, false);
    }

    /** @param deposits si se ensena tambien lo que hay para sacar */
    public MapTexture(Terrain terrain, int step, boolean deposits) {
        side = Grid.BLOCKS / step;
        NativeImage image = new NativeImage(side, side, false);
        for (int py = 0; py < side; py++) {
            for (int px = 0; px < side; px++) {
                int rgb = MapColors.shaded(terrain, Grid.FROM + px * step + step / 2, Grid.FROM + py * step + step / 2, step);
                if (deposits) {
                    int cellX = Grid.cell(Grid.FROM + px * step + step / 2);
                    int cellZ = Grid.cell(Grid.FROM + py * step + step / 2);
                    Resource resource = terrain.richest(cellX, cellZ);
                    if (resource != null) {
                        rgb = MapColors.blend((px + py) % 4 < 2 ? 0.8 : 0.45, rgb, resource.color);
                    }
                }
                image.setPixelRGBA(px, py, 0xFF000000 | (rgb & 0xFF) << 16 | rgb & 0xFF00 | rgb >> 16 & 0xFF);
            }
        }
        Minecraft.getInstance().getTextureManager().register(location, new DynamicTexture(image));
    }

    public void draw(GuiGraphics g, int x, int y, int size) {
        g.blit(location, x, y, size, size, 0, 0, side, side, side, side);
    }

    @Override
    public void close() {
        Minecraft.getInstance().getTextureManager().release(location);
    }
}
