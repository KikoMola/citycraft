package io.github.kikomola.citycraft.client.screen;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** Una barra que se arrastra, con su nombre a la izquierda y lo que marca a la derecha. */
class UiSlider extends AbstractWidget {
    private static final int TRACK = 4;

    private final double least;
    private final double most;
    private final DoubleSupplier value;
    private final DoubleConsumer change;
    private final Runnable done;
    private final DoubleFunction<Component> text;

    /** @param done al soltarla: es cuando se guarda */
    UiSlider(int x, int y, int width, Component label, double least, double most, DoubleSupplier value, DoubleConsumer change, Runnable done, DoubleFunction<Component> text) {
        super(x, y, width, 20, label);
        this.least = least;
        this.most = most;
        this.value = value;
        this.change = change;
        this.done = done;
        this.text = text;
    }

    private void set(double mouseX) {
        change.accept(least + (most - least) * Math.clamp((mouseX - getX() - 3) / (width - 6), 0, 1));
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        set(mouseX);
    }

    @Override
    protected void onDrag(double mouseX, double mouseY, double dragX, double dragY) {
        set(mouseX);
    }

    @Override
    public void onRelease(double mouseX, double mouseY) {
        done.run();
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int color = active ? Ui.TEXT : 0xFF6A7888;
        g.drawString(Ui.font(), getMessage(), x, y, color, false);
        Component now = text.apply(value.getAsDouble());
        g.drawString(Ui.font(), now, x + width - Ui.font().width(now), y, active ? Ui.MUTED : 0xFF6A7888, false);
        int track = y + 13;
        int knob = x + (int) Math.round((width - 6) * Math.clamp((value.getAsDouble() - least) / (most - least), 0, 1));
        g.fill(x, track, x + width, track + TRACK, Ui.DARK);
        g.fill(x, track, knob + 3, track + TRACK, active ? 0xFF2B7FAB : Ui.LINE);
        Ui.box(g, knob, track - 3, 6, TRACK + 6, active && isHoveredOrFocused() ? 0xFF6CC8F5 : active ? Ui.ACCENT : Ui.LINE, Ui.DARK);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
