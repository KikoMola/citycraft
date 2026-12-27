package io.github.kikomola.citycraft.client.screen;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import io.github.kikomola.citycraft.client.ClientCity;
import io.github.kikomola.citycraft.core.Branch;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.Calendar;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Good;
import io.github.kikomola.citycraft.core.Industry;
import io.github.kikomola.citycraft.core.Trade;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lo que hace cada rama de la industria con lo suyo: cuanto se saca, se fabrica, se vende y se guarda, y los botones para decidirlo. */
final class IndustryPanel {
    static final int HEIGHT = 144;
    private static final int BRANCH = 26;
    private static final int ROWS = 3;
    private static final int ROW = 20;
    private static final int HEADER = 54;
    /** Donde acaba cada columna de cifras: hecho, usado, vendido, fuera y guardado. */
    private static final int[] COLUMNS = {132, 164, 200, 238, 284};
    private static final String[] NAMES = {"made", "used", "sold", "abroad", "kept"};
    private static final int MINUS = 290;
    private static final int PLUS = 330;
    private static final int PART = 0xFFF2C230;

    private static final Map<Good, ItemStack> GOODS = new EnumMap<>(Good.class);
    private static final Map<Branch, ItemStack> BRANCHES = new EnumMap<>(Branch.class);
    private static final Map<BuildingKind, ItemStack> KINDS = new EnumMap<>(BuildingKind.class);

    static {
        for (Good good : Good.values()) {
            Item item = switch (good) {
                case LOGS -> Items.OAK_LOG;
                case CROPS -> Items.WHEAT;
                case FISH -> Items.COD;
                case ORE -> Items.RAW_IRON;
                case STONE -> Items.STONE;
                case CRUDE -> Items.BLACK_DYE;
                case PLANKS -> Items.OAK_PLANKS;
                case FIREWOOD -> Items.CAMPFIRE;
                case FLOUR -> Items.SUGAR;
                case CLOTH -> Items.WHITE_WOOL;
                case FROZEN -> Items.PACKED_ICE;
                case FISHMEAL -> Items.GUNPOWDER;
                case COAL -> Items.COAL;
                case COPPER -> Items.COPPER_INGOT;
                case CONCRETE -> Items.LIGHT_GRAY_CONCRETE;
                case GLASS -> Items.GLASS;
                case PETROL -> Items.LAVA_BUCKET;
                case DIESEL -> Items.HONEY_BOTTLE;
                case STEEL -> Items.IRON_INGOT;
                case CANS -> Items.BUCKET;
                case PLASTIC -> Items.SLIME_BALL;
                case FERTILIZER -> Items.BONE_MEAL;
                case MACHINES -> Items.PISTON;
                case VEHICLES -> Items.MINECART;
                case BREAD -> Items.BREAD;
                case CANNED -> Items.RABBIT_STEW;
                case MEALS -> Items.PUMPKIN_PIE;
                case PAPER -> Items.PAPER;
                case FURNITURE -> Items.RED_BED;
            };
            GOODS.put(good, new ItemStack(item));
        }
        for (Branch branch : Branch.values()) {
            Item item = switch (branch) {
                case LOGGING -> Items.IRON_AXE;
                case FARMING -> Items.IRON_HOE;
                case FISHING -> Items.FISHING_ROD;
                case MINING -> Items.IRON_PICKAXE;
                case QUARRYING -> Items.STONECUTTER;
                case OIL -> Items.BLACK_DYE;
                case METAL -> Items.ANVIL;
                case CHEMICAL -> Items.BREWING_STAND;
                case MACHINERY -> Items.PISTON;
                case FOOD -> Items.CAKE;
                case PAPER -> Items.BOOK;
            };
            BRANCHES.put(branch, new ItemStack(item));
        }
        KINDS.put(BuildingKind.WAREHOUSE_SMALL, new ItemStack(Items.CHEST_MINECART));
        KINDS.put(BuildingKind.WAREHOUSE, new ItemStack(Items.BARREL));
        KINDS.put(BuildingKind.WAREHOUSE_LARGE, new ItemStack(Items.SHULKER_BOX));
        KINDS.put(BuildingKind.GROCERY, new ItemStack(Items.APPLE));
        KINDS.put(BuildingKind.BUILDERS_YARD, new ItemStack(Items.BRICKS));
        KINDS.put(BuildingKind.HOME_STORE, new ItemStack(Items.LANTERN));
        KINDS.put(BuildingKind.GAS_STATION, new ItemStack(Items.FIRE_CHARGE));
        KINDS.put(BuildingKind.GARDEN_CENTRE, new ItemStack(Items.SUNFLOWER));
        KINDS.put(BuildingKind.DEALERSHIP, new ItemStack(Items.MINECART));
    }

