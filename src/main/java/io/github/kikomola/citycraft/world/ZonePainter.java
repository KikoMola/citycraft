package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Los edificios que crecen en las zonas. */
final class ZonePainter extends Plan {
    private static final Block[] WALLS = {Blocks.WHITE_TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.BRICKS, Blocks.LIGHT_GRAY_TERRACOTTA};
    private static final Block[] ROOFS = {Blocks.BRICKS, Blocks.DEEPSLATE_TILES, Blocks.DARK_OAK_PLANKS, Blocks.RED_TERRACOTTA};
    private static final Block[] AWNINGS = {Blocks.RED_WOOL, Blocks.GREEN_WOOL, Blocks.BLUE_WOOL, Blocks.ORANGE_WOOL};

    private ZonePainter(Canvas canvas, Building building) {
        super(canvas, building);
    }

    /** Las formas que ya habia en la 0.1, que valen para los tres niveles. Las nuevas cambian con el nivel. */
    private static final int OLD = 3;

    static void paint(Canvas canvas, Building building) {
        int design = building.design();
        switch (building.kind()) {
            case VENUE -> Venues.paint(canvas, building, design);
            case LEISURE_CENTRE -> Resorts.paint(canvas, building, design);
            case GALLERY -> Galleries.paint(canvas, building, design);
            case CULTURE_CENTRE -> Museums.paint(canvas, building, design);
            case OFFICE -> Offices.paint(canvas, building, design);
            case LOGGING_CAMP, SAWMILL, PAPER_MILL -> Woods.paint(canvas, building, design);
            case FARM, GRAIN_MILL, FOOD_FACTORY -> Fields.paint(canvas, building, design);
            case FISHERY, FISH_PLANT -> Harbours.paint(canvas, building, design);
            case MINE, ORE_PLANT, QUARRY, CEMENT_WORKS -> Pits.paint(canvas, building, design);
            case OIL_FIELD, REFINERY, CHEMICAL_PLANT -> Oils.paint(canvas, building, design);
            case STEELWORKS, MACHINE_WORKS -> Metals.paint(canvas, building, design);
            default -> {
                if (design < OLD) {
                    first(canvas, building);
                } else {
                    more(canvas, building, design - OLD);
                }
            }
        }
    }

    private static void more(Canvas canvas, Building building, int form) {
        switch (building.kind()) {
            case HOUSE -> Homes.paint(canvas, building, form);
            case APARTMENTS -> Flats.paint(canvas, building, form);
            case SHOP -> Shops.paint(canvas, building, form);
            case STORE -> Stores.paint(canvas, building, form);
            case FACTORY -> Factories.paint(canvas, building, form);
            default -> throw new IllegalArgumentException(building.kind().id());
        }
    }

    private static void first(Canvas canvas, Building building) {
        ZonePainter painter = new ZonePainter(canvas, building);
        switch (building.kind()) {
            case HOUSE -> {
                switch (building.design()) {
                    case 0 -> painter.house();
                    case 1 -> painter.villa();
                    default -> painter.bungalow();
                }
            }
            case APARTMENTS -> {
                switch (building.design()) {
                    case 0 -> painter.apartments();
                    case 1 -> painter.terraces();
                    default -> painter.slab();
                }
            }
            case SHOP -> {
                switch (building.design()) {
                    case 0 -> painter.shop();
                    case 1 -> painter.cafe();
                    default -> painter.market();
                }
            }
            case STORE -> {
                switch (building.design()) {
                    case 0 -> painter.store();
                    case 1 -> painter.setback();
                    default -> painter.cylinder();
                }
            }
            case FACTORY -> {
                switch (building.design()) {
                    case 0 -> painter.factory();
                    case 1 -> painter.silos();
                    default -> painter.warehouse();
                }
            }
            default -> throw new IllegalArgumentException(building.kind().id());
        }
    }

