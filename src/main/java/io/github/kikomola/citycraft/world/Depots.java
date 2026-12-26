package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.Good;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Los almacenes de todo, el de cada mercancia, que la ensena, y las tiendas que las venden. */
final class Depots extends Yard {
    private Depots(Canvas canvas, Building building) {
        super(canvas, building);
    }

    static void paint(Canvas canvas, Building building) {
        Depots depots = new Depots(canvas, building);
        depots.ground(Blocks.GRAY_CONCRETE);
        switch (building.kind()) {
            case WAREHOUSE_SMALL -> depots.small();
            case WAREHOUSE -> depots.medium();
            case WAREHOUSE_LARGE -> depots.large();
            case GROCERY -> depots.grocery();
            case BUILDERS_YARD -> depots.buildersYard();
            case HOME_STORE -> depots.homeStore();
            case GAS_STATION -> depots.gasStation();
            case GARDEN_CENTRE -> depots.gardenCentre();
            case DEALERSHIP -> depots.dealership();
            default -> depots.depot(building.kind().only);
        }
    }

    /** Todos miden 16 por 16. */
    private void depot(Good good) {
        switch (good) {
            case LOGS -> logYard();
            case CROPS -> barn();
            case FISH -> fishMarket();
            case ORE -> orePile();
            case STONE -> stoneYard();
            case CRUDE -> crude();
            case PLANKS -> planks();
            case FIREWOOD -> firewood();
            case FLOUR -> silos(4, 1.9, 13, Blocks.WHITE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.WHITE_WOOL);
            case CLOTH -> cloth();
            case FROZEN -> cold(8, Blocks.LIGHT_BLUE_CONCRETE, Blocks.PACKED_ICE);
            case FISHMEAL -> silos(3, 2.2, 10, Blocks.SMOOTH_SANDSTONE, Blocks.BROWN_CONCRETE, Blocks.BROWN_WOOL);
            case COAL -> coal();
            case COPPER -> copper();
            case CONCRETE -> silos(4, 2.2, 16, Blocks.LIGHT_GRAY_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.SMOOTH_STONE);
            case GLASS -> glass();
            case PETROL -> petrol();
            case DIESEL -> diesel();
            case STEEL -> steel();
            case CANS -> cans();
            case PLASTIC -> plastic();
            case FERTILIZER -> fertilizer();
            case MACHINES -> machines();
            case VEHICLES -> vehicles();
            case BREAD -> bread();
            case CANNED -> canned();
            case MEALS -> cold(6, Blocks.LIME_CONCRETE, Blocks.ORANGE_CONCRETE);
            case PAPER -> paper();
            case FURNITURE -> furniture();
        }
    }

    // --- Patios ---

    private void logYard() {
        ground(Blocks.COARSE_DIRT);
        path(7, 9, 0, 15, Blocks.GRAVEL);
        logs(0, 2, 6, 8, 4);
        logs(0, 10, 6, 15, 3);
        logs(10, 6, 15, 15, 3);
        lattice(8, 12, 1, 9, Blocks.YELLOW_CONCRETE);
        box(3, 10, 12, 14, 10, 12, Blocks.YELLOW_CONCRETE);
        box(12, 6, 12, 12, 9, 12, Blocks.CHAIN);
        box(10, 5, 11, 14, 5, 12, Blocks.OAK_WOOD);
        truck(12, 0, TONES[look], Blocks.OAK_WOOD);
    }

    private void barn() {
        lawn();
        path(5, 10, 0, 4, Blocks.COARSE_DIRT);
        Block wall = pick(Blocks.RED_CONCRETE, Blocks.RED_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.YELLOW_TERRACOTTA);
        skin(1, 0, 4, 12, 5, 15, (along, y, last) -> along == 0 || along == last || y == 5 ? Blocks.WHITE_CONCRETE : wall);
        box(5, 0, 4, 8, 3, 4, Blocks.HAY_BLOCK);
        gableDeep(0, 3, 13, 15, 6, Blocks.DEEPSLATE_TILES, wall);
        tank(14, 12.5, 1.6, 0, 13, Blocks.IRON_BLOCK, wall);
        box(1, 0, 1, 3, 1, 2, Blocks.HAY_BLOCK);
        crates(10, 1, 2, Blocks.ORANGE_WOOL, Blocks.LIME_WOOL);
    }

    private void orePile() {
        ground(Blocks.COARSE_DIRT);
        box(0, 0, 15, 15, 3, 15, Blocks.STONE_BRICKS);
        box(0, 0, 5, 0, 2, 14, Blocks.STONE_BRICKS);
        box(8, 0, 6, 8, 2, 14, Blocks.STONE_BRICKS);
        heap(4, 10.5, 3.6, 5, Blocks.RAW_IRON_BLOCK);
        heap(12, 10.5, 3.4, 5, Blocks.RAW_COPPER_BLOCK);
        belt(3, 0, 12, 9, 4, Blocks.YELLOW_CONCRETE);
        truck(1, 0, TONES[look], Blocks.RAW_IRON_BLOCK);
    }

