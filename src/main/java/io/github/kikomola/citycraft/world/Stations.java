package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingKind;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Las estaciones de tren. La via pasa por el fondo del solar, y la fachada mira al otro lado. */
final class Stations extends Yard {
    private Stations(Canvas canvas, Building building) {
        super(canvas, building);
    }

    static void paint(Canvas canvas, Building building) {
        Stations stations = new Stations(canvas, building);
        if (building.kind() == BuildingKind.RAIL_TERMINAL) {
            stations.terminal();
        } else if (building.kind() == BuildingKind.RAIL_CARGO) {
            stations.cargo();
        } else {
            stations.halt();
        }
    }

    /** Un anden a la altura de las puertas, con su linea amarilla. @param from desde que fondo */
    private void platform(int from) {
        int edge = depth - 1;
        box(0, 0, from, width - 1, 0, edge, Blocks.SMOOTH_STONE);
        box(0, 0, edge, width - 1, 0, edge, Blocks.POLISHED_ANDESITE);
        box(1, 0, edge - 1, width - 2, 0, edge - 1, Blocks.YELLOW_TERRACOTTA);
        for (int u : new int[] {0, width - 1}) {
            box(u, 0, from, u, 0, edge, Blocks.STONE_BRICKS);
        }
    }

    private void beacon(int u, int v) {
        box(u, 1, v, u, 4, v, Blocks.GRAY_CONCRETE);
        set(u, 5, v, Blocks.SEA_LANTERN);
    }

    /** Un banco de cara a la via. */
    private void bench(int u, int v) {
        box(u, 1, v, u + 2, 1, v, Blocks.SPRUCE_PLANKS);
    }

    /** Un cartel azul con su franja blanca, donde va el nombre. */
    private void board(int u, int y, int v) {
        box(u, y, v, u + 4, y, v, Blocks.BLUE_CONCRETE);
        box(u + 1, y, v, u + 3, y, v, Blocks.WHITE_CONCRETE);
    }

    /** Mide 40 por 8. */
    private void halt() {
        ground(Blocks.STONE_BRICKS);
        platform(1);
        for (int u = 0; u < width; u++) {
            leaf(u, 0, 0, u % 5 == 2 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES);
        }
        // Las dos subidas desde la calle
        for (int u : new int[] {9, 28}) {
            box(u, 0, 0, u + 2, 0, 0, Blocks.STONE_BRICKS);
        }
        // La marquesina: pared de cristal por detras y el tejado volado hacia la via
        for (int u = 12; u <= 27; u += 5) {
            box(u, 1, 2, u, 4, 2, Blocks.GRAY_CONCRETE);
        }
        box(13, 1, 2, 26, 3, 2, Blocks.LIGHT_BLUE_STAINED_GLASS);
        for (int u = 12; u <= 27; u += 5) {
            box(u, 1, 2, u, 4, 2, Blocks.GRAY_CONCRETE);
        }
        box(11, 5, 2, 28, 5, 5, Blocks.CYAN_TERRACOTTA);
        box(11, 5, 5, 28, 5, 5, Blocks.WHITE_CONCRETE);
        box(14, 4, 4, 14, 4, 4, Blocks.SEA_LANTERN);
        box(25, 4, 4, 25, 4, 4, Blocks.SEA_LANTERN);
        bench(14, 3);
        bench(18, 3);
        bench(23, 3);
        for (int u : new int[] {5, 34}) {
            beacon(u, 2);
        }
        for (int u : new int[] {2, 32}) {
            box(u, 1, 2, u, 3, 2, Blocks.GRAY_CONCRETE);
            box(u + 4, 1, 2, u + 4, 3, 2, Blocks.GRAY_CONCRETE);
            board(u, 3, 2);
        }
        box(30, 1, 3, 30, 2, 3, Blocks.RED_CONCRETE); // la maquina de los billetes
    }

