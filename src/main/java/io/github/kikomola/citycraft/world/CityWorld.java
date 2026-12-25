package io.github.kikomola.citycraft.world;

import java.util.Map;

import com.mojang.serialization.MapCodec;

import io.github.kikomola.citycraft.CityCraft;
import io.github.kikomola.citycraft.core.CitySetup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro y creacion de los mundos en los que se construye una ciudad. */
public final class CityWorld {
    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, CityCraft.MOD_ID);
    private static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, CityCraft.MOD_ID);

    static {
        GENERATORS.register("city", () -> CityChunkGenerator.CODEC);
        BIOME_SOURCES.register("city", () -> CityBiomeSource.CODEC);
    }

    /** Definida en data/citycraft/dimension_type/city.json: mediodia fijo. */
    public static final ResourceKey<DimensionType> DIMENSION_TYPE =
            ResourceKey.create(Registries.DIMENSION_TYPE, CityCraft.id("city"));

    private CityWorld() {
    }

    public static void register(IEventBus modEventBus) {
        GENERATORS.register(modEventBus);
        BIOME_SOURCES.register(modEventBus);
    }

    public static WorldDimensions dimensions(RegistryAccess registries, CitySetup setup) {
        var type = registries.lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(DIMENSION_TYPE);
        var generator = new CityChunkGenerator(new CityBiomeSource(setup, registries.lookupOrThrow(Registries.BIOME)));
        return new WorldDimensions(Map.of(LevelStem.OVERWORLD, new LevelStem(type, generator)));
    }

    /** Nada crece, llueve ni aparece por su cuenta: de lo que cambia se encarga la simulacion. */
    public static GameRules gameRules() {
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        rules.getRule(GameRules.RULE_DO_PATROL_SPAWNING).set(false, null);
        rules.getRule(GameRules.RULE_DO_TRADER_SPAWNING).set(false, null);
        rules.getRule(GameRules.RULE_DOINSOMNIA).set(false, null);
        rules.getRule(GameRules.RULE_DOFIRETICK).set(false, null);
        rules.getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, null);
        rules.getRule(GameRules.RULE_RANDOMTICKING).set(0, null);
        return rules;
    }
}