    private void stoneYard() {
        ground(Blocks.GRAVEL);
        Block[] rock = {Blocks.SMOOTH_STONE, Blocks.CALCITE, Blocks.POLISHED_GRANITE, Blocks.SMOOTH_SANDSTONE, Blocks.POLISHED_ANDESITE, Blocks.POLISHED_DIORITE};
        for (int i = 0; i < 6; i++) {
            int u = i % 3 * 5 + 1;
            int v = 7 + i / 3 * 5;
            box(u, 0, v, u + 3, 1 + (i * 5 + look) % 3, v + 2, rock[(i + look) % 6]);
        }
        gantry(1, 13, 6, 14, 7, Blocks.YELLOW_CONCRETE);
        heap(4, 3, 2.7, 3, Blocks.STONE);
        truck(11, 0, TONES[look], Blocks.SMOOTH_STONE);
    }

    private void coal() {
        ground(Blocks.COARSE_DIRT);
        heap(5, 10, 5, 7, Blocks.COAL_BLOCK);
        heap(12, 12, 3.3, 5, Blocks.COAL_BLOCK);
        belt(15, 1, 6, 9, 9, Blocks.RED_CONCRETE);
        office(11, 1, 15, 4, 3, Blocks.BRICKS, Blocks.DEEPSLATE_TILES);
        truck(2, 0, TONES[look], Blocks.COAL_BLOCK);
    }

    private void steel() {
        path(0, 15, 0, 1, Blocks.STONE_BRICKS);
        for (int i = 0; i < 4; i++) {
            box(1 + i * 2, 0, 6, 1 + i * 2, 1 + (i + look) % 2, 14, i % 2 == 0 ? Blocks.IRON_BLOCK : Blocks.RED_TERRACOTTA);
        }
        for (int i = 0; i < 3; i++) {
            // Las bobinas
            box(11, 0, 5 + i * 4, 14, 2, 7 + i * 4, i % 2 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.IRON_BLOCK);
            box(11, 1, 6 + i * 4, 14, 1, 6 + i * 4, Blocks.BLACK_CONCRETE);
        }
        gantry(0, 9, 4, 14, 8, pick(Blocks.YELLOW_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.RED_CONCRETE));
        box(2, 4, 9, 7, 5, 10, Blocks.IRON_BLOCK);
        truck(2, 0, TONES[look], Blocks.IRON_BLOCK);
    }

    private void vehicles() {
        Block[] paint = {Blocks.RED_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.CYAN_CONCRETE};
        for (int row = 0; row < 2; row++) {
            for (int i = 0; i < 5; i++) {
                path(i * 3, i * 3, 5 + row * 6, 9 + row * 6 - row, Blocks.WHITE_CONCRETE);
                car(1 + i * 3, 5 + row * 6, paint[(i * 2 + row * 3 + look) % 7]);
            }
        }
        // El segundo piso, sobre pilares
        for (int u : new int[] {0, 6, 12, 15}) {
            box(u, 0, 10, u, 3, 10, Blocks.LIGHT_GRAY_CONCRETE);
            box(u, 0, 15, u, 3, 15, Blocks.LIGHT_GRAY_CONCRETE);
        }
        box(0, 4, 10, 15, 4, 15, Blocks.LIGHT_GRAY_CONCRETE);
        for (int i = 0; i < 5; i++) {
            box(1 + i * 3, 5, 11, 2 + i * 3, 5, 14, paint[(i * 3 + look + 1) % 7]);
            box(1 + i * 3, 6, 12, 2 + i * 3, 6, 13, Blocks.GRAY_STAINED_GLASS);
        }
        office(1, 0, 5, 3, 3, Blocks.WHITE_CONCRETE, Blocks.BLUE_CONCRETE);
        box(9, 0, 1, 14, 0, 2, Blocks.BLACK_CONCRETE);
        box(9, 1, 1, 10, 2, 2, Blocks.RED_CONCRETE);
        box(12, 1, 1, 14, 1, 2, paint[look]);
    }

    // --- Silos y tanques ---

    /** @param product lo que se ve en la puerta */
    private void silos(int count, double radius, int top, Block wall, Block band, Block product) {
        path(0, 15, 0, 3, Blocks.STONE_BRICKS);
        for (int i = 0; i < count; i++) {
            hopper(count == 3 && i == 2 ? 8 : 4 + i % 2 * 7, count == 3 && i == 2 ? 13 : 7 + i / 2 * 5.6, radius, 3, top - i % 2, wall, band, Blocks.IRON_BLOCK);
        }
        box(3, top + 2, count == 3 ? 7 : 9, 12, top + 2, count == 3 ? 8 : 10, Blocks.IRON_BLOCK);
        lattice(14, 14, 1, top + 1, band);
        truck(1, 0, band, wall);
        for (int i = 0; i < 3; i++) {
            box(6 + i * 3, 0, 1, 7 + i * 3, (i + look) % 2, 2, product);
        }
    }

    private void crude() {
        rim(0, 0, 3, 15, 15, Blocks.STONE_BRICKS);
        tank(7.5, 9, 5.6, 0, 7, Blocks.WHITE_CONCRETE, Blocks.POLISHED_BLACKSTONE);
        // La escalera que lo rodea
        for (int i = 0; i < 12; i++) {
            double turn = Math.PI * (1.1 + i / 14.0);
            set((int) Math.round(7.5 + 6.3 * Math.cos(turn)), i * 7 / 12, (int) Math.round(9 + 6.3 * Math.sin(turn)), Blocks.YELLOW_CONCRETE);
        }
        box(13, 1, 0, 14, 1, 6, Blocks.WAXED_COPPER_BLOCK);
        box(13, 0, 1, 13, 0, 1, Blocks.IRON_BLOCK);
        truck(2, 0, Blocks.BLACK_CONCRETE, Blocks.IRON_BLOCK);
        box(8, 0, 0, 10, 1, 1, Blocks.BARREL);
    }

