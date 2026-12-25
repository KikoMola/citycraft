package io.github.kikomola.citycraft.game;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.Calendar;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.CitySetup;
import io.github.kikomola.citycraft.core.Speed;
import io.github.kikomola.citycraft.world.CityChunkGenerator;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** La ciudad en marcha en el servidor. Se guarda junto al mundo. */
public final class CityGame extends SavedData {
    private static final String FILE = "citycraft_city";

    private final CitySetup setup;
    private City city;
    /** Al volver a una ciudad se empieza siempre en pausa. */
    private Speed speed = Speed.PAUSED;
    /** Si se acaba de fundar. */
    private boolean fresh;

    private CityGame(CitySetup setup, City city) {
        this.setup = setup;
        this.city = city;
    }

    /** La ciudad de este servidor, o {@code null} si su mundo no es de este mod. */
    @Nullable
    public static CityGame get(MinecraftServer server) {
        ServerLevel level = server.overworld();
        if (!(level.getChunkSource().getGenerator() instanceof CityChunkGenerator generator)) {
            return null;
        }
        CitySetup setup = generator.setup();
        return level.getDataStorage().computeIfAbsent(new Factory<>(() -> found(setup), (tag, registries) -> load(setup, tag)), FILE);
    }

    private static CityGame found(CitySetup setup) {
        CityGame game = new CityGame(setup, City.found());
        game.fresh = true;
        game.setDirty();
        return game;
    }

    private static CityGame load(CitySetup setup, CompoundTag tag) {
        return new CityGame(setup, GameCodecs.CITY.parse(NbtOps.INSTANCE, tag.get("city")).getOrThrow());
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("city", GameCodecs.CITY.encodeStart(NbtOps.INSTANCE, city).getOrThrow());
        return tag;
    }

    boolean isFresh() {
        return fresh;
    }

    public CitySetup setup() {
        return setup;
    }

    public City city() {
        return city;
    }

    public Speed speed() {
        return speed;
    }

    /** @return si ha cambiado */
    boolean setSpeed(Speed wanted) {
        boolean changed = speed != wanted;
        speed = wanted;
        return changed;
    }

    /** Avanza lo que toca en un tick. @return si hay algo nuevo que contar a quien mira */
    boolean tick() {
        if (speed == Speed.PAUSED) {
            return false;
        }
        City before = city;
        city = city.advance(speed.stepsPerTick);
        setDirty();
        return Calendar.days(before.step()) != Calendar.days(city.step()) || before.money() != city.money()
                || before.population() != city.population();
    }
}
