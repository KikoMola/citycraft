package io.github.kikomola.citycraft.client.screen;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import io.github.kikomola.citycraft.CityCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelStorageException;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Los botones del menu principal: fundar una ciudad o seguir con la ultima. */
public final class TitleButtons {
    /** Como empiezan las carpetas de las ciudades, para no confundirlas con los demas mundos. */
    static final String FOLDER = "citycraft-";
    private static final int WIDTH = 200;
    private static final int GAP = 4;

    private TitleButtons() {
    }

    public static void add(ScreenEvent.Init.Post event, TitleScreen title) {
        // Hueco encima del primer boton: el resto de botones baja un poco para no pisar el logo.
        int shift = 12;
        int first = title.height;
        for (var listener : event.getListenersList()) {
            if (listener instanceof AbstractWidget widget && widget.getHeight() == 20) {
                first = Math.min(first, widget.getY());
                widget.setY(widget.getY() + shift);
            }
        }
        Minecraft mc = Minecraft.getInstance();
        int x = title.width / 2 - WIDTH / 2;
        int y = first + shift - 24;
        Component play = Component.translatable("citycraft.title.play");
        UiButton found = new UiButton(x, y, WIDTH, 20, play, true, () -> mc.setScreen(new SetupScreen(title)));
        AtomicReference<String> last = new AtomicReference<>();
        UiButton resume = new UiButton(x, y, WIDTH, 20, Component.empty(), true,
                () -> mc.createWorldOpenFlows().openWorld(last.get(), () -> mc.setScreen(new TitleScreen())));
        resume.visible = false;
        event.addListener(resume);
        event.addListener(found);
        findLast(mc, summary -> {
            Component another = Component.translatable("citycraft.title.new");
            int side = mc.font.width(another) + 14;
            found.setMessage(another);
            last.set(summary.getLevelId());
            resume.setMessage(Component.translatable("citycraft.title.continue", summary.getLevelName()));
            resume.setWidth(WIDTH - side - GAP);
            resume.visible = true;
            found.setX(x + WIDTH - side);
            found.setWidth(side);
        });
    }

    /** Busca la ciudad que se jugo por ultima vez, sin parar el juego mientras se leen. */
    private static void findLast(Minecraft mc, Consumer<LevelSummary> found) {
        try {
            List<LevelStorageSource.LevelDirectory> cities = mc.getLevelSource().findLevelCandidates().levels().stream()
                    .filter(level -> level.directoryName().startsWith(FOLDER)).toList();
            mc.getLevelSource().loadLevelSummaries(new LevelStorageSource.LevelCandidates(cities)).thenAcceptAsync(
                    summaries -> summaries.stream().filter(LevelSummary::primaryActionActive)
                            .max(Comparator.comparingLong(LevelSummary::getLastPlayed)).ifPresent(found), mc);
        } catch (LevelStorageException e) {
            CityCraft.LOGGER.error("No se han podido buscar las ciudades guardadas", e);
        }
    }
}