    private void petrol() {
        rim(0, 0, 3, 15, 15, Blocks.STONE_BRICKS);
        ball(4.2, 3, 9, 3.2, Blocks.WHITE_CONCRETE, Blocks.RED_CONCRETE);
        ball(11.6, 3, 11, 3.2, Blocks.WHITE_CONCRETE, Blocks.RED_CONCRETE);
        box(1, 2, 4, 14, 2, 4, Blocks.WAXED_COPPER_BLOCK);
        box(2, 0, 4, 2, 1, 4, Blocks.IRON_BLOCK);
        box(13, 0, 4, 13, 1, 4, Blocks.IRON_BLOCK);
        truck(2, 0, Blocks.RED_CONCRETE, Blocks.IRON_BLOCK);
        office(9, 0, 14, 2, 3, Blocks.WHITE_CONCRETE, Blocks.RED_CONCRETE);
    }

    private void diesel() {
        rim(0, 0, 4, 15, 15, Blocks.STONE_BRICKS);
        // Tres tanques tumbados
        for (int i = 0; i < 3; i++) {
            int u = 3 + i * 5;
            for (int du = -2; du <= 2; du++) {
                for (int dy = -2; dy <= 2; dy++) {
                    if (Math.hypot(du, dy) < 2.4) {
                        box(u + du, 3 + dy, 6, u + du, 3 + dy, 14, Blocks.LIGHT_GRAY_CONCRETE);
                        set(u + du, 3 + dy, 7, Blocks.YELLOW_CONCRETE);
                        set(u + du, 3 + dy, 13, Blocks.YELLOW_CONCRETE);
                    }
                }
            }
            box(u - 1, 0, 7, u + 1, 0, 7, Blocks.STONE_BRICKS);
            box(u - 1, 0, 13, u + 1, 0, 13, Blocks.STONE_BRICKS);
        }
        box(3, 6, 10, 13, 6, 10, Blocks.WAXED_COPPER_BLOCK);
        truck(1, 0, Blocks.YELLOW_CONCRETE, Blocks.IRON_BLOCK);
        shed(6, 0, 15, 3, 4, Blocks.IRON_BLOCK, Blocks.YELLOW_CONCRETE, false);
        box(9, 0, 1, 9, 1, 1, Blocks.RED_CONCRETE);
        box(12, 0, 1, 12, 1, 1, Blocks.RED_CONCRETE);
    }

    private void plastic() {
        Block[] colors = {Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.ORANGE_CONCRETE};
        for (int i = 0; i < 6; i++) {
            hopper(3 + i % 3 * 4.8, 7 + i / 3 * 5.4, 1.7, 3, 10 + (i + look) % 3, colors[(i + look) % 6], Blocks.WHITE_CONCRETE, Blocks.IRON_BLOCK);
        }
        truck(1, 0, colors[look]);
        for (int i = 0; i < 3; i++) {
            box(6 + i * 3, 0, 1, 7 + i * 3, i % 2, 2, colors[(i + look + 2) % 6]);
        }
    }

    // --- Cobertizos: el producto a la vista ---

    /** Una nave abierta por delante. @param deep si el tejado da el pinon a la calle */
    private void openHall(Block wall, Block roof, int height, boolean deep) {
        path(0, 15, 0, 3, Blocks.STONE_BRICKS);
        box(0, 0, 15, 15, height - 1, 15, wall);
        box(0, 0, 5, 0, height - 1, 14, wall);
        box(15, 0, 5, 15, height - 1, 14, wall);
        for (int u = 5; u < 12; u += 5) {
            box(u, 0, 5, u, height - 1, 5, wall);
        }
        if (deep) {
            gableDeep(0, 4, 15, 15, height, roof, wall);
        } else {
            gableWide(0, 4, 15, 15, height, roof, wall);
        }
    }

    private void planks() {
        openHall(Blocks.SPRUCE_PLANKS, pick(Blocks.GREEN_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.CUT_COPPER, Blocks.DARK_OAK_PLANKS), 6, false);
        Block[] wood = {Blocks.OAK_PLANKS, Blocks.BIRCH_PLANKS, Blocks.JUNGLE_PLANKS};
        for (int i = 0; i < 3; i++) {
            box(1 + i * 5, 0, 6, 4 + i * 5, 3 + (i + look) % 2, 13, wood[i]);
            for (int y = 1; y < 4; y += 2) {
                box(1 + i * 5, y, 6, 4 + i * 5, y, 6, Blocks.STRIPPED_OAK_WOOD);
            }
        }
        box(6, 0, 1, 9, 1, 3, Blocks.BIRCH_PLANKS);
        truck(1, 0, TONES[look], Blocks.OAK_PLANKS);
    }

    private void firewood() {
        ground(Blocks.COARSE_DIRT);
        for (int row = 0; row < 2; row++) {
            shed(0, 4 + row * 6, 15, 9 + row * 6, 4, Blocks.STRIPPED_SPRUCE_WOOD, pick(Blocks.DARK_OAK_PLANKS, Blocks.RED_TERRACOTTA, Blocks.SPRUCE_PLANKS, Blocks.GREEN_TERRACOTTA), false);
            for (int u = 2; u < 14; u++) {
                box(u, 0, 6 + row * 6, u, 2 + (u + row) % 2, 7 + row * 6, u % 2 == 0 ? Blocks.STRIPPED_OAK_WOOD : Blocks.STRIPPED_BIRCH_WOOD);
            }
        }
        heap(12, 1.8, 1.8, 2, Blocks.STRIPPED_OAK_WOOD);
        truck(2, 0, TONES[look], Blocks.STRIPPED_OAK_WOOD);
    }