    /** Dos plantas, tejado a dos aguas, camino de entrada y jardin detras. Mide 8 por 16. */
    private void house() {
        box(0, -1, 0, 7, -1, 15, Blocks.GRASS_BLOCK);
        box(3, -1, 0, 4, -1, 2, Blocks.STONE_BRICKS);
        walls(1, 0, 3, 6, 6, 9, WALLS[look], 3, 2);
        box(3, 0, 3, 3, 1, 3, Blocks.DARK_OAK_PLANKS);
        // El tejado sube un bloque por fila desde los dos lados.
        for (int step = 0; step < 4; step++) {
            for (int v = 2; v <= 10; v++) {
                if (v > 2 && v < 10) {
                    box(step, 6, v, 7 - step, 5 + step, v, WALLS[look]);
                }
                set(step, 6 + step, v, ROOFS[look]);
                set(7 - step, 6 + step, v, ROOFS[look]);
            }
        }
        box(1, 6, 3, 6, 6, 3, WALLS[look]);
        box(1, 6, 9, 6, 6, 9, WALLS[look]);
        box(2, 7, 3, 5, 7, 3, WALLS[look]);
        box(2, 7, 9, 5, 7, 9, WALLS[look]);
        box(3, 8, 3, 4, 8, 3, WALLS[look]);
        box(3, 8, 9, 4, 8, 9, WALLS[look]);
        box(5, 7, 7, 5, 10, 7, Blocks.STONE_BRICKS);
        // Setos y un arbol
        for (int v = 11; v < 16; v++) {
            leaf(0, 0, v, Blocks.AZALEA_LEAVES);
            leaf(7, 0, v, Blocks.AZALEA_LEAVES);
        }
        box(1, 0, 15, 6, 0, 15, Blocks.AZALEA_LEAVES);
        tree(look % 2 == 0 ? 2 : 5, 13, 3);
        if (grade > 1) {
            // Porche, jardineras y camino de piedra buena
            box(2, 3, 1, 5, 3, 2, Blocks.SMOOTH_STONE_SLAB);
            box(2, 0, 1, 2, 2, 1, Blocks.STRIPPED_SPRUCE_WOOD);
            box(5, 0, 1, 5, 2, 1, Blocks.STRIPPED_SPRUCE_WOOD);
            box(3, -1, 0, 4, -1, 2, Blocks.POLISHED_ANDESITE);
            leaf(1, 0, 2, Blocks.FLOWERING_AZALEA_LEAVES);
            leaf(6, 0, 2, Blocks.FLOWERING_AZALEA_LEAVES);
        }
        if (grade > 2) {
            // Piscina, con su borde, y placas en el tejado
            int pool = look % 2 == 0 ? 4 : 1;
            box(pool, -1, 11, pool + 2, -1, 14, Blocks.SMOOTH_QUARTZ);
            box(pool, 0, 11, pool + 2, 0, 14, Blocks.AIR);
            box(pool + 1, -1, 12, pool + 1, -1, 13, Blocks.LIGHT_BLUE_CONCRETE);
            box(1, 8, 4, 1, 8, 6, Blocks.BLUE_STAINED_GLASS);
            box(2, 9, 4, 2, 9, 6, Blocks.BLUE_STAINED_GLASS);
        }
    }

