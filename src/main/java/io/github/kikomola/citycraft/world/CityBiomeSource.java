package io.github.kikomola.citycraft.world;

import java.util.List;
import java.util.stream.Stream;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.kikomola.citycraft.core.CitySetup;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.game.GameCodecs;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

/** Los biomas solo dan el tono de la hierba y del agua. Lleva lo elegido al fundar la ciudad, que se guarda con el mundo. */
public final class CityBiomeSource extends BiomeSource {
    public static final MapCodec<CityBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            GameCodecs.SETUP.fieldOf("setup").forGetter(source -> source.setup),
            RegistryOps.retrieveGetter(Registries.BIOME)
    ).apply(i, CityBiomeSource::new));

    private final CitySetup setup;
    private final Terrain terrain;
    private final HolderGetter<Biome> biomes;

    public CityBiomeSource(CitySetup setup, HolderGetter<Biome> biomes) {
        this.setup = setup;
        this.terrain = new Terrain(setup.map(), setup.seed());
        this.biomes = biomes;
    }

    CitySetup setup() {
        return setup;
    }

    Terrain terrain() {
        return terrain;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return ALL.stream().map(biomes::getOrThrow);
    }

    /** Los que hay en el mapa. */
    public static final List<ResourceKey<Biome>> ALL = List.of(Biomes.PLAINS, Biomes.FOREST, Biomes.LUKEWARM_OCEAN);

    /** El de un sitio, en bloques. */
    public static ResourceKey<Biome> biome(Terrain terrain, int x, int z) {
        return terrain.isWater(x, z) ? Biomes.LUKEWARM_OCEAN : terrain.forest(x, z) > 0.4 ? Biomes.FOREST : Biomes.PLAINS;
    }

    @Override
    public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
        int x = quartX * 4 + 2;
        int z = quartZ * 4 + 2;
        return biomes.getOrThrow(biome(terrain, x, z));
    }
}