    private void cloth() {
        Block brick = pick(Blocks.BRICKS, Blocks.YELLOW_TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.RED_TERRACOTTA);
        openHall(brick, Blocks.DEEPSLATE_TILES, 7, true);
        Block[] wool = {Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.BLUE_WOOL, Blocks.MAGENTA_WOOL, Blocks.LIME_WOOL, Blocks.ORANGE_WOOL};
        for (int y = 0; y < 6; y += 2) {
            for (int i = 0; i < 7; i++) {
                box(1 + i * 2, y, 6, 1 + i * 2, y, 12, wool[(i + y + look) % 6]);
                box(2 + i * 2, y, 6, 2 + i * 2, y, 12, wool[(i * 2 + y + look + 3) % 6]);
            }
            box(1, y + 1, 7, 14, y + 1, 12, Blocks.OAK_PLANKS);
        }
        box(7, 0, 1, 9, 1, 2, wool[look]);
        truck(1, 0, TONES[look], wool[look + 1]);
    }

    private void copper() {
        openHall(Blocks.STONE_BRICKS, pick(Blocks.WAXED_OXIDIZED_COPPER, Blocks.WAXED_WEATHERED_COPPER, Blocks.WAXED_EXPOSED_COPPER, Blocks.WAXED_OXIDIZED_COPPER), 6, false);
        for (int i = 0; i < 3; i++) {
            for (int step = 0; step < 3; step++) {
                box(1 + i * 5, step, 6 + step, 4 + i * 5, step, 12, (i + step) % 2 == 0 ? Blocks.WAXED_COPPER_BLOCK : Blocks.WAXED_CUT_COPPER);
            }
        }
        box(7, 0, 1, 10, 1, 2, Blocks.WAXED_COPPER_BLOCK);
        truck(1, 0, TONES[look], Blocks.WAXED_COPPER_BLOCK);
    }

    private void glass() {
        openHall(Blocks.WHITE_CONCRETE, pick(Blocks.CYAN_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.LIME_CONCRETE), 7, false);
        Block[] panes = {Blocks.CYAN_STAINED_GLASS, Blocks.GLASS, Blocks.YELLOW_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.PURPLE_STAINED_GLASS, Blocks.GREEN_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS};
        for (int i = 0; i < 7; i++) {
            box(1 + i * 2, 0, 6, 1 + i * 2, 0, 12, Blocks.OAK_PLANKS);
            box(1 + i * 2, 1, 6, 1 + i * 2, 5, 12, panes[(i + look) % 7]);
        }
        for (int i = 0; i < 3; i++) {
            box(7 + i * 2, 0, 1, 7 + i * 2, 2, 3, panes[(i * 2 + look) % 7]);
        }
        truck(1, 0, TONES[look]);
    }

    private void paper() {
        openHall(Blocks.LIGHT_GRAY_CONCRETE, pick(Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.GRAY_CONCRETE), 7, true);
        for (int i = 0; i < 6; i++) {
            round(2.5 + i % 3 * 5, 0, 7.5 + i / 3 * 4.5, 1.6, 4 + (i + look) % 2, Blocks.WHITE_WOOL);
            box(2 + i % 3 * 5, 5 + (i + look) % 2, 7 + i / 3 * 4, 2 + i % 3 * 5, 5 + (i + look) % 2, 7 + i / 3 * 4, Blocks.STRIPPED_OAK_WOOD);
        }
        box(7, 0, 1, 9, 1, 3, Blocks.WHITE_WOOL);
        truck(1, 0, TONES[look], Blocks.WHITE_WOOL);
    }

    private void furniture() {
        Block tone = pick(Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.YELLOW_WOOL, Blocks.GREEN_WOOL);
        skin(0, 0, 5, 15, 7, 15, (along, y, last) -> y < 4 && y > 0 && along % 5 != 0 ? GLASS : y == 7 ? Blocks.WHITE_CONCRETE : Blocks.SPRUCE_PLANKS);
        box(0, 8, 5, 15, 8, 15, Blocks.LIGHT_GRAY_CONCRETE);
        // Un sillon en el tejado
        box(4, 9, 7, 11, 10, 12, tone);
        box(4, 11, 11, 11, 14, 12, tone);
        box(4, 11, 7, 4, 12, 12, tone);
        box(11, 11, 7, 11, 12, 12, tone);
        box(6, 11, 8, 9, 11, 10, Blocks.WHITE_WOOL);
        gate(10, 13, 5, 4);
        crates(6, 1, 3, Blocks.OAK_PLANKS, tone, Blocks.BIRCH_PLANKS);
        truck(1, 0, TONES[look]);
    }

    // --- Naves cerradas ---