    /** Seis plantas con balcones corridos y jardin alrededor. Mide 16 por 16. */
    private void apartments() {
        box(0, -1, 0, 15, -1, 15, Blocks.GRASS_BLOCK);
        box(6, -1, 0, 9, -1, 2, Blocks.SMOOTH_STONE);
        Block wall = grade == 3 ? look % 2 == 0 ? Blocks.QUARTZ_BLOCK : Blocks.SMOOTH_SANDSTONE : look % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.ORANGE_TERRACOTTA;
        // Seis plantas, y tres mas en cada nivel.
        int top = 12 * (grade + 1);
        walls(1, 0, 3, 14, top - 1, 12, wall, 4, 2);
        box(6, 0, 3, 9, 2, 3, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(5, 3, 2, 10, 3, 2, Blocks.SMOOTH_STONE_SLAB);
        for (int floor = 4; floor < top; floor += 4) {
            for (int u : new int[] {2, 10}) {
                box(u, floor - 1, 2, u + 3, floor - 1, 2, Blocks.SMOOTH_STONE);
                box(u, floor, 2, u + 3, floor, 2, Blocks.LIGHT_BLUE_STAINED_GLASS);
            }
            box(1, floor - 1, 3, 14, floor - 1, 3, Blocks.SMOOTH_STONE);
            box(1, floor - 1, 12, 14, floor - 1, 12, Blocks.SMOOTH_STONE);
        }
        box(1, top, 3, 14, top, 12, Blocks.SMOOTH_STONE);
        rim(1, top + 1, 3, 14, 12, wall);
        box(3, top + 1, 5, 5, top + 3, 7, Blocks.LIGHT_GRAY_CONCRETE);
        if (grade < 3) {
            box(10, top + 1, 8, 12, top + 1, 10, Blocks.IRON_BLOCK);
        } else {
            // Una terraza con jardin
            box(7, top, 4, 13, top, 11, Blocks.GRASS_BLOCK);
            for (int u = 8; u <= 12; u += 2) {
                leaf(u, top + 1, 10, Blocks.AZALEA_LEAVES);
                leaf(u, top + 1, 5, Blocks.FLOWERING_AZALEA_LEAVES);
            }
        }
        tree(2, 14, 3);
        tree(13, 14, 4);
        for (int u = 0; u < 16; u++) {
            if (u < 5 || u > 10) {
                leaf(u, 0, 0, Blocks.AZALEA_LEAVES);
            }
        }
    }

    /** Un escaparate con toldo a rayas y un patio detras. Mide 8 por 16. */
    private void shop() {
        box(0, -1, 0, 7, -1, 15, Blocks.SMOOTH_STONE);
        Block wall = look % 2 == 0 ? Blocks.BRICKS : Blocks.YELLOW_TERRACOTTA;
        walls(0, 0, 2, 7, 7, 11, wall, 4, 5);
        box(1, 0, 2, 6, 2, 2, Blocks.GLASS);
        box(3, 0, 2, 4, 1, 2, Blocks.DARK_OAK_PLANKS);
        for (int u = 0; u < 8; u++) {
            set(u, 3, 1, u % 2 == 0 ? AWNINGS[look] : Blocks.WHITE_WOOL);
            set(u, 3, 2, u % 2 == 0 ? AWNINGS[look] : Blocks.WHITE_WOOL);
        }
        box(0, 8, 2, 7, 8, 11, Blocks.GRAY_CONCRETE);
        rim(0, 9, 2, 7, 11, Blocks.SMOOTH_STONE_SLAB);
        // El rotulo
        box(1, 9, 2, 6, 10, 2, AWNINGS[look]);
        box(4, 9, 8, 5, 9, 9, Blocks.IRON_BLOCK);
        // Cajas en el patio
        box(1, 0, 13, 2, 0, 14, Blocks.BARREL);
        set(1, 1, 13, Blocks.BARREL);
        box(5, 0, 13, 6, 0, 13, Blocks.OAK_PLANKS);
        if (grade > 1) {
            // Un atico retranqueado, y en el nivel mas alto otro encima
            int roof = 9 + 4 * (grade - 1);
            walls(1, 9, 5, 6, roof - 1, 10, grade == 3 ? Blocks.QUARTZ_BLOCK : wall, 4, 2);
            box(1, roof, 5, 6, roof, 10, Blocks.GRAY_CONCRETE);
            rim(1, roof + 1, 5, 6, 10, AWNINGS[look]);
        }
    }

    /** Una torre de cristal sobre dos plantas de tiendas. Mide 16 por 16. */
    private void store() {
        box(0, -1, 0, 15, -1, 15, Blocks.POLISHED_ANDESITE);
        walls(0, 0, 1, 15, 6, 14, Blocks.QUARTZ_BLOCK, 4, 5);
        box(1, 0, 1, 14, 2, 1, Blocks.GLASS);
        box(6, 0, 1, 9, 2, 1, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(0, 3, 0, 15, 3, 1, look % 2 == 0 ? Blocks.CYAN_CONCRETE : Blocks.MAGENTA_CONCRETE);
        box(0, 7, 1, 15, 7, 14, Blocks.SMOOTH_STONE);
        // Siete plantas de cristal, y tres mas en cada nivel.
        int top = 23 + 12 * grade;
        for (int y = 8; y < top; y++) {
            boolean slab = y % 4 == 3;
            for (int u = 2; u <= 13; u++) {
                for (int v = 3; v <= 12; v++) {
                    if (u == 2 || u == 13 || v == 3 || v == 12) {
                        boolean post = (u == 2 || u == 13) && (v == 3 || v == 12);
                        set(u, y, v, slab || post ? Blocks.QUARTZ_BLOCK : grade == 3 ? Blocks.LIGHT_BLUE_STAINED_GLASS : look < 2 ? Blocks.BLUE_STAINED_GLASS : Blocks.CYAN_STAINED_GLASS);
                    } else if (slab) {
                        set(u, y, v, Blocks.SMOOTH_STONE);
                    } else if (u == 3 || u == 12 || v == 4 || v == 11) {
                        set(u, y, v, Blocks.LIGHT_BLUE_TERRACOTTA); // que no se vea el edificio hueco
                    }
                }
            }
        }
        box(2, top, 3, 13, top, 12, Blocks.SMOOTH_STONE);
        rim(2, top + 1, 3, 13, 12, Blocks.QUARTZ_BLOCK);
        box(5, top + 1, 6, 9, top + 2, 9, Blocks.LIGHT_GRAY_CONCRETE);
        box(11, top + 1, 10, 11, top + 6, 10, Blocks.IRON_BLOCK);
    }

    /** Nave con tejado en diente de sierra, chimenea y muelle de carga. Mide 24 por 16. */
    private void factory() {
        box(0, -1, 0, 23, -1, 15, Blocks.GRAY_CONCRETE);
        box(0, -1, 0, 23, -1, 0, Blocks.YELLOW_CONCRETE);
        Block wall = grade == 3 ? Blocks.WHITE_CONCRETE : grade == 2 ? Blocks.CYAN_TERRACOTTA : look % 2 == 0 ? Blocks.BRICKS : Blocks.LIGHT_GRAY_TERRACOTTA;
        walls(1, 0, 4, 16, 6, 14, wall, 5, 3);
        for (int gate : new int[] {3, 10}) {
            box(gate, 0, 4, gate + 3, 3, 4, Blocks.IRON_BLOCK);
        }
        for (int u = 1; u <= 16; u++) {
            int rise = 3 - (u - 1) % 4;
            for (int v = 4; v <= 14; v++) {
                boolean end = v == 4 || v == 14;
                for (int y = 7; y < 7 + rise; y++) {
                    if (end || (u - 1) % 4 == 0) {
                        set(u, y, v, end ? wall : Blocks.LIGHT_BLUE_STAINED_GLASS);
                    }
                }
                set(u, 7 + rise, v, Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        if (grade == 3) {
            // Sin chimenea: laboratorios de cristal y placas solares
            walls(18, 0, 10, 22, 11, 14, Blocks.QUARTZ_BLOCK, 4, 5);
            box(18, 12, 10, 22, 12, 14, Blocks.LIGHT_GRAY_CONCRETE);
            box(19, 13, 11, 21, 13, 13, Blocks.BLUE_STAINED_GLASS);
            box(18, 0, 3, 22, 0, 7, Blocks.GRASS_BLOCK);
            low(18, 3, 22, 3);
            tree(20, 6, 3);
            return;
        }
        for (int y = 0; y < 17; y++) {
            Block brick = y < 14 ? Blocks.BRICKS : y == 15 ? Blocks.WHITE_CONCRETE : Blocks.RED_CONCRETE;
            box(18, y, 12, 20, y, 14, brick);
            set(19, y, 13, Blocks.BLACK_CONCRETE);
        }
        // Contenedores
        box(18, 0, 3, 19, 1, 8, Blocks.BLUE_CONCRETE);
        box(21, 0, 3, 22, 1, 8, Blocks.ORANGE_CONCRETE);
        box(18, 2, 4, 19, 3, 9, Blocks.GREEN_CONCRETE);
        box(21, 0, 10, 22, 0, 13, Blocks.BARREL);
    }

    // --- Las otras formas ---

    /** El jardin de atras: setos, un arbol y, en el nivel mas alto, piscina. */
    private void garden(int from) {
        for (int v = from; v < 16; v++) {
            leaf(0, 0, v, Blocks.AZALEA_LEAVES);
            leaf(7, 0, v, Blocks.AZALEA_LEAVES);
        }
        low(1, 15, 6, 15);
        boolean left = look % 2 == 0;
        tree(left ? 2 : 5, 13, 3);
        if (grade > 2) {
            int pool = left ? 4 : 1;
            box(pool, -1, 11, pool + 2, -1, 14, Blocks.SMOOTH_QUARTZ);
            box(pool + 1, -1, 12, pool + 1, -1, 13, Blocks.LIGHT_BLUE_CONCRETE);
            box(pool, 0, 11, pool + 2, 0, 14, Blocks.AIR);
        }
    }

    /** Una casa moderna: dos cubos, el de arriba volado sobre la entrada, y terraza. */
    private void villa() {
        box(0, -1, 0, 7, -1, 15, Blocks.GRASS_BLOCK);
        box(3, -1, 0, 5, -1, 3, Blocks.SMOOTH_STONE);
        Block wall = look < 2 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE;
        Block wood = look % 2 == 0 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.STRIPPED_OAK_WOOD;
        walls(1, 0, 4, 6, 3, 9, wall, 4, 4);
        box(4, 0, 4, 4, 1, 4, Blocks.DARK_OAK_PLANKS);
        walls(0, 4, 2, 5, 6 + (grade > 1 ? 1 : 0), 8, wood, 4, 3);
        int top = grade > 1 ? 8 : 7;
        box(0, top, 2, 5, top, 8, Blocks.GRAY_CONCRETE);
        box(6, 4, 4, 6, 4, 9, Blocks.SMOOTH_STONE);
        box(1, 4, 9, 6, 4, 9, Blocks.SMOOTH_STONE);
        box(6, 5, 4, 6, 5, 9, Blocks.LIGHT_BLUE_STAINED_GLASS);
        if (grade > 1) {
            box(1, top + 1, 4, 3, top + 1, 6, Blocks.BLUE_STAINED_GLASS);
            leaf(1, 0, 1, Blocks.FLOWERING_AZALEA_LEAVES);
            leaf(6, 0, 1, Blocks.FLOWERING_AZALEA_LEAVES);
        }
        garden(10);
    }

    /** Una casa baja y larga, con porche y tejado a cuatro aguas. */
    private void bungalow() {
        box(0, -1, 0, 7, -1, 15, Blocks.GRASS_BLOCK);
        box(3, -1, 0, 4, -1, 2, Blocks.STONE_BRICKS);
        Block wall = WALLS[(look + 1) % 4];
        int height = grade > 1 ? 6 : 3;
        walls(1, 0, 3, 6, height, 10, wall, 3 + (grade > 1 ? 1 : 0), 2);
        box(3, 0, 3, 3, 1, 3, Blocks.DARK_OAK_PLANKS);
        for (int step = 0; step < 4; step++) {
            box(step, height + 1 + step, 2 + step, 7 - step, height + 1 + step, 11 - step, ROOFS[(look + 2) % 4]);
        }
        box(1, 3, 1, 6, 3, 2, Blocks.SPRUCE_PLANKS);
        box(1, 0, 1, 1, 2, 1, Blocks.STRIPPED_SPRUCE_WOOD);
        box(6, 0, 1, 6, 2, 1, Blocks.STRIPPED_SPRUCE_WOOD);
        if (grade > 1) {
            leaf(2, 0, 1, Blocks.FLOWERING_AZALEA_LEAVES);
            leaf(5, 0, 1, Blocks.FLOWERING_AZALEA_LEAVES);
        }
        garden(12);
    }

    /** Un bloque que se retranquea hacia arriba, con terrazas verdes. */
    private void terraces() {
        box(0, -1, 0, 15, -1, 15, Blocks.GRASS_BLOCK);
        box(6, -1, 0, 9, -1, 2, Blocks.SMOOTH_STONE);
        Block wall = grade == 3 ? Blocks.QUARTZ_BLOCK : look % 2 == 0 ? Blocks.SMOOTH_SANDSTONE : Blocks.LIGHT_GRAY_TERRACOTTA;
        int third = 4 * (grade + 1);
        for (int part = 0; part < 3; part++) {
            int y = part * third;
            int in = part * 2;
            walls(1 + in, y, 2 + in, 14 - in, y + third - 1, 13 - in, wall, 4, 2);
            box(1 + in, y + third, 2 + in, 14 - in, y + third, 13 - in, part == 2 ? Blocks.GRAY_CONCRETE : Blocks.SMOOTH_STONE);
            for (int u = 1 + in; u <= 14 - in && part < 2; u++) {
                leaf(u, y + third + 1, 2 + in, Blocks.AZALEA_LEAVES);
                leaf(u, y + third + 1, 13 - in, u % 3 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES);
            }
        }
        box(6, 0, 2, 9, 2, 2, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(5, 3, 1, 10, 3, 1, Blocks.SMOOTH_STONE);
        box(7, 3 * third + 1, 7, 9, 3 * third + 2, 9, Blocks.LIGHT_GRAY_CONCRETE);
        low(0, 0, 4, 0);
        low(11, 0, 15, 0);
    }

    /** Un bloque estrecho con franjas de color y los balcones en las esquinas. */
    private void slab() {
        box(0, -1, 0, 15, -1, 15, Blocks.GRASS_BLOCK);
        box(3, -1, 0, 12, -1, 3, Blocks.SMOOTH_STONE);
        Block[] stripes = {Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.GREEN_TERRACOTTA, Blocks.RED_TERRACOTTA};
        Block wall = grade == 3 ? Blocks.SMOOTH_QUARTZ : Blocks.WHITE_TERRACOTTA;
        int top = 12 * (grade + 1);
        walls(2, 0, 4, 13, top - 1, 11, wall, 4, 3);
        for (int y = 3; y < top; y += 4) {
            box(2, y, 4, 13, y, 4, stripes[look]);
            box(2, y, 11, 13, y, 11, stripes[look]);
            for (int u : new int[] {1, 12}) {
                box(u, y, 2, u + 2, y, 4, Blocks.SMOOTH_STONE);
                box(u, y + 1, 2, u + 2, y + 1, 2, Blocks.LIGHT_GRAY_STAINED_GLASS);
            }
        }
        box(1, top - 1, 2, 3, top + 1, 4, Blocks.AIR);
        box(12, top - 1, 2, 14, top + 1, 4, Blocks.AIR);
        walls(2, top - 4, 4, 13, top - 1, 11, wall, 4, 3);
        box(2, top, 4, 13, top, 11, Blocks.SMOOTH_STONE);
        rim(2, top + 1, 4, 13, 11, stripes[look]);
        box(6, 0, 4, 9, 2, 4, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(5, top + 1, 6, 7, top + 3, 9, Blocks.LIGHT_GRAY_CONCRETE);
        tree(2, 14, 4);
        tree(8, 14, 3);
        tree(13, 14, 4);
    }

    /** Un cafe con terraza delante. */
    private void cafe() {
        box(0, -1, 0, 7, -1, 15, Blocks.POLISHED_ANDESITE);
        Block wall = look % 2 == 0 ? Blocks.WHITE_TERRACOTTA : Blocks.SMOOTH_SANDSTONE;
        int height = 3 + 4 * grade;
        walls(0, 0, 4, 7, height, 12, wall, 4, 2);
        box(1, 0, 4, 6, 2, 4, Blocks.GLASS);
        box(3, 0, 4, 4, 1, 4, Blocks.DARK_OAK_PLANKS);
        for (int u = 0; u < 8; u++) {
            box(u, 3, 3, u, 3, 4, u % 2 == 0 ? AWNINGS[look] : Blocks.WHITE_WOOL);
        }
        for (int step = 0; step < 4; step++) {
            box(step, height + 1 + step, 4, 7 - step, height + 1 + step, 12, ROOFS[(look + 1) % 4]);
        }
        // Mesas con sombrilla
        for (int u : new int[] {1, 6}) {
            box(u, 0, 1, u, 1, 1, Blocks.OAK_FENCE);
            box(u - 1, 2, 0, u + 1, 2, 2, AWNINGS[(look + 1) % 4]);
        }
        box(1, 0, 14, 2, 1, 14, Blocks.BARREL);
    }

    /** Un mercado con lucernario y puestos de fruta. */
    private void market() {
        box(0, -1, 0, 7, -1, 15, Blocks.SMOOTH_STONE);
        Block wall = look % 2 == 0 ? Blocks.LIGHT_GRAY_TERRACOTTA : Blocks.BRICKS;
        int height = 1 + 4 * grade;
        walls(0, 0, 2, 7, height, 12, wall, 4, 6);
        box(1, 0, 2, 6, 2, 2, Blocks.GLASS);
        box(3, 0, 2, 4, 1, 2, Blocks.AIR);
        box(3, 0, 3, 4, 1, 3, Blocks.DARK_OAK_PLANKS);
        box(0, 3, 1, 7, 4, 2, AWNINGS[look]);
        box(0, height + 1, 2, 7, height + 1, 12, Blocks.GRAY_CONCRETE);
        box(2, height + 1, 4, 5, height + 2, 10, Blocks.LIGHT_BLUE_STAINED_GLASS);
        rim(0, height + 2, 2, 7, 12, Blocks.SMOOTH_STONE_SLAB);
        set(0, 0, 0, Blocks.MELON);
        set(1, 0, 0, Blocks.HAY_BLOCK);
        set(6, 0, 0, Blocks.PUMPKIN);
        set(7, 0, 0, Blocks.BARREL);
        box(5, 0, 13, 6, 1, 14, Blocks.BARREL);
    }

    /** Una torre que se estrecha en tres tramos. */
    private void setback() {
        box(0, -1, 0, 15, -1, 15, Blocks.POLISHED_ANDESITE);
        walls(0, 0, 1, 15, 6, 14, Blocks.SMOOTH_STONE, 4, 5);
        box(1, 0, 1, 14, 2, 1, Blocks.GLASS);
        box(0, 3, 0, 15, 3, 1, look % 2 == 0 ? Blocks.ORANGE_CONCRETE : Blocks.LIME_CONCRETE);
        box(0, 7, 1, 15, 7, 14, Blocks.SMOOTH_STONE);
        Block frame = grade == 3 ? Blocks.QUARTZ_BLOCK : look < 2 ? Blocks.BRICKS : Blocks.LIGHT_GRAY_CONCRETE;
        int part = 4 * (grade + 1);
        for (int i = 0; i < 3; i++) {
            int y = 8 + i * part;
            walls(2 + i, y, 3 + i, 13 - i, y + part - 1, 12 - i, frame, 4, 1);
            box(2 + i, y + part, 3 + i, 13 - i, y + part, 12 - i, Blocks.SMOOTH_STONE);
        }
        int top = 8 + 3 * part;
        box(6, top + 1, 6, 9, top + 3, 9, frame);
        box(7, top + 4, 7, 8, top + 9, 8, Blocks.IRON_BLOCK);
    }

    /** Una torre redonda de cristal. */
    private void cylinder() {
        box(0, -1, 0, 15, -1, 15, Blocks.POLISHED_ANDESITE);
        walls(1, 0, 1, 14, 4, 14, Blocks.QUARTZ_BLOCK, 5, 4);
        box(2, 0, 1, 13, 2, 1, Blocks.GLASS);
        box(1, 5, 1, 14, 5, 14, Blocks.GRASS_BLOCK);
        Block glass = grade == 3 ? Blocks.LIGHT_BLUE_STAINED_GLASS : look % 2 == 0 ? Blocks.GREEN_STAINED_GLASS : Blocks.BLUE_STAINED_GLASS;
        int top = 21 + 12 * grade;
        for (int y = 5; y <= top; y++) {
            boolean slab = y % 4 == 1 || y == top;
            for (int u = 2; u <= 13; u++) {
                for (int v = 2; v <= 13; v++) {
                    double away = Math.hypot(u - 7.5, v - 7.5);
                    if (away <= 5.9 && (away > 4.9 || slab)) {
                        set(u, y, v, slab ? Blocks.WHITE_CONCRETE : glass);
                    } else if (away <= 4.9 && away > 3.9) {
                        set(u, y, v, Blocks.LIGHT_BLUE_TERRACOTTA);
                    }
                }
            }
        }
        for (int u : new int[] {2, 13}) {
            for (int v : new int[] {2, 13}) {
                leaf(u, 6, v, Blocks.AZALEA_LEAVES);
            }
        }
        box(6, top + 1, 6, 9, top + 2, 9, Blocks.LIGHT_GRAY_CONCRETE);
    }

    /** Una planta con silos y tuberias. En el nivel mas alto, los silos son blancos y el humo desaparece. */
    private void silos() {
        box(0, -1, 0, 23, -1, 15, Blocks.GRAY_CONCRETE);
        box(0, -1, 0, 23, -1, 0, Blocks.YELLOW_CONCRETE);
        Block tank = grade == 3 ? Blocks.WHITE_CONCRETE : grade == 2 ? Blocks.LIGHT_BLUE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE;
        walls(1, 0, 3, 10, 6, 13, look % 2 == 0 ? Blocks.BROWN_TERRACOTTA : Blocks.CYAN_TERRACOTTA, 4, 3);
        box(1, 7, 3, 10, 7, 13, Blocks.LIGHT_GRAY_CONCRETE);
        box(3, 0, 3, 7, 3, 3, Blocks.IRON_BLOCK);
        for (double u : new double[] {14, 20}) {
            for (double v : new double[] {5, 11}) {
                round(u, 0, v, 2.6, 10, tank);
                round(u, 6, v, 2.6, 6, Blocks.WHITE_CONCRETE);
                round(u, 11, v, 1.6, 11, Blocks.IRON_BLOCK);
            }
        }
        box(11, 5, 8, 22, 5, 8, Blocks.WAXED_COPPER_BLOCK);
        box(17, 0, 8, 17, 12, 8, Blocks.WAXED_COPPER_BLOCK);
        if (grade == 3) {
            box(2, 8, 5, 9, 8, 11, Blocks.BLUE_STAINED_GLASS);
        }
    }

    /** Un almacen largo con muelles de carga y contenedores apilados. */
    private void warehouse() {
        box(0, -1, 0, 23, -1, 15, Blocks.GRAY_CONCRETE);
        Block[] colors = {Blocks.BLUE_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.GREEN_TERRACOTTA, Blocks.ORANGE_TERRACOTTA};
        Block wall = grade == 3 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE;
        walls(1, 0, 5, 22, 8, 14, wall, 9, 21);
        box(1, 6, 5, 22, 7, 5, colors[look]);
        box(1, 9, 5, 22, 9, 14, Blocks.LIGHT_GRAY_TERRACOTTA);
        for (int gate = 2; gate <= 18; gate += 4) {
            box(gate, 0, 5, gate + 2, 3, 5, Blocks.IRON_BLOCK);
            box(gate, 4, 4, gate + 2, 4, 4, Blocks.YELLOW_CONCRETE);
        }
        for (int u = 3; u <= 20; u += 4) {
            box(u, 10, 7, u + 1, 10, 12, grade > 1 ? Blocks.BLUE_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
        box(1, 0, 1, 4, 1, 2, Blocks.BLUE_CONCRETE);
        box(1, 2, 1, 4, 3, 2, Blocks.ORANGE_CONCRETE);
        box(19, 0, 1, 22, 1, 2, Blocks.GREEN_CONCRETE);
        if (grade == 3) {
            tree(11, 2, 3);
        }
    }
}
