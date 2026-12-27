package io.github.kikomola.citycraft.client.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.client.BoatTool;
import io.github.kikomola.citycraft.client.BusTool;
import io.github.kikomola.citycraft.client.ClientCity;
import io.github.kikomola.citycraft.client.MetroTool;
import io.github.kikomola.citycraft.client.TrainTool;
import io.github.kikomola.citycraft.client.TransitTool;
import io.github.kikomola.citycraft.core.Accounts;
import io.github.kikomola.citycraft.core.Airport;
import io.github.kikomola.citycraft.core.Boats;
import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Metro;
import io.github.kikomola.citycraft.core.Traffic;
import io.github.kikomola.citycraft.core.Trams;
import io.github.kikomola.citycraft.core.Transit;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Todas las lineas de la ciudad, con sus viajeros y lo que dejan, y el precio de los billetes. */
final class TransitPanel {
    static final int HEIGHT = 150;
    private static final int ROWS = 6;
    private static final int ROW = 13;
    private static final int TOP = 52;
    /** Donde acaba cada columna de cifras: vehiculos, viajeros e ingresos. */
    private static final int[] COLUMNS = {218, 276, 336};
    private static final String[] NAMES = {"vehicles", "riders", "income"};
    private static final int FARE = 67;

    /** Una linea, sea de lo que sea. @param mode si es {@code null}, es un aeropuerto; @param index cual es de las suyas */
    record Row(@Nullable Transit.Mode mode, int index, Component name, int color, int vehicles, int riders, boolean works) {
    }

    private final List<UiButton> rows = new ArrayList<>();
    private final Map<Transit.Mode, UiButton> less = new EnumMap<>(Transit.Mode.class);
    private final Map<Transit.Mode, UiButton> more = new EnumMap<>(Transit.Mode.class);
    private int x;
    private int y;
    /** La primera de las que se ven. */
    private int from;

    static String[] glyph(Transit.Mode mode) {
        return switch (mode) {
            case BUS -> Ui.BUS;
            case TRAM -> Ui.TRAM;
            case METRO -> Ui.METRO;
            case TRAIN -> Ui.TRAIN;
            case FERRY -> Ui.FERRY;
        };
    }

    static int color(Transit.Mode mode) {
        return switch (mode) {
            case BUS -> 0xFFF08A6C;
            case TRAM -> 0xFFE8604C;
            case METRO -> 0xFF6CC8F5;
            case TRAIN -> 0xFFF2C230;
            case FERRY -> 0xFF4FC3B0;
        };
    }

    static Component name(ClientCity city, int bus) {
        String name = city.city().lines().get(bus).name();
        return name.isEmpty() ? Component.translatable("citycraft.bus.line", bus + 1) : Component.literal(name);
    }