    private final Map<Branch, UiButton> branches = new EnumMap<>(Branch.class);
    /** Los de bajar y subir de cada fila. */
    private final List<UiButton> less = new ArrayList<>();
    private final List<UiButton> more = new ArrayList<>();
    private Branch chosen;
    private int x;
    private int y;

    IndustryPanel(Branch chosen) {
        this.chosen = chosen;
    }

    static ItemStack icon(Good good) {
        return GOODS.get(good);
    }

    static ItemStack icon(Branch branch) {
        return BRANCHES.get(branch);
    }

    /** El de un almacen o una tienda. */
    static ItemStack icon(BuildingKind kind) {
        return kind.only != null ? icon(kind.only) : KINDS.get(kind);
    }

    Branch chosen() {
        return chosen;
    }

    /** Los botones, que hay que poner en la pantalla. */
    List<UiButton> place(int left, int top) {
        x = left;
        y = top;
        branches.clear();
        less.clear();
        more.clear();
        List<UiButton> all = new ArrayList<>();
        for (Branch branch : Branch.values()) {
            UiButton button = UiButton.icon(x + 8 + branch.ordinal() * (BRANCH + 4), y + 29, BRANCH, 21, name(branch), (g, fx, fy, w, h, color) -> {
                g.renderItem(icon(branch), fx + (w - 16) / 2, fy + (h - 16) / 2);
                if (!ClientCity.current().city().budget().reached(branch.from)) {
                    shade(g, fx, fy, w, h);
                }
            }, () -> chosen = branch);
            button.setTooltip(Tooltip.create(describe(branch)));
            branches.put(branch, button);
            all.add(button);
        }
        for (int i = 0; i < ROWS; i++) {
            int row = i;
            for (int step = -1; step <= 1; step += 2) {
                int change = step * Industry.STEP;
                UiButton button = UiButton.icon(x + (step < 0 ? MINUS : PLUS), y + HEADER + 11 + i * ROW, 12, 12, Component.translatable(step < 0 ? "citycraft.industry.less" : "citycraft.industry.more"),
                        UiButton.glyph(step < 0 ? Ui.MINUS : Ui.PLUS), () -> change(row, change));
                (step < 0 ? less : more).add(button);
                all.add(button);
            }
        }
        return all;
    }