    /** Un contenedor a lo largo de la via. Mide 6 por 2 y 2 de alto. */
    private void container(int u, int y, int v, int tone) {
        Block paint = TONES[Math.floorMod(tone * 5 + look, TONES.length)];
        box(u, y, v, u + 5, y + 1, v + 1, paint);
        box(u, y, v, u, y + 1, v + 1, Blocks.LIGHT_GRAY_CONCRETE);
    }

    /** Mide 40 por 32: la nave con sus muelles hacia la calle, la campa de contenedores y una via muerta bajo la grua. */
    private void cargo() {
        ground(Blocks.LIGHT_GRAY_CONCRETE);
        box(0, -1, 0, width - 1, -1, 6, Blocks.GRAY_CONCRETE);
        box(24, -1, 7, 27, -1, 17, Blocks.GRAY_CONCRETE);
        box(0, -1, 16, width - 1, -1, 17, Blocks.GRAY_CONCRETE);
        // La nave
        Block tone = TONES[look % TONES.length];
        hall(2, 7, 22, 14, 7, Blocks.WHITE_CONCRETE, tone, Blocks.LIGHT_GRAY_CONCRETE);
        docks(4, 4, 7, tone);
        for (int u = 5; u < 20; u += 5) {
            box(u, 8, 9, u + 1, 8, 12, Blocks.IRON_BLOCK);
        }
        truck(4, 1, TONES[(look + 2) % TONES.length]);
        truck(12, 1, TONES[(look + 4) % TONES.length]);
        // La oficina y el aparcamiento
        office(30, 9, 37, 14, 5, Blocks.BRICKS, Blocks.GRAY_CONCRETE);
        for (int u = 30; u < 38; u += 3) {
            car(u, 3, TONES[(look + u) % TONES.length]);
        }
        // Los contenedores, apilados hasta tres
        for (int row = 0; row < 2; row++) {
            for (int i = 0; i < 5; i++) {
                int high = 1 + Math.floorMod(i * 7 + row * 5 + look, 3);
                for (int y = 0; y < high; y++) {
                    container(3 + i * 7, y * 2, 19 + row * 3, i * 3 + row + y * 2);
                }
            }
        }
        // La via muerta, con vagones cargados
        box(0, -1, 25, width - 1, -1, 28, Blocks.COBBLESTONE);
        for (int u = 0; u < width; u += 2) {
            box(u, -1, 25, u, -1, 28, Blocks.SPRUCE_PLANKS);
        }
        for (int i = 0; i < 3; i++) {
            int u = 2 + i * 12;
            box(u, 0, 26, u + 10, 0, 27, Blocks.BLACK_CONCRETE);
            if (i != look % 3) {
                container(u, 1, 26, i * 2 + 1);
            }
            container(u + 5, 1, 26, i * 3 + 2);
        }
        // La grua, a caballo de todo
        int crane = 9 + look * 3;
        for (int u : new int[] {crane, crane + 8}) {
            box(u, 0, 18, u, 10, 18, Blocks.YELLOW_CONCRETE);
            box(u, 0, 29, u, 10, 29, Blocks.YELLOW_CONCRETE);
            box(u, 11, 17, u, 11, 31, Blocks.YELLOW_CONCRETE);
        }
        box(crane, 11, 18, crane + 8, 11, 18, Blocks.YELLOW_CONCRETE);
        box(crane, 11, 29, crane + 8, 11, 29, Blocks.YELLOW_CONCRETE);
        box(crane, 12, 23, crane + 8, 12, 24, Blocks.GRAY_CONCRETE);
        box(crane + 3, 9, 23, crane + 5, 10, 24, Blocks.GRAY_CONCRETE);
        // El borde junto a la via de los trenes
        box(0, -1, 30, width - 1, -1, 31, Blocks.SMOOTH_STONE);
        box(0, -1, 30, width - 1, -1, 30, Blocks.YELLOW_TERRACOTTA);
        for (int u : new int[] {1, 28, 38}) {
            beacon(u, u == 28 ? 8 : 16);
        }
    }

