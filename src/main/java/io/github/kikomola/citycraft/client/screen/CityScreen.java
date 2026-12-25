package io.github.kikomola.citycraft.client.screen;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.math.Axis;

import io.github.kikomola.citycraft.client.CityCamera;
import io.github.kikomola.citycraft.client.ClientCity;
import io.github.kikomola.citycraft.client.Tool;
import io.github.kikomola.citycraft.core.Calendar;
import io.github.kikomola.citycraft.core.Speed;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** El HUD de la ciudad. Esta siempre abierta y no tiene fondo, asi se juega con el raton libre. */
public class CityScreen extends Screen {
    private static final int BAR = 22;
    private static final int TOOL = 26;
    private static final int TOP_BUTTON = 18;
    private static final int DATE_WIDTH = 82;
    /** Grados por punto de pantalla al girar con el raton, y por segundo con las teclas. */
    private static final double DRAG_TURN = 0.5;
    private static final double KEY_TURN = 100;
    private static final ItemStack EMERALD = new ItemStack(Items.EMERALD);
    private static final Map<Tool, ItemStack> ICONS = new EnumMap<>(Map.of(
            Tool.WATER, new ItemStack(Items.WATER_BUCKET),
            Tool.BULLDOZE, new ItemStack(Items.IRON_PICKAXE)));

    private final Map<Speed, UiButton> speeds = new EnumMap<>(Speed.class);
    private final Map<Tool, UiButton> tools = new EnumMap<>(Tool.class);
    private UiButton help;
    private long lastFrame = Util.getMillis();
    /** Si el raton esta arrastrando el mapa: no cuenta como clic en el HUD. */
    private boolean dragging;

    public CityScreen() {
        super(Component.translatable("citycraft.city.title"));
    }

    @Override
    protected void init() {
        ClientCity city = ClientCity.current();
        if (city == null) {
            return;
        }
        int x = 4;
        for (Speed speed : Speed.values()) {
            UiButton.Face face = speed == Speed.PAUSED ? UiButton.glyph(Ui.PAUSE)
                    : (g, fx, fy, w, h, color) -> Ui.play(g, speed.ordinal(), fx + w / 2, fy + (h - 7) / 2, color);
            UiButton button = UiButton.icon(x, height - BAR + 3, 20, 17, Component.translatable("citycraft.speed." + speed.id()), face,
                    () -> choose(speed));
            button.setTooltip(Tooltip.create(Component.translatable("citycraft.hint.key", button.getMessage(),
                    speed == Speed.PAUSED ? Component.translatable("citycraft.key.space") : Component.literal(String.valueOf(speed.ordinal())))));
            speeds.put(speed, addRenderableWidget(button));
            x += 22;
        }
        int count = Tool.values().length;
        int left = (width - count * (TOOL + 3) + 3) / 2;
        for (Tool tool : Tool.values()) {
            UiButton button = UiButton.icon(left + tool.ordinal() * (TOOL + 3), height - BAR - TOOL - 4, TOOL, TOOL,
                    Component.translatable(tool.key()), (g, fx, fy, w, h, color) -> toolIcon(g, tool, fx + (w - 16) / 2, fy + (h - 16) / 2),
                    () -> ClientCity.current().toggleTool(tool));
            button.setTooltip(Tooltip.create(button.getMessage()));
            tools.put(tool, addRenderableWidget(button));
        }
        int right = width - 4 - TOP_BUTTON;
        addRenderableWidget(topButton(right, "citycraft.city.menu", UiButton.glyph(Ui.MENU), this::openMenu));
        help = addRenderableWidget(topButton(right - 21, "citycraft.city.help", UiButton.glyph(Ui.HELP), city::toggleHelp));
        addRenderableWidget(topButton(right - 42, "citycraft.city.north", CityScreen::compass, () -> city.camera().faceNorth()));
    }

    private static UiButton topButton(int x, String label, UiButton.Face face, Runnable action) {
        UiButton button = UiButton.icon(x, 4, TOP_BUTTON, TOP_BUTTON, Component.translatable(label), face, action);
        button.setTooltip(Tooltip.create(button.getMessage()));
        return button;
    }

    private static void choose(Speed speed) {
        ClientCity city = ClientCity.current();
        if (speed == Speed.PAUSED) {
            city.togglePause();
        } else {
            city.setSpeed(speed);
        }
    }

