package io.github.kikomola.citycraft.world;

import java.util.function.BiConsumer;

import io.github.kikomola.citycraft.core.Landscape;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** Pone las obras sobre el terreno. El mundo del servidor no las lleva: cada cliente las construye en su copia. */
public final class CityBuilder {
    private CityBuilder() {
    }

    /** Compara un chunk con lo que le toca. @param change recibe cada bloque que no es el que deberia, con el que va en su lugar */
    public static void build(Landscape landscape, LevelChunk chunk, BiConsumer<BlockPos, BlockState> change) {
        Canvas.InMemory canvas = new Canvas.InMemory(chunk.getPos());
        new TerrainPainter(landscape).paint(canvas);
        canvas.compare(chunk, change);
    }
}