    private void cold(int top, Block tone, Block mark) {
        skin(0, 0, 5, 15, top, 15, (along, y, last) -> y == top || y == 1 ? tone : along % 3 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.WHITE_CONCRETE);
        box(0, top + 1, 5, 15, top + 1, 15, Blocks.WHITE_CONCRETE);
        docks(1, 3, 5, tone);
        for (int i = 0; i < 4; i++) {
            box(1 + i % 2 * 8, top + 2, 7 + i / 2 * 4, 4 + i % 2 * 8, top + 3, 9 + i / 2 * 4, Blocks.IRON_BLOCK);
            box(2 + i % 2 * 8, top + 4, 8 + i / 2 * 4, 3 + i % 2 * 8, top + 4, 8 + i / 2 * 4, Blocks.GRAY_CONCRETE);
        }
        // El cartel: un copo de nieve o un plato
        box(12, 4, 4, 14, 6, 4, mark == Blocks.PACKED_ICE ? Blocks.WHITE_CONCRETE : mark);
        set(13, 5, 4, tone);
        truck(1, 0, tone);
        truck(9, 0, Blocks.WHITE_CONCRETE);
        box(5, 0, 1, 7, 0, 2, mark);
    }

    private void fishMarket() {
        path(0, 15, 0, 4, Blocks.STONE_BRICKS);
        Block tone = pick(Blocks.BLUE_WOOL, Blocks.CYAN_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.BLUE_WOOL);
        skin(0, 0, 8, 15, 5, 15, (along, y, last) -> y == 5 || y == 0 ? Blocks.BLUE_CONCRETE : y > 2 && along % 3 != 0 ? GLASS : Blocks.WHITE_CONCRETE);
        vault(0, 8, 15, 15, 6, Blocks.LIGHT_GRAY_CONCRETE, Blocks.BLUE_CONCRETE);
        for (int u = 1; u < 15; u += 13) {
            box(u, 0, 4, u, 3, 4, Blocks.WHITE_CONCRETE);
        }
        awning(0, 15, 4, 4, 7, tone);
        for (int i = 0; i < 3; i++) {
            box(2 + i * 5, 0, 5, 4 + i * 5, 0, 6, Blocks.PACKED_ICE);
            set(3 + i * 5, 1, 5, i % 2 == 0 ? Blocks.LIGHT_GRAY_WOOL : Blocks.ORANGE_WOOL);
        }
        truck(1, 0, Blocks.BLUE_CONCRETE);
        crates(6, 1, 3, Blocks.BLUE_WOOL, Blocks.BARREL, Blocks.PACKED_ICE);
    }

    /** Una nave corriente con su muelle. */
    private void hallDepot(int top, Block wall, Block tone) {
        hall(0, 5, 15, 15, top, wall, tone, Blocks.LIGHT_GRAY_CONCRETE);
        docks(1, 3, 5, tone);
        truck(1, 0, tone);
    }