    private static List<Row> list(ClientCity city) {
        List<Row> all = new ArrayList<>();
        City now = city.city();
        Traffic traffic = city.traffic();
        for (int i = 0; i < now.lines().size(); i++) {
            Traffic.Line line = i < traffic.lines().size() ? traffic.lines().get(i) : null;
            all.add(new Row(Transit.Mode.BUS, i, name(city, i), BusTool.color(now, i), now.lines().get(i).buses(), line == null ? 0 : line.riders(), line == null || line.route() != null));
        }
        for (int i = 0; i < traffic.trams().lines().size(); i++) {
            all.add(new Row(Transit.Mode.TRAM, i, Component.translatable("citycraft.tram.line", i + 1), BusTool.COLORS[i % BusTool.COLORS.length], traffic.trams().count(i), traffic.tramRiders().get(i), true));
        }
        for (int i = 0; i < now.metro().lines().size(); i++) {
            Metro.Line line = now.metro().lines().get(i);
            Component name = line.name().isEmpty() ? Component.translatable("citycraft.metro.name", i + 1) : Component.literal(line.name());
            all.add(new Row(Transit.Mode.METRO, i, name, MetroTool.color(now.metro(), i), line.trains(), i < traffic.metroRiders().size() ? traffic.metroRiders().get(i) : 0, now.metro().route(line.stops()) != null));
        }
        List<Integer> riders = traffic.trainRiders();
        for (int i = 0; i < now.rail().lines().size(); i++) {
            Metro.Line line = now.rail().lines().get(i);
            Component name = line.name().isEmpty() ? Component.translatable("citycraft.rail.name", i + 1) : Component.literal(line.name());
            all.add(new Row(Transit.Mode.TRAIN, i, name, TrainTool.color(now.rail(), i), line.trains(), i < riders.size() ? riders.get(i) : 0, now.rail().route(now.roads(), line.stops()) != null));
        }
        for (int i = now.rail().lines().size(); i < riders.size(); i++) {
            all.add(new Row(Transit.Mode.TRAIN, -1, Component.translatable("citycraft.rail.regional"), 0xC9CDD2, Traffic.REGIONALS, riders.get(i), true));
        }
        Boats boats = now.boats();
        for (int i = boats.lines().size(); i < traffic.ferryRiders().size(); i++) {
            all.add(new Row(Transit.Mode.FERRY, -1, Component.translatable("citycraft.boat.regional"), 0x8C949C, 1, traffic.ferryRiders().get(i), true));
        }
        for (int i = 0; i < boats.lines().size(); i++) {
            Metro.Line line = boats.lines().get(i).plan();
            Component name = line.name().isEmpty() ? Component.translatable("citycraft.boat.name", i + 1) : Component.literal(line.name());
            all.add(new Row(Transit.Mode.FERRY, i, name, BoatTool.color(boats, i), line.trains(), i < traffic.ferryRiders().size() ? traffic.ferryRiders().get(i) : 0, Boats.route(now.utilities(), boats.lines().get(i)) != null));
        }
        now.utilities().buildings().stream().filter(building -> building.kind().isAirport()).sorted(Comparator.comparingInt(Building::key)).forEach(building ->
                all.add(new Row(null, -1, Component.translatable("citycraft.build." + building.kind().id()), 0xB79CF0, building.kind() == BuildingKind.AIRPORT ? 4 : 3, traffic.flyers().getOrDefault(building.key(), 0), Airport.isOpen(now, building))));
        return all;
    }

    /** Los botones, que hay que poner en la pantalla. */
    List<UiButton> place(int left, int top) {
        x = left;
        y = top;
        rows.clear();
        List<UiButton> all = new ArrayList<>();
        for (int i = 0; i < ROWS; i++) {
            int row = i;
            UiButton button = UiButton.icon(x + 6, y + TOP + i * ROW, 336, ROW, Component.translatable("citycraft.transit.lines"), (g, fx, fy, w, h, color) -> row(g, row, fx, fy), () -> open(row));
            rows.add(button);
            all.add(button);
        }
        for (Transit.Mode mode : Transit.Mode.values()) {
            for (int step = -1; step <= 1; step += 2) {
                int change = step * Transit.FARE_STEP;
                UiButton button = UiButton.icon(x + 20 + mode.ordinal() * FARE + (step < 0 ? 0 : 40), y + 20, 12, 12, Component.translatable(step < 0 ? "citycraft.transit.cheaper" : "citycraft.transit.dearer"),
                        UiButton.glyph(step < 0 ? Ui.MINUS : Ui.PLUS), () -> PacketDistributor.sendToServer(new Payloads.SetFare(mode, Math.clamp(ClientCity.current().city().transit().fare(mode) + change, 0, Transit.MOST_FARE))));
                button.setTooltip(Tooltip.create(button.getMessage()));
                (step < 0 ? less : more).put(mode, button);
                all.add(button);
            }
        }
        return all;
    }

    /** Abre una linea en su pestana. */
    private void open(int row) {
        ClientCity city = ClientCity.current();
        List<Row> all = list(city);
        if (from + row < all.size()) {
            Row line = all.get(from + row);
            if (line.mode == null) {
                city.transitTool().setPage(TransitTool.Page.PLANE);
                return;
            }
            city.transitTool().setPage(TransitTool.Page.valueOf(line.mode.name()));
            switch (line.mode) {
                case BUS -> city.busTool().choose(line.index);
                case METRO -> city.metroTool().choose(line.index);
                case TRAIN -> {
                    if (line.index >= 0) {
                        city.trainTool().choose(line.index);
                    }
                }
                case FERRY -> {
                    if (line.index >= 0) {
                        city.boatTool().choose(line.index);
                    }
                }
                case TRAM -> {
                }
            }
        }
    }

