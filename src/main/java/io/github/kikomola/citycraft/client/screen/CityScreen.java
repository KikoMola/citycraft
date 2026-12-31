package io.github.kikomola.citycraft.client.screen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Optional;
import java.util.function.BiConsumer;

import java.util.stream.Collectors;

import javax.annotation.Nullable;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.math.Axis;

import io.github.kikomola.citycraft.client.BoatTool;
import io.github.kikomola.citycraft.client.BusTool;
import io.github.kikomola.citycraft.client.CityCamera;
import io.github.kikomola.citycraft.client.ClientCity;
import io.github.kikomola.citycraft.client.DistrictTool;
import io.github.kikomola.citycraft.client.JunctionTool;
import io.github.kikomola.citycraft.client.LandTool;
import io.github.kikomola.citycraft.client.LineEditor;
import io.github.kikomola.citycraft.client.MetroTool;
import io.github.kikomola.citycraft.client.RoadTool;
import io.github.kikomola.citycraft.client.SunOptions;
import io.github.kikomola.citycraft.client.Tool;
import io.github.kikomola.citycraft.client.PlaneTool;
import io.github.kikomola.citycraft.client.TrainTool;
import io.github.kikomola.citycraft.client.TramTool;
import io.github.kikomola.citycraft.client.TransitTool;
import io.github.kikomola.citycraft.client.UtilityTool;
import io.github.kikomola.citycraft.client.ZoneTool;
import io.github.kikomola.citycraft.client.View;
import io.github.kikomola.citycraft.core.Accounts;
import io.github.kikomola.citycraft.core.Airport;
import io.github.kikomola.citycraft.core.Boats;
import io.github.kikomola.citycraft.core.Branch;
import io.github.kikomola.citycraft.core.Budget;
import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingDraft;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.BusLine;
import io.github.kikomola.citycraft.core.Calendar;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Coverage;
import io.github.kikomola.citycraft.core.Crossing;
import io.github.kikomola.citycraft.core.District;
import io.github.kikomola.citycraft.core.Districts;
import io.github.kikomola.citycraft.core.Feat;
import io.github.kikomola.citycraft.core.Feats;
import io.github.kikomola.citycraft.core.FirstStep;
import io.github.kikomola.citycraft.core.Good;
import io.github.kikomola.citycraft.core.Interchange;
import io.github.kikomola.citycraft.core.Grade;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Hitch;
import io.github.kikomola.citycraft.core.LineDraft;
import io.github.kikomola.citycraft.core.Loan;
import io.github.kikomola.citycraft.core.Metro;
import io.github.kikomola.citycraft.core.Milestone;
import io.github.kikomola.citycraft.core.PipeDraft;
import io.github.kikomola.citycraft.core.PowerStatus;
import io.github.kikomola.citycraft.core.Freight;
import io.github.kikomola.citycraft.core.Parcels;
import io.github.kikomola.citycraft.core.Rail;
import io.github.kikomola.citycraft.core.Resource;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.RoadDraft;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.RoadUpgrade;
import io.github.kikomola.citycraft.core.RoundaboutDraft;
import io.github.kikomola.citycraft.core.Service;
import io.github.kikomola.citycraft.core.Stall;
import io.github.kikomola.citycraft.core.Speed;
import io.github.kikomola.citycraft.core.Sun;
import io.github.kikomola.citycraft.core.Trade;
import io.github.kikomola.citycraft.core.Tourism;
import io.github.kikomola.citycraft.core.Traffic;
import io.github.kikomola.citycraft.core.Trams;
import io.github.kikomola.citycraft.core.WaterStatus;
import io.github.kikomola.citycraft.core.Zone;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** El HUD de la ciudad. Esta siempre abierta y no tiene fondo, asi se juega con el raton libre. */
public class CityScreen extends Screen {
    private static final int BAR = 22;
    private static final int TOOL = 26;
    private static final int TOP_BUTTON = 18;
    private static final int ROAD = 34;
    private static final int ROAD_HEIGHT = 22;
    private static final int ROAD_PANEL = 81;
    /** Lo que puede llevar una carretera, en el orden de sus botones. */
    private static final List<RoadType.Extra> EXTRAS = List.of(RoadType.Extra.NONE, RoadType.Extra.PARKING, RoadType.Extra.BIKE, RoadType.Extra.BUS, RoadType.Extra.TRAM, RoadType.Extra.TRAM_SIDE, RoadType.Extra.WALLS);
    private static final int POWER = 34;
    private static final int ZONE = 26;
    private static final int LINE = 16;
    private static final int SPECIAL = 25;
    private static final int UTILITY_PANEL = 70;
    private static final int UTILITY_PANEL_WIDTH = 348;
    private static final int TAB = 20;
    private static final int SWATCH = 18;
    private static final int NAME_WIDTH = 150;
    private static final int DATE_WIDTH = 82;
    private static final int VIEWS_Y = 26;
    private static final int VIEWS_PER_ROW = 6;
    private static final int VIEWS_WIDTH = 152;
    private static final int LEGEND_HEIGHT = 56;
    private static final int SUN_WIDTH = 176;
    private static final int SUN_HEIGHT = 164;
    private static final int SOUND_WIDTH = 150;
    private static final int SOUND_HEIGHT = 36;
    private static final int BUDGET_WIDTH = 210;
    private static final int BUDGET_HEIGHT = 188;
    private static final int TAX_ROW = 13;
    private static final int BUDGET_Y = 26;
    private static final int GOALS_WIDTH = 210;
    private static final int GOALS_HEIGHT = 171;
    private static final int GOAL = 10;
    private static final int FEAT = 15;
    private static final int PARTY_WIDTH = 230;
    private static final int PARTY_Y = 30;
    private static final int WON_HEIGHT = 74;
    private static final int PRIZE = 18;
    /** Los dibujos que caben en una fila. */
    private static final int GIFTS = 10;
    /** De lo que aun hay tiempo de arreglar. */
    private static final int SOON = 0xFFF2C230;
    private static final int LAND_WIDTH = 122;
    private static final int GUIDE_WIDTH = 190;
    private static final int GUIDE_HEIGHT = 74;
    /** Grados por punto de pantalla al girar con el raton, y por segundo con las teclas. */
    private static final double DRAG_TURN = 0.5;
    private static final double KEY_TURN = 100;
    private static final ItemStack COAL = new ItemStack(Items.COAL);
    private static final Map<District.Rule, ItemStack> RULE_ICONS = new EnumMap<>(Map.of(
            District.Rule.CLEAN, new ItemStack(Items.OAK_SAPLING),
            District.Rule.CARE, new ItemStack(Items.POPPY)));
    private static final ItemStack EMERALD = new ItemStack(Items.EMERALD);
    private static final Map<Tool, ItemStack> ICONS = new EnumMap<>(Map.of(
            Tool.WATER, new ItemStack(Items.WATER_BUCKET),
            Tool.INDUSTRY, new ItemStack(Items.BARREL),
            Tool.LAND, new ItemStack(Items.FILLED_MAP),
            Tool.BULLDOZE, new ItemStack(Items.IRON_PICKAXE)));

    private static final Map<Zone, Integer> ZONE_COLORS = new EnumMap<>(Map.of(Zone.RES_LOW, 0xFF7ED957, Zone.RES_HIGH, 0xFF3FBF55, Zone.COM_LOW, 0xFF63C5F2,
            Zone.COM_HIGH, 0xFF4C8DF5, Zone.INDUSTRY, 0xFFF2C230, Zone.LEISURE_LOW, 0xFFFF8AC4, Zone.LEISURE_HIGH, 0xFFE8509E, Zone.CULTURE_LOW, 0xFFC3A6FF,
            Zone.CULTURE_HIGH, 0xFF9A6BF0, Zone.OFFICES, 0xFF35D9C4));
    private static final Map<Zone.Group, Integer> GROUP_COLORS = Map.of(Zone.Group.HOMES, 0xFF7ED957, Zone.Group.SHOPS, 0xFF63C5F2,
            Zone.Group.LEISURE, 0xFFFF6FB5, Zone.Group.CULTURE, 0xFFB08CFF, Zone.Group.INDUSTRY, 0xFFF2C230, Zone.Group.OFFICES, 0xFF35D9C4);
    /** Las barras de demanda de abajo. */
    private static final int METER = 14;
    private static final int TRAIN = 0xFFF2C230;
    private static final int FERRY = 0xFF4FC3B0;
    private static final int PLANE = 0xFFB79CF0;
    private static final int METERS_WIDTH = 41;

    private final Map<Speed, UiButton> speeds = new EnumMap<>(Speed.class);
    private final Map<Tool, UiButton> tools = new EnumMap<>(Tool.class);
    private final Map<RoadType, UiButton> roads = new EnumMap<>(RoadType.class);
    /** Las pestanas de los servicios. */
    private final Map<Service.Group, UiButton> tabs = new EnumMap<>(Service.Group.class);
    private final Map<UtilityTool.Mode, UiButton> utilities = new EnumMap<>(UtilityTool.Mode.class);
    /** Las pestanas de la industria, y lo que hace cada rama. */
    private final Map<UtilityTool.Shelf, UiButton> shelves = new EnumMap<>(UtilityTool.Shelf.class);
    private IndustryPanel industry = new IndustryPanel(Branch.LOGGING);
    /** A que se puede dedicar un barrio; la que no tiene clave es la de hacer de todo. */
    private final Map<Optional<Branch>, UiButton> specialities = new HashMap<>();
    /** Por zona; la que no tiene clave es la de quitar. */
    private final Map<Optional<Zone>, UiButton> zones = new HashMap<>();
    /** Las pestanas de las zonas y de los barrios, y los botones de estos. */
    private final List<UiButton> areas = new ArrayList<>();
    private final Map<Integer, UiButton> districts = new HashMap<>();
    private final Map<District.Rule, UiButton> rules = new EnumMap<>(District.Rule.class);
    private UiButton removeDistrict;
    private EditBox districtName;
    private EditBox lineName;
    /** Lo que se puede cambiar de una linea: su color, y quitarle y ponerle autobuses. */
    private final List<UiButton> lineTools = new ArrayList<>();
    private final TransitPanel transit = new TransitPanel();
    /** Lo que se hace con el metro, y sus lineas. */
    private final Map<MetroTool.Mode, UiButton> digs = new EnumMap<>(MetroTool.Mode.class);
    private final List<UiButton> metroLines = new ArrayList<>();
    /** Y lo mismo del tren. */
    private final Map<TrainTool.Mode, UiButton> railways = new EnumMap<>(TrainTool.Mode.class);
    private final List<UiButton> trainLines = new ArrayList<>();
    private final Map<BoatTool.Mode, UiButton> harbours = new EnumMap<>(BoatTool.Mode.class);
    private final List<UiButton> ferryLines = new ArrayList<>();
    private final Map<PlaneTool.Mode, UiButton> airports = new EnumMap<>(PlaneTool.Mode.class);
    /** El barrio al que se le esta cambiando el nombre. */
    private int naming;
    /** Donde va el nombre de cada barrio sobre el mapa, y de que barrios salio. */
    private final Map<Integer, Vec3> places = new HashMap<>();
    private Districts placed;
    /** Los botones del presupuesto. */
    private final Map<Loan, UiButton> loans = new EnumMap<>(Loan.class);
    private final List<UiButton> taxes = new ArrayList<>();
    private UiButton repay;
    private UiButton budget;
    /** Los hitos y los logros. */
    private final List<UiButton> goalTabs = new ArrayList<>();
    private UiButton eye;
    private UiButton sun;
    /** Los que quitan y vuelven a poner los primeros pasos. */
    private UiButton closeGuide;
    private UiButton openGuide;
    private UiButton sound;
    private UiSlider volume;
    /** Lo del menu del sol. Los que mueven el sol a mano solo valen si esta quieto. */
    private final List<AbstractWidget> sunMenu = new ArrayList<>();
    private final List<UiSlider> sunSliders = new ArrayList<>();
    private UiButton sunStill;
    private UiButton sunMoves;
    private UiButton shadows;
    private UiButton nightLights;
    private final Map<View, UiButton> views = new EnumMap<>(View.class);
    private UiButton menu;
    /** Donde empieza el dinero en la barra de abajo. */
    private int moneyX;
    /** Donde empiezan los vecinos. */
    private int peopleX;
    private final Map<RoadType.Extra, UiButton> extras = new EnumMap<>(RoadType.Extra.class);
    /** Los de las lineas de autobus: la nueva y las que hay. */
    private final List<UiButton> lines = new ArrayList<>();
    /** Las pestanas del autobus y del tranvia, y los botones de este. */
    private final List<UiButton> rides = new ArrayList<>();
    private final Map<TramTool.Mode, UiButton> stations = new EnumMap<>(TramTool.Mode.class);
    private UiButton finishLine;
    private UiButton removeLine;
    private UiButton straight;
    /** Las pestanas de las carreteras y de las rotondas, y las rotondas. */
    private final List<UiButton> ways = new ArrayList<>();
    private final Map<RoadType, UiButton> rings = new EnumMap<>(RoadType.class);
    private UiButton corner;
    private final Map<Interchange, UiButton> interchanges = new EnumMap<>(Interchange.class);
    /** Los de los cruces, por su clave. */
    private final Map<String, UiButton> crossings = new HashMap<>();
    private UiButton over;
    private UiButton under;
    /** El puesto de la ciudad cuando se hicieron los botones. */
    private Milestone drawnFor;
    private Set<Feat> drawnFeats = Set.of();
    private UiButton help;
    /** Donde han quedado las barras de demanda. */
    private int metersX;
    private long lastFrame = Util.getMillis();
    /** Si se han quitado los paneles. */
    private boolean hidden;
    /** Si el raton esta arrastrando el mapa: no cuenta como clic en el HUD. */
    private boolean dragging;
    /** Si el boton derecho se ha movido desde que se pulso: entonces no suelta la herramienta. */
    private boolean moved;
    /** Si se demuele todo lo que pase bajo el raton. */
    private boolean wrecking;

    public CityScreen() {
        super(Component.translatable("citycraft.city.title"));
    }

    @Override
    protected void init() {
        ClientCity city = ClientCity.current();
        if (city == null) {
            return;
        }
        // Al cambiar el tamano de la ventana se hacen otra vez.
        lines.clear();
        rides.clear();
        taxes.clear();
        areas.clear();
        ways.clear();
        drawnFor = city.city().budget().milestone();
        drawnFeats = city.city().budget().feats().done();
        closeGuide = addRenderableWidget(UiButton.icon(4 + GUIDE_WIDTH - 18, VIEWS_Y + 4, 14, 14, Component.translatable("citycraft.guide.close"), UiButton.glyph(Ui.CROSS), () -> {
            SunOptions.GUIDE.set(false);
            SunOptions.save();
        }));
        closeGuide.setTooltip(Tooltip.create(Component.translatable("citycraft.guide.close.desc")));
        openGuide = addRenderableWidget(new UiButton(0, 0, 130, 16, Component.translatable("citycraft.guide.open"), false, () -> {
            SunOptions.GUIDE.set(true);
            SunOptions.save();
            city.toggleHelp();
        }));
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
        roadButtons(city.roadTool());
        utilityButtons(city.utilityTool());
        industryButtons(city.utilityTool());
        zoneButtons(city.zoneTool());
        districtButtons(city.districtTool());
        busButtons(city.busTool());
        tramButtons(city.tramTool());
        budgetButtons();
        int right = width - 4 - TOP_BUTTON;
        addRenderableWidget(topButton(right, "citycraft.city.menu", UiButton.glyph(Ui.MENU), this::openMenu));
        help = addRenderableWidget(topButton(right - 21, "citycraft.city.help", UiButton.glyph(Ui.HELP), city::toggleHelp));
        goalTabs.clear();
        for (boolean feats : new boolean[] {false, true}) {
            goalTabs.add(addRenderableWidget(new UiButton(width - 4 - GOALS_WIDTH + 8 + (feats ? (GOALS_WIDTH - 13) / 2 + 3 : 0), BUDGET_Y + 5, (GOALS_WIDTH - 19) / 2, 15,
                    Component.translatable(feats ? "citycraft.feats" : "citycraft.milestones.tab"), false, () -> ClientCity.current().setShowFeats(feats))));
        }
        budget = addRenderableWidget(topButton(right - 42, "citycraft.budget", (g, fx, fy, w, h, color) -> g.renderItem(EMERALD, fx + 1, fy + 1), city::toggleBudget));
        eye = addRenderableWidget(topButton(right - 63, "citycraft.views", UiButton.glyph(Ui.EYE), city::toggleViews));
        int column = 0;
        for (View view : View.values()) {
            UiButton button = UiButton.icon(11 + column % VIEWS_PER_ROW * 23, VIEWS_Y + 19 + column / VIEWS_PER_ROW * 23, 20, 20, Component.translatable(view.key()),
                    (g, fx, fy, w, h, color) -> viewIcon(g, view, fx + 2, fy + 2), () -> city.setView(view));
            button.setTooltip(Tooltip.create(button.getMessage()));
            views.put(view, addRenderableWidget(button));
            column++;
        }
        sun = addRenderableWidget(topButton(right - 84, "citycraft.sun", (g, fx, fy, w, h, color) -> Ui.icon(g, Ui.SUN, fx + 4, fy + 4, 0xFFFFD35A), city::toggleSun));
        sunButtons();
        sound = addRenderableWidget(topButton(right - 105, "citycraft.sound", UiButton.glyph(Ui.SOUND), city::toggleSound));
        volume = addRenderableWidget(new UiSlider(width - 4 - SOUND_WIDTH + 8, BUDGET_Y + 8, SOUND_WIDTH - 16, Component.translatable("citycraft.sound.volume"), 0, 1, SunOptions.VOLUME::get,
                SunOptions.VOLUME::set, SunOptions::save, value -> value < 0.01 ? Component.translatable("citycraft.sound.off") : Component.translatable("citycraft.sound.percent", Math.round(value * 100))));
        addRenderableWidget(topButton(right - 126, "citycraft.city.north", CityScreen::compass, () -> city.camera().faceNorth()));
    }

    private void sunButtons() {
        sunMenu.clear();
        sunSliders.clear();
        int x = width - 4 - SUN_WIDTH + 8;
        int y = BUDGET_Y + 20;
        int inner = SUN_WIDTH - 16;
        sunStill = sunButton(x, y, inner / 2 - 2, "still", () -> {
            if (!SunOptions.MOVES.get()) {
                return;
            }
            // Se queda donde estuviera, para poder pararlo en un buen momento.
            SunOptions.DIRECTION.set((Sun.azimuth(ClientCity.current().sun().hour()) + 360) % 360);
            SunOptions.ELEVATION.set(Math.clamp(Sun.height(ClientCity.current().sun().hour()), SunOptions.LOWEST, 90));
            SunOptions.MOVES.set(false);
        });
        sunMoves = sunButton(x + inner / 2 + 2, y, inner / 2 - 2, "moves", () -> SunOptions.MOVES.set(true));
        slider(new UiSlider(x, y + 22, inner, Component.translatable("citycraft.sun.direction"), 0, 360, SunOptions.DIRECTION::get, SunOptions.DIRECTION::set, SunOptions::save,
                value -> Component.translatable("citycraft.sun.degrees", Math.round(value))));
        slider(new UiSlider(x, y + 46, inner, Component.translatable("citycraft.sun.height"), SunOptions.LOWEST, 90, SunOptions.ELEVATION::get, SunOptions.ELEVATION::set, SunOptions::save,
                value -> value < -3 ? Component.translatable("citycraft.sun.night") : Component.translatable("citycraft.sun.degrees", Math.round(value))));
        shadows = sunButton(x, y + 72, inner, "shadows", () -> SunOptions.SHADOWS.set(!SunOptions.SHADOWS.get()));
        nightLights = sunButton(x, y + 91, inner, "lights", () -> SunOptions.LIGHTS.set(!SunOptions.LIGHTS.get()));
        sunButton(x, y + 116, inner, "reset", SunOptions::reset);
    }

    private void slider(UiSlider slider) {
        sunSliders.add(addRenderableWidget(slider));
        sunMenu.add(slider);
    }

    private UiButton sunButton(int x, int y, int wide, String key, Runnable action) {
        UiButton button = addRenderableWidget(new UiButton(x, y, wide, 16, Component.translatable("citycraft.sun." + key), false, () -> {
            action.run();
            SunOptions.save();
        }));
        button.setTooltip(Tooltip.create(Component.translatable("citycraft.sun." + key + ".desc")));
        sunMenu.add(button);
        return button;
    }

    private void sunPanel(GuiGraphics g, ClientCity city) {
        int x = width - 4 - SUN_WIDTH;
        Ui.panel(g, x, BUDGET_Y, SUN_WIDTH, SUN_HEIGHT);
        Ui.heading(g, Component.translatable("citycraft.sun"), x + 8, BUDGET_Y + 7);
        int minutes = (int) (city.sun().hour() * 60);
        String time = "%02d:%02d".formatted(minutes / 60, minutes % 60 / 10 * 10);
        g.drawString(font, time, x + SUN_WIDTH - 8 - font.width(time), BUDGET_Y + 7, Ui.MUTED, false);
    }

    private void busButtons(BusTool tool) {
        int x = utilityPanelX() + 6;
        int y = utilityPanelY() + 28;
        for (int i = -1; i < BusLine.MOST_LINES; i++) {
            int line = i;
            Component name = line < 0 ? Component.translatable("citycraft.bus.new") : Component.translatable("citycraft.bus.line", line + 1);
            UiButton button = UiButton.icon(x, y, LINE, ROAD_HEIGHT, name, (g, fx, fy, w, h, color) -> {
                if (line < 0) {
                    Ui.icon(g, Ui.PLUS, fx + (w - 7) / 2, fy + (h - 7) / 2, color);
                } else {
                    g.fill(fx + 3, fy + h - 6, fx + w - 3, fy + h - 4, 0xFF000000 | BusTool.color(ClientCity.current().city(), line));
                    String number = String.valueOf(line + 1);
                    g.drawString(font, number, fx + (w - font.width(number) + 1) / 2, fy + 5, color, false);
                }
            }, () -> tool.choose(line));
            button.setTooltip(Tooltip.create(name));
            lines.add(addRenderableWidget(button));
            x += LINE + 2;
        }
        int right = utilityPanelX() + UTILITY_PANEL_WIDTH - 6;
        finishLine = addRenderableWidget(new UiButton(right - 78, y - 23, 78, 18, Component.translatable("citycraft.bus.finish"), true, () -> editor().finish()));
        removeLine = addRenderableWidget(new UiButton(right - 78, y - 23, 78, 18, Component.translatable("citycraft.bus.remove"), false, () -> editor().removeChosen()));
        lineName = new EditBox(font, utilityPanelX() + 31, y - 19, NAME_WIDTH - 8, 10, Component.translatable("citycraft.bus.rename"));
        lineName.setBordered(false);
        lineName.setMaxLength(BusLine.NAME_LENGTH);
        lineName.setTextColor(Ui.TEXT);
        addRenderableWidget(lineName);
        lineTools.clear();
        lineTools.add(UiButton.icon(utilityPanelX() + 7, y - 23, 16, 16, Component.translatable("citycraft.bus.recolor"), (g, fx, fy, w, h, color) -> {
            g.fill(fx + 3, fy + 3, fx + w - 3, fy + h - 3, 0xFF000000 | editor().paint());
        }, () -> editor().recolor()));
        int buses = utilityPanelX() + UTILITY_PANEL_WIDTH / 2;
        lineTools.add(UiButton.icon(buses - 52, y + 25, 13, 13, Component.translatable("citycraft.bus.less"), UiButton.glyph(Ui.MINUS), () -> editor().add(-1)));
        lineTools.add(UiButton.icon(buses + 39, y + 25, 13, 13, Component.translatable("citycraft.bus.more"), UiButton.glyph(Ui.PLUS), () -> editor().add(1)));
        lineTools.forEach(button -> {
            button.setTooltip(Tooltip.create(button.getMessage()));
            addRenderableWidget(button);
        });
        transit.place((width - UTILITY_PANEL_WIDTH) / 2, transitPanelY()).forEach(this::addRenderableWidget);
    }