    private void cans() {
        hallDepot(7, Blocks.LIGHT_GRAY_CONCRETE, pick(Blocks.RED_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.ORANGE_CONCRETE));
        // Una piramide de latas en el tejado
        for (int row = 0; row < 3; row++) {
            for (int i = 0; i < 3 - row; i++) {
                round(3 + row * 2.5 + i * 5, 8 + row * 4, 10, 1.9, 11 + row * 4, Blocks.IRON_BLOCK);
                round(3 + row * 2.5 + i * 5, 9 + row * 4, 10, 1.9, 10 + row * 4, Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        crates(7, 1, 3, Blocks.IRON_BLOCK);
    }

    private void canned() {
        Block tone = pick(Blocks.RED_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.BLUE_CONCRETE);
        hallDepot(6, Blocks.WHITE_CONCRETE, tone);
        round(8, 7, 10, 3.8, 16, tone);
        round(8, 9, 10, 3.8, 13, Blocks.WHITE_CONCRETE);
        round(8, 10, 10, 3.8, 12, Blocks.LIGHT_BLUE_CONCRETE);
        round(8, 17, 10, 3.8, 17, Blocks.IRON_BLOCK);
        round(8, 17, 10, 2.8, 17, Blocks.LIGHT_GRAY_CONCRETE);
        crates(7, 1, 3, Blocks.BARREL, tone);
    }

    private void bread() {
        Block tone = pick(Blocks.BROWN_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.RED_CONCRETE, Blocks.BROWN_CONCRETE);
        hallDepot(6, Blocks.YELLOW_TERRACOTTA, tone);
        // Un pan redondo, con su cruz
        for (int y = 0; y < 5; y++) {
            round(8, 7 + y, 10, Math.sqrt(Math.max(0.5, 26 - y * y * 1.3)) - 0.6, 7 + y, Blocks.TERRACOTTA);
        }
        box(5, 11, 10, 11, 11, 10, Blocks.SMOOTH_SANDSTONE);
        box(8, 11, 7, 8, 11, 13, Blocks.SMOOTH_SANDSTONE);
        crates(7, 1, 3, Blocks.TERRACOTTA, Blocks.SMOOTH_SANDSTONE);
    }

    private void fertilizer() {
        path(0, 15, 0, 3, Blocks.STONE_BRICKS);
        // Dos cupulas ventiladas
        for (int i = 0; i < 2; i++) {
            for (int y = 0; y < 8; y++) {
                round(4 + i * 7.5, y, 10 + i, Math.sqrt(Math.max(0.6, 14.5 - y * y * 0.27)), y, y % 3 == 2 ? Blocks.LIME_CONCRETE : Blocks.WHITE_CONCRETE);
            }
            box(3 + i * 8, 8, 9 + i, 4 + i * 8, 9, 10 + i, Blocks.LIGHT_GRAY_CONCRETE);
        }
        truck(1, 0, Blocks.GREEN_CONCRETE, Blocks.WHITE_WOOL);
        for (int i = 0; i < 3; i++) {
            box(6 + i * 3, 0, 1, 7 + i * 3, 1 + (i + look) % 2, 3, i % 2 == 0 ? Blocks.WHITE_WOOL : Blocks.LIME_WOOL);
        }
    }

    private void machines() {
        Block tone = pick(Blocks.ORANGE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.RED_CONCRETE);
        hall(0, 8, 15, 15, 8, Blocks.GRAY_CONCRETE, tone, Blocks.LIGHT_GRAY_CONCRETE);
        gate(2, 6, 8, 6);
        gate(9, 13, 8, 6);
        gantry(1, 13, 2, 7, 9, tone);
        box(6, 4, 4, 9, 6, 5, Blocks.IRON_BLOCK);
        for (int i = 0; i < 3; i++) {
            box(2 + i * 4, 0, 4, 4 + i * 4, 1 + (i + look) % 2, 6, i % 2 == 0 ? Blocks.OAK_PLANKS : Blocks.BIRCH_PLANKS);
        }
        box(6, 0, 0, 11, 0, 1, Blocks.BLACK_CONCRETE);
        box(6, 1, 0, 7, 2, 1, tone);
        box(9, 1, 0, 11, 2, 1, Blocks.OAK_PLANKS);
        plant(5, 9, 10);
    }

    // --- Los de todo ---

    private void small() {
        Block tone = pick(Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.RED_CONCRETE);
        skin(0, 0, 5, 15, 5, 15, (along, y, last) -> y == 5 ? tone : y % 2 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.LIGHT_GRAY_TERRACOTTA);
        gableDeep(0, 4, 15, 15, 6, Blocks.LIGHT_GRAY_CONCRETE, tone);
        gate(5, 10, 5, 5);
        crates(6, 1, 3, Blocks.OAK_PLANKS, Blocks.BARREL, Blocks.BIRCH_PLANKS);
        truck(1, 0, tone);
    }

    private void medium() {
        Block tone = pick(Blocks.ORANGE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.RED_CONCRETE, Blocks.GREEN_CONCRETE);
        hall(0, 8, 23, 23, 9, Blocks.WHITE_CONCRETE, tone, Blocks.LIGHT_GRAY_CONCRETE);
        docks(1, 5, 8, tone);
        for (int u = 2; u < 23; u += 5) {
            box(u, 10, 10, u + 1, 10, 21, GLASS);
        }
        office(18, 4, 23, 8, 6, Blocks.WHITE_CONCRETE, tone);
        truck(1, 1, tone);
        truck(9, 1, TONES[(look + 2) % 6]);
        crates(5, 5, 1, Blocks.OAK_PLANKS);
        crates(13, 4, 2, Blocks.BARREL, Blocks.OAK_PLANKS);
        // El numero en la fachada
        box(4, 5, 7, 4, 8, 7, tone);
        box(7, 5, 7, 7, 8, 7, tone);
        box(4, 8, 7, 7, 8, 7, tone);
    }

    private void large() {
        Block tone = pick(Blocks.RED_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.CYAN_CONCRETE);
        hall(0, 14, 31, 31, 10, Blocks.WHITE_CONCRETE, tone, Blocks.LIGHT_GRAY_CONCRETE);
        // El almacen robotizado, alto y sin ventanas
        skin(18, 0, 17, 31, 23, 31, (along, y, last) -> along % 4 == 0 ? tone : y == 23 ? tone : Blocks.LIGHT_GRAY_CONCRETE);
        box(18, 24, 17, 31, 24, 31, Blocks.GRAY_CONCRETE);
        docks(1, 7, 14, tone);
        panels(1, 11, 16, 16, 30);
        // Los contenedores y su grua
        for (int row = 0; row < 2; row++) {
            for (int bay = 0; bay < 3; bay++) {
                int high = 1 + Math.floorMod(row * 5 + bay * 7 + look, 3);
                for (int level = 0; level < high; level++) {
                    box(11 + bay * 7, level * 2, 1 + row * 4, 16 + bay * 7, level * 2 + 1, 2 + row * 4, TONES[Math.floorMod(row * 3 + bay * 5 + level * 2 + look, 7)]);
                }
            }
        }
        gantry(18, 7, 1, 7, 9, Blocks.YELLOW_CONCRETE);
        for (int i = 0; i < 3; i++) {
            truck(1 + i * 8, 8, TONES[(look + i * 2) % 6]);
        }
        office(1, 0, 7, 5, 6, Blocks.WHITE_CONCRETE, tone);
    }

    // --- Tiendas ---

    /** Un supermercado, con su aparcamiento y una manzana en el cartel. */
    private void grocery() {
        Block tone = pick(Blocks.GREEN_CONCRETE, Blocks.RED_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.LIME_CONCRETE);
        skin(0, 0, 6, 23, 6, 15, (along, y, last) -> y > 4 ? tone : y > 0 && along % 6 != 0 ? GLASS : Blocks.WHITE_CONCRETE);
        flat(0, 6, 23, 15, 7, Blocks.LIGHT_GRAY_CONCRETE, Blocks.WHITE_CONCRETE);
        awning(8, 15, 4, 4, 5, look % 2 == 0 ? Blocks.GREEN_WOOL : Blocks.RED_WOOL);
        // La manzana
        for (int y = 0; y < 6; y++) {
            round(5, 8 + y, 10, y == 0 || y == 5 ? 2 : 3, 8 + y, Blocks.RED_CONCRETE);
        }
        box(5, 14, 10, 5, 15, 10, Blocks.OAK_LOG);
        box(6, 15, 10, 7, 15, 10, Blocks.LIME_CONCRETE);
        plant(16, 8, 9);
        for (int i = 0; i < 4; i++) {
            car(1 + i * 3, 0, TONES[(i + look) % 7]);
        }
        box(16, 0, 4, 18, 1, 5, Blocks.ORANGE_WOOL);
        box(20, 0, 4, 22, 1, 5, Blocks.LIME_WOOL);
        lamp(14, 1);
        low(16, 0, 23, 0);
    }

    /** Material de construccion: patio con de todo y una nave amarilla. */
    private void buildersYard() {
        Block tone = pick(Blocks.YELLOW_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE);
        hall(0, 6, 13, 15, 7, Blocks.LIGHT_GRAY_CONCRETE, tone, Blocks.GRAY_CONCRETE);
        gate(2, 5, 6, 5);
        box(8, 0, 6, 12, 3, 6, GLASS);
        // Un martillo en el tejado
        box(6, 8, 10, 7, 14, 11, Blocks.STRIPPED_OAK_WOOD);
        box(3, 14, 9, 10, 16, 12, Blocks.IRON_BLOCK);
        shed(14, 6, 23, 15, 5, Blocks.IRON_BLOCK, tone, true);
        box(16, 0, 9, 18, 2, 13, Blocks.OAK_PLANKS);
        box(20, 0, 9, 21, 1, 13, Blocks.SMOOTH_STONE);
        Block[] piles = {Blocks.BRICKS, Blocks.SMOOTH_STONE, Blocks.OAK_PLANKS, Blocks.STRIPPED_OAK_WOOD};
        for (int i = 0; i < 4; i++) {
            box(12 + i * 3, 0, 2, 13 + i * 3, 1 + (i + look) % 2, 4, piles[i]);
        }
        truck(1, 0, tone, Blocks.OAK_PLANKS);
        car(6, 0, TONES[look]);
    }

    /** Una tienda del hogar: azul o roja, enorme, con una lampara gigante en la puerta. */
    private void homeStore() {
        Block wall = pick(Blocks.CYAN_CONCRETE, Blocks.RED_CONCRETE, Blocks.PURPLE_CONCRETE, Blocks.GREEN_CONCRETE);
        skin(0, 0, 5, 23, 8, 15, (along, y, last) -> y > 0 && y < 4 && along > 8 && along % 4 != 0 ? GLASS : wall);
        box(0, 9, 5, 23, 9, 15, Blocks.LIGHT_GRAY_CONCRETE);
        box(9, 4, 3, 22, 4, 5, Blocks.YELLOW_CONCRETE);
        // Las letras: una casa
        box(3, 3, 4, 6, 5, 4, Blocks.YELLOW_CONCRETE);
        box(4, 6, 4, 5, 6, 4, Blocks.YELLOW_CONCRETE);
        box(4, 3, 4, 4, 4, 4, wall);
        box(2, 0, 1, 4, 0, 3, Blocks.POLISHED_BLACKSTONE);
        box(3, 1, 2, 3, 9, 2, Blocks.IRON_BLOCK);
        for (int i = 0; i < 3; i++) {
            round(3, 10 + i, 2, 2.4 - i * 0.6, 10 + i, i == 0 ? Blocks.SHROOMLIGHT : Blocks.WHITE_WOOL);
        }
        for (int i = 0; i < 4; i++) {
            car(9 + i * 3, 0, TONES[(i * 2 + look) % 7]);
        }
        plant(3, 10, 9);
        panels(11, 10, 7, 21, 14);
        box(21, 0, 1, 23, 1, 2, Blocks.OAK_PLANKS);
    }

    /** Una gasolinera. Mide 16 por 16. */
    private void gasStation() {
        Block tone = pick(Blocks.RED_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.BLUE_CONCRETE);
        for (int u : new int[] {2, 11}) {
            box(u, 0, 5, u, 5, 5, Blocks.WHITE_CONCRETE);
            box(u - 1, -1, 3, u + 1, -1, 7, Blocks.STONE_BRICKS);
            box(u, 0, 4, u, 1, 4, tone);
            box(u, 0, 6, u, 1, 6, tone);
        }
        box(0, 6, 2, 13, 6, 8, Blocks.WHITE_CONCRETE);
        rim(0, 7, 2, 13, 8, tone);
        box(5, 5, 5, 8, 5, 5, Blocks.SEA_LANTERN);
        car(5, 3, TONES[(look + 2) % 7]);
        skin(0, 0, 11, 15, 4, 15, (along, y, last) -> y == 4 ? tone : y > 0 && along % 4 != 0 ? GLASS : Blocks.WHITE_CONCRETE);
        box(0, 5, 11, 15, 5, 15, Blocks.LIGHT_GRAY_CONCRETE);
        // El poste con los precios
        box(15, 0, 1, 15, 9, 1, Blocks.LIGHT_GRAY_CONCRETE);
        box(14, 6, 0, 15, 10, 2, tone);
        box(14, 7, 0, 14, 8, 2, Blocks.WHITE_CONCRETE);
        low(0, 0, 3, 0);
        low(9, 0, 12, 0);
        plant(8, 6, 12);
    }

    /** Un centro de jardineria: invernadero, macetas y arboles por vender. */
    private void gardenCentre() {
        path(0, 23, 0, 5, Blocks.STONE_BRICKS);
        skin(0, 0, 6, 13, 5, 15, (along, y, last) -> along % 4 == 0 || y == 0 ? Blocks.WHITE_CONCRETE : Blocks.GLASS);
        box(1, 0, 7, 12, 5, 14, Blocks.AIR);
        for (int u = 2; u < 12; u += 3) {
            box(u, 0, 7, u, 0, 13, Blocks.OAK_PLANKS);
            planter(u, 1, 7, u, 13);
        }
        for (int step = 0; step < 5; step++) {
            box(0, 6 + step, 6 + step, 13, 6 + step, 6 + step, step == 4 ? Blocks.WHITE_CONCRETE : Blocks.GLASS);
            box(0, 6 + step, 15 - step, 13, 6 + step, 15 - step, step == 4 ? Blocks.WHITE_CONCRETE : Blocks.GLASS);
            for (int u : new int[] {0, 13}) {
                box(u, 6 + step, 6 + step, u, 6 + step, 15 - step, Blocks.GLASS);
            }
        }
        path(14, 23, 6, 15, Blocks.GRASS_BLOCK);
        for (int[] at : new int[][] {{16, 13}, {20, 13}}) {
            tree(at[0], at[1], 4);
        }
        pine(22, 9, 6);
        pine(16, 9, 5);
        box(18, 0, 8, 20, 0, 9, Blocks.LIGHT_BLUE_CONCRETE);
        Block[] wool = {Blocks.PINK_WOOL, Blocks.YELLOW_WOOL, Blocks.RED_WOOL, Blocks.PURPLE_WOOL};
        for (int i = 0; i < 4; i++) {
            box(1 + i * 3, 0, 3, 2 + i * 3, 0, 4, Blocks.TERRACOTTA);
            box(1 + i * 3, 1, 3, 2 + i * 3, 1, 4, wool[(i + look) % 4]);
        }
        box(15, 0, 3, 17, 1, 4, Blocks.WHITE_WOOL);
        box(19, 0, 3, 21, 1, 4, Blocks.STRIPPED_OAK_WOOD);
        car(3, 0, TONES[look]);
        // Un girasol a la entrada
        box(23, 0, 1, 23, 7, 1, Blocks.GREEN_WOOL);
        for (int dy = -2; dy <= 2; dy++) {
            for (int du = -2; du <= 0; du++) {
                if (Math.abs(dy) + Math.abs(du) < 4) {
                    set(23 + du, 8 + dy, 1, dy == 0 && du == -1 ? Blocks.BROWN_WOOL : Blocks.YELLOW_WOOL);
                }
            }
        }
    }

    /** Un concesionario: cristal, un coche en lo alto y la campa. Mide 24 por 24. */
    private void dealership() {
        Block tone = pick(Blocks.BLUE_CONCRETE, Blocks.RED_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.CYAN_CONCRETE);
        path(0, 23, 0, 0, Blocks.STONE_BRICKS);
        skin(2, 0, 11, 21, 6, 23, (along, y, last) -> y == 6 || y == 0 ? Blocks.WHITE_CONCRETE : along % 5 == 0 ? Blocks.WHITE_CONCRETE : GLASS);
        flat(2, 11, 21, 23, 7, Blocks.LIGHT_GRAY_CONCRETE, tone);
        box(1, 5, 9, 22, 5, 11, Blocks.WHITE_CONCRETE);
        rim(1, 6, 9, 22, 11, tone);
        // El coche del tejado, sobre su peana
        round(11.5, 8, 16, 4.4, 9, Blocks.WHITE_CONCRETE);
        box(8, 10, 15, 15, 11, 18, Blocks.RED_CONCRETE);
        box(10, 12, 15, 14, 13, 18, Blocks.GRAY_STAINED_GLASS);
        box(10, 14, 15, 13, 14, 18, Blocks.RED_CONCRETE);
        for (int u : new int[] {9, 13}) {
            box(u, 10, 15, u + 1, 10, 18, Blocks.BLACK_CONCRETE);
        }
        Block[] paint = {Blocks.RED_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.CYAN_CONCRETE};
        for (int i = 0; i < 6; i++) {
            car(1 + i * 3, 4, paint[(i + look) % 7]);
        }
        // Un tractor y un camion, que tambien los vende
        box(19, 0, 5, 21, 0, 7, Blocks.BLACK_CONCRETE);
        box(19, 1, 5, 21, 1, 7, Blocks.GREEN_CONCRETE);
        box(19, 2, 6, 21, 3, 7, Blocks.GRAY_STAINED_GLASS);
        box(19, 4, 6, 21, 4, 7, Blocks.GREEN_CONCRETE);
        // El tubo de la marca
        box(22, 0, 1, 22, 11, 1, Blocks.LIGHT_GRAY_CONCRETE);
        box(20, 9, 1, 23, 12, 1, tone);
        box(21, 10, 1, 22, 11, 1, Blocks.WHITE_CONCRETE);
        for (int u = 2; u < 19; u += 4) {
            box(u, 0, 1, u, 4, 1, Blocks.IRON_BLOCK);
            box(u + 1, 3, 1, u + 1, 4, 1, u % 8 == 2 ? tone == Blocks.BLUE_CONCRETE ? Blocks.BLUE_WOOL : Blocks.RED_WOOL : Blocks.WHITE_WOOL);
        }
    }
}