    void scroll(double steps) {
        from = Math.clamp(from - (int) Math.signum(steps), 0, Math.max(0, list(ClientCity.current()).size() - ROWS));
    }

    void update(boolean visible) {
        ClientCity city = ClientCity.current();
        int count = visible ? list(city).size() : 0;
        from = Math.clamp(from, 0, Math.max(0, count - ROWS));
        for (int i = 0; i < ROWS; i++) {
            rows.get(i).visible = visible && from + i < count;
        }
        for (Transit.Mode mode : Transit.Mode.values()) {
            less.get(mode).visible = more.get(mode).visible = visible;
            less.get(mode).active = city.city().transit().fare(mode) > 0;
            more.get(mode).active = city.city().transit().fare(mode) < Transit.MOST_FARE;
        }
    }

    private void row(GuiGraphics g, int row, int left, int top) {
        List<Row> all = list(ClientCity.current());
        if (from + row >= all.size()) {
            return;
        }
        Row line = all.get(from + row);
        g.fill(left + 4, top + 3, left + 11, top + 10, 0xFF000000 | line.color);
        g.drawString(Ui.font(), Ui.fit(line.name, 118), left + 16, top + 3, line.works ? Ui.TEXT : Ui.BAD, false);
        int fare = line.mode == null ? Airport.FEE : ClientCity.current().city().transit().fare(line.mode);
        String[] figures = {Ui.number(line.vehicles), Ui.number(line.riders), Ui.number(line.riders * 2L * fare / 100)};
        for (int i = 0; i < figures.length; i++) {
            g.drawString(Ui.font(), figures[i], x + COLUMNS[i] - Ui.font().width(figures[i]), top + 3, i == 2 ? Ui.MONEY : Ui.TEXT, false);
        }
    }

    void draw(GuiGraphics g, ClientCity city, int w) {
        Ui.panel(g, x, y, w, HEIGHT);
        Ui.heading(g, Component.translatable("citycraft.transit.lines"), x + 8, y + 6);
        for (Transit.Mode mode : Transit.Mode.values()) {
            int left = x + 8 + mode.ordinal() * FARE;
            Ui.icon(g, glyph(mode), left, y + 21, color(mode));
            int fare = city.city().transit().fare(mode);
            String price = Ui.decimal(fare / 100.0, 2);
            g.drawString(Ui.font(), price, left + 38 - Ui.font().width(price) / 2, y + 22, fare == 0 ? Ui.MUTED : Ui.TEXT, false);
        }
        for (int i = 0; i < NAMES.length; i++) {
            Component name = Component.translatable("citycraft.transit." + NAMES[i]);
            g.drawString(Ui.font(), name, x + COLUMNS[i] - Ui.font().width(name), y + TOP - 11, Ui.MUTED, false);
        }
        List<Row> all = list(city);
        if (all.isEmpty()) {
            g.drawString(Ui.font(), Component.translatable("citycraft.transit.none"), x + 10, y + TOP + 6, Ui.MUTED, false);
        }
        if (all.size() > ROWS) {
            // Lo que se ha bajado por la lista.
            int track = ROWS * ROW;
            int size = Math.max(8, track * ROWS / all.size());
            int at = y + TOP + (track - size) * from / (all.size() - ROWS);
            g.fill(x + w - 5, y + TOP, x + w - 3, y + TOP + track, Ui.RAISED);
            g.fill(x + w - 5, at, x + w - 3, at + size, Ui.MUTED);
        }
        Accounts accounts = city.accounts();
        Component changes = Component.translatable("citycraft.transit.changes", Ui.number(city.traffic().changes()));
        g.drawString(Ui.font(), changes, x + 8, y + HEIGHT - 13, Ui.MUTED, false);
        Component visitors = Component.translatable("citycraft.transit.visitors", Ui.number(city.traffic().visitors()));
        g.drawString(Ui.font(), visitors, x + 100, y + HEIGHT - 13, Ui.MUTED, false);
        long net = city.traffic().income() - accounts.transport();
        Component total = Component.translatable("citycraft.transit.net", (net > 0 ? "+" : "") + Ui.number(net));
        g.drawString(Ui.font(), total, x + w - 8 - Ui.font().width(total), y + HEIGHT - 13, net < 0 ? Ui.BAD : Ui.MONEY, false);
    }
}
