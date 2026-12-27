package io.github.kikomola.citycraft.client.screen;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;

import io.github.kikomola.citycraft.CityCraft;
import io.github.kikomola.citycraft.client.MapTexture;
import io.github.kikomola.citycraft.core.CitySetup;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.MapKind;
import io.github.kikomola.citycraft.core.Resource;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.world.CityWorld;
import net.minecraft.FileUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;

/** Fundar una ciudad: nombre, mapa y semilla, con el mapa que va a salir a la derecha. */
public class SetupScreen extends Screen {
    private static final int MARGIN = 10;
    private static final int TOP = 30;
    private static final int FOOTER = 30;
    private static final int FIELD = 18;
    private static final int LEGEND = 66;

    private final Screen parent;
    private final Random random = new Random();
    private final Map<MapKind, MapTexture> thumbnails = new EnumMap<>(MapKind.class);
    private String name = "";
    private MapKind kind = MapKind.PLAINS;
    private boolean creative;
    private String seedText = randomSeed();
    /** El mapa elegido, y la semilla con la que se dibujo. */
    private MapTexture preview;
    private Terrain.Survey survey;
    private long shownSeed;
    private UiButton found;
    private int leftWidth;

    public SetupScreen(Screen parent) {
        super(Component.translatable("citycraft.setup.title"));
        this.parent = parent;
    }

    private String randomSeed() {
        return Integer.toString(random.nextInt(100_000_000));
    }

    private String randomName() {
        String[] names = Component.translatable("citycraft.setup.names").getString().split("\\|");
        String next;
        do {
            next = names[random.nextInt(names.length)];
        } while (next.equals(name) && names.length > 1);
        return next;
    }

    private long seed() {
        return WorldOptions.parseSeed(seedText).orElse(0);
    }

    @Override
    protected void init() {
        if (name.isEmpty()) {
            name = randomName();
        }
        leftWidth = Math.clamp((int) (width * 0.44), 180, 260);
        int x = MARGIN + 8;
        int inner = leftWidth - 16;

        EditBox nameBox = field(x, nameY(), inner - FIELD - 4, "citycraft.setup.name", CitySetup.NAME_LENGTH, name, text -> {
            name = text;
            found.active = !name.isBlank();
        });
        found = new UiButton(width - MARGIN - 130, height - 24, 130, 18, Component.translatable("citycraft.setup.found"), true, this::found);
        found.active = !name.isBlank();
        addRenderableWidget(dice(x + inner - FIELD, nameY(), "citycraft.setup.other_name", () -> nameBox.setValue(randomName())));

        for (MapKind each : MapKind.values()) {
            addRenderableWidget(new MapCard(x, cardsY() + each.ordinal() * (cardHeight() + 4), inner, cardHeight(), each));
        }

        EditBox seedBox = field(x, seedY(), inner - FIELD - 4, "citycraft.setup.seed", 32, seedText, text -> {
            seedText = text;
            redraw();
        });
        addRenderableWidget(dice(x + inner - FIELD, seedY(), "citycraft.setup.other_seed", () -> seedBox.setValue(randomSeed())));

        addRenderableWidget(new UiButton(MARGIN, height - 24, 80, 18, Component.translatable("gui.back"), false, this::onClose));
        addRenderableWidget(found);
        // Las dos formas de jugar, entre los dos botones de abajo
        int mode = Math.min(90, (width - MARGIN * 2 - 80 - 130 - 24) / 2);
        List<UiButton> modes = new ArrayList<>();
        for (boolean each : new boolean[] {false, true}) {
            UiButton button = new UiButton(width - MARGIN - 130 - 12 - (each ? 1 : 2) * (mode + 2), height - 24, mode, 18, Component.translatable("citycraft.setup." + (each ? "creative" : "normal")), false, () -> {
                creative = each;
                modes.forEach(other -> other.setSelected(modes.indexOf(other) == (each ? 1 : 0)));
            });
            button.setTooltip(Tooltip.create(Component.translatable("citycraft.setup." + (each ? "creative" : "normal") + ".desc")));
            button.setSelected(creative == each);
            modes.add(addRenderableWidget(button));
        }
        redraw();
    }

    private int nameY() {
        return TOP + 20;
    }

    private int cardsY() {
        return nameY() + FIELD + 20;
    }

    private int cardHeight() {
        return Math.clamp((seedY() - 14 - cardsY()) / 2 - 4, 26, 48);
    }

    private int seedY() {
        return height - FOOTER - FIELD - 9;
    }

    private EditBox field(int x, int y, int w, String label, int length, String value, Consumer<String> changed) {
        EditBox box = new EditBox(font, x + 5, y + 5, w - 8, FIELD - 8, Component.translatable(label));
        box.setBordered(false);
        box.setMaxLength(length);
        box.setTextColor(Ui.TEXT);
        box.setValue(value);
        box.setResponder(changed);
        return addRenderableWidget(box);
    }

    private static UiButton dice(int x, int y, String label, Runnable action) {
        UiButton button = UiButton.icon(x, y, FIELD, FIELD, Component.translatable(label), UiButton.glyph(Ui.DICE), action);
        button.setTooltip(Tooltip.create(button.getMessage()));
        return button;
    }

    /** Vuelve a dibujar los mapas si ha cambiado lo elegido. */
    private void redraw() {
        long seed = seed();
        if (thumbnails.isEmpty() || seed != shownSeed) {
            shownSeed = seed;
            for (MapKind each : MapKind.values()) {
                close(thumbnails.put(each, new MapTexture(new Terrain(each, seed), 16)));
            }
            choose(kind);
        }
    }

    private void choose(MapKind wanted) {
        kind = wanted;
        close(preview);
        Terrain terrain = new Terrain(kind, seed());
        preview = new MapTexture(terrain, 4, true);
        survey = terrain.survey();
    }

