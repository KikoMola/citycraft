package io.github.kikomola.citycraft.client;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;

import io.github.kikomola.citycraft.core.Ambience;
import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.Service;
import io.github.kikomola.citycraft.core.Speed;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * Lo que suena. La camara esta demasiado alta para los sonidos con sitio de Minecraft, asi que van todos pegados a ella y el
 * volumen sale de lo que hay debajo ({@link Ambience}).
 */
final class Soundscape {
    /** Cada cuantos ticks se mira que hay cerca. */
    private static final int LOOK = 10;
    /** Los ticks entre los dos tonos de una sirena. */
    private static final int SIREN = 9;

    private final ClientCity city;
    private final RandomSource random = RandomSource.create();
    private Ambience now = Ambience.SILENCE;
    private Rumble rumble;
    private int ticks;
    /** Los martillazos que quedan por dar, con el volumen de cada uno; 0 es un silencio. */
    private final Deque<Double> hammer = new ArrayDeque<>();

    Soundscape(ClientCity city) {
        this.city = city;
    }

    /** El rumor de los coches, que no para: solo sube y baja. */
    private final class Rumble extends AbstractTickableSoundInstance {
        Rumble() {
            super(SoundEvents.MINECART_INSIDE, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            looping = true;
            delay = 0;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = 0.001F;
            pitch = 0.55F;
        }

        @Override
        public void tick() {
            if (ClientCity.current() != city) {
                stop();
                return;
            }
            double wanted = city.speed() == Speed.PAUSED ? 0 : 0.4 * now.traffic() * volume();
            volume = (float) Math.max(0.001, volume + (wanted - volume) * 0.08);
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }

    private static double volume() {
        return SunOptions.VOLUME.get();
    }

    private void play(SoundEvent sound, double volume, double pitch) {
        double loud = volume * volume();
        if (loud > 0.005) {
            Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound.getLocation(), SoundSource.AMBIENT, (float) loud, (float) pitch,
                    SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
        }
    }

    /** De vez en cuando. @param every cada cuantos ticks, de media, cuando suena del todo */
    private boolean sometimes(double amount, int every) {
        return random.nextDouble() * every < amount;
    }

    private double between(double least, double most) {
        return least + random.nextDouble() * (most - least);
    }

    void tick() {
        if (ticks++ % LOOK == 0) {
            now = Ambience.of(city.terrain(), city.city(), city.traffic(), city.camera().x(), city.camera().z(), city.camera().distance());
        }
        if ((rumble == null || rumble.isStopped() || !Minecraft.getInstance().getSoundManager().isActive(rumble)) && now.traffic() > 0.02 && volume() > 0 && ticks % LOOK == 1) {
            rumble = new Rumble();
            Minecraft.getInstance().getSoundManager().play(rumble);
        }
        boolean night = city.sun().night() > 0.5;
        if (!night && sometimes(now.nature(), 45)) {
            play(SoundEvents.PARROT_AMBIENT, between(0.4, 1) * now.nature(), between(1.5, 2));
        }
        if (night && sometimes(Math.min(now.nature(), now.water() * 3), 60)) {
            play(SoundEvents.FROG_AMBIENT, between(0.3, 0.6), between(0.8, 1.1));
        }
        if (sometimes(now.water(), 45)) {
            play(SoundEvents.WATER_AMBIENT, between(0.15, 0.3) * now.water(), between(0.7, 1));
        }
        if (city.speed() == Speed.PAUSED) {
            return;
        }
        if (sometimes(now.traffic(), 260)) {
            // Una bocina, a lo lejos.
            play(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 0.12 * now.traffic(), between(1.1, 1.5));
        }
        double roar = city.people().roar(city.camera().x(), city.camera().z(), 160 + city.camera().distance());
        if (roar > 0.1 && ticks % 9 == 0) {
            play(SoundEvents.FIRECHARGE_USE, 0.32 * roar, 0.5);
        }
        if (now.fire() > 0) {
            if (ticks % 25 == 0) {
                play(SoundEvents.FIRE_AMBIENT, 0.5 * now.fire(), between(0.8, 1.1));
            }
            if (ticks % SIREN == 0 && city.landscape().coverage().given(Service.FIRE) > 0) {
                play(SoundEvents.NOTE_BLOCK_BIT.value(), 0.24 * now.fire(), ticks / SIREN % 2 == 0 ? 1.19 : 0.89);
            }
        }
        if (ticks % 4 == 0 && !hammer.isEmpty()) {
            double blow = hammer.poll();
            if (blow > 0) {
                play(random.nextBoolean() ? SoundEvents.WOOD_PLACE : SoundEvents.STONE_PLACE, blow, between(0.8, 1.2));
            }
        }
    }

    /** Se han levantado edificios: si alguno queda cerca, se oye la obra. */
    void built(Collection<Building> buildings) {
        double reach = 45 + city.camera().distance() * 0.5;
        double near = buildings.stream().mapToDouble(building -> 1 - Math.hypot(building.centerX() - city.camera().x(), building.centerZ() - city.camera().z()) / reach).max().orElse(0);
        if (near > 0 && hammer.isEmpty()) {
            for (int i = 0; i < 9; i++) {
                hammer.add(i % 4 == 3 ? 0 : 0.35 * near);
            }
        }
    }
}