    private void tramButtons(TramTool tool) {
        for (TransitTool.Page page : TransitTool.Page.values()) {
            String[] sign = switch (page) {
                case BUS -> Ui.BUS;
                case TRAM -> Ui.TRAM;
                case METRO -> Ui.METRO;
                case TRAIN -> Ui.TRAIN;
                case FERRY -> Ui.FERRY;
                case PLANE -> Ui.PLANE;
                case LINES -> Ui.LIST;
            };
            UiButton tab = UiButton.icon(utilityPanelX() + 6 + page.ordinal() * (TAB + 3), utilityPanelY() - TAB - 1, TAB, TAB, Component.translatable(page.key()),
                    (g, fx, fy, w, h, color) -> Ui.icon(g, sign, fx + w / 2 - 5, fy + h / 2 - 5, switch (page) {
                        case BUS -> 0xFFF08A6C;
                        case TRAM -> 0xFFE8604C;
                        case METRO -> 0xFF6CC8F5;
                        case TRAIN -> TRAIN;
                        case FERRY -> FERRY;
                        case PLANE -> PLANE;
                        case LINES -> color;
                    }),
                    () -> ClientCity.current().transitTool().setPage(page));
            tab.setTooltip(Tooltip.create(tab.getMessage()));
            rides.add(addRenderableWidget(tab));
        }
        int x = utilityPanelX() + 6;
        MetroTool metro = ClientCity.current().metroTool();
        for (MetroTool.Mode mode : MetroTool.Mode.values()) {
            String[] glyph = switch (mode) {
                case TUNNEL -> Ui.TUNNEL;
                case STATION -> Ui.METRO;
                case LINE -> Ui.METRO_LINE;
                case REMOVE -> Ui.CROSS;
            };
            UiButton button = UiButton.icon(x + mode.ordinal() * (POWER + 3), utilityPanelY() + 28, POWER, ROAD_HEIGHT, Component.translatable(mode.key()),
                    (g, fx, fy, w, h, color) -> Ui.icon(g, glyph, fx + (w - glyph[0].length()) / 2, fy + (h - glyph.length) / 2, mode == MetroTool.Mode.REMOVE ? Ui.BAD : 0xFF6CC8F5), () -> {
                        if (mode == MetroTool.Mode.LINE) {
                            metro.choose(-1);
                        } else {
                            metro.setMode(mode);
                        }
                    });
            button.setTooltip(Tooltip.create(button.getMessage()));
            digs.put(mode, addRenderableWidget(button));
        }
        TrainTool train = ClientCity.current().trainTool();
        for (TrainTool.Mode mode : TrainTool.Mode.values()) {
            String[] glyph = switch (mode) {
                case TRACK -> Ui.TRACK;
                case HALT -> Ui.TRAM_STOP;
                case TERMINAL -> Ui.TERMINAL;
                case CARGO -> Ui.CARGO;
                case LINE -> Ui.METRO_LINE;
            };
            UiButton button = UiButton.icon(x + mode.ordinal() * (POWER + 3), utilityPanelY() + 28, POWER, ROAD_HEIGHT, Component.translatable(mode.key()),
                    (g, fx, fy, w, h, color) -> Ui.icon(g, glyph, fx + (w - glyph[0].length()) / 2, fy + (h - glyph.length) / 2, TRAIN), () -> {
                        if (mode == TrainTool.Mode.LINE) {
                            train.choose(-1);
                        } else {
                            train.setMode(mode);
                        }
                    });
            button.setTooltip(Tooltip.create(button.getMessage()));
            railways.put(mode, addRenderableWidget(button));
        }
        for (int i = 0; i < Rail.MOST_LINES; i++) {
            int line = i;
            UiButton button = UiButton.icon(x + TrainTool.Mode.values().length * (POWER + 3) + 6 + i * (LINE + 2), utilityPanelY() + 28, LINE, ROAD_HEIGHT, Component.translatable("citycraft.rail.name", line + 1), (g, fx, fy, w, h, color) -> {
                g.fill(fx + 3, fy + h - 6, fx + w - 3, fy + h - 4, 0xFF000000 | TrainTool.color(ClientCity.current().city().rail(), line));
                String number = String.valueOf(line + 1);
                g.drawString(font, number, fx + (w - font.width(number) + 1) / 2, fy + 5, color, false);
            }, () -> train.choose(line));
            button.setTooltip(Tooltip.create(button.getMessage()));
            trainLines.add(addRenderableWidget(button));
        }
        for (PlaneTool.Mode mode : PlaneTool.Mode.values()) {
            String[] glyph = mode == PlaneTool.Mode.AIRPORT ? Ui.PLANE : Ui.PROPELLER;
            UiButton button = UiButton.icon(x + mode.ordinal() * (POWER + 3), utilityPanelY() + 28, POWER, ROAD_HEIGHT, Component.translatable(mode.key()),
                    (g, fx, fy, w, h, color) -> Ui.icon(g, glyph, fx + (w - glyph[0].length()) / 2, fy + (h - glyph.length) / 2, PLANE), () -> ClientCity.current().planeTool().setMode(mode));
            button.setTooltip(Tooltip.create(ClientCity.current().city().budget().allows(mode.building) ? button.getMessage() : locked(button.getMessage(), mode.building)));
            airports.put(mode, addRenderableWidget(button));
        }
        BoatTool boat = ClientCity.current().boatTool();
        for (BoatTool.Mode mode : BoatTool.Mode.values()) {
            String[] glyph = switch (mode) {
                case PIER -> Ui.PIER;
                case LINE -> Ui.METRO_LINE;
                case PORT -> Ui.PORT;
            };
            UiButton button = UiButton.icon(x + mode.ordinal() * (POWER + 3), utilityPanelY() + 28, POWER, ROAD_HEIGHT, Component.translatable(mode.key()),
                    (g, fx, fy, w, h, color) -> Ui.icon(g, glyph, fx + (w - glyph[0].length()) / 2, fy + (h - glyph.length) / 2, FERRY), () -> {
                        if (mode == BoatTool.Mode.LINE) {
                            boat.choose(-1);
                        } else {
                            boat.setMode(mode);
                        }
                    });
            BuildingKind kind = mode.building;
            Component locked = kind == null || ClientCity.current().city().budget().allows(kind) ? button.getMessage() : locked(button.getMessage(), kind);
            button.setTooltip(Tooltip.create(locked));
            harbours.put(mode, addRenderableWidget(button));
        }
        for (int i = 0; i < Boats.MOST_LINES; i++) {
            int line = i;
            UiButton button = UiButton.icon(x + BoatTool.Mode.values().length * (POWER + 3) + 6 + i * (LINE + 2), utilityPanelY() + 28, LINE, ROAD_HEIGHT, Component.translatable("citycraft.boat.name", line + 1), (g, fx, fy, w, h, color) -> {
                g.fill(fx + 3, fy + h - 6, fx + w - 3, fy + h - 4, 0xFF000000 | BoatTool.color(ClientCity.current().city().boats(), line));
                String number = String.valueOf(line + 1);
                g.drawString(font, number, fx + (w - font.width(number) + 1) / 2, fy + 5, color, false);
            }, () -> boat.choose(line));
            button.setTooltip(Tooltip.create(button.getMessage()));
            ferryLines.add(addRenderableWidget(button));
        }
        for (int i = 0; i < Metro.MOST_LINES; i++) {
            int line = i;
            UiButton button = UiButton.icon(x + 4 * (POWER + 3) + 6 + i * (LINE + 2), utilityPanelY() + 28, LINE, ROAD_HEIGHT, Component.translatable("citycraft.metro.name", line + 1), (g, fx, fy, w, h, color) -> {
                g.fill(fx + 3, fy + h - 6, fx + w - 3, fy + h - 4, 0xFF000000 | MetroTool.color(ClientCity.current().city().metro(), line));
                String number = String.valueOf(line + 1);
                g.drawString(font, number, fx + (w - font.width(number) + 1) / 2, fy + 5, color, false);
            }, () -> metro.choose(line));
            button.setTooltip(Tooltip.create(button.getMessage()));
            metroLines.add(addRenderableWidget(button));
        }
        for (TramTool.Mode mode : TramTool.Mode.values()) {
            String[] glyph = switch (mode) {
                case END -> Ui.TRAM_END;
                case MIDDLE -> Ui.TRAM_STOP;
                case REMOVE -> Ui.CROSS;
            };
            UiButton button = UiButton.icon(x, utilityPanelY() + 28, POWER, ROAD_HEIGHT, Component.translatable(mode.key()),
                    (g, fx, fy, w, h, color) -> Ui.icon(g, glyph, fx + (w - glyph[0].length()) / 2, fy + (h - glyph.length) / 2, mode == TramTool.Mode.REMOVE ? Ui.BAD : 0xFFE8604C),
                    () -> tool.setMode(mode));
            button.setTooltip(Tooltip.create(button.getMessage()));
            stations.put(mode, addRenderableWidget(button));
            x += POWER + 3;
        }
    }

    private void budgetButtons() {
        int x = budgetX();
        for (Zone.Group group : Zone.Group.TAXED) {
            int y = BUDGET_Y + 20 + Zone.Group.TAXED.indexOf(group) * TAX_ROW;
            for (int step = -1; step <= 1; step += 2) {
                int change = step;
                UiButton button = UiButton.icon(x + (step < 0 ? 84 : 128), y, 14, TAX_ROW - 1, Component.translatable(step < 0 ? "citycraft.budget.lower" : "citycraft.budget.raise"),
                        UiButton.glyph(step < 0 ? Ui.MINUS : Ui.PLUS), () -> PacketDistributor.sendToServer(
                                new Payloads.SetTax(group, ClientCity.current().city().budget().tax(group) + change)));
                button.setTooltip(Tooltip.create(button.getMessage()));
                taxes.add(addRenderableWidget(button));
            }
        }
        for (Loan loan : Loan.values()) {
            UiButton button = new UiButton(x + 8 + loan.ordinal() * 66, BUDGET_Y + 167, 62, 16, Component.literal(Ui.number(loan.amount)), false,
                    () -> PacketDistributor.sendToServer(new Payloads.Bank(Optional.of(loan))));
            Component terms = Component.translatable("citycraft.budget.terms", Ui.number(loan.payment), loan.days);
            button.setTooltip(Tooltip.create(loan.from == Milestone.HAMLET ? terms : locked(terms, loan.from)));
            loans.put(loan, addRenderableWidget(button));
        }
        repay = addRenderableWidget(new UiButton(x + 8, BUDGET_Y + 167, BUDGET_WIDTH - 16, 16, Component.empty(), false,
                () -> PacketDistributor.sendToServer(new Payloads.Bank(Optional.empty()))));
        menu = addRenderableWidget(new UiButton(width / 2 - 60, height / 2 + 14, 120, 20, Component.translatable("citycraft.broke.menu"), true, this::openMenu));
    }

    private int budgetX() {
        return width - 4 - BUDGET_WIDTH;
    }

    private void roadButtons(RoadTool tool) {
        int left = roadPanelX() + 6;
        int y = roadPanelY() + 28;
        for (int i = 0; i < RoadTool.TYPES.size(); i++) {
            RoadType type = RoadTool.TYPES.get(i);
            UiButton button = UiButton.icon(left + i * (ROAD + 3), y, ROAD, ROAD_HEIGHT, Component.translatable("citycraft.road." + type.id()),
                    (g, fx, fy, w, h, color) -> roadIcon(g, type, fx + 3, fy + h / 2, w - 6), () -> tool.setType(type));
            button.setTooltip(Tooltip.create(Component.translatable("citycraft.road." + type.id() + ".desc")));
            roads.put(type, addRenderableWidget(button));
        }
        for (RoadTool.Page page : RoadTool.Page.values()) {
            UiButton tab = UiButton.icon(left + page.ordinal() * (TAB + 3), roadPanelY() - TAB - 1, TAB, TAB, Component.translatable(page.key()),
                    (g, fx, fy, w, h, color) -> {
                        switch (page) {
                            case TRACE -> roadIcon(g, RoadType.STREET, fx + 3, fy + h / 2, w - 6);
                            case UPGRADE -> Ui.icon(g, Ui.UPGRADE, fx + (w - Ui.UPGRADE[0].length()) / 2, fy + (h - Ui.UPGRADE.length) / 2, color);
                            case JUNCTIONS -> Ui.icon(g, Ui.JUNCTION, fx + (w - Ui.JUNCTION[0].length()) / 2, fy + (h - Ui.JUNCTION.length) / 2, color);
                            case RINGS -> ringIcon(g, RoadType.ROUNDABOUT_TREES, fx + w / 2, fy + h / 2, 7);
                        }
                    }, () -> tool.setPage(page));
            tab.setTooltip(Tooltip.create(tab.getMessage()));
            ways.add(addRenderableWidget(tab));
        }
        for (int i = 0; i < RoadTool.RINGS.size(); i++) {
            RoadType type = RoadTool.RINGS.get(i);
            UiButton button = UiButton.icon(left + i * (ROAD + 3), y, ROAD, ROAD_HEIGHT, Component.translatable("citycraft.road." + type.id()),
                    (g, fx, fy, w, h, color) -> ringIcon(g, type, fx + w / 2, fy + h / 2, type.ring == 2 ? 7 : 9), () -> tool.setRing(type));
            button.setTooltip(Tooltip.create(button.getMessage()));
            rings.put(type, addRenderableWidget(button));
        }
        for (Interchange kind : Interchange.values()) {
            UiButton button = UiButton.icon(left + (RoadTool.RINGS.size() + kind.ordinal()) * (ROAD + 3) + 6, y, ROAD, ROAD_HEIGHT, Component.translatable("citycraft.interchange." + kind.id()),
                    UiButton.glyph(switch (kind) {
                        case DIAMOND -> Ui.DIAMOND;
                        case TRUMPET -> Ui.TRUMPET;
                        case CLOVER -> Ui.CLOVER;
                    }), () -> tool.setInterchange(kind));
            button.setTooltip(Tooltip.create(button.getMessage()));
            interchanges.put(kind, addRenderableWidget(button));
        }
        JunctionTool junction = ClientCity.current().junctionTool();
        crossings.clear();
        int next = 0;
        for (Crossing.Control control : Crossing.Control.values()) {
            crossing(left + next++ * (ROAD + 3), y, "control." + control.id(), switch (control) {
                case AUTO -> Ui.AUTO;
                case LIGHTS -> Ui.LIGHTS;
                case SIGNS -> Ui.SIGN;
            }, () -> junction.setControl(control));
        }
        crossing(left + next++ * (ROAD + 3) + 6, y, "favour.yield", Ui.FAVOUR_YIELD, () -> junction.favour(Crossing.Sign.YIELD));
        crossing(left + next * (ROAD + 3) + 6, y, "favour.stop", Ui.FAVOUR_STOP, () -> junction.favour(Crossing.Sign.STOP));
        int x = left;
        y += ROAD_HEIGHT + 3;
        crossing(left, y, "lanes.normal", Ui.LANES, junction::normal);
        crossing(left + ROAD + 3, y, "lanes.apart", Ui.LANES_APART, junction::apart);
        crossing(left + 2 * (ROAD + 3), y, "lanes.clear", Ui.CROSS, junction::clear);
        for (RoadType.Extra extra : EXTRAS) {
            String[] glyph = switch (extra) {
                case NONE -> Ui.PLAIN;
                case PARKING -> Ui.PARKING;
                case BUS -> Ui.BUS;
                case BIKE -> Ui.BIKE;
                case TRAM -> Ui.TRACK;
                case TRAM_SIDE -> Ui.TRACK_SIDE;
                case WALLS -> Ui.WALLS;
            };
            int tint = switch (extra) {
                case NONE -> Ui.TEXT;
                case PARKING, WALLS -> 0xFF6CC8F5;
                case BUS -> 0xFFF08A6C;
                case BIKE -> 0xFF7FD08A;
                case TRAM, TRAM_SIDE -> 0xFFE8604C;
            };
            UiButton button = UiButton.icon(x, y, ROAD_HEIGHT, ROAD_HEIGHT, Component.translatable("citycraft.road.extra." + extra.id()),
                    (g, fx, fy, w, h, color) -> Ui.icon(g, glyph, fx + (w - glyph[0].length()) / 2, fy + (h - glyph.length) / 2,
                            tool.type().with(extra) == null ? 0xFF6A7888 : extra == RoadType.Extra.NONE ? color : tint),
                    () -> tool.setExtra(extra));
            button.setTooltip(Tooltip.create(button.getMessage()));
            extras.put(extra, addRenderableWidget(button));
            x += ROAD_HEIGHT + 3;
        }
        x = roadPanelX() + roadPanelWidth() - 6 - 4 * ROAD_HEIGHT - 9;
        straight = addRenderableWidget(UiButton.icon(x, y, ROAD_HEIGHT, ROAD_HEIGHT, Component.translatable("citycraft.road.straight"),
                UiButton.glyph(Ui.STRAIGHT), () -> tool.setCorner(false)));
        corner = addRenderableWidget(UiButton.icon(x + ROAD_HEIGHT + 3, y, ROAD_HEIGHT, ROAD_HEIGHT, Component.translatable("citycraft.road.corner"),
                UiButton.glyph(Ui.CORNER), () -> tool.setCorner(true)));
        straight.setTooltip(Tooltip.create(straight.getMessage()));
        over = addRenderableWidget(UiButton.icon(x + 2 * (ROAD_HEIGHT + 3), y, ROAD_HEIGHT, ROAD_HEIGHT, Component.translatable("citycraft.road.over"),
                UiButton.glyph(Ui.OVERPASS), () -> tool.setOver(!tool.over())));
        over.setTooltip(Tooltip.create(Component.translatable("citycraft.hint.key", Component.translatable("citycraft.road.over.desc"), "V")));
        corner.setTooltip(Tooltip.create(corner.getMessage()));
        under = addRenderableWidget(UiButton.icon(x + 3 * (ROAD_HEIGHT + 3), y, ROAD_HEIGHT, ROAD_HEIGHT, Component.translatable("citycraft.road.under"),
                UiButton.glyph(Ui.TUNNEL), () -> tool.setUnder(!tool.under())));
        under.setTooltip(Tooltip.create(Component.translatable("citycraft.hint.key", Component.translatable("citycraft.road.under.desc"), "X")));
    }

    /** Un boton de los de decidir lo que se hace en un cruce. */
    private void crossing(int x, int y, String key, String[] glyph, Runnable action) {
        UiButton button = UiButton.icon(x, y, ROAD, ROAD_HEIGHT, Component.translatable("citycraft.junction." + key), UiButton.glyph(glyph), action);
        button.setTooltip(Tooltip.create(button.getMessage()));
        crossings.put(key, addRenderableWidget(button));
    }

    private void utilityButtons(UtilityTool tool) {
        for (Service.Group group : Service.Group.values()) {
            UiButton tab = UiButton.icon(utilityPanelX() + 6 + group.ordinal() * (TAB + 3), utilityPanelY() - TAB - 1, TAB, TAB, Component.translatable("citycraft.services." + group.id()),
                    (g, fx, fy, w, h, color) -> groupIcon(g, group, fx + w / 2, fy + h / 2), () -> tool.setGroup(group));
            tab.setTooltip(Tooltip.create(tab.getMessage()));
            tabs.put(group, addRenderableWidget(tab));
        }
        Map<Object, Integer> next = new HashMap<>();
        for (UtilityTool.Mode mode : UtilityTool.Mode.values()) {
            int x = utilityPanelX() + 6 + (next.merge(mode.page(), 1, Integer::sum) - 1) * (buttonWidth(mode) + 3);
            UiButton button = UiButton.icon(x, utilityPanelY() + 28, buttonWidth(mode), ROAD_HEIGHT, Component.translatable(mode.key()),
                    (g, fx, fy, w, h, color) -> {
                        utilityIcon(g, mode, fx + (w - 16) / 2, fy + (h - 16) / 2);
                        if (mode.building != null && !ClientCity.current().city().budget().allows(mode.building)) {
                            g.pose().pushPose();
                            g.pose().translate(0, 0, 200);
                            g.fill(fx + 1, fy + 1, fx + w - 1, fy + h - 1, 0xB018212D);
                            g.pose().popPose();
                        }
                    }, () -> tool.setMode(mode));
            button.setTooltip(Tooltip.create(mode.building == null || ClientCity.current().city().budget().allows(mode.building) ? button.getMessage()
                    : locked(button.getMessage(), mode.building)));
            utilities.put(mode, addRenderableWidget(button));
        }
    }

    /** En las pestanas con muchas cosas, los botones son mas estrechos. */
    private static int buttonWidth(UtilityTool.Mode mode) {
        return mode.shelf != null || mode.building != null && (mode.building.service == Service.LEISURE || mode.building.isWonder()) ? ZONE : POWER;
    }

    private void industryButtons(UtilityTool tool) {
        for (UtilityTool.Shelf shelf : UtilityTool.Shelf.values()) {
            UiButton tab = UiButton.icon(utilityPanelX() + 6 + shelf.ordinal() * (TAB + 3), utilityPanelY() - TAB - 1, TAB, TAB, Component.translatable(shelf.key()),
                    (g, fx, fy, w, h, color) -> g.renderItem(shelfIcon(shelf), fx + (w - 16) / 2, fy + (h - 16) / 2), () -> tool.setShelf(shelf));
            tab.setTooltip(Tooltip.create(tab.getMessage()));
            shelves.put(shelf, addRenderableWidget(tab));
        }
        industry = new IndustryPanel(industry.chosen());
        industry.place(utilityPanelX(), productionY()).forEach(this::addRenderableWidget);
    }

