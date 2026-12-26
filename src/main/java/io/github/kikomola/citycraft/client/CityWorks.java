package io.github.kikomola.citycraft.client;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.world.CityBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.lighting.LightEngine;

/**
 * Construye la ciudad en el mundo de este cliente. El servidor manda el terreno virgen: cada chunk se viste al llegar y
 * se rehace cuando cambia algo cerca.
 */
final class CityWorks {
    private static final int CHUNKS_PER_TICK = 6;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private final ClientCity city;
    /** Chunks por rehacer. */
    private final Set<ChunkPos> pending = new LinkedHashSet<>();

    CityWorks(ClientCity city) {
        this.city = city;
    }

    /** Apunta los chunks que hay que rehacer, con las claves de {@link Landscape#regions}. */
    void rebuild(Collection<Long> regions) {
        regions.forEach(region -> pending.add(new ChunkPos(Landscape.regionX(region), Landscape.regionZ(region))));
    }

    void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        int budget = CHUNKS_PER_TICK;
        for (Iterator<ChunkPos> it = pending.iterator(); it.hasNext() && budget > 0;) {
            ChunkPos pos = it.next();
            it.remove();
            LevelChunk chunk = level.getChunkSource().getChunk(pos.x, pos.z, false);
            if (chunk != null) {
                CityBuilder.build(city.landscape(), chunk, (at, state) -> level.setBlock(at, state, FLAGS));
                budget--;
            }
        }
    }

    /** Viste un chunk recien llegado antes de que se dibuje. */
    void dress(ClientLevel level, LevelChunk chunk) {
        if (!city.landscape().touches(chunk.getPos().x, chunk.getPos().z)) {
            return;
        }
        List<BlockPos> lit = new ArrayList<>();
        // El servidor manda la luz hasta una seccion por encima del terreno, que es lo unico que conoce.
        int known = level.getMinSection();
        for (int i = 0; i < chunk.getSectionsCount(); i++) {
            known = chunk.getSection(i).hasOnlyAir() ? known : chunk.getSectionYFromSectionIndex(i) + 1;
        }
        int unknown = known + 1;
        CityBuilder.build(city.landscape(), chunk, (pos, state) -> {
            BlockState old = chunk.getBlockState(pos);
            chunk.setBlockState(pos, state, false);
            if (LightEngine.hasDifferentLightProperties(level, pos, old, state)) {
                lit.add(pos);
            }
        });
        // La luz del terreno virgen llega detras, en la misma cola: la de las obras se calcula despues de ella.
        level.queueLightUpdate(() -> level.queueLightUpdate(() -> {
            LevelLightEngine engine = level.getChunkSource().getLightEngine();
            // Mas arriba solo hay cielo y lo que hayan subido las torres, que sin esto saldrian negras.
            for (int y = unknown; y < engine.getMaxLightSection(); y++) {
                engine.queueSectionData(LightLayer.SKY, SectionPos.of(chunk.getPos(), y), new DataLayer(15));
            }
            lit.forEach(engine::checkBlock);
        }));
    }
}