    /** Mide 40 por 24: la plaza, el vestibulo con su reloj y el anden bajo una cubierta de cristal. */
    private void terminal() {
        ground(Blocks.POLISHED_ANDESITE);
        for (int u = 0; u < width; u++) {
            box(u, -1, 0, u, -1, 4, u % 8 == 0 ? Blocks.SMOOTH_STONE : Blocks.POLISHED_ANDESITE);
        }
        platform(16);
        Block wall = pick(Blocks.BRICKS, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.TERRACOTTA);
        Block trim = Blocks.QUARTZ_BLOCK;
        Block roof = pick(Blocks.DARK_PRISMARINE, Blocks.DEEPSLATE_TILES, Blocks.DARK_PRISMARINE, Blocks.DEEPSLATE_TILES);
        // Las dos alas
        skin(1, 0, 6, 13, 6, 15, (along, y, last) -> along == 0 || along == last || y == 6 || y == 0 ? trim : along % 3 != 0 && y >= 2 && y <= 4 ? GLASS : wall);
        skin(26, 0, 6, 38, 6, 15, (along, y, last) -> along == 0 || along == last || y == 6 || y == 0 ? trim : along % 3 != 0 && y >= 2 && y <= 4 ? GLASS : wall);
        hip(1, 6, 13, 15, 7, roof, 3);
        hip(26, 6, 38, 15, 7, roof, 3);
        // El vestibulo, con un ventanal en arco
        skin(13, 0, 5, 26, 11, 15, (along, y, last) -> {
            double away = Math.abs(along - last / 2.0);
            if (last > 11) {
                return along == 0 || along == last || y == 11 ? trim : away < 4.8 && y >= 3 && Math.hypot(away, Math.max(0, y - 5)) < 4.8 ? along % 3 == 0 ? trim : GLASS : wall;
            }
            return along == 0 || along == last || y == 11 ? trim : wall;
        });
        for (int u : new int[] {16, 19, 22}) {
            box(u, 0, 5, u + 1, 2, 5, Blocks.BLACK_STAINED_GLASS);
        }
        box(14, 3, 3, 25, 3, 4, Blocks.WHITE_CONCRETE);
        box(15, 0, 3, 15, 2, 3, Blocks.QUARTZ_PILLAR);
        box(24, 0, 3, 24, 2, 3, Blocks.QUARTZ_PILLAR);
        gableDeep(13, 5, 26, 15, 12, roof, wall);
        // El reloj, en el pinon
        box(18, 12, 4, 21, 15, 4, trim);
        box(19, 13, 4, 20, 14, 4, Blocks.SEA_LANTERN);
        // La cubierta del anden, en boveda
        for (int u = 2; u < width - 2; u++) {
            boolean rib = u % 6 == 2;
            box(u, 8, 16, u, 8, 17, rib ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_BLUE_STAINED_GLASS);
            box(u, 9, 18, u, 9, 20, rib ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_BLUE_STAINED_GLASS);
            box(u, 8, 21, u, 8, 22, rib ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_BLUE_STAINED_GLASS);
            if (rib) {
                box(u, 1, 20, u, 8, 20, Blocks.GRAY_CONCRETE);
                set(u, 6, 21, Blocks.SEA_LANTERN);
            }
        }
        for (int u = 5; u < width - 5; u += 6) {
            bench(u - 1, 17);
        }
        board(10, 4, 20);
        board(28, 4, 20);
        // La plaza: arboles, setos y farolas
        for (int u : new int[] {5, 33}) {
            box(u - 2, 0, 1, u + 2, 0, 3, Blocks.SMOOTH_QUARTZ);
            planter(u - 1, 0, 2, u + 1, 2);
            tree(u, 2, 4);
        }
        for (int u : new int[] {11, 28}) {
            box(u, 0, 1, u, 3, 1, Blocks.GRAY_CONCRETE);
            set(u, 4, 1, Blocks.SEA_LANTERN);
        }
    }
}