    private static ItemStack shelfIcon(UtilityTool.Shelf shelf) {
        return switch (shelf) {
            case PRODUCTION -> IndustryPanel.icon(Good.MACHINES);
            case GENERAL -> IndustryPanel.icon(BuildingKind.WAREHOUSE_SMALL);
            case RAW -> IndustryPanel.icon(Good.LOGS);
            case MATERIALS -> IndustryPanel.icon(Good.PLANKS);
            case HEAVY -> IndustryPanel.icon(Good.STEEL);
            case GOODS -> IndustryPanel.icon(Good.BREAD);
            case SHOPS -> EMERALD;
        };
    }

    private int productionY() {
        return height - BAR - TOOL - 8 - IndustryPanel.HEIGHT - 4;
    }

    /** Donde empieza el panel de la herramienta que se tiene, sin sus pestanas. */
    private int panelTop(ClientCity city) {
        return city.utilityTool().isPlanning() ? productionY() : city.transitTool().isOpen(TransitTool.Page.LINES) ? transitPanelY() : utilityPanelY();
    }

    private void zoneButtons(ZoneTool tool) {
        int x = utilityPanelX() + 6;
        for (int i = 0; i <= Zone.SHOWN.size(); i++) {
            Zone zone = i < Zone.SHOWN.size() ? Zone.SHOWN.get(i) : null;
            UiButton button = UiButton.icon(x, utilityPanelY() + 28, ZONE, ROAD_HEIGHT, Component.translatable(zoneKey(zone)),
                    (g, fx, fy, w, h, color) -> zoneIcon(g, zone, fx + w / 2, fy + h / 2), () -> tool.setZone(zone));
            button.setTooltip(Tooltip.create(button.getMessage()));
            zones.put(Optional.ofNullable(zone), addRenderableWidget(button));
            x += ZONE + 3;
        }
    }

    private void districtButtons(DistrictTool tool) {
        for (DistrictTool.Page page : DistrictTool.Page.values()) {
            boolean district = page == DistrictTool.Page.RULES;
            UiButton tab = UiButton.icon(utilityPanelX() + 6 + page.ordinal() * (TAB + 3), utilityPanelY() - TAB - 1, TAB, TAB,
                    Component.translatable(page == DistrictTool.Page.BRANCHES ? "citycraft.specialities" : district ? "citycraft.districts" : "citycraft.tool.zones"),
                    (g, fx, fy, w, h, color) -> {
                        if (page == DistrictTool.Page.BRANCHES) {
                            g.renderItem(IndustryPanel.icon(Branch.LOGGING), fx + (w - 16) / 2, fy + (h - 16) / 2);
                            return;
                        }
                        for (int part = 0; part < 4; part++) {
                            int left = fx + w / 2 - 5 + part % 2 * 6;
                            int top = fy + h / 2 - 5 + part / 2 * 6;
                            int paint = 0xFF000000 | (district ? DistrictTool.color(part < 3 ? 0 : 1) : new int[] {0x7ED957, 0x63C5F2, 0xF2C230, 0x3FBF55}[part]);
                            g.fill(left, top, left + (district ? 6 : 5), top + (district ? 6 : 5), paint);
                        }
                    }, () -> tool.setPage(page));
            tab.setTooltip(Tooltip.create(tab.getMessage()));
            areas.add(addRenderableWidget(tab));
        }
        int x = utilityPanelX() + 8;
        int y = utilityPanelY();
        for (int i = 0; i <= Districts.MOST; i++) {
            int id = i < Districts.MOST ? i : Districts.NONE;
            UiButton button = UiButton.icon(x + i * (SWATCH + 3), y + 21, SWATCH, SWATCH, Component.translatable(id == Districts.NONE ? "citycraft.district.none" : "citycraft.district.name", id + 1),
                    (g, fx, fy, w, h, color) -> {
                        if (id == Districts.NONE) {
                            Ui.icon(g, Ui.CROSS, fx + (w - Ui.CROSS[0].length()) / 2, fy + (h - Ui.CROSS.length) / 2, Ui.BAD);
                        } else {
                            boolean used = ClientCity.current().city().districts().all().containsKey(id);
                            g.fill(fx + 4, fy + 4, fx + w - 4, fy + h - 4, 0xFF000000 | DistrictTool.color(id));
                            if (!used) {
                                g.fill(fx + 6, fy + 6, fx + w - 6, fy + h - 6, Ui.RAISED);
                            }
                        }
                    }, () -> tool.choose(id));
            districts.put(id, addRenderableWidget(button));
        }
        for (District.Rule rule : District.Rule.values()) {
            UiButton button = UiButton.icon(x + rule.ordinal() * (POWER + 3), y + 43, POWER, ROAD_HEIGHT, Component.translatable("citycraft.district." + rule.id()),
                    (g, fx, fy, w, h, color) -> ruleIcon(g, rule, fx + (w - 16) / 2, fy + (h - 16) / 2), () -> tool.toggle(rule));
            button.setTooltip(Tooltip.create(Component.translatable("citycraft.district.rule", button.getMessage(), Component.translatable("citycraft.district." + rule.id() + ".desc", ruleFigures(rule)))));
            rules.put(rule, addRenderableWidget(button));
        }
        for (int i = 0; i <= Branch.values().length; i++) {
            Branch branch = i == 0 ? null : Branch.values()[i - 1];
            UiButton button = UiButton.icon(x + i * (SPECIAL + 3), y + 43, SPECIAL, ROAD_HEIGHT, branch == null ? Component.translatable("citycraft.branch.none") : IndustryPanel.name(branch),
                    (g, fx, fy, w, h, color) -> {
                        if (branch == null) {
                            zoneIcon(g, Zone.INDUSTRY, fx + w / 2, fy + h / 2);
                            return;
                        }
                        g.renderItem(IndustryPanel.icon(branch), fx + (w - 16) / 2, fy + (h - 16) / 2);
                        if (!ClientCity.current().city().budget().reached(branch.from)) {
                            IndustryPanel.shade(g, fx, fy, w, h);
                        }
                    }, () -> tool.specialise(branch));
            button.setTooltip(Tooltip.create(branch == null ? Component.translatable("citycraft.branch.none.desc") : IndustryPanel.describe(branch)));
            specialities.put(Optional.ofNullable(branch), addRenderableWidget(button));
        }
        removeDistrict = addRenderableWidget(new UiButton(x + UTILITY_PANEL_WIDTH - 16 - 88, y + 45, 88, 18, Component.translatable("citycraft.district.remove"), false, tool::remove));
        districtName = new EditBox(font, x + 4, y + 7, NAME_WIDTH - 8, 10, Component.translatable("citycraft.district.rename"));
        districtName.setBordered(false);
        districtName.setMaxLength(District.NAME_LENGTH);
        districtName.setTextColor(Ui.TEXT);
        addRenderableWidget(districtName);
    }

    /** Las cifras que dice la explicacion de cada norma. */
    private static Object[] ruleFigures(District.Rule rule) {
        return switch (rule) {
            case LOW_BUILDINGS -> new Object[0];
            case LOW_TAX -> new Object[] {100 - rule.tax};
            case HIGH_TAX -> new Object[] {rule.tax - 100};
            case CLEAN -> new Object[] {100 - District.CLEAN_TAX};
            case CARE -> new Object[] {District.CARE_COST};
        };
    }

    private static void ruleIcon(GuiGraphics g, District.Rule rule, int x, int y) {
        ItemStack stack = RULE_ICONS.get(rule);
        if (stack != null) {
            g.renderItem(stack, x, y);
        } else if (rule == District.Rule.LOW_BUILDINGS) {
            zoneIcon(g, Zone.RES_LOW, x + 8, y + 8);
        } else {
            boolean up = rule == District.Rule.HIGH_TAX;
            g.renderItem(EMERALD, x - 5, y);
            for (int i = 0; i < 5; i++) {
                int row = up ? y + 4 + i : y + 12 - i;
                g.fill(x + 15 - i, row, x + 16 + i, row + 1, up ? Ui.BAD : Ui.MONEY);
            }
        }
    }

    private void districtPanel(GuiGraphics g, ClientCity city) {
        DistrictTool tool = city.districtTool();
        District district = tool.district();
        int x = utilityPanelX();
        int y = utilityPanelY();
        Ui.panel(g, x, y, UTILITY_PANEL_WIDTH, UTILITY_PANEL);
        if (district == null) {
            Ui.heading(g, Component.translatable(tool.chosen() == Districts.NONE ? "citycraft.district.none" : "citycraft.district.new"), x + 8, y + 7);
            g.drawString(font, Component.translatable(tool.chosen() == Districts.NONE ? "citycraft.district.none.desc"
                    : tool.isSpecialising() ? "citycraft.specialities.desc" : "citycraft.district.new.desc"), x + 8, y + 50, Ui.MUTED, false);
            return;
        }
        Ui.box(g, x + 7, y + 4, NAME_WIDTH, 14, districtName.isFocused() ? Ui.HOVER : Ui.RAISED, districtName.isFocused() ? Ui.ACCENT : Ui.LINE);
        if (tool.isSpecialising()) {
            Component name = district.branch() == null ? Component.translatable("citycraft.branch.none") : IndustryPanel.name(district.branch());
            g.drawString(font, name, x + UTILITY_PANEL_WIDTH - 8 - font.width(name), y + 7, district.branch() == null ? Ui.MUTED : Ui.TEXT, false);
            return;
        }
        // Lo que pasa dentro de cada edificio solo lo sabe el servidor: aqui se reparten los vecinos entre las viviendas.
        int housing = 0;
        int here = 0;
        for (Building building : city.city().utilities().buildings()) {
            if (building.kind().zone != null && building.kind().zone.group == Zone.Group.HOMES && !building.abandoned()) {
                housing += building.room();
                here += city.city().districts().at(building.key()) == tool.chosen() ? building.room() : 0;
            }
        }
        int people = housing == 0 ? 0 : (int) Math.round((double) city.city().population() * here / housing);
        figure(g, "district.people", people, x + UTILITY_PANEL_WIDTH - 8, y + 7, 1, false);
    }

    /** El nombre de cada barrio, sobre el mapa. */
    private void districtNames(GuiGraphics g, ClientCity city) {
        Districts now = city.city().districts();
        if (placed != now) {
            placed = now;
            places.clear();
            now.all().keySet().forEach(id -> {
                List<Integer> cells = now.cells(id);
                if (!cells.isEmpty()) {
                    double x = cells.stream().mapToInt(Road::nodeX).average().orElse(0);
                    double z = cells.stream().mapToInt(Road::nodeZ).average().orElse(0);
                    double wx = (x + 0.5) * Grid.CELL;
                    double wz = (z + 0.5) * Grid.CELL;
                    places.put(id, new Vec3(wx, city.landscape().standY(wx, wz), wz));
                }
            });
        }
        places.forEach((id, place) -> {
            Vec2 at = city.camera().project(place, aspect());
            if (at.x < 0 || at.x > 1 || at.y < 0 || at.y > 1) {
                return;
            }
            Component name = DistrictTool.name(id, now.all().get(id));
            int w = font.width(name) + 12;
            int x = Math.round(at.x * width) - w / 2;
            int y = Math.round(at.y * height) - 8;
            if (y + 15 > height - BAR) {
                return;
            }
            Ui.box(g, x, y, w, 15, Ui.PANEL, 0xFF000000 | DistrictTool.color(id));
            g.drawString(font, name, x + 6, y + 4, Ui.TEXT, false);
        });
    }

    /** Deja de escribir el nombre y lo manda. @return si se estaba escribiendo */
    private boolean stopNaming() {
        if (lineName != null && lineName.isFocused()) {
            if (editor().chosen() >= 0) {
                editor().rename(lineName.getValue().strip());
            }
            setFocused(null);
            return true;
        }
        if (districtName == null || !districtName.isFocused()) {
            return false;
        }
        ClientCity.current().districtTool().rename(naming, districtName.getValue());
        setFocused(null);
        return true;
    }

    /** Donde se esta escribiendo, si se escribe en alguna parte. */
    @Nullable
    private EditBox typing() {
        return districtName != null && districtName.isFocused() ? districtName : lineName != null && lineName.isFocused() ? lineName : null;
    }

    private int transitPanelY() {
        return height - BAR - TOOL - 8 - TransitPanel.HEIGHT - 4;
    }

    private static String zoneKey(@Nullable Zone zone) {
        return "citycraft.zone." + (zone == null ? "none" : zone.id());
    }

    private static void zoneIcon(GuiGraphics g, @Nullable Zone zone, int centerX, int centerY) {
        String[] glyph = zone == null ? Ui.CROSS : switch (zone) {
            case RES_LOW -> Ui.HOUSE;
            case RES_HIGH -> Ui.FLATS;
            case COM_LOW -> Ui.SHOP;
            case COM_HIGH -> Ui.OFFICES;
            case INDUSTRY -> Ui.FACTORY;
            case OFFICES -> Ui.BRIEFCASE;
            case LEISURE_LOW -> Ui.GLASS;
            case LEISURE_HIGH -> Ui.WHEEL;
            case CULTURE_LOW -> Ui.PAINTING;
            case CULTURE_HIGH -> Ui.TEMPLE;
        };
        Ui.icon(g, glyph, centerX - glyph[0].length() / 2, centerY - glyph.length / 2, zone == null ? Ui.BAD : ZONE_COLORS.get(zone));
    }

    private int utilityPanelX() {
        return (width - UTILITY_PANEL_WIDTH) / 2;
    }

    private int utilityPanelY() {
        return height - BAR - TOOL - 8 - UTILITY_PANEL - 4;
    }

    private static int roadPanelWidth() {
        return RoadTool.TYPES.size() * (ROAD + 3) + 9;
    }

    private int roadPanelX() {
        return (width - roadPanelWidth()) / 2;
    }

