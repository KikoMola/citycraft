package io.github.kikomola.citycraft.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** Boton con el estilo del juego. */
class UiButton extends AbstractButton {
    /** Lo que se dibuja dentro, en lugar del texto. */
    interface Face {
        void draw(GuiGraphics g, int x, int y, int width, int height, int color);
    }

    private final boolean primary;
    private final Runnable action;
    private Face face;
    /** Para botones que se quedan pulsados: opcion elegida o activada. */
    protected boolean selected;

    UiButton(int x, int y, int width, int height, Component label, boolean primary, Runnable action) {
        super(x, y, width, height, label);
        this.primary = primary;
        this.action = action;
    }

    /** Con un dibujo en lugar de texto, que queda para el narrador. */
    static UiButton icon(int x, int y, int width, int height, Component label, Face face, Runnable action) {
        UiButton button = new UiButton(x, y, width, height, label, false, action);
        button.face = face;
        return button;
    }

    static Face glyph(String[] rows) {
        return (g, x, y, w, h, color) -> Ui.icon(g, rows, x + (w - rows[0].length()) / 2, y + (h - rows.length) / 2, color);
    }

    void setSelected(boolean selected) {
        this.selected = selected;
    }

    @Override
    public void onPress() {
        action.run();
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        boolean lit = active && isHoveredOrFocused();
        int fill = primary && active ? lit ? 0xFF6CC8F5 : Ui.ACCENT : selected ? 0xFF1F5E80 : lit ? Ui.HOVER : Ui.RAISED;
        Ui.box(g, x, y, width, height, fill, selected || lit ? Ui.ACCENT : primary && active ? 0xFF2B7FAB : Ui.LINE);
        int color = !active ? 0xFF6A7888 : primary ? Ui.DARK : Ui.TEXT;
        if (face != null) {
            face.draw(g, x, y, width, height, color);
            return;
        }
        Component text = Ui.fit(getMessage(), width - 6);
        g.drawString(Ui.font(), text, x + (width - Ui.font().width(text) + 1) / 2, y + (height - 8) / 2, color, false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