    /** Oscurece un dibujo que aun no se puede usar. */
    static void shade(GuiGraphics g, int x, int y, int w, int h) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xB018212D);
        g.pose().popPose();
    }

    private List<Good> goods() {
        List<Good> goods = new ArrayList<>();
        if (chosen.raw() != null) {
            goods.add(chosen.raw());
        }
        goods.addAll(chosen.products());
        return goods;
    }

    private void change(int row, int change) {
        if (row < goods().size()) {
            Good good = goods().get(row);
            PacketDistributor.sendToServer(new Payloads.SetPlan(good, Math.clamp(ClientCity.current().city().industry().plan(good) + change, 0, 100)));
        }
    }

    void update(boolean visible) {
        City city = ClientCity.current().city();
        branches.forEach((branch, button) -> {
            button.visible = visible;
            button.setSelected(branch == chosen);
        });
        List<Good> goods = goods();
        for (int i = 0; i < ROWS; i++) {
            boolean used = visible && i < goods.size();
            less.get(i).visible = more.get(i).visible = used;
            if (used) {
                int plan = city.industry().plan(goods.get(i));
                less.get(i).active = plan > 0;
                more.get(i).active = plan < 100;
            }
        }
    }

    static Component name(Branch branch) {
        return Component.translatable("citycraft.branch." + branch.id());
    }

    static Component name(Good good) {
        return Component.translatable("citycraft.good." + good.id());
    }

    /** Varias mercancias seguidas. */
    static Component names(Iterable<Good> goods) {
        MutableComponent all = Component.empty();
        for (Good good : goods) {
            all.append(all.getSiblings().isEmpty() ? "" : ", ").append(name(good));
        }
        return all;
    }

    /** Lo que necesita una rama que no hace ella. */
    private static Set<Good> needs(Branch branch) {
        Set<Good> needs = new LinkedHashSet<>();
        branch.products().forEach(product -> product.needs.stream().filter(need -> need.branch != branch).forEach(needs::add));
        return needs;
    }

    /** Que hace una rama, y desde cuando. */
    static Component describe(Branch branch) {
        Component what = branch.raw() != null ? Component.translatable("citycraft.branch.extracts", name(branch), name(branch.raw()), names(branch.products()),
                Component.translatable("citycraft.resource." + branch.resource.id()))
                : Component.translatable("citycraft.branch.makes", name(branch), names(branch.products()), names(needs(branch)));
        return ClientCity.current().city().budget().reached(branch.from) ? what
                : Component.translatable("citycraft.milestones.locked", what, Component.translatable("citycraft.milestone." + branch.from.id()), Ui.number(branch.from.population));
    }

    /** Una cantidad en centesimas: con un decimal si es pequena. */
    static String amount(int hundredths) {
        int whole = Math.abs(hundredths);
        return (hundredths < 0 && whole >= 5 ? "-" : "") + (whole >= 1_000 || whole % 100 < 5 ? Ui.number(whole / 100) : Ui.decimal(whole / 100.0));
    }

    void draw(GuiGraphics g, ClientCity client, int width) {
        City city = client.city();
        Trade trade = client.trade();
        Ui.panel(g, x, y, width, HEIGHT);
        Ui.heading(g, name(chosen), x + 8, y + 6);
        int right = x + width - 8;
        long balance = trade.balance();
        Component total = Component.translatable("citycraft.industry.total", (balance > 0 ? "+" : "") + Ui.number(balance));
        g.drawString(Ui.font(), total, right - Ui.font().width(total), y + 6, balance > 0 ? Ui.MONEY : balance < 0 ? Ui.BAD : Ui.MUTED, false);
        boolean idle = trade.digging(chosen) == 0 && trade.plants(chosen) == 0;
        Component state;
        if (!city.budget().reached(chosen.from)) {
            state = Component.translatable("citycraft.industry.locked", Component.translatable("citycraft.milestone." + chosen.from.id()), Ui.number(chosen.from.population));
        } else if (idle) {
            state = Component.translatable(chosen.raw() == null ? "citycraft.industry.none" : "citycraft.industry.none_raw");
        } else if (chosen.raw() == null) {
            state = Component.translatable("citycraft.industry.plants", amount(trade.plants(chosen)));
        } else if (trade.digging(chosen) == 0) {
            state = Component.translatable("citycraft.industry.no_deposit", Component.translatable("citycraft.resource." + chosen.resource.id()));
        } else {
            state = Component.translatable("citycraft.industry.works", amount(trade.digging(chosen)), amount(trade.plants(chosen)));
        }
        g.drawString(Ui.font(), Ui.fit(state, width - 16), x + 8, y + 17, idle || chosen.raw() != null && trade.digging(chosen) == 0 ? PART : Ui.MUTED, false);

        for (int i = 0; i < COLUMNS.length; i++) {
            Component column = Component.translatable("citycraft.industry." + NAMES[i]);
            g.drawString(Ui.font(), column, x + COLUMNS[i] - Ui.font().width(column), y + HEADER, Ui.MUTED, false);
        }
        List<Good> goods = goods();
        long day = Calendar.days(city.step());
        for (int i = 0; i < goods.size(); i++) {
            Good good = goods.get(i);
            Trade.Flow flow = trade.of(good);
            int top = y + HEADER + 10 + i * ROW;
            g.fill(x + 6, top - 1, right + 2, top + ROW - 2, i % 2 == 0 ? 0x30FFFFFF : 0x18FFFFFF);
            g.renderItem(icon(good), x + 8, top);
            g.drawString(Ui.font(), Ui.fit(name(good), 76), x + 27, top, Ui.TEXT, false);
            int market = good.market(day);
            String price = Ui.decimal(good.price * market / 10_000.0);
            g.drawString(Ui.font(), price, x + 27, top + 9, market > 104 ? Ui.MONEY : market < 96 ? Ui.BAD : Ui.MUTED, false);
            int abroad = flow.sent() - flow.bought();
            cell(g, 0, top, amount(flow.made()), null, flow.made() > 0 ? Ui.TEXT : Ui.MUTED);
            cell(g, 1, top, amount(flow.used()), null, flow.used() > 0 ? Ui.TEXT : Ui.MUTED);
            cell(g, 2, top, good.appetite() == 0 ? "–" : amount(flow.sold()), flow.wanted() > flow.sold() ? "/ " + amount(flow.wanted()) : null, flow.sold() > 0 ? Ui.TEXT : Ui.MUTED);
            cell(g, 3, top, (abroad > 0 ? "+" : "") + amount(abroad), null, abroad > 0 ? Ui.MONEY : abroad < 0 ? Ui.BAD : Ui.MUTED);
            cell(g, 4, top, amount(city.industry().stock(good)), trade.room(good) > 0 ? "/ " + Ui.number(trade.room(good) / 100) : null, city.industry().stock(good) > 0 ? Ui.TEXT : Ui.MUTED);
            Component plan = Component.translatable("citycraft.budget.tax", city.industry().plan(good));
            g.drawString(Ui.font(), plan, x + 316 - Ui.font().width(plan) / 2, top + 3, Ui.TEXT, false);
        }
        int foot = y + HEIGHT - 17;
        if (wastes(city, trade)) {
            g.drawString(Ui.font(), Ui.fit(Component.translatable("citycraft.industry.waste"), width - 16), x + 8, foot + 4, PART, false);
            return;
        }
        if (chosen.raw() != null) {
            g.drawString(Ui.font(), Ui.fit(Component.translatable("citycraft.industry.how"), width - 16), x + 8, foot + 4, Ui.MUTED, false);
            return;
        }
        // De donde viene lo que necesita.
        Component label = Component.translatable("citycraft.industry.needs");
        g.drawString(Ui.font(), label, x + 8, foot + 4, Ui.MUTED, false);
        int left = x + 12 + Ui.font().width(label);
        for (Good need : needs(chosen)) {
            Trade.Flow flow = trade.of(need);
            g.renderItem(icon(need), left, foot);
            int color = flow.bought() == 0 ? flow.used() > 0 ? Ui.MONEY : Ui.TEXT : flow.bought() < flow.used() ? PART : Ui.BAD;
            g.drawString(Ui.font(), name(need), left + 18, foot + 4, color, false);
            left += 26 + Ui.font().width(name(need));
        }
    }

    /** Si se exporta a proposito una materia prima que luego hay que volver a comprar, mas cara. */
    private boolean wastes(City city, Trade trade) {
        return chosen.raw() != null && city.industry().plan(chosen.raw()) > 0 && trade.of(chosen.raw()).sent() > 0 && trade.of(chosen.raw()).bought() > 0;
    }

    private void cell(GuiGraphics g, int column, int top, String text, String under, int color) {
        g.drawString(Ui.font(), text, x + COLUMNS[column] - Ui.font().width(text), under == null ? top + 4 : top, color, false);
        if (under != null) {
            g.drawString(Ui.font(), under, x + COLUMNS[column] - Ui.font().width(under), top + 9, Ui.MUTED, false);
        }
    }

    /** Lo que se cuenta al pasar el raton por una fila o por lo que hace falta. Vacio si no hay nada debajo. */
    List<Component> hint(ClientCity client, double mouseX, double mouseY) {
        City city = client.city();
        Trade trade = client.trade();
        int row = (int) Math.floor((mouseY - y - HEADER - 9) / ROW);
        List<Good> goods = goods();
        if (mouseX < x + 6 || mouseX > x + MINUS || row < 0 || row >= goods.size()) {
            return List.of();
        }
        Good good = goods.get(row);
        Trade.Flow flow = trade.of(good);
        List<Component> lines = new ArrayList<>();
        lines.add(name(good));
        int market = good.market(Calendar.days(city.step()));
        lines.add(text("price", Ui.decimal(good.price * market / 10_000.0), (market >= 100 ? "+" : "") + (market - 100)));
        if (!good.needs.isEmpty()) {
            lines.add(text("made_of", names(good.needs)));
        }
        lines.add(text("made.tip", amount(flow.made())));
        if (flow.used() > 0) {
            lines.add(text("used.tip", amount(flow.used())));
        }
        if (good.appetite() > 0) {
            lines.add(text("sold.tip", amount(flow.sold()), amount(flow.wanted())));
        }
        if (flow.bought() > 0) {
            lines.add(text("bought.tip", amount(flow.bought())));
            lines.add(text("importing.tip", trade.importing() - 100));
        }
        if (flow.sent() > 0) {
            lines.add(text("sent.tip", amount(flow.sent())));
        }
        lines.add(trade.room(good) == 0 ? text("no_room") : text("kept.tip", amount(city.industry().stock(good)), Ui.number(trade.room(good) / 100)));
        int plan = city.industry().plan(good);
        int all = good.branch.products().stream().mapToInt(city.industry()::plan).sum();
        lines.add(good.isRaw() ? text("export.tip", plan) : text("effort.tip", plan, all == 0 ? 0 : Math.round(100.0F * plan / all)));
        return lines;
    }

    private static Component text(String key, Object... parts) {
        return Component.translatable("citycraft.industry." + key.toLowerCase(Locale.ROOT), parts);
    }
}