    private int roadPanelY() {
        return height - BAR - TOOL - 8 - ROAD_PANEL - 4;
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
        ClientCity city = ClientCity.current();
        if (city != null && city.landTool().isOpen()) {
            city.dropTool();
            city.camera().settle(); // que no se guarde la partida mirando desde ahi arriba
        }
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
        if (hidden) {
            // Solo la ciudad, para las fotos.
            city.busTool().hover(null);
            city.tramTool().hover(null);
            city.metroTool().hover(null);
            city.trainTool().hover(null);
            city.boatTool().hover(null);
            city.planeTool().hover(null);
            city.zoneTool().hover(null);
            city.districtTool().hover(null);
            city.utilityTool().hover(null);
            city.roadTool().hover(null);
            return;
        }
        if (city.city().budget().milestone() != drawnFor || !city.city().budget().feats().done().equals(drawnFeats)) {
            rebuildWidgets(); // hay botones que dicen lo que falta para abrirse
        }
        makeRoom(city);
        speeds.forEach((speed, button) -> button.setSelected(speed == city.speed()));
        tools.forEach((tool, button) -> button.setSelected(tool == city.tool()));
        help.setSelected(city.showHelp());
        budget.setSelected(city.showBudget());
        eye.setSelected(city.view() != null);
        sun.setSelected(city.showSun());
        closeGuide.visible = city.firstStep() != null && !city.landTool().isOpen() && city.view() == null && !city.showsDeposits() && !city.showHelp() && !city.utilityTool().isPlanning();
        openGuide.visible = city.showHelp() && !SunOptions.GUIDE.get() && city.city().budget().milestone() == Milestone.HAMLET;
        sound.setSelected(city.showSound());
        volume.visible = city.showSound();
        goalTabs.forEach(tab -> {
            tab.visible = city.showGoals();
            tab.setSelected(city.showFeats() == (goalTabs.indexOf(tab) == 1));
        });
        sunMenu.forEach(widget -> widget.visible = city.showSun());
        sunSliders.forEach(slider -> slider.active = !SunOptions.MOVES.get());
        sunStill.setSelected(!SunOptions.MOVES.get());
        sunMoves.setSelected(SunOptions.MOVES.get());
        shadows.setSelected(SunOptions.SHADOWS.get());
        nightLights.setSelected(SunOptions.LIGHTS.get());
        views.forEach((view, button) -> {
            button.visible = showsViews(city) && !smallViews && !city.showsDeposits();
            button.setSelected(view == city.view());
        });
        boolean broke = city.city().budget().broke();
        if (broke && city.tool() != null) {
            city.dropTool();
        }
        if (broke && city.showBudget()) {
            city.toggleBudget();
        }
        if (broke && city.showGoals()) {
            city.toggleGoals();
        }
        if (broke && city.showSun()) {
            city.toggleSun();
        }
        budget.visible = !broke;
        tools.values().forEach(button -> button.visible = !broke);
        menu.visible = broke;
        boolean owes = city.city().budget().loan() != null;
        taxes.forEach(button -> button.visible = city.showBudget());
        loans.forEach((loan, button) -> {
            button.visible = city.showBudget() && !owes && !city.city().budget().creative();
            button.active = city.city().budget().reached(loan.from);
        });
        repay.visible = city.showBudget() && owes;
        repay.active = city.city().money() >= city.city().budget().owed();
        repay.setMessage(Component.translatable("citycraft.budget.repay", Ui.number(city.city().budget().owed())));
        RoadTool road = city.roadTool();
        roads.forEach((type, button) -> {
            button.visible = city.tool() == Tool.ROADS && road.page().lays();
            button.active = road.page() == RoadTool.Page.TRACE || type != RoadType.RAMP;
            button.setSelected(type == road.type().base);
        });
        extras.forEach((extra, button) -> {
            button.visible = city.tool() == Tool.ROADS && road.page().lays();
            button.active = road.type().with(extra) != null;
            button.setSelected(extra == road.type().extra);
        });
        over.setSelected(road.over());
        under.setSelected(road.under());
        under.active = road.type() != RoadType.RAMP;
        under.visible = over.visible = straight.visible = corner.visible = city.tool() == Tool.ROADS && road.page() == RoadTool.Page.TRACE;
        for (int i = 0; i < ways.size(); i++) {
            ways.get(i).visible = city.tool() == Tool.ROADS;
            ways.get(i).setSelected(road.page().ordinal() == i);
        }
        int node = city.tool() == Tool.ROADS && road.page() == RoadTool.Page.JUNCTIONS ? city.junctionTool().node() : -1;
        crossings.forEach((key, button) -> button.visible = node >= 0);
        if (node >= 0) {
            Crossing crossing = city.junctionTool().crossing();
            for (Crossing.Control control : Crossing.Control.values()) {
                crossings.get("control." + control.id()).setSelected(crossing.control() == control);
            }
            crossings.get("control.lights").active = city.city().roads().takesLights(node);
            crossings.get("favour.yield").active = crossings.get("favour.stop").active = city.city().roads().at(node).size() > 2;
            crossings.get("lanes.normal").setSelected(crossing.links() == null);
        }
        rings.forEach((type, button) -> {
            button.visible = city.tool() == Tool.ROADS && road.page() == RoadTool.Page.RINGS;
            button.setSelected(type == road.ring() && road.interchange() == null);
        });
        interchanges.forEach((kind, button) -> {
            button.visible = city.tool() == Tool.ROADS && road.page() == RoadTool.Page.RINGS;
            button.setSelected(kind == road.interchange());
        });
        straight.setSelected(!road.corner());
        corner.setSelected(road.corner());
        UtilityTool utility = city.utilityTool();
        utilities.forEach((mode, button) -> {
            button.visible = city.tool() == mode.tool && mode.page().equals(utility.mode().page()) && !utility.isPlanning();
            button.active = mode.building == null || city.city().budget().allows(mode.building);
            button.setSelected(mode == utility.mode());
        });
        tabs.forEach((group, button) -> {
            button.visible = city.tool() == Tool.SERVICES;
            button.setSelected(group == utility.mode().group());
        });
        shelves.forEach((shelf, button) -> {
            button.visible = city.tool() == Tool.INDUSTRY;
            button.setSelected(shelf == utility.shelf());
            button.setY(panelTop(city) - TAB - 1);
        });
        industry.update(utility.isPlanning());
        zones.forEach((zone, button) -> {
            button.visible = city.tool() == Tool.ZONES && !city.districtTool().isOpen();
            button.setSelected(zone.orElse(null) == city.zoneTool().zone());
        });
        DistrictTool barrio = city.districtTool();
        for (int i = 0; i < areas.size(); i++) {
            areas.get(i).visible = city.tool() == Tool.ZONES;
            areas.get(i).setSelected(barrio.page().ordinal() == i);
        }
        districts.forEach((id, button) -> {
            button.visible = barrio.isOpen();
            button.setSelected(id == barrio.chosen());
        });
        District chosen = barrio.isOpen() ? barrio.district() : null;
        rules.forEach((rule, button) -> {
            button.visible = chosen != null && !barrio.isSpecialising();
            button.setSelected(chosen != null && chosen.has(rule));
        });
        specialities.forEach((branch, button) -> {
            button.visible = chosen != null && barrio.isSpecialising();
            button.active = branch.isEmpty() || city.city().budget().reached(branch.get().from);
            button.setSelected(chosen != null && chosen.branch() == branch.orElse(null));
        });
        removeDistrict.visible = chosen != null && !barrio.isSpecialising();
        if (chosen == null) {
            if (districtName.isFocused()) {
                stopNaming();
            }
        } else if (!districtName.isFocused() && !districtName.getValue().equals(chosen.name())) {
            districtName.setValue(chosen.name());
        }
        districtName.visible = chosen != null;
        districtName.setHint(Component.translatable("citycraft.district.name", barrio.chosen() + 1).withColor(Ui.MUTED));
        TramTool tram = city.tramTool();
        for (int i = 0; i < rides.size(); i++) {
            rides.get(i).visible = city.tool() == Tool.TRANSPORT;
            rides.get(i).setSelected(city.transitTool().page().ordinal() == i);
            rides.get(i).setY((city.transitTool().isOpen(TransitTool.Page.LINES) ? transitPanelY() : utilityPanelY()) - TAB - 1);
        }
        stations.forEach((mode, button) -> {
            button.visible = tram.isOpen();
            button.setSelected(mode == tram.mode());
        });
        boolean busOpen = city.transitTool().isOpen(TransitTool.Page.BUS);
        transit.update(city.transitTool().isOpen(TransitTool.Page.LINES));
        BusTool bus = city.busTool();
        for (int i = 0; i < lines.size(); i++) {
            lines.get(i).visible = busOpen && i <= city.city().lines().size();
            lines.get(i).setSelected(i - 1 == bus.chosen());
        }
        MetroTool metro = city.metroTool();
        boolean ready = city.city().budget().reached(Metro.FROM);
        digs.forEach((mode, button) -> {
            button.visible = metro.isOpen();
            button.active = ready;
            button.setSelected(mode == metro.mode() && metro.chosen() < 0);
        });
        for (int i = 0; i < metroLines.size(); i++) {
            metroLines.get(i).visible = metro.isOpen() && i < city.city().metro().lines().size();
            metroLines.get(i).setSelected(i == metro.chosen());
        }
        TrainTool train = city.trainTool();
        boolean trainReady = city.city().budget().reached(Rail.FROM);
        railways.forEach((mode, button) -> {
            button.visible = train.isOpen();
            button.active = trainReady;
            button.setSelected(mode == train.mode() && train.chosen() < 0);
        });
        for (int i = 0; i < trainLines.size(); i++) {
            trainLines.get(i).visible = train.isOpen() && i < city.city().rail().lines().size();
            trainLines.get(i).setSelected(i == train.chosen());
        }
        PlaneTool plane = city.planeTool();
        airports.forEach((mode, button) -> {
            button.visible = plane.isOpen();
            button.active = city.city().budget().allows(mode.building);
            button.setSelected(mode == plane.mode());
        });
        BoatTool boat = city.boatTool();
        harbours.forEach((mode, button) -> {
            button.visible = boat.isOpen();
            button.active = city.city().budget().reached(mode.building == null ? Boats.FROM : mode.building.from);
            button.setSelected(mode == boat.mode() && boat.chosen() < 0);
        });
        for (int i = 0; i < ferryLines.size(); i++) {
            ferryLines.get(i).visible = boat.isOpen() && i < city.city().boats().lines().size();
            ferryLines.get(i).setSelected(i == boat.chosen());
        }
        boolean lineOpen = boat.isOpen() && boat.mode() == BoatTool.Mode.LINE || busOpen || metro.isOpen() && metro.mode() == MetroTool.Mode.LINE || train.isOpen() && train.mode() == TrainTool.Mode.LINE;
        LineEditor editor = editor();
        finishLine.visible = lineOpen && editor.chosen() < 0;
        finishLine.active = editor.canFinish();
        boolean editing = lineOpen && editor.chosen() >= 0;
        removeLine.visible = editing;
        lineTools.forEach(button -> button.visible = editing);
        if (!editing) {
            if (lineName.isFocused()) {
                setFocused(null);
            }
        } else {
            lineTools.get(1).active = editor.vehicles() > 1;
            lineTools.get(2).active = editor.vehicles() < editor.mostVehicles();
            if (!lineName.isFocused() && !lineName.getValue().equals(editor.name())) {
                lineName.setValue(editor.name());
            }
            lineName.setHint(Component.translatable(busOpen ? "citycraft.bus.line" : train.isOpen() ? "citycraft.rail.name" : boat.isOpen() ? "citycraft.boat.name" : "citycraft.metro.name", editor.chosen() + 1).withColor(Ui.MUTED));
        }
        lineName.visible = editing;
        boolean free = !overHud(mouseX, mouseY);
        bus.hover(free && busOpen ? pick(city) : null);
        tram.hover(free && tram.isOpen() ? pick(city) : null);
        metro.hover(free && metro.isOpen() && ready ? pick(city) : null);
        train.hover(free && train.isOpen() && trainReady ? pick(city) : null);
        boat.hover(free && boat.isOpen() ? pick(city) : null);
        plane.hover(free && plane.isOpen() ? pick(city) : null);
        barrio.hover(free && barrio.isOpen() ? pick(city) : null);
        city.zoneTool().hover(free && city.tool() == Tool.ZONES && !barrio.isOpen() ? pick(city) : null);
        inspect(free && city.tool() == null && !broke ? pick(city) : null, city);
        utility.hover(free && isUtility(city.tool()) ? pick(city) : null);
        city.landTool().hover(free && city.landTool().isOpen() ? pick(city) : null);
        road.hover(free && (city.tool() == Tool.ROADS || city.tool() == Tool.BULLDOZE) ? pick(city) : null);
        if (wrecking && city.tool() == Tool.BULLDOZE) {
            road.demolish();
        }
        if (city.landTool().isOpen()) {
            prices(g, city);
        }
        bar(g, city);
        int count = Tool.values().length;
        int trayWidth = count * (TOOL + 3) + 5;
        if (!broke) {
            Ui.panel(g, (width - trayWidth) / 2, height - BAR - TOOL - 8, trayWidth, TOOL + 9);
        }
        if (barrio.isOpen()) {
            districtNames(g, city);
        }
        if (city.landTool().isOpen()) {
            alerts.clear(); // ahi va lo que se explica de las casillas
        } else {
            warnings(g, city);
        }
        if (closeGuide.visible) {
            guide(g, city, city.firstStep());
        }
        if (barrio.isSpecialising()) {
            Ui.panel(g, 4, VIEWS_Y, VIEWS_WIDTH, LEGEND_HEIGHT);
            Ui.heading(g, Component.translatable("citycraft.view.resources"), 12, VIEWS_Y + 7);
            resources(g, VIEWS_Y + 20);
        } else if (showsViews(city)) {
            viewPanel(g, city, city.view());
        }
        if (city.showBudget()) {
            budgetPanel(g, city);
        }
        if (city.showSun()) {
            sunPanel(g, city);
        }
        if (city.showSound()) {
            Ui.panel(g, width - 4 - SOUND_WIDTH, BUDGET_Y, SOUND_WIDTH, SOUND_HEIGHT);
        }
        gifts.clear();
        if (city.showGoals()) {
            goalsPanel(g, city);
        }
        if (broke) {
            lost(g, city.city().budget());
        }
        if (city.tool() == Tool.ROADS) {
            roadPanel(g, road);
        } else if (utility.isPlanning()) {
            industry.draw(g, city, UTILITY_PANEL_WIDTH);
        } else if (isUtility(city.tool())) {
            utilityPanel(g, city);
        } else if (barrio.isOpen()) {
            districtPanel(g, city);
        } else if (city.tool() == Tool.ZONES) {
            zonePanel(g, city);
        } else if (tram.isOpen()) {
            tramPanel(g, city);
        } else if (metro.isOpen()) {
            metroPanel(g, city);
        } else if (train.isOpen()) {
            trainPanel(g, city);
        } else if (boat.isOpen()) {
            boatPanel(g, city);
        } else if (plane.isOpen()) {
            planePanel(g, city);
        } else if (city.transitTool().isOpen(TransitTool.Page.LINES)) {
            transit.draw(g, city, UTILITY_PANEL_WIDTH);
        } else if (city.tool() == Tool.TRANSPORT) {
            busPanel(g, city);
        } else if (city.tool() != null) {
            toolPanel(g, city.tool());
        }
        if (city.showHelp()) {
            help(g);
        }
        super.render(g, mouseX, mouseY, partialTick);
        if (city.reached() != null) {
            party(g, city, city.reached());
        } else if (city.won() != null) {
            won(g, city, city.won());
        }
        List<Component> hint = utility.isPlanning() ? industry.hint(city, mouseX, mouseY) : List.of();
        if (!hint.isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            card(g, hint, 0, mouseX, mouseY);
            g.pose().popPose();
        } else if (overFeat(city, mouseX, mouseY) != null) {
            Feat feat = overFeat(city, mouseX, mouseY);
            List<Component> about = new ArrayList<>(List.of(Component.translatable("citycraft.feat." + feat.id()), Component.translatable("citycraft.feat." + feat.id() + ".goal", Ui.number(feat.goal))));
            about.add(Component.translatable("citycraft.feats.opens", Component.translatable("citycraft.build." + feat.wonder().id())));
            if (feat.isStreak() && city.city().population() < Feats.FROM) {
                about.add(Component.translatable("citycraft.feats.from", Ui.number(Feats.FROM)));
            }
            card(g, about, 0, mouseX, mouseY);
        } else if (free && inspected != null) {
            inspection(g, city, mouseX, mouseY);
        } else if (free && city.zoneTool().hoverReason() != null) {
            Stall.Reason reason = city.zoneTool().hoverReason();
            card(g, List.of(Component.translatable(zoneKey(city.zoneTool().hoverZone())), stallText(city.zoneTool().hoverZone(), reason)),
                    reason == Stall.Reason.SOON || reason == Stall.Reason.NO_DEMAND ? 0 : 1, mouseX, mouseY);
        } else if (free && city.landTool().isOpen()) {
            if (city.landTool().hover() >= 0) {
                parcel(g, city, city.landTool().hover(), mouseX, mouseY);
            }
        } else if (free) {
            label(g, city, mouseX, mouseY);
        } else if (mouseY >= height - BAR && mouseX >= metersX && mouseX < metersX + METERS_WIDTH) {
            card(g, demandTexts(city), 0, mouseX, mouseY);
        } else if (mouseY >= height - BAR && mouseX >= peopleX && mouseX < moneyX) {
            Milestone now = city.city().budget().milestone();
            card(g, now.next() == null ? List.of(name(now)) : List.of(name(now), Component.translatable("citycraft.milestones.missing",
                    Ui.number(Math.max(1, now.next().population - city.city().population())), name(now.next()))), 0, mouseX, mouseY);
        } else if (mouseY >= height - BAR && mouseX >= moneyX) {
            long balance = city.accounts().balance();
            card(g, List.of(Component.translatable("citycraft.budget"), Component.translatable("citycraft.budget.daily", signed(balance))), balance < 0 ? 1 : 0, mouseX, mouseY);
        } else {
            gifts.forEach((corner, what) -> {
                if (mouseX >= corner[0] && mouseX < corner[0] + PRIZE && mouseY >= corner[1] && mouseY < corner[1] + PRIZE) {
                    g.pose().pushPose();
                    g.pose().translate(0, 0, 400);
                    card(g, List.of(what), 0, mouseX, mouseY);
                    g.pose().popPose();
                }
            });
        }
    }

    /** Con la posicion exacta del raton: la de la interfaz va a saltos de varios pixeles. */
    private Vec3 pick(ClientCity city) {
        return city.camera().pick(minecraft.mouseHandler.xpos() / minecraft.getWindow().getScreenWidth(),
                minecraft.mouseHandler.ypos() / minecraft.getWindow().getScreenHeight(), aspect());
    }

    private void roadPanel(GuiGraphics g, RoadTool tool) {
        int x = roadPanelX();
        int y = roadPanelY();
        int w = roadPanelWidth();
        Ui.panel(g, x, y, w, ROAD_PANEL);
        if (tool.page() == RoadTool.Page.JUNCTIONS) {
            JunctionTool junction = ClientCity.current().junctionTool();
            Ui.heading(g, Component.translatable("citycraft.roads.junctions"), x + 8, y + 6);
            String step = junction.node() < 0 ? "pick" : junction.hasSource() ? "to" : "from";
            g.drawString(font, Component.translatable("citycraft.junction." + step), x + 8, y + 17, Ui.MUTED, false);
            if (junction.node() < 0) {
                Ui.paragraph(g, Component.translatable("citycraft.junction.about"), x + 8, y + 32, w - 16, Ui.TEXT);
            } else if (!ClientCity.current().city().roads().hasLights(junction.node())) {
                Ui.paragraph(g, Component.translatable("citycraft.junction.signs"), x + 6 + 3 * (ROAD + 3) + 8, y + 28 + ROAD_HEIGHT + 6, w - 3 * (ROAD + 3) - 22, Ui.MUTED);
            }
            return;
        }
        if (tool.page() == RoadTool.Page.RINGS && tool.interchange() != null) {
            String name = "citycraft.interchange." + tool.interchange().id();
            Ui.heading(g, Component.translatable(name), x + 8, y + 6);
            g.drawString(font, Component.translatable(name + ".desc"), x + 8, y + 17, Ui.MUTED, false);
            g.drawString(font, Component.translatable("citycraft.interchange.turn"), x + 8, y + 28 + ROAD_HEIGHT + 10, Ui.MUTED, false);
            return;
        }
        RoadType type = tool.page() == RoadTool.Page.RINGS ? tool.ring() : tool.type();
        String key = "citycraft.road." + type.id();
        Ui.heading(g, Component.translatable(key), x + 8, y + 6);
        g.drawString(font, Component.translatable(key + ".desc"), x + 8, y + 17, Ui.MUTED, false);
        if (tool.page() == RoadTool.Page.UPGRADE) {
            Component how = Component.translatable("citycraft.roads.upgrade.how");
            g.drawString(font, how, x + 6 + EXTRAS.size() * (ROAD_HEIGHT + 3) + 6, y + 28 + ROAD_HEIGHT + 10, Ui.MUTED, false);
        }
        String cost = Ui.number(type.ring > 0 ? 2 * City.refund(new Road(0, 0, 0, type, false, 0)) : type.cost);
        money(g, cost, x + w - 8 - font.width(cost), y + 6, Ui.MONEY);
    }

    private void utilityPanel(GuiGraphics g, ClientCity city) {
        int x = utilityPanelX();
        int y = utilityPanelY();
        Ui.panel(g, x, y, UTILITY_PANEL_WIDTH, UTILITY_PANEL);
        UtilityTool.Mode mode = city.utilityTool().mode();
        Ui.heading(g, Component.translatable(mode.key()), x + 8, y + 6);
        g.drawString(font, Component.translatable(mode.key() + ".desc"), x + 8, y + 17, Ui.MUTED, false);
        String cost = Ui.number(mode.cost());
        money(g, cost, x + UTILITY_PANEL_WIDTH - 8 - font.width(cost), y + 6, Ui.MONEY);
        int right = x + UTILITY_PANEL_WIDTH - 8;
        Component state;
        boolean bad;
        if (mode.tool == Tool.POWER) {
            PowerStatus power = city.landscape().power();
            figure(g, "power.supply", power.supply(), x + 8, y + 56, 0, false);
            figure(g, "power.demand", power.demand(), right, y + 56, 1, power.demand() > power.supply());
            bad = power.dark() > 0 || !power.idle().isEmpty();
            state = !power.idle().isEmpty() ? Component.translatable("citycraft.power.idle", power.idle().size()) : bad ? Component.translatable("citycraft.power.dark", power.dark()) : Component.translatable("citycraft.power.all");
        } else if (mode.building != null && mode.building.service != null) {
            Coverage coverage = city.landscape().coverage();
            Service service = mode.building.service;
            if (mode.building.serves > 0) {
                figure(g, service.onlyHomes ? "services.serves.homes" : "services.serves", mode.building.serves, x + 8, y + 56, 0, false);
            }
            figure(g, "budget.daily", -mode.building.upkeep, right, y + 56, 1, false);
            bad = coverage.wanting(service) > 0;
            state = coverage.missing(service) > 0 ? Component.translatable("citycraft.services." + service.id() + ".missing", coverage.missing(service))
                    : Component.translatable("citycraft.services." + service.id() + ".all");
        } else if (mode.building != null && mode.building.isWonder()) {
            Feat feat = mode.building.feat();
            boolean built = city.city().utilities().buildings().stream().anyMatch(building -> building.kind() == mode.building);
            figure(g, "budget.daily", -mode.building.upkeep, right, y + 56, 1, false);
            Component how = built ? Component.translatable("citycraft.problem.unique") : city.city().budget().allows(mode.building) ? Component.translatable("citycraft.wonders.ready")
                    : Component.translatable("citycraft.wonders.feat", Component.translatable("citycraft.feat." + feat.id()));
            g.drawString(font, how, x + 8, y + 56, Ui.MUTED, false);
            return;
        } else if (mode.building != null && mode.building.isTrade()) {
            Trade trade = city.trade();
            if (mode.building.holds > 0) {
                figure(g, "industry.holds", mode.building.holds, x + 8, y + 56, 0, false);
            } else {
                figure(g, "industry.buyers", mode.building.serves, x + 8, y + 56, 0, false);
            }
            if (mode.building.only != null) {
                Component kept = Component.translatable("citycraft.industry.kept.tip", IndustryPanel.amount(city.city().industry().stock(mode.building.only)), Ui.number(trade.room(mode.building.only) / 100));
                g.drawString(font, kept, x + UTILITY_PANEL_WIDTH / 2 - font.width(kept) / 2, y + 56, Ui.TEXT, false);
            }
            figure(g, "budget.daily", -mode.building.upkeep, right, y + 56, 1, false);
            return;
        } else {
            WaterStatus water = city.landscape().water();
            figure(g, "water.supply", water.supply(), x + 8, y + 56, 0, water.demand() > water.supply());
            figure(g, "water.drained", water.drained(), x + UTILITY_PANEL_WIDTH / 2, y + 56, 0.5F, water.demand() > water.drained());
            figure(g, "water.demand", water.demand(), right, y + 56, 1, false);
            bad = water.dry() > 0 || water.stopped() > 0 || water.apart() > 0 || water.supply() == 0 || water.drained() == 0;
            state = water.stopped() > 0 ? Component.translatable("citycraft.water.stopped", water.stopped())
                    : water.supply() == 0 ? Component.translatable("citycraft.water.no_pump")
                    : water.drained() == 0 ? Component.translatable("citycraft.water.no_drain")
                    : water.apart() > 0 ? Component.translatable("citycraft.water.apart", water.apart())
                    : bad ? Component.translatable("citycraft.water.dry", water.dry()) : Component.translatable("citycraft.water.all");
        }
        // Al lado de los botones, como va la red.
        int left = x + 12 + (int) utilities.keySet().stream().filter(other -> other.page().equals(mode.page())).count() * (buttonWidth(mode) + 3);
        int row = y + 30;
        for (FormattedCharSequence line : font.split(state, right - left)) {
            g.drawString(font, line, left, row, bad ? Ui.BAD : Ui.MUTED, false);
            row += 10;
        }
    }

    private void busPanel(GuiGraphics g, ClientCity city) {
        int x = utilityPanelX();
        int y = utilityPanelY();
        int right = x + UTILITY_PANEL_WIDTH - 8;
        Ui.panel(g, x, y, UTILITY_PANEL_WIDTH, UTILITY_PANEL);
        BusTool tool = city.busTool();
        int line = tool.chosen();
        if (line < 0) {
            boolean lost = tool.stops().size() >= 2 && tool.route() == null;
            Ui.heading(g, Component.translatable("citycraft.bus.new"), x + 8, y + 6);
            g.drawString(font, Component.translatable(lost ? "citycraft.bus.no_route" : city.city().lines().size() >= BusLine.MOST_LINES ? "citycraft.bus.full"
                    : "citycraft.bus.new.desc"), x + 8, y + 17, lost ? Ui.BAD : Ui.MUTED, false);
            String cost = Ui.number(BusLine.cost(tool.stops().size()));
            money(g, cost, right - 86 - font.width(cost), y + 10, Ui.MONEY);
            figure(g, "bus.stops", tool.stops().size(), x + 8, y + 56, 0, false);
            return;
        }
        BusLine chosen = city.city().lines().get(line);
        Traffic.Line now = line < city.traffic().lines().size() ? city.traffic().lines().get(line) : null;
        boolean lost = now != null && now.route() == null;
        Ui.box(g, x + 27, y + 5, NAME_WIDTH, 16, lineName.isFocused() ? Ui.HOVER : Ui.RAISED, lineName.isFocused() ? Ui.ACCENT : Ui.LINE);
        g.drawString(font, lost ? Component.translatable("citycraft.bus.no_route") : Component.translatable("citycraft.bus.stops", chosen.stops().size()),
                x + 33 + NAME_WIDTH, y + 9, lost ? Ui.BAD : Ui.MUTED, false);
        figure(g, "bus.riders", now == null ? 0 : now.riders(), x + 8, y + 56, 0, false);
        figure(g, "bus.buses", chosen.buses(), x + UTILITY_PANEL_WIDTH / 2, y + 56, 0.5F, false);
        figure(g, "budget.daily", -chosen.upkeep(), right, y + 56, 1, false);
    }

    /** La herramienta de la que son las lineas que se estan cambiando. */
    private static LineEditor editor() {
        ClientCity city = ClientCity.current();
        return city.metroTool().isOpen() ? city.metroTool() : city.trainTool().isOpen() ? city.trainTool() : city.boatTool().isOpen() ? city.boatTool() : city.busTool();
    }

    private void metroPanel(GuiGraphics g, ClientCity city) {
        int x = utilityPanelX();
        int y = utilityPanelY();
        int right = x + UTILITY_PANEL_WIDTH - 8;
        MetroTool tool = city.metroTool();
        Metro metro = city.city().metro();
        Ui.panel(g, x, y, UTILITY_PANEL_WIDTH, UTILITY_PANEL);
        if (tool.chosen() >= 0) {
            Metro.Line line = metro.lines().get(tool.chosen());
            boolean lost = metro.route(line.stops()) == null;
            Ui.box(g, x + 27, y + 5, NAME_WIDTH, 16, lineName.isFocused() ? Ui.HOVER : Ui.RAISED, lineName.isFocused() ? Ui.ACCENT : Ui.LINE);
            g.drawString(font, lost ? Component.translatable("citycraft.metro.apart") : Component.translatable("citycraft.metro.stops", line.stops().size()), x + 33 + NAME_WIDTH, y + 9, lost ? Ui.BAD : Ui.MUTED, false);
            figure(g, "bus.riders", tool.chosen() < city.traffic().metroRiders().size() ? city.traffic().metroRiders().get(tool.chosen()) : 0, x + 8, y + 56, 0, false);
            figure(g, "metro.trains", line.trains(), x + UTILITY_PANEL_WIDTH / 2, y + 56, 0.5F, false);
            figure(g, "budget.daily", -line.upkeep(), right, y + 56, 1, false);
            return;
        }
        boolean ready = city.city().budget().reached(Metro.FROM);
        Ui.heading(g, Component.translatable(tool.mode().key()), x + 8, y + 6);
        boolean apart = tool.stops().size() >= 2 && metro.route(tool.stops()) == null;
        g.drawString(font, !ready ? locked(Component.translatable("citycraft.transit.metro"), Metro.FROM) : Component.translatable(apart ? "citycraft.metro.apart" : tool.mode().key() + ".desc"), x + 8, y + 17, !ready || apart ? Ui.BAD : Ui.MUTED, false);
        if (tool.mode().cost > 0) {
            String cost = Ui.number(tool.mode().cost);
            money(g, cost, right - font.width(cost), y + 6, Ui.MONEY);
        }
        figure(g, "bus.riders", city.traffic().metroRiders().stream().mapToInt(Integer::intValue).sum(), x + 8, y + 56, 0, false);
        figure(g, "metro.stations", metro.stations().size(), x + UTILITY_PANEL_WIDTH / 2, y + 56, 0.5F, false);
        figure(g, "budget.daily", (int) -metro.upkeep(), right, y + 56, 1, false);
    }