    private void openMenu() {
        minecraft.setScreen(null); // pauseGame no hace nada si ya hay una pantalla abierta
        minecraft.pauseGame(false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // --- Dibujo ---

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // La ciudad es el fondo.
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        ClientCity city = ClientCity.current();
        if (city == null) {
            return;
        }
        moveWithKeys(city);
        speeds.forEach((speed, button) -> button.setSelected(speed == city.speed()));
        tools.forEach((tool, button) -> button.setSelected(tool == city.tool()));
        help.setSelected(city.showHelp());
        bar(g, city);
        int count = Tool.values().length;
        int trayWidth = count * (TOOL + 3) + 5;
        Ui.panel(g, (width - trayWidth) / 2, height - BAR - TOOL - 8, trayWidth, TOOL + 9);
        if (city.tool() != null) {
            toolPanel(g, city.tool());
        }
        if (city.showHelp()) {
            help(g);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void bar(GuiGraphics g, ClientCity city) {
        int top = height - BAR;
        g.fill(0, top, width, height, 0xF418212D);
        g.fill(0, top, width, top + 1, Ui.LINE);

        int x = 4 + 22 * Speed.values().length + 4;
        Calendar date = city.city().date();
        Component text = Component.translatable("citycraft.city.date", date.day(), Component.translatable("citycraft.month." + date.month()), date.year());
        g.drawString(font, text, x, top + 6, city.speed() == Speed.PAUSED ? Ui.MUTED : Ui.TEXT, false);
        int progress = (int) Math.round((double) DATE_WIDTH * (date.day() - 1) / Calendar.DAYS_PER_MONTH);
        g.fill(x, top + 17, x + DATE_WIDTH, top + 18, Ui.RAISED);
        g.fill(x, top + 17, x + progress, top + 18, Ui.ACCENT);

        String money = Ui.number(city.city().money());
        int right = width - 8 - font.width(money);
        g.drawString(font, money, right, top + 8, Ui.MONEY, false);
        right -= 14;
        g.pose().pushPose();
        g.pose().translate(right, top + 6, 0);
        g.pose().scale(0.75F, 0.75F, 1);
        g.renderItem(EMERALD, 0, 0);
        g.pose().popPose();
        String people = Ui.number(city.city().population());
        right -= 12 + font.width(people);
        g.drawString(font, people, right, top + 8, Ui.TEXT, false);
        right -= Ui.ICON + 4;
        Ui.icon(g, Ui.PEOPLE, right, top + 7, Ui.MUTED);

        // El nombre va centrado, o pegado a las cifras si no cabe en medio.
        int from = x + DATE_WIDTH + 8;
        Component name = Ui.fit(Component.literal(city.setup().name()), right - 8 - from);
        int nameWidth = font.width(name);
        g.drawString(font, name, Math.clamp((width - nameWidth) / 2, from, Math.max(from, right - 8 - nameWidth)), top + 8, Ui.TEXT, false);
    }

    private void toolPanel(GuiGraphics g, Tool tool) {
        Component text = Component.translatable("citycraft.tool.soon");
        Component name = Component.translatable(tool.key());
        int w = Math.max(font.width(text), font.width(name)) + 16;
        int x = (width - w) / 2;
        int y = height - BAR - TOOL - 8 - 36;
        Ui.panel(g, x, y, w, 32);
        Ui.heading(g, name, x + 8, y + 6);
        g.drawString(font, text, x + 8, y + 18, Ui.MUTED, false);
    }

    private static void toolIcon(GuiGraphics g, Tool tool, int x, int y) {
        ItemStack stack = ICONS.get(tool);
        if (stack != null) {
            g.renderItem(stack, x, y);
            return;
        }
        if (tool == Tool.POWER) {
            Ui.icon(g, Ui.BOLT, x + 3, y + 1, 0xFFF4C542);
            return;
        }
        // Una carretera en perspectiva.
        for (int row = 0; row < 14; row++) {
            int half = 2 + row * 5 / 13;
            g.fill(x + 8 - half, y + 1 + row, x + 8 + half, y + 2 + row, 0xFF6B7683);
            g.fill(x + 8 - half, y + 1 + row, x + 9 - half, y + 2 + row, Ui.TEXT);
            g.fill(x + 7 + half, y + 1 + row, x + 8 + half, y + 2 + row, Ui.TEXT);
            if (row % 5 < 3) {
                g.fill(x + 7, y + 1 + row, x + 9, y + 2 + row, 0xFFF4D35E);
            }
        }
    }

    /** La aguja senala al norte. */
    private static void compass(GuiGraphics g, int x, int y, int w, int h, int color) {
        ClientCity city = ClientCity.current();
        if (city == null) {
            return;
        }
        g.pose().pushPose();
        g.pose().translate(x + w / 2.0F, y + h / 2.0F, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees((float) (CityCamera.NORTH - city.camera().yaw())));
        for (int i = 0; i < 6; i++) {
            int half = 1 + i / 2;
            g.fill(-half, i - 6, half, i - 5, 0xFFE8604C);
            g.fill(-half, 5 - i, half, 6 - i, 0xFFC9D3DE);
        }
        g.pose().popPose();
    }

    private static final List<String> CONTROLS = List.of("move", "zoom", "turn", "drag", "pause", "speed", "help");

    private void help(GuiGraphics g) {
        int keys = 0;
        int words = 0;
        for (String control : CONTROLS) {
            keys = Math.max(keys, font.width(Component.translatable("citycraft.help." + control + ".key")));
            words = Math.max(words, font.width(Component.translatable("citycraft.help." + control)));
        }
        int w = keys + words + 26;
        int h = CONTROLS.size() * 12 + 24;
        int x = width - 4 - w;
        int y = 26;
        Ui.panel(g, x, y, w, h);
        Ui.heading(g, Component.translatable("citycraft.city.help"), x + 8, y + 7);
        int row = y + 21;
        for (String control : CONTROLS) {
            g.drawString(font, Component.translatable("citycraft.help." + control + ".key"), x + 8, row, Ui.TEXT, false);
            g.drawString(font, Component.translatable("citycraft.help." + control), x + 18 + keys, row, Ui.MUTED, false);
            row += 12;
        }
    }

    // --- Teclado ---

    private void moveWithKeys(ClientCity city) {
        long now = Util.getMillis();
        double seconds = Math.min(0.1, (now - lastFrame) / 1000.0);
        lastFrame = now;
        double right = axis(minecraft.options.keyLeft, GLFW.GLFW_KEY_LEFT, minecraft.options.keyRight, GLFW.GLFW_KEY_RIGHT);
        double ahead = axis(minecraft.options.keyDown, GLFW.GLFW_KEY_DOWN, minecraft.options.keyUp, GLFW.GLFW_KEY_UP);
        if (right != 0 || ahead != 0) {
            double amount = seconds * city.camera().distance() / Math.hypot(right, ahead);
            city.camera().slide(right * amount, ahead * amount);
        }
        int turn = (isDown(GLFW.GLFW_KEY_E) ? 1 : 0) - (isDown(GLFW.GLFW_KEY_Q) ? 1 : 0);
        if (turn != 0) {
            city.camera().turn(turn * KEY_TURN * seconds);
        }
    }

    private int axis(KeyMapping negative, int negativeKey, KeyMapping positive, int positiveKey) {
        return (isDown(positive) || isDown(positiveKey) ? 1 : 0) - (isDown(negative) || isDown(negativeKey) ? 1 : 0);
    }

    private boolean isDown(KeyMapping mapping) {
        return mapping.getKey().getType() == InputConstants.Type.KEYSYM && isDown(mapping.getKey().getValue());
    }

    private boolean isDown(int key) {
        return key >= 0 && InputConstants.isKeyDown(minecraft.getWindow().getWindow(), key);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        ClientCity city = ClientCity.current();
        if (city == null) {
            return false;
        }
        switch (key) {
            case GLFW.GLFW_KEY_ESCAPE -> {
                if (city.tool() != null) {
                    city.dropTool();
                } else {
                    openMenu();
                }
            }
            case GLFW.GLFW_KEY_SPACE -> city.togglePause();
            case GLFW.GLFW_KEY_1 -> city.setSpeed(Speed.NORMAL);
            case GLFW.GLFW_KEY_2 -> city.setSpeed(Speed.FAST);
            case GLFW.GLFW_KEY_3 -> city.setSpeed(Speed.FASTEST);
            case GLFW.GLFW_KEY_H -> city.toggleHelp();
            case GLFW.GLFW_KEY_N -> city.camera().faceNorth();
            default -> {
                return false;
            }
        }
        return true;
    }

    // --- Raton ---

    private double aspect() {
        return (double) minecraft.getWindow().getWidth() / minecraft.getWindow().getHeight();
    }

    /** Si el raton esta sobre algo del HUD, y no sobre la ciudad. */
    private boolean overHud(double mouseX, double mouseY) {
        return mouseY >= height - BAR || getChildAt(mouseX, mouseY).isPresent();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            setFocused(null); // que Espacio no repulse el boton
            return true;
        }
        dragging = !overHud(mouseX, mouseY);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        ClientCity city = ClientCity.current();
        if (city == null || !dragging) {
            return false;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
            city.camera().turn(dragX * DRAG_TURN);
            city.camera().tilt(dragY * DRAG_TURN);
        } else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            // El terreno sigue al raton
            Vec3 before = city.camera().groundAt((mouseX - dragX) / width, (mouseY - dragY) / height, aspect());
            Vec3 after = city.camera().groundAt(mouseX / width, mouseY / height, aspect());
            city.camera().pan(before.x - after.x, before.z - after.z);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        ClientCity city = ClientCity.current();
        if (city != null && !overHud(mouseX, mouseY)) {
            city.camera().zoom(scrollY, city.camera().pick(mouseX / width, mouseY / height, aspect()));
        }
        return true;
    }
}
