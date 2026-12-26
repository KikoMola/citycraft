package io.github.kikomola.citycraft.world;

import java.util.Map;

import io.github.kikomola.citycraft.core.Landscape;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;

/** El mapa con las obras puestas. El mundo del servidor no las lleva: cada cliente saca de aqui los bloques que dibuja. */
public final class CityBuilder {
    /** Hasta donde se construye, desde el fondo del mundo. */
    public static final int HEIGHT = Canvas.HEIGHT;

    private CityBuilder() {
    }

    /** Los bloques de un chunk, por capas de abajo arriba y dentro de cada una por filas. No toca el mundo: vale en cualquier hilo. */
    public static BlockState[] blocks(Landscape landscape, Map<Integer, Rise.Stage> rising, int chunkX, int chunkZ) {
        Canvas.InMemory canvas = new Canvas.InMemory(new ChunkPos(chunkX, chunkZ));
        new TerrainPainter(landscape, rising).paint(canvas);
        return canvas.blocks;
    }
}