    private void trainPanel(GuiGraphics g, ClientCity city) {
        int x = utilityPanelX();
        int y = utilityPanelY();
        int right = x + UTILITY_PANEL_WIDTH - 8;
        TrainTool tool = city.trainTool();
        Rail rail = city.city().rail();
        List<Integer> riders = city.traffic().trainRiders();
        Ui.panel(g, x, y, UTILITY_PANEL_WIDTH, UTILITY_PANEL);
        if (tool.chosen() >= 0) {
            Metro.Line line = rail.lines().get(tool.chosen());
            boolean lost = rail.route(city.city().roads(), line.stops()) == null;
            Ui.box(g, x + 27, y + 5, NAME_WIDTH, 16, lineName.isFocused() ? Ui.HOVER : Ui.RAISED, lineName.isFocused() ? Ui.ACCENT : Ui.LINE);
            g.drawString(font, lost ? Component.translatable("citycraft.rail.apart") : Component.translatable("citycraft.metro.stops", line.stops().size()), x + 33 + NAME_WIDTH, y + 9, lost ? Ui.BAD : Ui.MUTED, false);
            figure(g, "bus.riders", tool.chosen() < riders.size() ? riders.get(tool.chosen()) : 0, x + 8, y + 56, 0, false);
            figure(g, "metro.trains", line.trains(), x + UTILITY_PANEL_WIDTH / 2, y + 56, 0.5F, false);
            figure(g, "budget.daily", -line.trains() * Rail.TRAIN_UPKEEP, right, y + 56, 1, false);
            return;
        }
        boolean ready = city.city().budget().reached(Rail.FROM);
        Ui.heading(g, Component.translatable(tool.mode().key()), x + 8, y + 6);
        boolean apart = tool.stops().size() >= 2 && rail.route(city.city().roads(), tool.stops()) == null;
        g.drawString(font, !ready ? locked(Component.translatable("citycraft.transit.train"), Rail.FROM) : Component.translatable(apart ? "citycraft.rail.apart" : tool.mode().key() + ".desc"), x + 8, y + 17, !ready || apart ? Ui.BAD : Ui.MUTED, false);
        if (tool.mode().cost > 0) {
            String cost = Ui.number(tool.mode().cost);
            money(g, cost, right - font.width(cost), y + 6, Ui.MONEY);
        }
        if (tool.mode() == TrainTool.Mode.CARGO) {
            freight(g, city, Freight.Way.TRAIN, x, right, y + 56);
            return;
        }
        figure(g, "bus.riders", riders.stream().mapToInt(Integer::intValue).sum(), x + 8, y + 56, 0, false);
        int outside = Rail.exits(city.city().roads()).size();
        g.drawCenteredString(font, Component.translatable(outside > 0 ? "citycraft.rail.outside" : "citycraft.rail.inside"), x + UTILITY_PANEL_WIDTH / 2, y + 56, outside > 0 ? Ui.TEXT : Ui.MUTED);
        figure(g, "budget.daily", (int) -rail.upkeep(), right, y + 56, 1, false);
    }

    private void planePanel(GuiGraphics g, ClientCity city) {
        int x = utilityPanelX();
        int y = utilityPanelY();
        int right = x + UTILITY_PANEL_WIDTH - 8;
        PlaneTool tool = city.planeTool();
        BuildingKind kind = tool.mode().building;
        boolean ready = city.city().budget().allows(kind);
        Ui.panel(g, x, y, UTILITY_PANEL_WIDTH, UTILITY_PANEL);
        Ui.heading(g, Component.translatable(tool.mode().key()), x + 8, y + 6);
        g.drawString(font, !ready ? locked(Component.translatable(tool.mode().key()), kind.from) : Component.translatable("citycraft.plane." + kind.id() + ".desc"), x + 8, y + 17, ready ? Ui.MUTED : Ui.BAD, false);
        String cost = Ui.number(kind.cost);
        money(g, cost, right - font.width(cost), y + 6, Ui.MONEY);
        Component room = Component.translatable("citycraft.plane.room", Ui.number(Airport.room(kind)));
        g.drawString(font, room, right - font.width(room), y + 35, Ui.TEXT, false);
        figure(g, "bus.riders", city.traffic().flyers().values().stream().mapToInt(Integer::intValue).sum(), x + 8, y + 56, 0, false);
        figure(g, "budget.daily", -kind.upkeep, right, y + 56, 1, false);
    }

    private void boatPanel(GuiGraphics g, ClientCity city) {
        int x = utilityPanelX();
        int y = utilityPanelY();
        int right = x + UTILITY_PANEL_WIDTH - 8;
        BoatTool tool = city.boatTool();
        Boats boats = city.city().boats();
        List<Integer> riders = city.traffic().ferryRiders();
        Ui.panel(g, x, y, UTILITY_PANEL_WIDTH, UTILITY_PANEL);
        if (tool.chosen() >= 0) {
            Boats.Line line = boats.lines().get(tool.chosen());
            boolean lost = Boats.route(city.city().utilities(), line) == null;
            Ui.box(g, x + 27, y + 5, NAME_WIDTH, 16, lineName.isFocused() ? Ui.HOVER : Ui.RAISED, lineName.isFocused() ? Ui.ACCENT : Ui.LINE);
            g.drawString(font, lost ? Component.translatable("citycraft.boat.lost") : Component.translatable("citycraft.boat.piers", line.plan().stops().size()), x + 33 + NAME_WIDTH, y + 9, lost ? Ui.BAD : Ui.MUTED, false);
            figure(g, "bus.riders", tool.chosen() < riders.size() ? riders.get(tool.chosen()) : 0, x + 8, y + 56, 0, false);
            figure(g, "boat.ferries", line.plan().trains(), x + UTILITY_PANEL_WIDTH / 2, y + 56, 0.5F, false);
            figure(g, "budget.daily", -line.plan().trains() * Boats.FERRY_UPKEEP, right, y + 56, 1, false);
            return;
        }
        BuildingKind kind = tool.mode().building;
        Milestone from = kind == null ? Boats.FROM : kind.from;
        boolean ready = city.city().budget().reached(from);
        boolean apart = tool.stops().size() >= 2 && tool.plotted() == null;
        Ui.heading(g, Component.translatable(tool.mode().key()), x + 8, y + 6);
        g.drawString(font, !ready ? locked(Component.translatable(tool.mode().key()), from) : Component.translatable(apart ? "citycraft.boat.apart" : tool.mode().key() + ".desc"), x + 8, y + 17, !ready || apart ? Ui.BAD : Ui.MUTED, false);
        if (kind != null) {
            String cost = Ui.number(kind.cost);
            money(g, cost, right - font.width(cost), y + 6, Ui.MONEY);
        }
        if (tool.mode() == BoatTool.Mode.PORT) {
            freight(g, city, Freight.Way.SHIP, x, right, y + 56);
            return;
        }
        figure(g, "bus.riders", riders.stream().mapToInt(Integer::intValue).sum(), x + 8, y + 56, 0, false);
        figure(g, "boat.piers", (int) city.city().utilities().buildings().stream().filter(building -> building.kind() == BuildingKind.FERRY_PIER).count(), x + UTILITY_PANEL_WIDTH / 2, y + 56, 0.5F, false);
        figure(g, "budget.daily", (int) -(boats.upkeep() + city.city().utilities().buildings().stream().filter(building -> building.kind().site == BuildingKind.Site.QUAY).mapToInt(building -> building.kind().upkeep).sum()), right, y + 56, 1, false);
    }

    /** Lo que descargan ya las terminales de una clase, y a cuanto sale importar entre todas. */
    private void freight(GuiGraphics g, ClientCity city, Freight.Way way, int x, int right, int y) {
        List<Freight.Gate> gates = city.gates().stream().filter(gate -> gate.way() == way).toList();
        Map<Integer, Integer> cargo = city.traffic().cargo();
        g.drawString(font, Component.translatable("citycraft.rail.trucks", Ui.number(gates.stream().mapToInt(gate -> cargo.getOrDefault(gate.building().key(), 0)).sum()), Ui.number(gates.stream().mapToInt(Freight.Gate::trucks).sum())), x + 8, y, Ui.TEXT, false);
        Component importing = Component.translatable("citycraft.rail.importing", city.trade().importing() - 100);
        g.drawString(font, importing, right - font.width(importing), y, city.trade().importing() < Freight.Way.ROAD.price ? Ui.MONEY : Ui.MUTED, false);
    }

    private void tramPanel(GuiGraphics g, ClientCity city) {
        int x = utilityPanelX();
        int y = utilityPanelY();
        int right = x + UTILITY_PANEL_WIDTH - 8;
        TramTool.Mode mode = city.tramTool().mode();
        Trams trams = city.traffic().trams();
        Ui.panel(g, x, y, UTILITY_PANEL_WIDTH, UTILITY_PANEL);
        Ui.heading(g, Component.translatable(mode.key()), x + 8, y + 6);
        g.drawString(font, Component.translatable(mode.key() + ".desc"), x + 8, y + 17, Ui.MUTED, false);
        if (mode.cost > 0) {
            String cost = Ui.number(mode.cost);
            money(g, cost, right - font.width(cost), y + 6, Ui.MONEY);
        }
        // Lo que falta para que haya una linea.
        boolean track = city.city().roads().roads().stream().anyMatch(Trams::hasTrack);
        long ends = city.city().stations().values().stream().filter(end -> end).count();
        Component state = !track ? Component.translatable("citycraft.tram.no_track") : ends < 2 ? Component.translatable("citycraft.tram.no_ends")
                : trams.lines().isEmpty() ? Component.translatable("citycraft.tram.apart", Trams.LEAST_LEGS) : Component.translatable("citycraft.tram.lines", trams.lines().size(), trams.count());
        int row = y + 30;
        for (FormattedCharSequence line : font.split(state, right - x - 12 - stations.size() * (POWER + 3))) {
            g.drawString(font, line, x + 12 + stations.size() * (POWER + 3), row, trams.lines().isEmpty() ? Ui.BAD : Ui.MUTED, false);
            row += 10;
        }
        figure(g, "bus.riders", city.traffic().tramRiders().stream().mapToInt(Integer::intValue).sum(), x + 8, y + 56, 0, false);
        figure(g, "budget.daily", (int) -Trams.upkeep(city.city()), right, y + 56, 1, false);
    }

    private void zonePanel(GuiGraphics g, ClientCity city) {
        int x = utilityPanelX();
        int y = utilityPanelY();
        Ui.panel(g, x, y, UTILITY_PANEL_WIDTH, UTILITY_PANEL);
        String key = zoneKey(city.zoneTool().zone());
        Ui.heading(g, Component.translatable(key), x + 8, y + 6);
        g.drawString(font, Component.translatable(key + ".desc"), x + 8, y + 17, Ui.MUTED, false);
        int column = 0;
        for (Zone.Group group : Zone.Group.SHOWN) {
            int left = x + 8 + column++ * 56;
            int demand = city.demand().of(group);
            g.drawString(font, Component.translatable(groupKey(group)), left, y + 54, Ui.TEXT, false);
            g.fill(left, y + 64, left + 50, y + 66, Ui.RAISED);
            g.fill(left, y + 64, left + 50 * demand / 100, y + 66, GROUP_COLORS.get(group));
        }
    }

    private static String groupKey(Zone.Group group) {
        return "citycraft.demand." + group.name().toLowerCase(Locale.ROOT);
    }

    /** El edificio bajo el raton, cuando no se tiene ninguna herramienta. */
    @Nullable
    private Building inspected;

    private void inspect(@Nullable Vec3 point, ClientCity city) {
        inspected = point == null ? null : city.city().utilities().at(Road.node(Grid.cell(point.x), Grid.cell(point.z)));
    }