    private static void close(MapTexture texture) {
        if (texture != null) {
            texture.close();
        }
    }

    // --- Dibujo ---

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Ui.backdrop(g, preview, width, height);
        g.fill(0, 0, width, 22, 0xD00E151E);
        g.fill(0, 22, width, 23, Ui.ACCENT);
        g.drawString(font, title, MARGIN, 7, Ui.TEXT, false);

        Ui.panel(g, MARGIN, TOP, leftWidth, height - TOP - FOOTER);
        int x = MARGIN + 8;
        int inner = leftWidth - 16;
        Ui.heading(g, Component.translatable("citycraft.setup.name"), x, nameY() - 11);
        Ui.box(g, x, nameY(), inner - FIELD - 4, FIELD, Ui.DARK, Ui.LINE);
        Ui.heading(g, Component.translatable("citycraft.setup.map"), x, cardsY() - 11);
        Ui.heading(g, Component.translatable("citycraft.setup.seed"), x, seedY() - 11);
        Ui.box(g, x, seedY(), inner - FIELD - 4, FIELD, Ui.DARK, Ui.LINE);

        preview(g, MARGIN * 2 + leftWidth, TOP, width - leftWidth - MARGIN * 3, height - TOP - FOOTER);
    }

    private void preview(GuiGraphics g, int x, int y, int w, int h) {
        Ui.panel(g, x, y, w, h);
        Component description = Component.translatable("citycraft.map." + kind.id() + ".desc");
        int text = font.split(description, w - 16).size() * 10 + 26;
        int legend = LEGEND;
        for (Resource resource : Resource.values()) {
            legend = Math.max(legend, 14 + font.width(Component.translatable("citycraft.resource." + resource.id())));
        }
        int size = Math.min(w - 24 - legend, h - 14 - text);
        int mx = x + (w - size - legend - 8) / 2;
        preview.draw(g, mx, y + 8, size);
        g.renderOutline(mx - 1, y + 7, size + 2, size + 2, Ui.LINE);
        // El terreno con el que se empieza; el resto se compra
        int from = -Grid.MIN * size / Grid.SIZE;
        int home = Grid.HOME * size / Grid.SIZE;
        g.renderOutline(mx + from - 1, y + 7 + from, home + 2, home + 2, 0xA0000000);
        g.renderOutline(mx + from, y + 8 + from, home, home, 0xF0FFFFFF);
        // Lo que hay para sacar, junto al mapa
        int ly = y + 8;
        Ui.heading(g, Component.translatable("citycraft.setup.resources"), mx + size + 8, ly);
        for (Resource resource : Resource.values()) {
            ly += 12;
            g.fill(mx + size + 8, ly + 1, mx + size + 15, ly + 8, 0xFF000000 | resource.color);
            g.drawString(font, Component.translatable("citycraft.resource." + resource.id()), mx + size + 20, ly, Ui.TEXT, false);
        }
        int ty = Ui.paragraph(g, description, x + 8, y + h - text, w - 16, Ui.TEXT) + 3;
        Component[] facts = {
                Component.translatable("citycraft.setup.buildable", Math.round(survey.buildable() * 100)),
                Component.translatable("citycraft.setup.water", Math.round(survey.water() * 100)),
                Component.translatable("citycraft.setup.relief", survey.highest() - Terrain.WATER_Y)};
        int room = w - 16;
        int total = 0;
        for (Component fact : facts) {
            total += font.width(fact);
        }
        int gap = Math.max(4, (room - total) / (facts.length - 1));
        int fx = x + 8;
        for (Component fact : facts) {
            g.drawString(font, fact, fx, ty, Ui.MUTED, false);
            fx += font.width(fact) + gap;
        }
    }

    /** Uno de los mapas, con su miniatura. */
    private final class MapCard extends UiButton {
        private final MapKind map;

        MapCard(int x, int y, int width, int height, MapKind map) {
            super(x, y, width, height, Component.translatable("citycraft.map." + map.id()), false, () -> choose(map));
            this.map = map;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            boolean chosen = kind == map;
            boolean lit = isHoveredOrFocused();
            Ui.box(g, getX(), getY(), width, height, chosen ? 0xFF1F4058 : lit ? Ui.HOVER : Ui.RAISED, chosen || lit ? Ui.ACCENT : Ui.LINE);
            int size = height - 6;
            thumbnails.get(map).draw(g, getX() + 3, getY() + 3, size);
            g.drawString(font, getMessage(), getX() + size + 10, getY() + (height - 8) / 2, Ui.TEXT, false);
        }
    }

    // --- Salir ---

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
        release();
    }

    private void release() {
        thumbnails.values().forEach(SetupScreen::close);
        thumbnails.clear();
        close(preview);
        preview = null;
    }

    private void found() {
        CitySetup setup = new CitySetup(name, kind, seed(), creative);
        String folder;
        try {
            // Carpeta en ASCII: una tilde en la ruta falla en sistemas sin locale UTF-8.
            folder = FileUtil.findAvailableName(minecraft.getLevelSource().getBaseDir(), TitleButtons.FOLDER + kind.id(), "");
        } catch (IOException e) {
            CityCraft.LOGGER.error("No se pudo elegir carpeta para la ciudad", e);
            return;
        }
        LevelSettings settings = new LevelSettings(setup.name(), GameType.SPECTATOR, false, Difficulty.PEACEFUL, true,
                CityWorld.gameRules(), WorldDataConfiguration.DEFAULT);
        release();
        minecraft.createWorldOpenFlows().createFreshLevel(folder, settings, new WorldOptions(setup.seed(), false, false),
                registries -> CityWorld.dimensions(registries, setup), new TitleScreen());
    }
}