    /** Que es el edificio bajo el raton y como esta. */
    private void inspection(GuiGraphics g, ClientCity city, int mouseX, int mouseY) {
        BuildingKind kind = inspected.kind();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("citycraft.build." + kind.id()));
        if (city.sites().isRising(inspected.key())) {
            lines.add(Component.translatable("citycraft.building.rising"));
            card(g, lines, 0, mouseX, mouseY);
            return;
        }
        int problems = 0;
        boolean fire = false;
        if (inspected.abandoned()) {
            lines.add(Component.translatable("citycraft.building.abandoned"));
            problems++;
        } else {
            if (kind.zone != null) {
                lines.add(Component.translatable(kind.zone.group == Zone.Group.HOMES ? "citycraft.building.homes" : "citycraft.building.jobs", inspected.room()));
                lines.add(Component.translatable("citycraft.building.grade", inspected.grade(), kind.grades()));
            }
            if (kind.branch() != null) {
                lines.add(kind.extracts() ? Component.translatable("citycraft.building.extracts", IndustryPanel.name(kind.branch().raw()))
                        : Component.translatable("citycraft.building.makes", IndustryPanel.names(kind.branch().products())));
            }
            if (kind.only != null) {
                lines.add(Component.translatable("citycraft.industry.kept.tip", IndustryPanel.amount(city.city().industry().stock(kind.only)), Ui.number(city.trade().room(kind.only) / 100)));
            } else if (kind.holds > 0) {
                lines.add(Component.translatable("citycraft.industry.holds", Ui.number(kind.holds)));
                Arrays.stream(Good.values()).filter(good -> city.city().industry().stock(good) >= 100).sorted(Comparator.comparingInt(good -> -city.city().industry().stock(good))).limit(5)
                        .forEach(good -> lines.add(Component.translatable("citycraft.building.stock", IndustryPanel.name(good), IndustryPanel.amount(city.city().industry().stock(good)))));
            }
            if (kind == BuildingKind.RAIL_CARGO || kind == BuildingKind.CARGO_PORT) {
                Freight.Gate gate = city.gates().stream().filter(one -> one.building().key() == inspected.key()).findFirst().orElse(null);
                if (gate != null) {
                    lines.add(Component.translatable("citycraft.rail.trucks", Ui.number(city.traffic().cargo().getOrDefault(inspected.key(), 0)), Ui.number(gate.trucks())));
                    if (kind == BuildingKind.CARGO_PORT) {
                        Boats.Passage passage = city.city().boats().ports().get(inspected.key());
                        lines.add(Component.translatable(gate.trucks() == Boats.SHIP ? "citycraft.boat.ships" : passage != null && passage.big() ? "citycraft.boat.bridge" : "citycraft.boat.barges"));
                    }
                } else {
                    lines.add(Component.translatable(Freight.hasStreet(city.city(), inspected) ? "citycraft.rail.no_outside" : "citycraft.rail.no_street"));
                    problems++;
                }
            }
            if (kind.isAirport()) {
                Integer flyers = city.traffic().flyers().get(inspected.key());
                if (flyers != null) {
                    lines.add(Component.translatable("citycraft.plane.flyers", Ui.number(flyers), Ui.number(Airport.room(kind))));
                    lines.add(Component.translatable("citycraft.plane.fees", Ui.number(flyers * 2L * Airport.FEE / 100)));
                } else {
                    lines.add(Component.translatable("citycraft.plane.no_street"));
                    problems++;
                }
            }
            if (Tourism.appeal(inspected) > 0 && city.traffic().visitors() > 0 && (kind.zone == null || kind.zone.group != Zone.Group.SHOPS)) {
                lines.add(Component.translatable("citycraft.building.visitors", Ui.number(Tourism.visiting(city.city(), inspected, city.traffic().visitors()))));
            }
            for (Good good : kind.sells) {
                lines.add(Component.translatable("citycraft.building.sells", IndustryPanel.name(good), IndustryPanel.amount(city.trade().of(good).sold())));
            }
            if (kind.isPlant()) {
                lines.add(Component.translatable("citycraft.power.output", Ui.number(inspected.power(city.terrain()))));
            }
            if (kind.zone != null) {
                lines.add(Component.translatable("citycraft.building.value", Math.round(city.land().value(inspected))));
                if (inspected.grade() < kind.grades()) {
                    // Solo lo que falta para subir.
                    int value = Grade.value(kind.zone, inspected.grade() + 1);
                    int studies = Grade.studies(kind.zone, inspected.grade() + 1);
                    if (city.land().value(inspected) < value) {
                        lines.add(Component.translatable("citycraft.building.needs_value", inspected.grade() + 1, value));
                    }
                    if (100 * city.city().studies() < studies * City.EDUCATED) {
                        lines.add(Component.translatable("citycraft.building.needs_studies", inspected.grade() + 1, studies));
                    }
                    if (city.landscape().power().spare(inspected.key()) < kind.load / 2
                            || city.landscape().water().spare(inspected.key()) < kind.water / 2) {
                        lines.add(Component.translatable("citycraft.building.needs_supply", inspected.grade() + 1));
                    }
                }
            }
            if (city.city().fires().containsKey(inspected.key())) {
                fire = true;
            }
            Coverage coverage = city.landscape().coverage();
            if (kind.isWonder()) {
                lines.add(Component.translatable("citycraft.build." + kind.id() + ".desc"));
            }
            if (kind.service != null && kind.serves > 0) {
                lines.add(Component.translatable("citycraft.building.serves", Ui.number(coverage.used(inspected.key())), Ui.number(coverage.most(inspected))));
            }
            boolean stuffed = kind.store() > 0 && city.city().full(inspected) >= 1;
            if (kind.store() > 0 && !stuffed) {
                lines.add(Component.translatable("citycraft.building.full", (int) (100 * city.city().full(inspected))));
            }
            if (stuffed) {
                lines.add(Component.translatable("citycraft.building.stuffed"));
                problems++;
            }
            for (Service service : Service.values()) {
                if (coverage.lacks(service, inspected)) {
                    lines.add(Component.translatable("citycraft.building.no_" + service.id()));
                    problems++;
                }
            }
            if (kind.load > 0 && !city.landscape().power().served().contains(inspected.key())) {
                lines.add(Component.translatable("citycraft.building.no_power"));
                problems++;
            }
            if (kind.water > 0 && !city.landscape().water().served().contains(inspected.key())) {
                lines.add(Component.translatable("citycraft.building.no_water"));
                problems++;
            }
        }
        int district = city.city().districts().at(inspected.key());
        if (district != Districts.NONE) {
            lines.add(1, DistrictTool.name(district, city.city().districts().all().get(district)));
        }
        if (fire) {
            lines.add(Component.translatable("citycraft.building.fire"));
            problems++;
        }
        card(g, lines, problems, mouseX, mouseY);
    }

    /** Una ficha junto al raton, con su titulo. @param problems cuantas de las ultimas lineas son malas noticias */
    private void card(GuiGraphics g, List<Component> lines, int problems, int mouseX, int mouseY) {
        int w = lines.stream().mapToInt(font::width).max().orElse(0) + 12;
        int h = lines.size() * 10 + 8;
        int x = Math.min(mouseX + 12, width - w - 2);
        int y = Math.clamp(mouseY - h - 4, 2, height - BAR - h - 2);
        Ui.panel(g, x, y, w, h);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), x + 6, y + 5 + i * 10, i == 0 ? Ui.ACCENT : i >= lines.size() - problems ? Ui.BAD : Ui.TEXT, false);
        }
    }

    private static String signed(long amount) {
        return (amount > 0 ? "+" : "") + Ui.number(amount);
    }

    private void budgetPanel(GuiGraphics g, ClientCity city) {
        int x = budgetX();
        int right = x + BUDGET_WIDTH - 8;
        Accounts accounts = city.accounts();
        Budget now = city.city().budget();
        Ui.panel(g, x, BUDGET_Y, BUDGET_WIDTH, BUDGET_HEIGHT);
        Ui.heading(g, Component.translatable("citycraft.budget"), x + 8, BUDGET_Y + 7);
        for (Zone.Group group : Zone.Group.TAXED) {
            int row = BUDGET_Y + 23 + Zone.Group.TAXED.indexOf(group) * TAX_ROW;
            g.drawString(font, Component.translatable(groupKey(group)), x + 8, row, Ui.TEXT, false);
            Component tax = Component.translatable("citycraft.budget.tax", now.tax(group));
            g.drawString(font, tax, x + 113 - font.width(tax) / 2, row, now.tax(group) > 12 ? Ui.BAD : Ui.TEXT, false);
            amount(g, accounts.tax(group), right, row);
        }
        int row = BUDGET_Y + 75;
        long[] costs = {accounts.power(), accounts.water(), accounts.services(), accounts.roads(), accounts.transport() - accounts.tickets(), accounts.loan() + accounts.interest(), -accounts.trade(), -accounts.visitors()};
        String[] names = {"power", "water", "services", "roads", "transport", "debt", "trade", "visitors"};
        // Lo del final solo sale si hay algo, y si sale todo, se aprieta.
        int gap = Arrays.stream(costs).skip(5).allMatch(cost -> cost != 0) ? 8 : 9;
        for (int i = 0; i < costs.length; i++) {
            if (i < 5 || costs[i] != 0) {
                g.drawString(font, Component.translatable("citycraft.budget." + names[i]), x + 8, row, Ui.MUTED, false);
                amount(g, -costs[i], right, row);
                row += gap;
            }
        }
        g.fill(x + 8, row + 1, right, row + 2, Ui.LINE);
        g.drawString(font, Component.translatable("citycraft.budget.total"), x + 8, row + 6, Ui.TEXT, false);
        amount(g, accounts.balance(), right, row + 6);
        if (now.creative()) {
            Ui.paragraph(g, Component.translatable("citycraft.budget.creative"), x + 8, BUDGET_Y + 156, BUDGET_WIDTH - 16, Ui.MUTED);
            return;
        }
        g.drawString(font, now.loan() == null ? Component.translatable("citycraft.budget.borrow")
                : Component.translatable("citycraft.budget.days", Math.ceilDiv(now.loanTurns(), Calendar.TURNS_PER_DAY)), x + 8, BUDGET_Y + 156, Ui.MUTED, false);
    }

    private void amount(GuiGraphics g, long amount, int right, int y) {
        String text = signed(amount);
        g.drawString(font, text, right - font.width(text), y, amount > 0 ? Ui.MONEY : amount < 0 ? Ui.BAD : Ui.MUTED, false);
    }

    /** Las vistas dejan sitio a la produccion si se pisan. */
    private boolean showsViews(ClientCity city) {
        return city.view() != null && !city.landTool().isOpen() && (!city.utilityTool().isPlanning() || utilityPanelX() >= 4 + VIEWS_WIDTH || productionY() - TAB - 1 > VIEWS_Y + viewPanelHeight());
    }

    private int viewRows() {
        return smallViews ? 0 : Math.ceilDiv(View.values().length, VIEWS_PER_ROW);
    }

    private int viewPanelHeight() {
        return 24 + viewRows() * 23 + (ClientCity.current().view() == View.TRAFFIC || ClientCity.current().view() == View.TRANSIT ? 62 : 52);
    }

    /** Las vistas: que ensena la elegida y que quiere decir cada color. */
    private void viewPanel(GuiGraphics g, ClientCity city, View view) {
        Ui.panel(g, 4, VIEWS_Y, VIEWS_WIDTH, viewPanelHeight());
        Ui.heading(g, Component.translatable("citycraft.views"), 12, VIEWS_Y + 7);
        int y = VIEWS_Y + 22 + viewRows() * 23;
        g.drawString(font, Component.translatable(view.key()), 12, y, Ui.TEXT, false);
        List<Component> figures = switch (view) {
            case TRAFFIC -> List.of(Component.translatable("citycraft.traffic.trips", Ui.number(city.traffic().trips())),
                    Component.translatable("citycraft.traffic.cyclists", Ui.number(city.traffic().cyclists())),
                    Component.translatable("citycraft.traffic.jam", city.traffic().jam()));
            case TRANSIT -> List.of(Component.translatable("citycraft.bus.riders", Ui.number(city.traffic().lines().stream().mapToInt(Traffic.Line::riders).sum() + city.traffic().tramRiders().stream().mapToInt(Integer::intValue).sum()
                            + city.traffic().metroRiders().stream().mapToInt(Integer::intValue).sum() + city.traffic().trainRiders().stream().mapToInt(Integer::intValue).sum())),
                    Component.translatable("citycraft.transit.changes", Ui.number(city.traffic().changes())),
                    Component.translatable("citycraft.traffic.trips", Ui.number(city.traffic().trips())));
            case VALUE -> List.of(Component.translatable("citycraft.view.average", city.land().averageValue()));
            case POLLUTION -> List.of(Component.translatable("citycraft.view.homes", city.land().averagePollution()));
            case POWER -> List.of(Component.translatable("citycraft.power.dark", city.landscape().power().dark()));
            case WATER -> List.of(Component.translatable("citycraft.water.dry", city.landscape().water().dry()));
            case RESOURCES -> List.<Component>of();
            case UNDERGROUND -> List.of(Component.translatable("citycraft.view.underground.tunnels", Ui.number(city.city().roads().roads().stream().filter(Road::isBuried).count() * Grid.CELL)));
            case EDUCATION -> List.of(Component.translatable("citycraft.view.studies", 100 * city.city().studies() / City.EDUCATED));
            default -> List.of(Component.translatable("citycraft.view.served", Ui.number(city.landscape().coverage().given(view.services.getFirst())),
                    Ui.number(city.landscape().coverage().asked(view.services.getFirst()))));
        };
        for (int i = 0; i < figures.size(); i++) {
            g.drawString(font, figures.get(i), 12, y + 11 + i * 10, Ui.MUTED, false);
        }
        if (view == View.RESOURCES) {
            resources(g, y + 13);
            return;
        }
        if (view == View.TRANSIT) {
            Ui.paragraph(g, Component.translatable("citycraft.view.transit.how"), 12, y + 43, VIEWS_WIDTH - 16, Ui.MUTED);
            return;
        }
        if (view == View.UNDERGROUND) {
            Ui.paragraph(g, Component.translatable("citycraft.view.underground.how"), 12, y + 24, VIEWS_WIDTH - 16, Ui.MUTED);
            return;
        }
        int bar = y + 14 + 10 * Math.max(2, figures.size());
        for (int i = 0; i < VIEWS_WIDTH - 16; i++) {
            double part = (double) i / (VIEWS_WIDTH - 17);
            int color = switch (view) {
                case POWER -> part < 0.5 ? 0xFFE2452F : 0xFFFFC928;
                case WATER -> part < 0.5 ? 0xFFE2452F : 0xFF3FA9F5;
                default -> ClientCity.viewColor(view, part);
            };
            g.fill(12 + i, bar, 13 + i, bar + 3, color);
        }
        String legend = view.services.isEmpty() ? view.key() : "citycraft.view.service";
        g.drawString(font, Component.translatable(legend + ".low"), 12, bar + 6, Ui.MUTED, false);
        Component high = Component.translatable(legend + ".high");
        g.drawString(font, high, VIEWS_WIDTH - 4 - font.width(high), bar + 6, Ui.MUTED, false);
    }

    /** De que color va cada recurso. */
    private void resources(GuiGraphics g, int y) {
        for (Resource resource : Resource.values()) {
            int left = 12 + resource.ordinal() % 2 * 64;
            int top = y + resource.ordinal() / 2 * 11;
            g.fill(left, top, left + 7, top + 7, 0xFF000000 | resource.color);
            g.drawString(font, Component.translatable("citycraft.resource." + resource.id()), left + 11, top, Ui.TEXT, false);
        }
    }

    private static void viewIcon(GuiGraphics g, View view, int x, int y) {
        switch (view) {
            case TRAFFIC -> Ui.icon(g, Ui.CAR, x + 3, y + 4, 0xFFF2D13C);
            case TRANSIT -> Ui.icon(g, Ui.BUS, x + 3, y + 3, 0xFFF08A6C);
            case VALUE -> g.renderItem(EMERALD, x, y);
            case POLLUTION -> Ui.icon(g, Ui.SMOKE, x + 2, y + 2, 0xFFB08AC0);
            case POWER -> Ui.icon(g, Ui.BOLT, x + 3, y + 1, 0xFFF4C542);
            case WATER -> Ui.icon(g, Ui.DROP, x + 4, y + 3, 0xFF6CC8F5);
            case GARBAGE -> Ui.icon(g, Ui.BIN, x + 3, y + 3, 0xFF9CCB5A);
            case POLICE -> Ui.icon(g, Ui.BADGE, x + 3, y + 3, 0xFF6EA8FF);
            case HEALTH -> Ui.icon(g, Ui.MEDICAL, x + 3, y + 3, 0xFF5FD0E0);
            case BURIAL -> Ui.icon(g, Ui.TOMB, x + 3, y + 3, 0xFFC9D3DE);
            case EDUCATION -> Ui.icon(g, Ui.CAP, x + 1, y + 3, 0xFFF2C94C);
            case FIRE -> Ui.icon(g, Ui.HELMET, x + 3, y + 4, 0xFFFF6A4D);
            case LEISURE -> Ui.icon(g, Ui.TREE, x + 3, y + 3, 0xFF7ED957);
            case RESOURCES -> g.renderItem(IndustryPanel.icon(Good.ORE), x, y);
            case UNDERGROUND -> Ui.icon(g, Ui.TUNNEL, x + 2, y + 3, Ui.TEXT);
        }
    }

    private static void groupIcon(GuiGraphics g, Service.Group group, int centerX, int centerY) {
        switch (group) {
            case GARBAGE -> Ui.icon(g, Ui.BIN, centerX - 5, centerY - 5, 0xFF9CCB5A);
            case POLICE -> Ui.icon(g, Ui.BADGE, centerX - 5, centerY - 5, 0xFF6EA8FF);
            case HEALTH -> Ui.icon(g, Ui.MEDICAL, centerX - 5, centerY - 5, 0xFF5FD0E0);
            case EDUCATION -> Ui.icon(g, Ui.CAP, centerX - 7, centerY - 5, 0xFFF2C94C);
            case FIRE -> Ui.icon(g, Ui.HELMET, centerX - 5, centerY - 4, 0xFFFF6A4D);
            case LEISURE -> Ui.icon(g, Ui.TREE, centerX - 5, centerY - 5, 0xFF7ED957);
            case SPORT -> Ui.icon(g, Ui.BALL, centerX - 5, centerY - 5, 0xFFFFA552);
            case MONUMENTS -> Ui.icon(g, Ui.ARCH, centerX - 6, centerY - 5, 0xFFE8D9A8);
            case WONDERS -> Ui.icon(g, Ui.STAR, centerX - 5, centerY - 5, 0xFFFFD75E);
        }
    }

    /** Arriba, lo que no puede esperar: las deudas y los servicios sin los que se va la gente. */
    private void warnings(GuiGraphics g, ClientCity city) {
        Budget now = city.city().budget();
        if (now.broke()) {
            return;
        }
        alerts.clear();
        List<Component> texts = new ArrayList<>();
        if (!city.city().fires().isEmpty()) {
            texts.add(Component.translatable("citycraft.warning.fire", city.city().fires().size()));
        }
        if (now.redTurns() > 0) {
            texts.add(now.daysLeft() >= 0 ? Component.translatable("citycraft.red.grown", now.daysLeft()) : Component.translatable("citycraft.red.town"));
        }
        Coverage coverage = city.landscape().coverage();
        for (Service service : Service.values()) {
            if (service.patience > 0 && coverage.wanting(service) > 0) {
                texts.add(Component.translatable("citycraft.warning." + service.id(), coverage.wanting(service)));
            }
        }
        int sure = texts.size();
        city.city().filling(coverage).stream().sorted().forEach(service -> texts.add(Component.translatable("citycraft.warning." + service.id() + ".filling")));
        Hitch hitch = city.hitch();
        if (hitch != null) {
            texts.add(Component.translatable("citycraft.hitch." + hitch.id()));
        }
        Stall stall = hitch == null ? city.stall() : null;
        stallAlert = -1;
        if (stall != null) {
            stallAlert = stall.cell() < 0 ? -1 : texts.size();
            texts.add(Component.translatable("citycraft.stall." + stall.reason().id(), Component.translatable(groupKey(stall.group())).getString().toLowerCase(Locale.ROOT)));
        }
        int x = 4;
        int y = 4;
        int room = width - 8 - 8 * 21;
        int tall = 18;
        for (Component text : texts) {
            List<FormattedCharSequence> lines = font.split(text, room - 20); // uno muy largo va en dos lineas
            int w = lines.stream().mapToInt(font::width).max().orElse(0) + 16;
            int h = 8 + 10 * lines.size();
            if (x > 4 && x + w > room) {
                x = 4; // que no se meta debajo de los botones
                y += tall + 2;
                tall = 18;
            }
            Ui.panel(g, x, y, w, h);
            for (int i = 0; i < lines.size(); i++) {
                g.drawString(font, lines.get(i), x + 8, y + 5 + 10 * i, alerts.size() < sure ? Ui.BAD : SOON, false);
            }
            alerts.add(new int[] {x, y, x + w, y + h});
            tall = Math.max(tall, h);
            x += w + 3;
        }
    }

    private static Component stallText(Zone zone, Stall.Reason reason) {
        BuildingKind kind = BuildingKind.of(zone);
        return Component.translatable("citycraft.stall.at." + reason.id(), kind.width, kind.depth);
    }

    /** Donde acaba cada aviso de arriba. */
    /** Los dibujos de los objetivos que se ven, por su esquina. */
    private final Map<int[], Component> gifts = new HashMap<>();
    private final List<int[]> alerts = new ArrayList<>();
    private int seenFire;
    /** Cual de ellos dice que algo no crece, si se sabe donde. */
    private int stallAlert = -1;

    private boolean overAlerts(double mouseX, double mouseY) {
        return alertAt(mouseX, mouseY) >= 0;
    }

    /** El aviso que hay en un punto, o -1. */
    private int alertAt(double mouseX, double mouseY) {
        for (int i = 0; i < alerts.size(); i++) {
            int[] box = alerts.get(i);
            if (mouseX >= box[0] && mouseX < box[2] && mouseY >= box[1] && mouseY < box[3]) {
                return i;
            }
        }
        return -1;
    }

    /** Un clic en el aviso de incendio lleva la camara a uno, y el siguiente, al siguiente. En el de una zona parada, a ella, con lo que le falta. */
    private boolean pressAlert(ClientCity city, double mouseX, double mouseY) {
        Stall stall = city.stall();
        if (stallAlert >= 0 && stall != null && stall.cell() >= 0 && alertAt(mouseX, mouseY) == stallAlert) {
            city.camera().lookAt(Grid.center(Road.nodeX(stall.cell())), Grid.center(Road.nodeZ(stall.cell())));
            if (city.tool() != Tool.ZONES) {
                city.toggleTool(Tool.ZONES);
            }
            return true;
        }
        List<Building> burning = city.city().fires().keySet().stream().sorted().map(city.city().utilities()::building).filter(Objects::nonNull).toList();
        if (burning.isEmpty() || alertAt(mouseX, mouseY) != 0) {
            return false;
        }
        Building building = burning.get(seenFire++ % burning.size());
        city.camera().lookAt(building.centerX(), building.centerZ());
        return true;
    }

    /** La partida perdida. */
    private void lost(GuiGraphics g, Budget now) {
        Component title = Component.translatable("citycraft.broke");
        List<FormattedCharSequence> lines = font.split(Component.translatable("citycraft.broke.text", Ui.number(now.peak())), 220);
        g.fill(0, 0, width, height - BAR, 0x900E151E);
        Ui.panel(g, width / 2 - 125, height / 2 - 48, 250, 92);
        Ui.scaled(g, title, width / 2.0F - font.width(title) * 0.75F, height / 2.0F - 38, 1.5F, Ui.BAD);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), (width - font.width(lines.get(i))) / 2, height / 2 - 18 + i * 10, Ui.TEXT, false);
        }
    }

    /** Una barra por cada cosa que se puede pedir. */
    private void meters(GuiGraphics g, ClientCity city, int x, int y) {
        int left = x;
        for (Zone.Group group : Zone.Group.SHOWN) {
            int full = METER * city.demand().of(group) / 100;
            g.fill(left, y, left + 5, y + METER, Ui.RAISED);
            g.fill(left, y + METER - full, left + 5, y + METER, GROUP_COLORS.get(group));
            left += 7;
        }
    }

    private static List<Component> demandTexts(ClientCity city) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("citycraft.demand"));
        for (Zone.Group group : Zone.Group.SHOWN) {
            lines.add(Component.translatable("citycraft.demand.value", Component.translatable(groupKey(group)), city.demand().of(group)));
        }
        lines.add(Component.translatable("citycraft.demand.jobs", Ui.number(city.demand().jobs())));
        return lines;
    }

    /** Una cifra con su nombre. @param align que parte del texto cae en x: 0 el principio, 1 el final */
    private void figure(GuiGraphics g, String key, int value, int x, int y, float align, boolean bad) {
        Component text = Component.translatable("citycraft." + key, Ui.number(value));
        g.drawString(font, text, x - Math.round(font.width(text) * align), y, bad ? Ui.BAD : Ui.TEXT, false);
    }

    private static boolean isUtility(Tool tool) {
        return tool == Tool.POWER || tool == Tool.WATER || tool == Tool.SERVICES || tool == Tool.INDUSTRY;
    }

    private static void utilityIcon(GuiGraphics g, UtilityTool.Mode mode, int x, int y) {
        switch (mode) {
            case WIND -> Ui.icon(g, Ui.TURBINE, x + 1, y + 1, Ui.TEXT);
            case COAL -> g.renderItem(COAL, x, y);
            case LINE -> Ui.icon(g, Ui.PYLON, x + 2, y + 1, Ui.TEXT);
            case TOWER -> Ui.icon(g, Ui.TOWER, x + 2, y + 1, 0xFF6CC8F5);
            case PUMP -> Ui.icon(g, Ui.PUMP, x + 2, y + 2, 0xFF6CC8F5);
            case DRAIN -> Ui.icon(g, Ui.DRAIN, x + 2, y + 2, 0xFFC9A06A);
            case FOUNTAIN -> Ui.icon(g, Ui.FOUNTAIN, x + 1, y + 2, 0xFF6CC8F5);
            case PIPE -> Ui.icon(g, Ui.PIPE, x + 2, y + 4, Ui.TEXT);
            case LANDFILL -> Ui.icon(g, Ui.HEAP, x + 2, y + 4, 0xFFC9A06A);
            case INCINERATOR -> Ui.icon(g, Ui.FLAME, x + 3, y + 3, 0xFFF0904C);
            case RECYCLER -> Ui.icon(g, Ui.RECYCLE, x + 2, y + 2, 0xFF7ED957);
            case STATION -> Ui.icon(g, Ui.BADGE, x + 3, y + 3, 0xFF6EA8FF);
            case HEADQUARTERS -> Ui.icon(g, Ui.HEADQUARTERS, x + 2, y + 2, 0xFF6EA8FF);
            case PRISON -> Ui.icon(g, Ui.BARS, x + 2, y + 3, 0xFFC9D3DE);
            case CLINIC -> Ui.icon(g, Ui.MEDICAL, x + 3, y + 3, 0xFF5FD0E0);
            case HEALTH_CENTRE -> Ui.icon(g, Ui.HEALTH_CENTRE, x + 2, y + 3, 0xFF5FD0E0);
            case HOSPITAL -> Ui.icon(g, Ui.HOSPITAL, x + 2, y + 2, 0xFF5FD0E0);
            case CEMETERY -> Ui.icon(g, Ui.TOMB, x + 3, y + 3, 0xFFC9D3DE);
            case CREMATORIUM -> Ui.icon(g, Ui.URN, x + 4, y + 3, 0xFFC9A06A);
            case NURSERY -> Ui.icon(g, Ui.BLOCKS, x + 2, y + 2, 0xFFF2C94C);
            case PRIMARY_SCHOOL -> Ui.icon(g, Ui.PENCIL, x + 3, y + 3, 0xFFF2C94C);
            case SECONDARY_SCHOOL -> Ui.icon(g, Ui.BOOK, x + 2, y + 3, 0xFFF2C94C);
            case UNIVERSITY -> Ui.icon(g, Ui.CAP, x + 1, y + 3, 0xFFF2C94C);
            case FIRE_STATION -> Ui.icon(g, Ui.HYDRANT, x + 4, y + 2, 0xFFFF6A4D);
            case FIRE_HEADQUARTERS -> Ui.icon(g, Ui.ENGINES, x + 2, y + 3, 0xFFFF6A4D);
            case PLAYGROUND -> Ui.icon(g, Ui.SWING, x + 3, y + 4, 0xFF7ED957);
            case PARK -> Ui.icon(g, Ui.TREE, x + 3, y + 3, 0xFF7ED957);
            case SPORTS -> Ui.icon(g, Ui.BALL, x + 3, y + 3, 0xFFFFA552);
            case SQUARE -> Ui.icon(g, Ui.SQUARE, x + 2, y + 3, 0xFF7ED957);
            case ROSE_GARDEN -> Ui.icon(g, Ui.ROSE, x + 3, y + 2, 0xFFFF9AC0);
            case DOG_PARK -> Ui.icon(g, Ui.PAW, x + 2, y + 3, 0xFF7ED957);
            case POND -> Ui.icon(g, Ui.BOAT, x + 2, y + 2, 0xFF6CC8F5);
            case ZEN_GARDEN -> Ui.icon(g, Ui.PAGODA, x + 2, y + 2, 0xFFFF6A4D);
            case BOTANIC -> Ui.icon(g, Ui.GREENHOUSE, x + 2, y + 2, 0xFF7ED957);
            case BASKETBALL -> Ui.icon(g, Ui.HOOP, x + 2, y + 3, 0xFFFFA552);
            case TENNIS -> Ui.icon(g, Ui.RACKET, x + 2, y + 2, 0xFFFFA552);
            case SKATE_PARK -> Ui.icon(g, Ui.SKATE, x + 2, y + 3, 0xFFFFA552);
            case CLIMBING -> Ui.icon(g, Ui.MOUNTAIN, x + 2, y + 3, 0xFFFFA552);
            case SWIMMING_POOL -> Ui.icon(g, Ui.SWIM, x + 2, y + 2, 0xFF6CC8F5);
            case GYMNASIUM -> Ui.icon(g, Ui.DUMBBELL, x + 2, y + 4, 0xFFFFA552);
            case STADIUM -> Ui.icon(g, Ui.STADIUM, x + 2, y + 3, 0xFFFFA552);
            case STATUE -> Ui.icon(g, Ui.STATUE, x + 2, y + 2, 0xFFE8D9A8);
            case OBELISK -> Ui.icon(g, Ui.OBELISK, x + 3, y + 2, 0xFFE8D9A8);
            case CLOCK_TOWER -> Ui.icon(g, Ui.CLOCK, x + 2, y + 3, 0xFFE8D9A8);
            case OLD_MILL -> Ui.icon(g, Ui.MILL, x + 2, y + 2, 0xFFE8D9A8);
            case LIGHTHOUSE -> Ui.icon(g, Ui.LIGHTHOUSE, x + 2, y + 2, 0xFFE8D9A8);
            case ARCH -> Ui.icon(g, Ui.ARCH, x + 2, y + 2, 0xFFE8D9A8);
            case CASTLE -> Ui.icon(g, Ui.CASTLE, x + 2, y + 3, 0xFFE8D9A8);
            case COLOSSUS -> Ui.icon(g, Ui.COLOSSUS, x + 2, y + 2, 0xFFE8D9A8);
            case LIFE_INSTITUTE -> Ui.icon(g, Ui.HELIX, x + 3, y + 2, 0xFF5FD0E0);
            case OLYMPIC_STADIUM -> Ui.icon(g, Ui.TORCH, x + 3, y + 2, 0xFFFFA552);
            case GREAT_LIBRARY -> Ui.icon(g, Ui.DOME, x + 2, y + 2, 0xFFF2C94C);
            case WATCHTOWER -> Ui.icon(g, Ui.WATCH, x + 3, y + 2, 0xFFFF6A4D);
            case PALACE_OF_JUSTICE -> Ui.icon(g, Ui.SCALES, x + 2, y + 2, 0xFF6EA8FF);
            case TRANSIT_HUB -> Ui.icon(g, Ui.HALL, x + 2, y + 3, 0xFFF08A6C);
            case EXPO_PALACE -> Ui.icon(g, Ui.CRYSTAL, x + 2, y + 3, 0xFF7FE0C8);
            case ANCIENT_TREE -> Ui.icon(g, Ui.ANCIENT, x + 2, y + 2, 0xFF7ED957);
            case SOLAR_CROWN -> Ui.icon(g, Ui.SUN, x + 3, y + 2, 0xFFFFD75E);
            case GREAT_WHEEL -> Ui.icon(g, Ui.FERRIS, x + 2, y + 2, 0xFFFF8AC4);
            default -> g.renderItem(IndustryPanel.icon(mode.building), x, y);
        }
    }

    /** Una cantidad con su esmeralda delante. */
    private void money(GuiGraphics g, String amount, int x, int y, int color) {
        g.drawString(font, amount, x, y, color, false);
        g.pose().pushPose();
        g.pose().translate(x - 14, y - 2, 0);
        g.pose().scale(0.75F, 0.75F, 1);
        g.renderItem(EMERALD, 0, 0);
        g.pose().popPose();
    }

    /** Junto al raton: lo que cuesta lo que se esta trazando, o lo que lo impide. */
    private void label(GuiGraphics g, ClientCity city, int mouseX, int mouseY) {
        String amount = null;
        Component problem = null;
        Component note = null;
        if (city.tool() == Tool.ROADS && city.roadTool().ringDraft() != null) {
            RoundaboutDraft ring = city.roadTool().ringDraft();
            amount = Ui.number(ring.cost());
            problem = ring.problem() == null ? null : Component.translatable("citycraft.problem." + ring.problem().id());
        } else if (city.tool() == Tool.ROADS && city.roadTool().interchangeDraft() != null) {
            Interchange.Draft draft = city.roadTool().interchangeDraft();
            amount = Ui.number(draft.cost());
            problem = draft.problem() == null ? null : Component.translatable("citycraft.problem." + draft.problem().id());
        } else if (city.tool() == Tool.ROADS && city.roadTool().upgrade() != null) {
            RoadUpgrade upgrade = city.roadTool().upgrade();
            boolean turns = city.roadTool().target().type() == city.roadTool().type();
            amount = turns || upgrade.problem() == RoadDraft.Problem.KIND ? null : Ui.number(upgrade.cost());
            note = turns ? Component.translatable("citycraft.roads.turn") : upgrade.razed().isEmpty() ? null : Component.translatable("citycraft.roads.razed", upgrade.razed().size());
            problem = upgrade.problem() == null ? null : Component.translatable("citycraft.problem." + upgrade.problem().id());
        } else if (city.tool() == Tool.ROADS && city.roadTool().draft() != null) {
            RoadDraft draft = city.roadTool().draft();
            amount = draft.roads().isEmpty() ? null : Ui.number(draft.cost());
            problem = draft.problem() == null ? null : Component.translatable("citycraft.problem." + draft.problem().id());
        } else if (isUtility(city.tool()) && city.utilityTool().building() != null) {
            BuildingDraft site = city.utilityTool().building();
            amount = Ui.number(site.building().kind().cost);
            problem = site.problem() == null ? null : Component.translatable("citycraft.problem." + site.problem().id());
            int power = site.building().power(city.terrain());
            note = site.building().kind() == BuildingKind.WIND ? Component.translatable("citycraft.power.wind",
                    Math.round(city.terrain().wind(site.building().centerX(), site.building().centerZ()) * 100), Ui.number(power))
                    : power > 0 ? Component.translatable("citycraft.power.output", Ui.number(power))
                    : Component.translatable("citycraft.power.load", site.building().kind().load);
        } else if (city.tool() == Tool.POWER && city.utilityTool().line() != null) {
            LineDraft line = city.utilityTool().line();
            amount = line.problem() == LineDraft.Problem.LINE_BLOCKED ? null : Ui.number(line.cost());
            problem = line.problem() == null ? null : Component.translatable("citycraft.problem." + line.problem().id());
            note = Component.translatable(city.landscape().power().touches(city.utilityTool().zone()) ? "citycraft.power.joined" : "citycraft.power.apart");
        } else if (city.tool() == Tool.WATER && city.utilityTool().pipe() != null) {
            PipeDraft pipe = city.utilityTool().pipe();
            amount = Ui.number(pipe.cost());
            problem = pipe.problem() == null ? null : Component.translatable("citycraft.problem." + pipe.problem().id());
        } else if (city.metroTool().isOpen()) {
            MetroTool metro = city.metroTool();
            Metro.Draft draft = metro.draft();
            if (draft != null) {
                amount = draft.tracks().isEmpty() ? null : Ui.number(draft.cost());
                problem = draft.problem() == null ? null : Component.translatable("citycraft.problem." + draft.problem().id());
            } else if (metro.isWrong()) {
                problem = Component.translatable("citycraft.problem.no_street");
            } else if (metro.hover() >= 0 && metro.mode() == MetroTool.Mode.REMOVE) {
                amount = "+" + Ui.number(metro.refund());
            } else if (metro.hover() >= 0 && metro.mode() == MetroTool.Mode.STATION) {
                amount = Ui.number(Metro.STATION_COST);
                problem = Metro.STATION_COST > city.city().money() ? Component.translatable("citycraft.problem.money") : null;
            }
        } else if (city.trainTool().isOpen()) {
            TrainTool train = city.trainTool();
            Rail.Draft draft = train.draft();
            if (draft != null) {
                amount = Ui.number(draft.cost());
                problem = draft.blocked() != null ? Component.translatable("citycraft.problem." + draft.blocked().id())
                        : draft.problem() != null ? Component.translatable("citycraft.rail.problem." + draft.problem().name().toLowerCase(java.util.Locale.ROOT)) : null;
            } else if (train.isWrong()) {
                problem = Component.translatable("citycraft.rail.problem.track");
            }
        } else if (city.planeTool().isOpen()) {
            BuildingDraft draft = city.planeTool().draft();
            if (draft != null) {
                amount = Ui.number(draft.building().kind().cost);
                problem = draft.problem() == null ? null : Component.translatable("citycraft.problem." + draft.problem().id());
            }
        } else if (city.boatTool().isOpen()) {
            BuildingDraft draft = city.boatTool().draft();
            if (draft != null) {
                amount = Ui.number(draft.building().kind().cost);
                problem = draft.problem() == null ? null : Component.translatable("citycraft.problem." + draft.problem().id());
                if (problem == null && draft.building().kind() == BuildingKind.CARGO_PORT && !Freight.hasStreet(city.city(), draft.building())) {
                    problem = Component.translatable("citycraft.rail.no_street");
                }
            }
        } else if (city.tramTool().isOpen()) {
            TramTool tram = city.tramTool();
            boolean remove = tram.mode() == TramTool.Mode.REMOVE;
            amount = tram.hover() < 0 ? null : remove ? "+" + Ui.number(city.city().stationRefund(tram.hover())) : Ui.number(tram.mode().cost);
            problem = tram.isWrong() ? Component.translatable("citycraft.problem.no_track")
                    : amount != null && !remove && tram.mode().cost > city.city().money() ? Component.translatable("citycraft.problem.money") : null;
        } else if (city.tool() == Tool.BULLDOZE && city.roadTool().obstacle() >= 0) {
            amount = "+" + Ui.number(city.city().clearRefund(city.roadTool().obstacle()));
        } else if (city.tool() == Tool.BULLDOZE && city.roadTool().target() != null) {
            Road road = city.roadTool().target();
            amount = !city.city().canDemolish(road) ? null : "+" + Ui.number(road.isUnder() ? city.city().roads().tunnel(road).stream().mapToLong(City::refund).sum() : City.refund(road));
            problem = city.city().canDemolish(road) ? null : Component.translatable("citycraft.problem.keep_highway");
        }
        if (amount == null && problem == null && note == null) {
            return;
        }
        int inner = Math.max(note == null ? 0 : font.width(note), Math.max(amount == null ? 0 : font.width(amount) + 14, problem == null ? 0 : font.width(problem)));
        int h = 8 + (amount == null ? 0 : 10) + (note == null ? 0 : 10) + (problem == null ? 0 : 10);
        int x = Math.min(mouseX + 12, width - inner - 14);
        int y = Math.clamp(mouseY - h - 4, 2, height - BAR - h);
        Ui.panel(g, x, y, inner + 12, h);
        int row = y + 5;
        if (amount != null) {
            money(g, amount, x + 20, row, problem == null ? Ui.MONEY : Ui.MUTED);
            row += 10;
        }
        if (note != null) {
            g.drawString(font, note, x + 6, row, Ui.TEXT, false);
            row += 10;
        }
        if (problem != null) {
            g.drawString(font, problem, x + 6, row, Ui.BAD, false);
        }
    }

    /** Un trozo de carretera visto desde arriba. */
    /** Una rotonda vista desde arriba, con lo que lleva en medio. */
    private static void ringIcon(GuiGraphics g, RoadType type, int centerX, int centerY, int radius) {
        int middle = switch (type) {
            case ROUNDABOUT_FLOWERS -> 0xFFF07AB0;
            case ROUNDABOUT_OBELISK -> 0xFFF1F5F9;
            case ROUNDABOUT_FOUNTAIN -> 0xFF4CA8F0;
            default -> 0xFF2F7D3A;
        };
        for (int dx = -radius; dx < radius; dx++) {
            for (int dy = -radius; dy < radius; dy++) {
                double away = Math.hypot(dx + 0.5, dy + 0.5);
                if (away < radius) {
                    g.fill(centerX + dx, centerY + dy, centerX + dx + 1, centerY + dy + 1, away > radius - 1 ? 0xFFA9AFB6 : away > radius * 0.55 ? 0xFF565D68 : away > radius * 0.3 ? 0xFF6C9A48 : middle);
                }
            }
        }
    }

    private static void roadIcon(GuiGraphics g, RoadType type, int x, int centerY, int w) {
        if (type == RoadType.RAIL) {
            g.fill(x, centerY - 6, x + w, centerY + 6, 0xFF6E6A66);
            for (int sleeper = x + 1; sleeper < x + w - 1; sleeper += 4) {
                g.fill(sleeper, centerY - 5, sleeper + 2, centerY - 1, 0xFF4B3524);
                g.fill(sleeper, centerY + 1, sleeper + 2, centerY + 5, 0xFF4B3524);
            }
            for (int rail : new int[] {-5, -2, 1, 4}) {
                g.fill(x, centerY + rail, x + w, centerY + rail + 1, 0xFFC4C9CE);
            }
            return;
        }
        if (type == RoadType.DIRT_ROAD || type == RoadType.PEDESTRIAN) {
            boolean dirt = type == RoadType.DIRT_ROAD;
            g.fill(x, centerY - 5, x + w, centerY + 5, dirt ? 0xFF94703F : 0xFF9A6C57);
            for (int i = 0; i < w - 2; i += 4) {
                g.fill(x + i + 1, centerY - 4 + i * 5 % 8, x + i + 3, centerY - 3 + i * 5 % 8, dirt ? 0xFF7A5A30 : 0xFFB98A74);
            }
            if (!dirt) {
                g.fill(x + 6, centerY - 4, x + 10, centerY - 1, 0xFF5E9A48);
                g.fill(x + w - 10, centerY + 1, x + w - 6, centerY + 4, 0xFF5E9A48);
            }
            return;
        }
        if (type == RoadType.HIGHWAY_ONE_WAY) {
            g.fill(x, centerY - 5, x + w, centerY + 5, 0xFF3B4048);
            g.fill(x, centerY - 5, x + w, centerY - 4, 0xFFD9DADB);
            g.fill(x, centerY + 4, x + w, centerY + 5, 0xFFD9DADB);
            for (int side = -2; side <= 2; side += 4) {
                int tip = x + w / 2 + 6;
                g.fill(x + w / 2 - 7, centerY + side, tip, centerY + side + 1, Ui.TEXT);
                g.fill(tip - 3, centerY + side - 1, tip - 2, centerY + side + 2, Ui.TEXT);
            }
            return;
        }
        if (type == RoadType.BOULEVARD) {
            g.fill(x, centerY - 9, x + w, centerY + 9, 0xFFA9AFB6);
            g.fill(x, centerY - 8, x + w, centerY + 8, 0xFF3B4048);
            g.fill(x, centerY - 1, x + w, centerY + 1, 0xFF6C9A48);
            for (int dash = x + 1; dash < x + w - 2; dash += 6) {
                for (int side : new int[] {-6, -4, 3, 5}) {
                    g.fill(dash, centerY + side, dash + 3, centerY + side + 1, 0xFFD9DADB);
                }
            }
            return;
        }
        if (type == RoadType.HIGHWAY) {
            g.fill(x, centerY - 8, x + w, centerY + 8, 0xFF3B4048);
            g.fill(x, centerY - 1, x + w, centerY + 1, 0xFF6C9A48);
            for (int side : new int[] {-8, -2, 1, 7}) {
                g.fill(x, centerY + side, x + w, centerY + side + 1, 0xFFD9DADB);
            }
            for (int dash = x + 1; dash < x + w - 2; dash += 6) {
                for (int side : new int[] {-6, -4, 3, 5}) {
                    g.fill(dash, centerY + side, dash + 3, centerY + side + 1, 0xFF9AA0A8);
                }
            }
            return;
        }
        if (type == RoadType.RAMP) {
            g.fill(x, centerY + 3, x + w, centerY + 8, 0xFF3B4048);
            for (int i = 0; i < 14; i++) {
                g.fill(x + 6 + i, centerY + 3 - i * 11 / 14, x + 13 + i, centerY + 4 - i * 11 / 14, 0xFF6B7683);
            }
            g.fill(x, centerY + 5, x + w, centerY + 6, 0xFFD9DADB);
            return;
        }
        boolean avenue = type == RoadType.AVENUE;
        int walk = avenue ? 8 : type == RoadType.ONE_WAY ? 5 : 6;
        int lane = avenue ? 7 : type == RoadType.ONE_WAY ? 3 : 5;
        g.fill(x, centerY - walk, x + w, centerY + walk, 0xFFA9AFB6);
        g.fill(x, centerY - lane, x + w, centerY + lane, 0xFF3B4048);
        if (avenue) {
            g.fill(x, centerY - 1, x + w, centerY + 1, 0xFF6C9A48);
        }
        if (type.isOneWay()) {
            for (int side = type == RoadType.ONE_WAY ? 0 : -3; side <= 3; side += 6) {
                int tip = x + w / 2 + 5;
                g.fill(x + w / 2 - 6, centerY + side, tip - 2, centerY + side + 1, Ui.TEXT);
                g.fill(tip - 3, centerY + side - 1, tip - 2, centerY + side + 2, Ui.TEXT);
                g.fill(tip - 2, centerY + side, tip, centerY + side + 1, Ui.TEXT);
            }
        }
        if (type != RoadType.ONE_WAY) {
            for (int dash = x + 1; dash < x + w - 2; dash += 6) {
                for (int side = avenue ? -4 : 0; side <= 4; side += 8) {
                    g.fill(dash, centerY + side, dash + 3, centerY + side + 1, 0xFFD9DADB);
                }
            }
        }
    }

    /** Los primeros pasos: el que toca, y el boton de la herramienta que hace falta, encendido. */
    private void guide(GuiGraphics g, ClientCity city, FirstStep step) {
        int y = VIEWS_Y;
        Ui.panel(g, 4, y, GUIDE_WIDTH, GUIDE_HEIGHT);
        String key = "citycraft.guide." + step.id();
        g.drawString(font, Component.translatable("citycraft.guide", step.ordinal() + 1, FirstStep.values().length), 12, y + 7, Ui.MUTED, false);
        Ui.heading(g, Component.translatable(key), 12, y + 19);
        Ui.paragraph(g, Component.translatable(key + ".desc"), 12, y + 31, GUIDE_WIDTH - 16, Ui.TEXT);
        Tool tool = switch (step) {
            case ROAD -> Tool.ROADS;
            case POWER -> Tool.POWER;
            case WATER -> Tool.WATER;
            case ZONES, SHOPS -> Tool.ZONES;
            case LIFE -> null;
        };
        UiButton button = tool == null ? city.speed() == Speed.PAUSED ? speeds.get(Speed.NORMAL) : null : city.tool() == tool ? null : tools.get(tool);
        if (button != null) {
            int alpha = (int) (0xA0 + 0x5F * Math.sin(Util.getMillis() / 250.0)) << 24;
            Ui.box(g, button.getX() - 2, button.getY() - 2, button.getWidth() + 4, button.getHeight() + 4, 0, alpha | 0xF2C230);
        }
    }

    /** Los objetivos, y lo que trae el siguiente. */
    private static int goalsHeight(ClientCity city) {
        Budget budget = city.city().budget();
        if (city.showFeats()) {
            return 28 + Feat.values().length * FEAT;
        }
        Milestone now = budget.milestone();
        if (budget.creative()) {
            return 32 + Milestone.values().length * GOAL + (now.next() == null ? 29 : 19); // sin premios
        }
        return GOALS_HEIGHT + 6 + (now.next() == null ? 0 : now.next().buildings().isEmpty() ? -PRIZE - 1 : moreGifts(now.next()));
    }

    private void goalsPanel(GuiGraphics g, ClientCity city) {
        int x = width - 4 - GOALS_WIDTH;
        int right = x + GOALS_WIDTH - 8;
        int y = BUDGET_Y + 7;
        Milestone now = city.city().budget().milestone();
        Ui.panel(g, x, BUDGET_Y, GOALS_WIDTH, goalsHeight(city));
        y += 20;
        if (city.showFeats()) {
            feats(g, city, x, right, y);
            return;
        }
        for (Milestone milestone : Milestone.values()) {
            boolean done = milestone.compareTo(now) <= 0;
            if (milestone == now) {
                g.fill(x + 4, y - 1, right + 4, y + GOAL - 1, Ui.RAISED);
            }
            g.fill(x + 9, y + 1, x + 14, y + 6, done ? Ui.MONEY : Ui.LINE);
            g.drawString(font, name(milestone), x + 20, y, done ? Ui.TEXT : Ui.MUTED, false);
            String people = Ui.number(milestone.population);
            g.drawString(font, people, right - font.width(people), y, done ? Ui.TEXT : Ui.MUTED, false);
            y += GOAL;
        }
        y += 4;
        Milestone next = now.next();
        if (next == null) {
            Ui.paragraph(g, Component.translatable("citycraft.milestones.last"), x + 8, y + 4, GOALS_WIDTH - 16, Ui.MUTED);
            return;
        }
        int people = city.city().population();
        g.fill(x + 8, y, right, y + 3, Ui.DARK);
        g.fill(x + 8, y, x + 8 + (right - x - 8) * Math.min(people, next.population) / next.population, y + 3, Ui.ACCENT);
        g.drawString(font, Component.translatable("citycraft.milestones.progress", Ui.number(people), Ui.number(next.population)), x + 8, y + 7, Ui.MUTED, false);
        if (city.city().budget().creative()) {
            return;
        }
        y += 19;
        Ui.heading(g, Component.translatable("citycraft.milestones.next", name(next)), x + 8, y);
        prize(g, next, right, y);
        gifts(g, next, x + 8, y + 12);
        if (next.population == Budget.GROWN) {
            g.drawString(font, Component.translatable("citycraft.milestones.risk"), x + 8, y + 33 + moreGifts(next), Ui.BAD, false);
        }
    }

    /** Los logros, cada uno con lo que lleva. */
    private void feats(GuiGraphics g, ClientCity city, int x, int right, int y) {
        Feats feats = city.city().budget().feats();
        for (Feat feat : Feat.values()) {
            boolean done = feats.has(feat);
            g.fill(x + 9, y + 1, x + 14, y + 6, done ? Ui.MONEY : Ui.LINE);
            String count = done ? "" : Component.translatable("citycraft.feats.count", Ui.number(feats.count(feat)), Ui.number(feat.goal)).getString();
            g.drawString(font, Ui.fit(Component.translatable("citycraft.feat." + feat.id()), right - x - 26 - font.width(count)), x + 20, y, done ? Ui.TEXT : Ui.MUTED, false);
            g.drawString(font, count, right - font.width(count), y, Ui.MUTED, false);
            if (!done) {
                g.fill(x + 20, y + 10, right, y + 11, Ui.DARK);
                g.fill(x + 20, y + 10, x + 20 + (int) ((right - x - 20) * feats.part(feat)), y + 11, Ui.ACCENT);
            }
            y += FEAT;
        }
    }

    /** El logro que hay bajo el raton, o {@code null}. */
    @Nullable
    private Feat overFeat(ClientCity city, int mouseX, int mouseY) {
        int row = Math.floorDiv(mouseY - BUDGET_Y - 25, FEAT);
        return !city.showGoals() || !city.showFeats() || mouseX < width - 4 - GOALS_WIDTH || mouseX >= width - 4 || row < 0 || row >= Feat.values().length ? null : Feat.values()[row];
    }

    /** El logro que se acaba de conseguir. */
    private void won(GuiGraphics g, ClientCity city, Feat feat) {
        int x = (width - PARTY_WIDTH) / 2;
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        Ui.box(g, x, PARTY_Y, PARTY_WIDTH, WON_HEIGHT, Ui.PANEL, Ui.ACCENT);
        Component name = Component.translatable("citycraft.feat." + feat.id());
        Component goal = Component.translatable("citycraft.feat." + feat.id() + ".goal", Ui.number(feat.goal));
        g.drawString(font, Component.translatable("citycraft.feats.won"), x + 10, PARTY_Y + 8, Ui.ACCENT, false);
        Ui.scaled(g, name, x + 10, PARTY_Y + 20, 1.5F, Ui.TEXT);
        Ui.paragraph(g, goal, x + 10, PARTY_Y + 37, PARTY_WIDTH - 20, Ui.MUTED);
        if (!city.city().budget().creative()) { // ahi ya estaba abierta
            g.drawString(font, Ui.fit(Component.translatable("citycraft.feats.opens", Component.translatable("citycraft.build." + feat.wonder().id())), PARTY_WIDTH - 20), x + 10, PARTY_Y + 60, Ui.MONEY, false);
        }
        g.pose().popPose();
    }

    /** Lo que se acaba de conseguir, unos segundos o hasta que se pulse. */
    private void party(GuiGraphics g, ClientCity city, Milestone reached) {
        int x = (width - PARTY_WIDTH) / 2;
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        Ui.box(g, x, PARTY_Y, PARTY_WIDTH, partyHeight(reached), Ui.PANEL, Ui.ACCENT);
        Component title = Component.translatable("citycraft.milestone." + reached.id() + ".reached");
        Ui.scaled(g, title, x + (PARTY_WIDTH - font.width(title) * 1.5F) / 2, PARTY_Y + 9, 1.5F, Ui.TEXT);
        Component name = Component.literal(city.setup().name());
        g.drawString(font, Ui.fit(name, PARTY_WIDTH / 2 - 12), x + 10, PARTY_Y + 28, Ui.MUTED, false);
        if (!creative()) {
            prize(g, reached, x + PARTY_WIDTH - 10, PARTY_Y + 28);
        }
        if (!creative() && !reached.buildings().isEmpty()) {
            Ui.heading(g, Component.translatable("citycraft.milestones.opens"), x + 10, PARTY_Y + 42);
            gifts(g, reached, x + 10, PARTY_Y + 53);
        }
        g.pose().popPose();
    }

    private static boolean creative() {
        return ClientCity.current().city().budget().creative();
    }

    private static int partyHeight(Milestone reached) {
        return creative() || reached.buildings().isEmpty() ? 44 : 80 + moreGifts(reached);
    }

    private void prize(GuiGraphics g, Milestone milestone, int right, int y) {
        Component prize = Component.translatable("citycraft.milestones.prize", Ui.number(milestone.prize));
        g.drawString(font, prize, right - font.width(prize), y, Ui.MONEY, false);
    }

    /** Lo que ocupan de mas esos dibujos cuando no caben en una fila. */
    private static int moreGifts(Milestone milestone) {
        long depots = milestone.buildings().stream().filter(kind -> kind.only != null).count();
        long all = milestone.buildings().size() - depots + (depots > 0 ? 1 : 0) + Arrays.stream(Branch.values()).filter(branch -> branch.from == milestone).count() + milestone.loans().size() + (milestone == Metro.FROM || milestone == Rail.FROM ? 1 : 0);
        return (int) Math.max(0, all - 1) / GIFTS * (PRIZE + 1);
    }

    /** Los dibujos de lo que se puede construir desde un objetivo. */
    private void gifts(GuiGraphics g, Milestone milestone, int x, int y) {
        List<Good> depots = milestone.buildings().stream().map(kind -> kind.only).filter(Objects::nonNull).toList();
        int count = 0;
        for (UtilityTool.Mode mode : UtilityTool.Mode.values()) {
            if (mode.building != null && mode.building.only == null && milestone.buildings().contains(mode.building)) {
                gift(g, x, y, count++, Component.translatable(mode.key()), (left, top) -> utilityIcon(g, mode, left, top));
            }
        }
        // Los almacenes de cada cosa van juntos, que son muchos
        if (!depots.isEmpty()) {
            gift(g, x, y, count++, Component.translatable("citycraft.milestones.depots", IndustryPanel.names(depots)), (left, top) -> g.renderItem(IndustryPanel.icon(depots.getFirst()), left, top));
        }
        for (Branch branch : Branch.values()) {
            if (branch.from == milestone) {
                gift(g, x, y, count++, Component.translatable("citycraft.milestones.branch", IndustryPanel.name(branch)), (left, top) -> g.renderItem(IndustryPanel.icon(branch), left, top));
            }
        }
        if (milestone == Metro.FROM) {
            gift(g, x, y, count++, Component.translatable("citycraft.transit.metro"), (left, top) -> Ui.icon(g, Ui.METRO, left + 2, top + 2, 0xFF6CC8F5));
        }
        if (milestone == Rail.FROM) {
            gift(g, x, y, count++, Component.translatable("citycraft.transit.train"), (left, top) -> Ui.icon(g, Ui.TRAIN, left + 3, top + 3, TRAIN));
        }
        if (milestone == Boats.FROM) {
            gift(g, x, y, count++, Component.translatable("citycraft.transit.ferry"), (left, top) -> Ui.icon(g, Ui.FERRY, left + 3, top + 3, FERRY));
        }
        for (PlaneTool.Mode mode : PlaneTool.Mode.values()) {
            if (milestone == mode.building.from) {
                gift(g, x, y, count++, Component.translatable(mode.key()), (left, top) -> Ui.icon(g, mode == PlaneTool.Mode.AIRPORT ? Ui.PLANE : Ui.PROPELLER, left + 3, top + 3, PLANE));
            }
        }
        if (milestone == BuildingKind.CARGO_PORT.from) {
            gift(g, x, y, count++, Component.translatable("citycraft.build.cargo_port"), (left, top) -> Ui.icon(g, Ui.PORT, left + 3, top + 3, FERRY));
        }
        for (Loan loan : milestone.loans()) {
            gift(g, x, y, count++, Component.translatable("citycraft.milestones.loan", Ui.number(loan.amount)), (left, top) -> g.renderItem(EMERALD, left, top));
        }
    }

    /** @param index que hueco le toca, contando por filas */
    private void gift(GuiGraphics g, int x, int y, int index, Component what, BiConsumer<Integer, Integer> icon) {
        int left = x + index % GIFTS * (PRIZE + 1);
        int top = y + index / GIFTS * (PRIZE + 1);
        Ui.box(g, left, top, PRIZE, PRIZE, Ui.RAISED, Ui.LINE);
        icon.accept(left + 1, top + 1);
        gifts.put(new int[] {left, top}, what);
    }

    private static Component name(Milestone milestone) {
        return Component.translatable("citycraft.milestone." + milestone.id());
    }

    /** Lo que falta para poder construir algo. */
    private static Component locked(Component what, BuildingKind kind) {
        return kind.isWonder() ? Component.translatable("citycraft.feats.locked", what, Component.translatable("citycraft.feat." + kind.feat().id())) : locked(what, kind.from);
    }

    private static Component locked(Component what, Milestone from) {
        return Component.translatable("citycraft.milestones.locked", what, name(from), Ui.number(from.population));
    }

    private boolean overParty(double mouseX, double mouseY) {
        Milestone reached = ClientCity.current() == null ? null : ClientCity.current().reached();
        int tall = reached != null ? partyHeight(reached) : ClientCity.current() != null && ClientCity.current().won() != null ? WON_HEIGHT : 0;
        return Math.abs(mouseX - width / 2.0) < PARTY_WIDTH / 2.0 && mouseY >= PARTY_Y && mouseY < PARTY_Y + tall;
    }

    private void bar(GuiGraphics g, ClientCity city) {
        int top = height - BAR;
        g.fill(0, top, width, height, 0xF418212D);
        g.fill(0, top, width, top + 1, Ui.LINE);

        int x = 4 + 22 * Speed.values().length + 4;
        Calendar date = city.city().date();
        Component text = Component.translatable("citycraft.city.date", date.day(), Component.translatable("citycraft.month." + date.month()), date.year());
        g.drawString(font, text, x, top + 6, city.speed() == Speed.PAUSED ? Ui.MUTED : Ui.TEXT, false);
        int progress = (int) Math.round(DATE_WIDTH * Calendar.dayProgress(city.city().step()));
        g.fill(x, top + 17, x + DATE_WIDTH, top + 18, Ui.RAISED);
        g.fill(x, top + 17, x + progress, top + 18, Ui.ACCENT);

        String money = city.city().budget().creative() ? "\u221e" : Ui.number(city.city().money());
        int right = width - 8 - font.width(money);
        g.drawString(font, money, right, top + 8, city.city().money() < 0 ? Ui.BAD : Ui.MONEY, false);
        right -= 14;
        moneyX = right;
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
        peopleX = right;
        Milestone next = city.city().budget().milestone().next();
        if (next != null) {
            int full = moneyX - 8 - right;
            g.fill(right, top + 18, right + full, top + 19, Ui.RAISED);
            g.fill(right, top + 18, right + full * Math.min(city.city().population(), next.population) / next.population, top + 19, Ui.ACCENT);
        }
        right -= METERS_WIDTH + 10;
        metersX = right;
        meters(g, city, right, top + 4);

        // El nombre va centrado, o pegado a las cifras si no cabe en medio.
        int from = x + DATE_WIDTH + 8;
        Component name = Ui.fit(Component.literal(city.setup().name()), right - 8 - from);
        int nameWidth = font.width(name);
        g.drawString(font, name, Math.clamp((width - nameWidth) / 2, from, Math.max(from, right - 8 - nameWidth)), top + 8, Ui.TEXT, false);
    }

    /** Si solo tiene un nombre y una linea que la explica. */
    private static boolean isPlain(Tool tool) {
        return tool == Tool.BULLDOZE || tool == Tool.LAND;
    }

    private int toolPanelWidth(Tool tool) {
        return Math.max(font.width(Component.translatable(tool.key() + ".hint")), font.width(Component.translatable(tool.key()))) + 16;
    }

    private int toolPanelY() {
        return height - BAR - TOOL - 8 - 36;
    }

    /** Lo que hay en una casilla, y lo que impide comprarla. */
    private void parcel(GuiGraphics g, ClientCity city, int parcel, int mouseX, int mouseY) {
        List<Component> lines = new ArrayList<>();
        Parcels parcels = city.city().parcels();
        Component problem = parcels.owns(parcel) ? null : !parcels.canReach(parcel) ? Component.translatable("citycraft.land.far")
                : city.landTool().price(parcel) > city.city().money() ? Component.translatable("citycraft.problem.money") : null;
        if (parcels.owns(parcel)) {
            lines.add(Component.translatable("citycraft.land.own"));
        }
        lines.add(Component.translatable("citycraft.land.dry", Math.round(100 * city.terrain().dry(parcel))));
        String found = city.landTool().resources().stream().map(resource -> Component.translatable("citycraft.resource." + resource.id()).getString()).collect(Collectors.joining(", "));
        if (!found.isEmpty()) {
            lines.add(Component.literal(found));
        }
        if (problem != null) {
            lines.add(problem);
        }
        card(g, lines, problem == null ? 0 : 1, mouseX, mouseY);
    }

    /** Lo que cuesta cada casilla que se puede comprar, encima de ella. */
    private void prices(GuiGraphics g, ClientCity city) {
        for (int parcel = 0; parcel < Parcels.COUNT; parcel++) {
            if (city.city().parcels().canReach(parcel)) {
                int price = city.landTool().price(parcel);
                Vec2 at = city.camera().project(LandTool.middle(parcel), aspect());
                String text = Ui.number(price);
                g.drawString(font, text, (int) (at.x * width) - font.width(text) / 2, (int) (at.y * height) - 4, price <= city.city().money() ? Ui.MONEY : Ui.BAD, true);
            }
        }
    }

    private void toolPanel(GuiGraphics g, Tool tool) {
        Component text = Component.translatable(tool.key() + ".hint");
        Component name = Component.translatable(tool.key());
        int w = toolPanelWidth(tool);
        if (tool == Tool.LAND) {
            // Arriba y estrecho: abajo taparia el mapa
            int lines = font.split(text, LAND_WIDTH - 16).size();
            Ui.panel(g, 4, VIEWS_Y, LAND_WIDTH, 24 + lines * 10);
            Ui.heading(g, name, 12, VIEWS_Y + 6);
            Ui.paragraph(g, text, 12, VIEWS_Y + 18, LAND_WIDTH - 16, Ui.MUTED);
            return;
        }
        int x = (width - w) / 2;
        int y = toolPanelY();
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
        if (tool == Tool.ZONES) {
            g.fill(x + 1, y + 1, x + 8, y + 8, 0xFF7ED957);
            g.fill(x + 9, y + 1, x + 15, y + 8, 0xFF63C5F2);
            g.fill(x + 1, y + 9, x + 8, y + 15, 0xFFF2C230);
            g.fill(x + 9, y + 9, x + 15, y + 15, 0xFF3FBF55);
            return;
        }
        if (tool == Tool.TRANSPORT) {
            Ui.icon(g, Ui.BUS, x + 3, y + 3, 0xFFF08A6C);
            return;
        }
        if (tool == Tool.SERVICES) {
            Ui.icon(g, Ui.SERVICES, x + 2, y + 2, 0xFFE6D3A3);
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

    private static final List<String> CONTROLS = List.of("move", "zoom", "turn", "drag", "roads", "angle", "over", "under", "zones", "power", "water", "services", "industry", "bus", "land", "bulldoze", "budget", "goals", "views", "sun", "hide", "pause", "speed", "help");

    private void help(GuiGraphics g) {
        // En una columna si cabe encima de las herramientas, y si no, en dos.
        int y = 26;
        boolean fits = y + CONTROLS.size() * 9 + 28 <= height - BAR - TOOL - 12;
        int rows = fits ? CONTROLS.size() : (CONTROLS.size() + 1) / 2;
        List<List<String>> columns = fits ? List.of(CONTROLS) : List.of(CONTROLS.subList(0, rows), CONTROLS.subList(rows, CONTROLS.size()));
        int w = 0;
        for (List<String> column : columns) {
            w += widest(column, ".key") + widest(column, "") + 26;
        }
        int x = width - 4 - w;
        Ui.panel(g, x, y, w, rows * 9 + 28);
        openGuide.setPosition(x + w - 134, y + 3);
        Ui.heading(g, Component.translatable("citycraft.city.help"), x + 8, y + 7);
        for (List<String> column : columns) {
            int keys = widest(column, ".key");
            int row = y + 21;
            for (String control : column) {
                g.drawString(font, Component.translatable("citycraft.help." + control + ".key"), x + 8, row, Ui.TEXT, false);
                g.drawString(font, Component.translatable("citycraft.help." + control), x + 18 + keys, row, Ui.MUTED, false);
                row += 9;
            }
            x += keys + widest(column, "") + 26;
        }
    }

    private int widest(List<String> controls, String end) {
        return controls.stream().mapToInt(control -> font.width(Component.translatable("citycraft.help." + control + end))).max().orElse(0);
    }

    // --- Teclado ---

    private void moveWithKeys(ClientCity city) {
        long now = Util.getMillis();
        double seconds = Math.min(0.1, (now - lastFrame) / 1000.0);
        lastFrame = now;
        if (typing() != null || city.landTool().isOpen()) {
            return;
        }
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
        if (city.city().budget().broke() && key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_N) {
            return false;
        }
        if (typing() != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                stopNaming();
            } else {
                typing().keyPressed(key, scanCode, modifiers);
            }
            return true;
        }
        switch (key) {
            case GLFW.GLFW_KEY_ESCAPE -> {
                if (city.roadTool().cancel() || city.utilityTool().cancel() || city.zoneTool().cancel() || city.districtTool().cancel() || city.busTool().cancel() || city.metroTool().cancel() || city.trainTool().cancel() || city.boatTool().cancel()) {
                    return true;
                }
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
            case GLFW.GLFW_KEY_R -> city.toggleTool(Tool.ROADS);
            case GLFW.GLFW_KEY_Z -> city.toggleTool(Tool.ZONES);
            case GLFW.GLFW_KEY_U -> city.toggleTool(Tool.TRANSPORT);
            case GLFW.GLFW_KEY_P -> city.toggleTool(Tool.POWER);
            case GLFW.GLFW_KEY_G -> city.toggleTool(Tool.SERVICES);
            case GLFW.GLFW_KEY_I -> city.toggleTool(Tool.INDUSTRY);
            case GLFW.GLFW_KEY_F -> city.toggleTool(Tool.WATER);
            case GLFW.GLFW_KEY_K -> city.toggleTool(Tool.LAND);
            case GLFW.GLFW_KEY_B -> city.toggleTool(Tool.BULLDOZE);
            case GLFW.GLFW_KEY_V -> city.roadTool().setOver(!city.roadTool().over());
            case GLFW.GLFW_KEY_X -> city.roadTool().setUnder(!city.roadTool().under());
            case GLFW.GLFW_KEY_C -> city.roadTool().turn();
            case GLFW.GLFW_KEY_T -> city.toggleViews();
            case GLFW.GLFW_KEY_M -> city.toggleBudget();
            case GLFW.GLFW_KEY_O -> city.toggleGoals();
            case GLFW.GLFW_KEY_L -> city.toggleSun();
            case GLFW.GLFW_KEY_F1 -> hidden = !hidden;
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

    /** La herramienta que habia en el fotograma anterior. */
    @Nullable
    private Tool lastTool;
    /** Si las vistas se quedan sin botones para dejar sitio al panel de abajo. */
    private boolean smallViews;

    /**
     * En una pantalla pequena no caben a la vez el panel de una herramienta y uno de los de la derecha: se queda el ultimo que
     * se ha abierto. El de las vistas hace falta mientras se construye, asi que encoge.
     */
    private void makeRoom(ClientCity city) {
        int left = width;
        int bottom = 0;
        if (city.showBudget()) {
            left = budgetX();
            bottom = BUDGET_Y + BUDGET_HEIGHT;
        } else if (city.showGoals()) {
            left = width - 4 - GOALS_WIDTH;
            bottom = BUDGET_Y + goalsHeight(city);
        } else if (city.showSun()) {
            left = width - 4 - SUN_WIDTH;
            bottom = BUDGET_Y + SUN_HEIGHT;
        }
        Tool tool = city.tool();
        int half = tool == null ? 0 : (tool == Tool.ROADS ? roadPanelWidth() : isPlain(tool) ? toolPanelWidth(tool) : UTILITY_PANEL_WIDTH) / 2;
        int top = tool == null ? height : tool == Tool.ROADS ? roadPanelY() - TAB - 1 : isPlain(tool) ? toolPanelY() : panelTop(city) - TAB - 1;
        if (tool != null && width / 2 + half > left && top < bottom) {
            if (tool == lastTool) {
                city.dropTool();
            } else {
                city.closeSide();
            }
        }
        lastTool = city.tool();
        smallViews = lastTool != null && width / 2 - half < 4 + VIEWS_WIDTH && top < VIEWS_Y + 24 + Math.ceilDiv(View.values().length, VIEWS_PER_ROW) * 23 + 52;
    }

    /** Si el raton esta sobre algo del HUD, y no sobre la ciudad. */
    private boolean overHud(double mouseX, double mouseY) {
        ClientCity city = ClientCity.current();
        boolean overPanel = city != null && city.tool() == Tool.ROADS && mouseX >= roadPanelX() && mouseX < roadPanelX() + roadPanelWidth()
                && mouseY >= roadPanelY() - TAB || city != null && (isUtility(city.tool()) || city.tool() == Tool.ZONES || city.tool() == Tool.TRANSPORT) && mouseX >= utilityPanelX()
                && mouseX < utilityPanelX() + UTILITY_PANEL_WIDTH && mouseY >= panelTop(city) - (city.tool() == Tool.SERVICES || city.tool() == Tool.INDUSTRY || city.tool() == Tool.TRANSPORT || city.tool() == Tool.ZONES ? TAB : 0);
        overPanel |= city != null && showsViews(city) && mouseX < 4 + VIEWS_WIDTH && mouseY >= VIEWS_Y && mouseY < VIEWS_Y + viewPanelHeight();
        overPanel |= city != null && city.showSun() && mouseX >= width - 4 - SUN_WIDTH && mouseY >= BUDGET_Y && mouseY < BUDGET_Y + SUN_HEIGHT;
        overPanel |= city != null && city.showBudget() && mouseX >= budgetX() && mouseY >= BUDGET_Y && mouseY < BUDGET_Y + BUDGET_HEIGHT;
        overPanel |= closeGuide != null && closeGuide.visible && mouseX >= 4 && mouseX < 4 + GUIDE_WIDTH && mouseY >= VIEWS_Y && mouseY < VIEWS_Y + GUIDE_HEIGHT;
        overPanel |= city != null && city.showSound() && mouseX >= width - 4 - SOUND_WIDTH && mouseY >= BUDGET_Y && mouseY < BUDGET_Y + SOUND_HEIGHT;
        overPanel |= city != null && city.showGoals() && mouseX >= width - 4 - GOALS_WIDTH && mouseY >= BUDGET_Y && mouseY < BUDGET_Y + goalsHeight(city);
        return mouseY >= height - BAR || overPanel || overParty(mouseX, mouseY) || overAlerts(mouseX, mouseY) || getChildAt(mouseX, mouseY).filter(child -> child.isMouseOver(mouseX, mouseY)).isPresent();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (hidden) {
            dragging = true;
            moved = button != GLFW.GLFW_MOUSE_BUTTON_LEFT;
            return true;
        }
        if (overParty(mouseX, mouseY)) {
            ClientCity.current().stopParty();
            return true;
        }
        stopNaming();
        if (super.mouseClicked(mouseX, mouseY, button)) {
            if (districtName.isMouseOver(mouseX, mouseY)) {
                setFocused(districtName);
                naming = ClientCity.current().districtTool().chosen();
            } else if (lineName.isMouseOver(mouseX, mouseY)) {
                setFocused(lineName);
            } else {
                setFocused(null); // que Espacio no repulse el boton
            }
            return true;
        }
        dragging = !overHud(mouseX, mouseY);
        moved = false;
        ClientCity city = ClientCity.current();
        if (city != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT && pressAlert(city, mouseX, mouseY)) {
            return true;
        }
        if (city != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT && mouseY >= height - BAR && mouseX >= peopleX) {
            if (mouseX >= moneyX) {
                city.toggleBudget();
            } else {
                city.toggleGoals();
            }
        }
        if (city != null && dragging && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (city.tool() == Tool.ROADS) {
                city.roadTool().press();
            } else if (city.landTool().isOpen()) {
                city.landTool().press();
            } else if (isUtility(city.tool())) {
                city.utilityTool().press();
            } else if (city.districtTool().isOpen()) {
                city.districtTool().press();
            } else if (city.tool() == Tool.ZONES) {
                city.zoneTool().press();
            } else if (city.metroTool().isOpen()) {
                city.metroTool().press();
            } else if (city.trainTool().isOpen()) {
                city.trainTool().press();
            } else if (city.boatTool().isOpen()) {
                city.boatTool().press();
            } else if (city.planeTool().isOpen()) {
                city.planeTool().press();
            } else if (city.transitTool().isOpen(TransitTool.Page.LINES)) {
                return true;
            } else if (city.tramTool().isOpen()) {
                city.tramTool().press();
            } else if (city.tool() == Tool.TRANSPORT) {
                city.busTool().press();
            }
            wrecking = city.tool() == Tool.BULLDOZE;
            if (wrecking) {
                city.roadTool().demolish(); // ya, que un clic rapido puede acabar antes del siguiente fotograma
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        ClientCity city = ClientCity.current();
        if (city != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT && city.tool() == Tool.ROADS && city.roadTool().isDrawing() && dragging) {
            city.roadTool().release();
        } else if (city != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT && city.metroTool().isOpen() && dragging) {
            city.metroTool().release();
        } else if (city != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT && isUtility(city.tool()) && dragging) {
            city.utilityTool().release();
        } else if (city != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT && city.tool() == Tool.ZONES && dragging) {
            if (city.districtTool().isOpen()) {
                city.districtTool().release();
            } else {
                city.zoneTool().release();
            }
        } else if (city != null && button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && dragging && !moved && !city.roadTool().cancel()
                && !city.utilityTool().cancel() && !city.zoneTool().cancel() && !city.districtTool().cancel() && !city.busTool().cancel() && !city.metroTool().cancel() && !city.trainTool().cancel() && !city.boatTool().cancel()) {
            city.dropTool();
        }
        wrecking = false;
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        ClientCity city = ClientCity.current();
        if (city == null || !dragging || city.landTool().isOpen()) {
            return false;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
            city.camera().turn(dragX * DRAG_TURN);
            city.camera().tilt(dragY * DRAG_TURN);
        } else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            // El terreno sigue al raton
            moved = true;
            Vec3 before = city.camera().groundAt((mouseX - dragX) / width, (mouseY - dragY) / height, aspect());
            Vec3 after = city.camera().groundAt(mouseX / width, mouseY / height, aspect());
            city.camera().pan(before.x - after.x, before.z - after.z);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        ClientCity city = ClientCity.current();
        if (city != null && city.transitTool().isOpen(TransitTool.Page.LINES) && overHud(mouseX, mouseY)) {
            transit.scroll(scrollY);
            return true;
        }
        if (city != null && !overHud(mouseX, mouseY) && !city.landTool().isOpen()) {
            city.camera().zoom(scrollY, city.camera().pick(mouseX / width, mouseY / height, aspect()));
        }
        return true;
    }
}
