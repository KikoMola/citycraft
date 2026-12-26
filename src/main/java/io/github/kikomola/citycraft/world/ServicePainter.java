package io.github.kikomola.citycraft.world;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.Landscape;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Los edificios publicos. */
public final class ServicePainter extends Lot {
    /** Donde esta la boca de la chimenea de la incineradora, y su altura. */
    public static final double FLUE_U = 19.5;
    public static final double FLUE_V = 19.5;
    public static final int FLUE = 26;

    private static final Block[] RUBBISH = {Blocks.BROWN_TERRACOTTA, Blocks.ROOTED_DIRT, Blocks.LIGHT_GRAY_CONCRETE_POWDER, Blocks.GRAY_TERRACOTTA, Blocks.CYAN_TERRACOTTA,
            Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.PODZOL, Blocks.GREEN_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.COARSE_DIRT};
    private static final Block[] BALES = {Blocks.BLUE_CONCRETE_POWDER, Blocks.YELLOW_CONCRETE_POWDER, Blocks.GREEN_CONCRETE_POWDER, Blocks.LIGHT_GRAY_CONCRETE_POWDER};

    private ServicePainter(Canvas canvas, Building building) {
        super(canvas, building);
    }

    static void paint(Canvas canvas, Building building, Landscape landscape) {
        ServicePainter painter = new ServicePainter(canvas, building);
        switch (building.kind()) {
            case LANDFILL -> painter.landfill(landscape.stage(building));
            case RECYCLER -> painter.recycler();
            case INCINERATOR -> painter.incinerator();
            case STATION -> painter.station();
            case HEADQUARTERS -> painter.headquarters();
            case PRISON -> painter.prison();
            case CLINIC -> painter.clinic();
            case HEALTH_CENTRE -> painter.healthCentre();
            case HOSPITAL -> painter.hospital();
            case CEMETERY -> painter.cemetery(landscape.stage(building));
            case CREMATORIUM -> painter.crematorium();
            case NURSERY -> painter.nursery();
            case PRIMARY_SCHOOL -> painter.primary();
            case SECONDARY_SCHOOL -> painter.secondary();
            case UNIVERSITY -> painter.university();
            case FIRE_STATION -> painter.fireStation();
            case FIRE_HEADQUARTERS -> painter.fireHeadquarters();
            case PLAYGROUND -> painter.playground();
            case PARK -> painter.park(landscape.water().served().contains(building.key()));
            case SPORTS -> painter.sports();
            default -> throw new IllegalArgumentException(building.kind().id());
        }
    }

    private static int mix(int u, int y, int v) {
        int hash = (u * 73_428_767 ^ y * 91_231_331 ^ v * 19_349_663) * 0x5BD1E995;
        return Math.floorMod(hash >>> 13, 10);
    }

    /** Un solar vallado con montones de basura que crecen segun se llena. Mide 32 por 32. */
    private void landfill(int stage) {
        for (int u = 0; u < width; u++) {
            for (int v = 0; v < depth; v++) {
                set(u, -1, v, mix(u, 0, v) < 8 ? Blocks.COARSE_DIRT : mix(u, 0, v) < 9 ? Blocks.ROOTED_DIRT : Blocks.GRAVEL);
            }
        }
        // El camino de los camiones: entra, y rodea los montones
        box(13, -1, 0, 18, -1, 8, Blocks.GRAY_CONCRETE);
        box(2, -1, 7, 29, -1, 9, Blocks.GRAY_CONCRETE);
        // La valla, abierta en la entrada
        for (int u = 0; u < width; u++) {
            if (u < 13 || u > 18) {
                fence(u, 0);
            }
            fence(u, depth - 1);
        }
        for (int v = 1; v < depth - 1; v++) {
            fence(0, v);
            fence(width - 1, v);
        }
        // La caseta y la bascula
        walls(3, 0, 2, 9, 3, 5, Blocks.WHITE_TERRACOTTA, 4, 2);
        box(2, 4, 1, 10, 4, 6, Blocks.GREEN_TERRACOTTA);
        box(14, -1, 3, 17, -1, 5, Blocks.IRON_BLOCK);
        // Tres montones, que acaban por juntarse
        double grown = 0.45 + 0.55 * stage / 6;
        heap(9, 20, 8.5 * grown, 10 * grown);
        heap(22, 18, 7.5 * grown, 8 * grown);
        heap(20, 25, 8.5 * grown, 12 * grown);
        // Una excavadora
        box(26, 0, 11, 28, 1, 14, Blocks.YELLOW_CONCRETE);
        box(26, 2, 12, 28, 3, 13, Blocks.BLACK_STAINED_GLASS);
        box(25, 0, 10, 29, 0, 10, Blocks.IRON_BLOCK);
    }

    private void fence(int u, int v) {
        set(u, 0, v, Blocks.STONE_BRICKS);
        box(u, 1, v, u, 1, v, (u + v) % 4 == 0 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.GREEN_STAINED_GLASS);
    }

    private void heap(double centerU, double centerV, double radius, double height) {
        for (int u = 1; u < width - 1; u++) {
            for (int v = 10; v < depth - 1; v++) {
                double part = 1 - Math.hypot(u - centerU, v - centerV) / radius;
                int top = (int) Math.round(Math.min(1, part * 1.35) * height + mix(u, 5, v) * 0.08 - 0.4);
                for (int y = 0; y < top; y++) {
                    set(u, y, v, RUBBISH[mix(u, y, v)]);
                }
            }
        }
    }

    /** Una nave verde con placas solares, y las balas de cada color fuera. Mide 24 por 24. */
    private void recycler() {
        box(0, -1, 0, 23, -1, 23, Blocks.LIGHT_GRAY_CONCRETE);
        box(1, -1, 0, 5, -1, 22, Blocks.GRAY_CONCRETE);
        walls(7, 0, 4, 22, 8, 17, Blocks.WHITE_CONCRETE, 9, 3);
        box(7, 6, 4, 22, 8, 4, Blocks.GREEN_CONCRETE);
        box(7, 6, 17, 22, 8, 17, Blocks.GREEN_CONCRETE);
        box(7, 6, 5, 7, 8, 16, Blocks.GREEN_CONCRETE);
        box(22, 6, 5, 22, 8, 16, Blocks.GREEN_CONCRETE);
        for (int gate : new int[] {9, 14}) {
            box(gate, 0, 4, gate + 3, 4, 4, Blocks.LIGHT_GRAY_TERRACOTTA);
        }
        box(7, 9, 4, 22, 9, 17, Blocks.LIME_TERRACOTTA);
        // Placas solares en filas
        for (int v = 6; v <= 15; v += 3) {
            box(9, 10, v, 20, 10, v + 1, Blocks.BLUE_STAINED_GLASS);
            box(9, 9, v, 20, 9, v + 1, Blocks.BLUE_TERRACOTTA);
        }
        // Las oficinas
        walls(17, 0, 1, 22, 4, 4, Blocks.QUARTZ_BLOCK, 5, 5);
        box(17, 5, 1, 22, 5, 3, Blocks.SMOOTH_STONE);
        // Una bala de cada cosa
        for (int i = 0; i < 4; i++) {
            int u = 7 + i * 4;
            box(u, 0, 19, u + 2, 1, 21, BALES[i]);
            box(u, 2, 19, u + 1, 2, 20, BALES[i]);
        }
        tree(2, 21, 3);
        for (int v = 5; v < 19; v++) {
            leaf(0, 0, v, Blocks.AZALEA_LEAVES);
        }
    }

    /** Dos plantas con la franja azul, cochera y bandera. Mide 16 por 16. */
    private void station() {
        box(0, -1, 0, 15, -1, 15, Blocks.SMOOTH_STONE);
        walls(1, 0, 3, 11, 7, 11, Blocks.WHITE_CONCRETE, 4, 2);
        box(1, 3, 3, 11, 3, 3, Blocks.BLUE_CONCRETE);
        box(1, 3, 11, 11, 3, 11, Blocks.BLUE_CONCRETE);
        box(1, 3, 4, 1, 3, 10, Blocks.BLUE_CONCRETE);
        box(5, 0, 3, 7, 2, 3, Blocks.BLUE_STAINED_GLASS);
        box(4, 3, 2, 8, 3, 2, Blocks.BLUE_CONCRETE);
        set(4, 2, 2, Blocks.SEA_LANTERN);
        set(8, 2, 2, Blocks.SEA_LANTERN);
        box(1, 8, 3, 11, 8, 11, Blocks.LIGHT_GRAY_CONCRETE);
        rim(1, 9, 3, 11, 11, Blocks.BLUE_CONCRETE);
        box(3, 9, 6, 5, 10, 8, Blocks.LIGHT_GRAY_CONCRETE);
        box(9, 9, 9, 9, 14, 9, Blocks.IRON_BLOCK);
        // Cochera
        walls(12, 0, 4, 15, 3, 11, Blocks.WHITE_CONCRETE, 4, 7);
        box(13, 0, 4, 14, 2, 4, Blocks.GRAY_CONCRETE);
        box(12, 4, 4, 15, 4, 11, Blocks.BLUE_TERRACOTTA);
        box(12, -1, 0, 15, -1, 3, Blocks.GRAY_CONCRETE);
        flag(2, 1, 7);
        box(1, -1, 13, 14, -1, 15, Blocks.GRASS_BLOCK);
        tree(3, 14, 3);
        tree(12, 14, 3);
    }

    /** Un zocalo ancho y una torre azul con helipuerto. Mide 24 por 24. */
    private void headquarters() {
        box(0, -1, 0, 23, -1, 23, Blocks.SMOOTH_STONE);
        walls(1, 0, 4, 22, 7, 16, Blocks.WHITE_CONCRETE, 4, 2);
        box(1, 3, 4, 22, 3, 4, Blocks.BLUE_CONCRETE);
        box(1, 3, 16, 22, 3, 16, Blocks.BLUE_CONCRETE);
        box(9, 0, 4, 14, 2, 4, Blocks.BLUE_STAINED_GLASS);
        box(8, 3, 2, 15, 3, 3, Blocks.BLUE_CONCRETE);
        box(8, 0, 2, 8, 2, 2, Blocks.QUARTZ_BLOCK);
        box(15, 0, 2, 15, 2, 2, Blocks.QUARTZ_BLOCK);
        box(1, 8, 4, 22, 8, 16, Blocks.LIGHT_GRAY_CONCRETE);
        rim(1, 9, 4, 22, 16, Blocks.SMOOTH_STONE_SLAB);
        for (int y = 9; y < 25; y++) {
            boolean slab = y % 4 == 0;
            for (int u = 5; u <= 18; u++) {
                for (int v = 5; v <= 15; v++) {
                    boolean edge = u == 5 || u == 18 || v == 5 || v == 15;
                    boolean corner = (u == 5 || u == 18) && (v == 5 || v == 15);
                    if (edge) {
                        set(u, y, v, slab || corner ? Blocks.WHITE_CONCRETE : Blocks.BLUE_STAINED_GLASS);
                    } else if (u == 6 || u == 17 || v == 6 || v == 14 || slab) {
                        set(u, y, v, Blocks.LIGHT_BLUE_TERRACOTTA);
                    }
                }
            }
        }
        // El helipuerto
        box(5, 25, 5, 18, 25, 15, Blocks.GRAY_CONCRETE);
        for (int v = 7; v <= 13; v++) {
            set(10, 25, v, Blocks.WHITE_CONCRETE);
            set(13, 25, v, Blocks.WHITE_CONCRETE);
        }
        box(11, 25, 10, 12, 25, 10, Blocks.WHITE_CONCRETE);
        for (int u : new int[] {5, 18}) {
            for (int v : new int[] {5, 15}) {
                set(u, 26, v, Blocks.SEA_LANTERN);
            }
        }
        flag(3, 1, 9);
        flag(20, 1, 9);
        // El patio de los coches
        box(1, -1, 18, 22, -1, 22, Blocks.GRAY_CONCRETE);
        for (int u = 2; u <= 22; u += 4) {
            box(u, -1, 20, u, -1, 22, Blocks.WHITE_CONCRETE);
        }
    }

    /** Muro con torres en las esquinas, tres galerias y dos patios. Mide 40 por 32. */
    private void prison() {
        box(0, -1, 0, 39, -1, 31, Blocks.LIGHT_GRAY_CONCRETE_POWDER);
        for (int u = 0; u < 40; u++) {
            wall(u, 0);
            wall(u, 31);
        }
        for (int v = 1; v < 31; v++) {
            wall(0, v);
            wall(39, v);
        }
        for (int u : new int[] {0, 36}) {
            for (int v : new int[] {0, 28}) {
                box(u, 0, v, u + 3, 8, v + 3, Blocks.STONE_BRICKS);
                walls(u, 9, v, u + 3, 11, v + 3, Blocks.SMOOTH_STONE, 3, 5);
                box(u, 12, v, u + 3, 12, v + 3, Blocks.DEEPSLATE_TILES);
            }
        }
        // La entrada
        box(17, 0, 0, 22, 6, 0, Blocks.SMOOTH_STONE);
        box(18, 0, 0, 21, 4, 0, Blocks.IRON_BLOCK);
        box(18, -1, 0, 21, -1, 4, Blocks.GRAY_CONCRETE);
        // Las galerias: una al frente y dos hacia el fondo
        walls(5, 0, 5, 34, 8, 10, Blocks.LIGHT_GRAY_CONCRETE, 3, 1);
        box(5, 9, 5, 34, 9, 10, Blocks.GRAY_CONCRETE);
        for (int u : new int[] {7, 27}) {
            walls(u, 0, 11, u + 5, 11, 27, Blocks.LIGHT_GRAY_CONCRETE, 3, 1);
            box(u, 12, 11, u + 5, 12, 27, Blocks.GRAY_CONCRETE);
            box(u + 2, 13, 13, u + 3, 13, 25, Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
        // El patio, con su pista
        box(15, -1, 13, 24, -1, 27, Blocks.RED_TERRACOTTA);
        for (int v : new int[] {13, 20, 27}) {
            box(15, -1, v, 24, -1, v, Blocks.WHITE_CONCRETE);
        }
        box(15, -1, 13, 15, -1, 27, Blocks.WHITE_CONCRETE);
        box(24, -1, 13, 24, -1, 27, Blocks.WHITE_CONCRETE);
    }

    /** Una cruz azul en la fachada, de cinco por cinco. */
    private void cross(int u, int y, int v) {
        box(u, y, v, u + 4, y + 4, v, Blocks.WHITE_CONCRETE);
        box(u + 1, y + 2, v, u + 3, y + 2, v, Blocks.BLUE_CONCRETE);
        box(u + 2, y + 1, v, u + 2, y + 3, v, Blocks.BLUE_CONCRETE);
    }

    /** Una planta baja con jardin. Mide 16 por 16. */
    private void clinic() {
        box(0, -1, 0, 15, -1, 15, Blocks.GRASS_BLOCK);
        box(6, -1, 0, 9, -1, 2, Blocks.SMOOTH_STONE);
        walls(1, 0, 3, 14, 4, 11, Blocks.WHITE_CONCRETE, 5, 2);
        box(6, 0, 3, 9, 2, 3, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(1, 4, 3, 14, 4, 3, Blocks.LIGHT_BLUE_CONCRETE);
        box(1, 4, 11, 14, 4, 11, Blocks.LIGHT_BLUE_CONCRETE);
        box(1, 4, 4, 1, 4, 10, Blocks.LIGHT_BLUE_CONCRETE);
        box(14, 4, 4, 14, 4, 10, Blocks.LIGHT_BLUE_CONCRETE);
        box(5, 3, 1, 10, 3, 2, Blocks.SMOOTH_STONE_SLAB);
        box(1, 5, 3, 14, 5, 11, Blocks.LIGHT_GRAY_CONCRETE);
        cross(5, 5, 3);
        box(10, 6, 8, 12, 6, 9, Blocks.IRON_BLOCK);
        tree(3, 14, 3);
        tree(12, 14, 3);
        for (int u = 0; u < 16; u++) {
            if (u < 5 || u > 10) {
                leaf(u, 0, 0, Blocks.AZALEA_LEAVES);
            }
        }
    }

    /** Dos plantas y la entrada de ambulancias. Mide 24 por 16. */
    private void healthCentre() {
        box(0, -1, 0, 23, -1, 15, Blocks.SMOOTH_STONE);
        walls(1, 0, 3, 22, 7, 12, Blocks.WHITE_CONCRETE, 4, 2);
        box(1, 3, 3, 22, 3, 3, Blocks.LIGHT_BLUE_CONCRETE);
        box(1, 3, 12, 22, 3, 12, Blocks.LIGHT_BLUE_CONCRETE);
        box(9, 0, 3, 14, 2, 3, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(8, 3, 1, 15, 3, 2, Blocks.LIGHT_BLUE_CONCRETE);
        box(1, 8, 3, 22, 8, 12, Blocks.LIGHT_GRAY_CONCRETE);
        rim(1, 9, 3, 22, 12, Blocks.SMOOTH_STONE_SLAB);
        cross(10, 8, 3);
        box(17, -1, 0, 21, -1, 2, Blocks.GRAY_CONCRETE);
        box(17, 0, 3, 20, 2, 3, Blocks.RED_CONCRETE);
        box(4, 9, 8, 7, 10, 10, Blocks.IRON_BLOCK);
        box(1, -1, 14, 22, -1, 15, Blocks.GRASS_BLOCK);
        tree(4, 14, 3);
        tree(19, 14, 3);
    }

    /** Un zocalo con urgencias y dos torres, la mas alta con helipuerto. Mide 32 por 24. */
    private void hospital() {
        box(0, -1, 0, 31, -1, 23, Blocks.SMOOTH_STONE);
        walls(1, 0, 5, 30, 7, 18, Blocks.WHITE_CONCRETE, 4, 3);
        box(1, 8, 5, 30, 8, 18, Blocks.LIGHT_GRAY_CONCRETE);
        rim(1, 9, 5, 30, 18, Blocks.SMOOTH_STONE_SLAB);
        ward(3, 6, 13, 17, 28);
        ward(18, 6, 28, 17, 20);
        cross(6, 23, 6);
        cross(21, 15, 6);
        // El helipuerto
        box(3, 29, 6, 13, 29, 17, Blocks.GREEN_CONCRETE);
        for (int v = 9; v <= 14; v++) {
            set(6, 29, v, Blocks.WHITE_CONCRETE);
            set(10, 29, v, Blocks.WHITE_CONCRETE);
        }
        box(7, 29, 11, 9, 29, 12, Blocks.WHITE_CONCRETE);
        box(20, 21, 9, 25, 22, 14, Blocks.LIGHT_GRAY_CONCRETE);
        // Entrada y urgencias
        box(12, 0, 5, 17, 3, 5, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(11, 4, 2, 18, 4, 4, Blocks.WHITE_CONCRETE);
        box(11, 0, 2, 11, 3, 2, Blocks.QUARTZ_PILLAR);
        box(18, 0, 2, 18, 3, 2, Blocks.QUARTZ_PILLAR);
        box(22, -1, 0, 29, -1, 4, Blocks.GRAY_CONCRETE);
        box(22, 4, 2, 29, 4, 4, Blocks.RED_CONCRETE);
        box(23, 0, 5, 28, 2, 5, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(1, -1, 20, 30, -1, 23, Blocks.GRASS_BLOCK);
        for (int u = 4; u < 30; u += 7) {
            tree(u, 21, 4);
        }
    }

    /** Una torre de habitaciones con franjas celestes. */
    private void ward(int u0, int v0, int u1, int v1, int top) {
        for (int y = 9; y <= top; y++) {
            boolean slab = y % 4 == 0;
            for (int u = u0; u <= u1; u++) {
                for (int v = v0; v <= v1; v++) {
                    if (u == u0 || u == u1 || v == v0 || v == v1) {
                        boolean corner = (u == u0 || u == u1) && (v == v0 || v == v1);
                        boolean window = !corner && !slab && y % 4 != 1 && (u + v) % 3 != 0;
                        set(u, y, v, window ? Blocks.LIGHT_BLUE_STAINED_GLASS : slab ? Blocks.LIGHT_BLUE_CONCRETE : Blocks.WHITE_CONCRETE);
                    } else if (slab || u == u0 + 1 || u == u1 - 1 || v == v0 + 1 || v == v1 - 1) {
                        set(u, y, v, Blocks.GRAY_TERRACOTTA);
                    }
                }
            }
        }
        box(u0, top + 1, v0, u1, top + 1, v1, Blocks.LIGHT_GRAY_CONCRETE);
        if (top < 28) {
            rim(u0, top + 2, v0, u1, v1, Blocks.SMOOTH_STONE_SLAB);
        }
    }

    /** Un prado con cipreses y una capilla, que se va llenando de lapidas. Mide 32 por 24. */
    private void cemetery(int stage) {
        box(0, -1, 0, 31, -1, 23, Blocks.GRASS_BLOCK);
        box(15, -1, 0, 17, -1, 15, Blocks.GRAVEL);
        box(2, -1, 7, 29, -1, 8, Blocks.GRAVEL);
        for (int u = 0; u < width; u++) {
            if (u < 14 || u > 18) {
                hedge(u, 0);
            }
            hedge(u, depth - 1);
        }
        for (int v = 1; v < depth - 1; v++) {
            hedge(0, v);
            hedge(width - 1, v);
        }
        for (int u : new int[] {14, 18}) {
            box(u, 0, 0, u, 3, 0, Blocks.STONE_BRICKS);
            set(u, 4, 0, Blocks.SEA_LANTERN);
        }
        // La capilla
        walls(13, 0, 15, 19, 5, 21, Blocks.SMOOTH_STONE, 6, 2);
        box(15, 0, 15, 17, 2, 15, Blocks.DARK_OAK_PLANKS);
        for (int step = 0; step < 4; step++) {
            box(13 + step, 6 + step, 14, 19 - step, 6 + step, 21, Blocks.DEEPSLATE_TILES);
        }
        box(16, 10, 15, 16, 13, 15, Blocks.QUARTZ_BLOCK);
        box(15, 12, 15, 17, 12, 15, Blocks.QUARTZ_BLOCK);
        // Las lapidas, en filas: tantas como la parte que va llena
        int graves = 0;
        int most = stage == 0 ? 3 : stage * 13;
        for (int v : new int[] {5, 10, 13, 16, 19, 3}) {
            for (int u = 3; u <= 28; u += 2) {
                if ((u < 12 || u > 20) && graves < most) {
                    set(u, 0, v, mix(u, 0, v) < 5 ? Blocks.STONE_BRICK_WALL : Blocks.POLISHED_ANDESITE);
                    set(u, -1, v - 1, Blocks.PODZOL);
                    graves++;
                }
            }
        }
        for (int u : new int[] {12, 20}) {
            for (int v : new int[] {4, 11}) {
                cypress(u, v);
            }
        }
    }

    private void hedge(int u, int v) {
        leaf(u, 0, v, Blocks.AZALEA_LEAVES);
        leaf(u, 1, v, Blocks.AZALEA_LEAVES);
    }

    private void cypress(int u, int v) {
        box(u, 0, v, u, 5, v, Blocks.SPRUCE_LOG);
        for (int y = 1; y <= 7; y++) {
            leaf(u, y, v, Blocks.SPRUCE_LEAVES);
            if (y < 6) {
                leaf(u - 1, y, v, Blocks.SPRUCE_LEAVES);
                leaf(u + 1, y, v, Blocks.SPRUCE_LEAVES);
                leaf(u, y, v - 1, Blocks.SPRUCE_LEAVES);
                leaf(u, y, v + 1, Blocks.SPRUCE_LEAVES);
            }
        }
    }

    /** Una sala baja de piedra clara con su chimenea y un jardin. Mide 16 por 16. */
    private void crematorium() {
        box(0, -1, 0, 15, -1, 15, Blocks.GRASS_BLOCK);
        box(6, -1, 0, 9, -1, 2, Blocks.SMOOTH_STONE);
        walls(2, 0, 3, 13, 4, 11, Blocks.SMOOTH_SANDSTONE, 5, 3);
        box(6, 0, 3, 9, 3, 3, Blocks.DARK_OAK_PLANKS);
        for (int u : new int[] {4, 7, 8, 11}) {
            box(u, 0, 2, u, 4, 2, Blocks.QUARTZ_PILLAR);
        }
        box(7, 0, 2, 8, 4, 2, Blocks.AIR);
        box(2, 5, 1, 13, 5, 11, Blocks.SMOOTH_STONE);
        box(4, 6, 4, 11, 6, 9, Blocks.BROWN_TERRACOTTA);
        box(11, 0, 10, 12, 11, 11, Blocks.LIGHT_GRAY_CONCRETE);
        box(11, 11, 10, 12, 11, 11, Blocks.GRAY_CONCRETE);
        cypress(2, 13);
        cypress(7, 13);
        cypress(13, 13);
    }

    /** Una casita de colores con arenero y juegos. Mide 16 por 16. */
    private void nursery() {
        Block[] colors = {Blocks.YELLOW_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.LIME_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE};
        box(0, -1, 0, 15, -1, 15, Blocks.GRASS_BLOCK);
        box(6, -1, 0, 9, -1, 2, Blocks.SMOOTH_STONE);
        walls(1, 0, 3, 14, 4, 9, Blocks.WHITE_CONCRETE, 5, 2);
        for (int i = 0; i < 4; i++) {
            int from = 1 + i * 7 / 2;
            box(from, 5, 3, i == 3 ? 14 : from + 3, 5, 9, colors[i]);
            box(from, 0, 3, from, 4, 3, colors[i]);
        }
        box(7, 0, 3, 8, 2, 3, Blocks.OAK_PLANKS);
        // El arenero, el tobogan y los cubos
        box(1, -1, 11, 5, -1, 14, Blocks.SAND);
        rim(1, 0, 11, 5, 14, Blocks.OAK_SLAB);
        box(8, 0, 13, 8, 2, 13, Blocks.RED_CONCRETE);
        set(9, 1, 13, Blocks.YELLOW_CONCRETE);
        set(10, 0, 13, Blocks.YELLOW_CONCRETE);
        set(12, 0, 11, Blocks.LIGHT_BLUE_WOOL);
        set(13, 0, 11, Blocks.LIME_WOOL);
        set(13, 1, 11, Blocks.RED_WOOL);
        low(0, 10, 0, 15);
        low(15, 10, 15, 15);
        low(0, 15, 15, 15);
        tree(13, 13, 3);
    }

    /** Dos plantas de ladrillo y un patio con su pista. Mide 24 por 16. */
    private void primary() {
        box(0, -1, 0, 23, -1, 15, Blocks.SMOOTH_STONE);
        walls(1, 0, 2, 22, 7, 8, Blocks.BRICKS, 4, 2);
        box(1, 3, 2, 22, 3, 2, Blocks.SMOOTH_SANDSTONE);
        box(9, 0, 1, 14, 9, 2, Blocks.SMOOTH_SANDSTONE);
        box(11, 0, 1, 12, 2, 1, Blocks.DARK_OAK_PLANKS);
        box(11, 5, 1, 12, 6, 1, Blocks.LIGHT_BLUE_STAINED_GLASS);
        box(1, 8, 2, 22, 8, 8, Blocks.DEEPSLATE_TILES);
        box(2, 9, 4, 21, 9, 6, Blocks.DEEPSLATE_TILES);
        court(3, 10, 14, 14, Blocks.GREEN_CONCRETE);
        low(0, 15, 23, 15);
        low(0, 9, 0, 14);
        low(23, 9, 23, 14);
        tree(18, 12, 3);
        tree(21, 12, 4);
        flag(5, 0, 8);
    }

    /** Una pista con sus lineas y dos canastas o porterias. */
    private void court(int u0, int v0, int u1, int v1, Block ground) {
        box(u0, -1, v0, u1, -1, v1, ground);
        rim(u0, -1, v0, u1, v1, Blocks.WHITE_CONCRETE);
        box((u0 + u1) / 2, -1, v0, (u0 + u1) / 2, -1, v1, Blocks.WHITE_CONCRETE);
        int middle = (v0 + v1) / 2;
        for (int u : new int[] {u0, u1}) {
            box(u, 0, middle - 1, u, 1, middle - 1, Blocks.IRON_BLOCK);
            box(u, 0, middle + 1, u, 1, middle + 1, Blocks.IRON_BLOCK);
            box(u, 2, middle - 1, u, 2, middle + 1, Blocks.IRON_BLOCK);
        }
    }

    /** Tres plantas en ele y dos pistas. Mide 24 por 24. */
    private void secondary() {
        box(0, -1, 0, 23, -1, 23, Blocks.SMOOTH_STONE);
        walls(1, 0, 2, 22, 11, 9, Blocks.SMOOTH_SANDSTONE, 4, 3);
        walls(1, 0, 10, 7, 7, 21, Blocks.SMOOTH_SANDSTONE, 4, 3);
        for (int y = 3; y <= 11; y += 4) {
            box(1, y, 2, 22, y, 2, Blocks.CYAN_TERRACOTTA);
        }
        box(1, 12, 2, 22, 12, 9, Blocks.LIGHT_GRAY_CONCRETE);
        rim(1, 13, 2, 22, 9, Blocks.CYAN_TERRACOTTA);
        box(1, 8, 10, 7, 8, 21, Blocks.LIGHT_GRAY_CONCRETE);
        rim(1, 9, 10, 7, 21, Blocks.CYAN_TERRACOTTA);
        box(10, 0, 2, 13, 2, 2, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(9, 3, 1, 14, 3, 1, Blocks.CYAN_CONCRETE);
        box(4, 13, 4, 7, 14, 7, Blocks.LIGHT_GRAY_CONCRETE);
        box(15, 13, 5, 19, 13, 6, Blocks.BLUE_STAINED_GLASS);
        court(10, 11, 21, 15, Blocks.RED_TERRACOTTA);
        court(10, 17, 21, 21, Blocks.GREEN_CONCRETE);
        low(0, 23, 23, 23);
        flag(18, 0, 9);
    }

    /** Un patio con jardin entre tres alas, y la torre del reloj sobre la entrada. Mide 40 por 32. */
    private void university() {
        box(0, -1, 0, 39, -1, 31, Blocks.GRASS_BLOCK);
        box(17, -1, 0, 22, -1, 31, Blocks.SMOOTH_STONE);
        box(10, -1, 19, 29, -1, 21, Blocks.SMOOTH_STONE);
        walls(2, 0, 5, 37, 11, 11, Blocks.SMOOTH_SANDSTONE, 4, 2);
        gable(2, 12, 5, 37, 11, true);
        for (int u : new int[] {2, 31}) {
            walls(u, 0, 12, u + 6, 9, 28, Blocks.SMOOTH_SANDSTONE, 5, 2);
            gable(u, 10, 12, u + 6, 28, false);
        }
        // La entrada con columnas y la torre
        box(16, 0, 4, 23, 8, 5, Blocks.CUT_SANDSTONE);
        box(18, 0, 3, 21, 5, 4, Blocks.AIR);
        box(18, 0, 5, 21, 4, 5, Blocks.DARK_OAK_PLANKS);
        for (int u : new int[] {15, 17, 22, 24}) {
            box(u, 0, 3, u, 8, 3, Blocks.QUARTZ_PILLAR);
        }
        box(15, 9, 3, 24, 9, 5, Blocks.QUARTZ_BLOCK);
        for (int y = 10; y <= 24; y++) {
            box(17, y, 5, 22, y, 10, y % 5 == 4 ? Blocks.QUARTZ_BLOCK : Blocks.SMOOTH_SANDSTONE);
        }
        for (int v : new int[] {5, 10}) {
            box(18, 20, v, 21, 23, v, Blocks.WHITE_CONCRETE);
            box(19, 21, v, 19, 23, v, Blocks.BLACK_CONCRETE);
            set(20, 21, v, Blocks.BLACK_CONCRETE);
        }
        for (int step = 0; step < 3; step++) {
            box(17 + step, 25 + step * 2, 5 + step, 22 - step, 26 + step * 2, 10 - step, Blocks.OXIDIZED_CUT_COPPER);
        }
        // El claustro: una fuente seca de piedra y arboles
        round(19.5, 0, 20, 2.6, 0, Blocks.SMOOTH_STONE);
        round(19.5, 1, 20, 0.8, 2, Blocks.QUARTZ_BLOCK);
        for (int u : new int[] {12, 15, 24, 27}) {
            tree(u, 15, 4);
            tree(u, 25, 4);
        }
        low(9, 31, 16, 31);
        low(23, 31, 30, 31);
        low(0, 0, 14, 0);
        low(25, 0, 39, 0);
    }

    /** Un tejado a dos aguas de teja. @param along si la cumbrera va a lo largo de la calle */
    private void gable(int u0, int y, int v0, int u1, int v1, boolean along) {
        int steps = (along ? v1 - v0 : u1 - u0) / 2;
        for (int step = 0; step <= steps; step++) {
            if (along) {
                box(u0, y + step, v0 + step, u1, y + step, v1 - step, Blocks.RED_TERRACOTTA);
            } else {
                box(u0 + step, y + step, v0, u1 - step, y + step, v1, Blocks.RED_TERRACOTTA);
            }
        }
    }

    /** Cocheras de puertas blancas y la torre de las mangueras. Mide 16 por 16. */
    private void fireStation() {
        box(0, -1, 0, 15, -1, 15, Blocks.SMOOTH_STONE);
        box(1, -1, 0, 10, -1, 3, Blocks.GRAY_CONCRETE);
        walls(1, 0, 4, 14, 6, 12, Blocks.BRICKS, 7, 3);
        for (int gate : new int[] {2, 7}) {
            box(gate - 1, 0, 4, gate + 4, 4, 4, Blocks.SMOOTH_SANDSTONE);
            box(gate, 0, 4, gate + 3, 3, 4, Blocks.WHITE_CONCRETE);
            box(gate, 2, 4, gate + 3, 2, 4, Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
        box(13, 0, 4, 13, 1, 4, Blocks.DARK_OAK_PLANKS);
        box(1, 7, 4, 14, 7, 12, Blocks.RED_CONCRETE);
        box(2, 7, 5, 13, 7, 11, Blocks.LIGHT_GRAY_CONCRETE);
        walls(11, 7, 9, 14, 13, 12, Blocks.BRICKS, 4, 2);
        box(11, 14, 9, 14, 14, 12, Blocks.RED_CONCRETE);
        flag(12, 1, 8);
        box(1, -1, 14, 14, -1, 15, Blocks.GRASS_BLOCK);
        tree(4, 14, 3);
    }

    /** Cuatro cocheras, oficinas encima, una torre alta y el patio de practicas. Mide 24 por 24. */
    private void fireHeadquarters() {
        box(0, -1, 0, 23, -1, 23, Blocks.SMOOTH_STONE);
        box(1, -1, 0, 18, -1, 4, Blocks.GRAY_CONCRETE);
        walls(1, 0, 5, 22, 8, 15, Blocks.BRICKS, 5, 2);
        for (int i = 0; i < 4; i++) {
            int gate = 2 + i * 4;
            box(gate, 0, 5, gate + 2, 3, 5, Blocks.WHITE_CONCRETE);
            box(gate, 2, 5, gate + 2, 2, 5, Blocks.LIGHT_BLUE_STAINED_GLASS);
            box(gate + 3, 0, 5, gate + 3, 4, 5, Blocks.SMOOTH_SANDSTONE);
        }
        box(1, 4, 5, 22, 4, 5, Blocks.RED_CONCRETE);
        box(19, 0, 5, 20, 2, 5, Blocks.LIGHT_GRAY_STAINED_GLASS);
        box(1, 9, 5, 22, 9, 15, Blocks.LIGHT_GRAY_CONCRETE);
        rim(1, 10, 5, 22, 15, Blocks.RED_CONCRETE);
        walls(17, 9, 10, 21, 22, 14, Blocks.BRICKS, 4, 2);
        box(16, 23, 9, 22, 23, 15, Blocks.RED_CONCRETE);
        box(19, 24, 12, 19, 28, 12, Blocks.IRON_BLOCK);
        // El patio: una torre quemada para practicar y conos
        box(1, -1, 17, 22, -1, 22, Blocks.GRAY_CONCRETE);
        walls(3, 0, 18, 6, 7, 21, Blocks.STONE_BRICKS, 4, 1);
        box(3, 8, 18, 6, 8, 21, Blocks.COAL_BLOCK);
        for (int u = 10; u <= 20; u += 3) {
            set(u, 0, 20, Blocks.ORANGE_CONCRETE);
        }
        flag(21, 1, 9);
    }

    /** Suelo de colores, tobogan, columpios y arenero. Mide 16 por 16. */
    private void playground() {
        box(0, -1, 0, 15, -1, 15, Blocks.GRASS_BLOCK);
        box(2, -1, 2, 13, -1, 13, Blocks.ORANGE_TERRACOTTA);
        box(3, -1, 8, 7, -1, 12, Blocks.LIGHT_BLUE_CONCRETE);
        box(6, -1, 0, 9, -1, 2, Blocks.SMOOTH_STONE);
        // Una torre con dos toboganes
        box(4, 0, 3, 6, 2, 5, Blocks.AIR);
        for (int u : new int[] {4, 6}) {
            for (int v : new int[] {3, 5}) {
                box(u, 0, v, u, 4, v, Blocks.STRIPPED_SPRUCE_WOOD);
            }
        }
        box(4, 2, 3, 6, 2, 5, Blocks.OAK_PLANKS);
        box(4, 5, 3, 6, 5, 5, Blocks.RED_CONCRETE);
        set(5, 6, 4, Blocks.RED_CONCRETE);
        for (int step = 0; step < 3; step++) {
            set(7 + step, 2 - step, 4, Blocks.YELLOW_CONCRETE);
        }
        // Columpios
        for (int u : new int[] {9, 13}) {
            box(u, 0, 9, u, 3, 9, Blocks.IRON_BLOCK);
        }
        box(9, 4, 9, 13, 4, 9, Blocks.IRON_BLOCK);
        for (int u : new int[] {10, 12}) {
            set(u, 1, 9, Blocks.LIME_CONCRETE);
            box(u, 2, 9, u, 3, 9, Blocks.IRON_BARS);
        }
        // Arenero
        box(3, -1, 9, 6, -1, 12, Blocks.SAND);
        rim(3, 0, 9, 6, 12, Blocks.OAK_SLAB);
        set(4, 0, 10, Blocks.PURPLE_WOOL);
        low(0, 1, 0, 15);
        low(15, 1, 15, 15);
        low(1, 15, 14, 15);
        low(0, 0, 4, 0);
        low(11, 0, 15, 0);
        tree(12, 13, 3);
    }

    /** Un parque con su estanque, un templete, caminos y arboles. Mide 32 por 32. */
    private void park(boolean running) {
        box(0, -1, 0, 31, -1, 31, Blocks.GRASS_BLOCK);
        box(15, -1, 0, 16, -1, 31, Blocks.GRAVEL);
        box(0, -1, 15, 31, -1, 16, Blocks.GRAVEL);
        for (int u = 0; u < width; u++) {
            for (int v = 0; v < depth; v++) {
                double away = Math.hypot(u - 15.5, v - 15.5);
                if (away < 8.5 && away > 6.4) {
                    set(u, -1, v, Blocks.GRAVEL);
                } else if (away <= 6.4) {
                    set(u, -1, v, away > 5.2 ? Blocks.STONE_BRICKS : running ? Blocks.WATER : Blocks.CRACKED_STONE_BRICKS);
                    if (away <= 5.2) {
                        set(u, -2, v, Blocks.PRISMARINE_BRICKS);
                    }
                }
            }
        }
        round(15.5, -1, 15.5, 1.2, 1, Blocks.QUARTZ_BLOCK);
        // El templete
        round(25, -1, 7, 3.6, -1, Blocks.SMOOTH_STONE);
        for (int u : new int[] {23, 27}) {
            for (int v : new int[] {5, 9}) {
                box(u, 0, v, u, 3, v, Blocks.QUARTZ_PILLAR);
            }
        }
        round(25, 4, 7, 3.6, 4, Blocks.OXIDIZED_CUT_COPPER);
        round(25, 5, 7, 2.2, 5, Blocks.OXIDIZED_CUT_COPPER);
        set(25, 6, 7, Blocks.OXIDIZED_CUT_COPPER);
        // Flores en franjas
        for (int u = 4; u <= 11; u++) {
            leaf(u, 0, 5, Blocks.FLOWERING_AZALEA_LEAVES);
            leaf(u, 0, 26, Blocks.FLOWERING_AZALEA_LEAVES);
        }
        for (int[] at : new int[][] {{4, 9}, {9, 11}, {4, 21}, {9, 23}, {22, 22}, {27, 20}, {24, 27}, {28, 27}, {11, 28}, {20, 3}, {28, 13}, {3, 2}, {11, 2}, {20, 28}}) {
            tree(at[0], at[1], 3 + mix(at[0], 1, at[1]) % 3);
        }
        // Bancos
        for (int v : new int[] {10, 21}) {
            box(13, 0, v, 13, 0, v + 1, Blocks.SPRUCE_SLAB);
            box(18, 0, v, 18, 0, v + 1, Blocks.SPRUCE_SLAB);
        }
        for (int u = 0; u < width; u++) {
            if (u < 14 || u > 17) {
                leaf(u, 0, 0, Blocks.AZALEA_LEAVES);
                leaf(u, 0, 31, Blocks.AZALEA_LEAVES);
            }
            if (u < 14 || u > 17) {
                leaf(0, 0, u, Blocks.AZALEA_LEAVES);
                leaf(31, 0, u, Blocks.AZALEA_LEAVES);
            }
        }
    }

    /** Un campo con su pista de atletismo, grada y focos. Mide 32 por 24. */
    private void sports() {
        box(0, -1, 0, 31, -1, 23, Blocks.SMOOTH_STONE);
        box(2, -1, 6, 29, -1, 22, Blocks.RED_TERRACOTTA);
        rim(3, -1, 7, 28, 21, Blocks.WHITE_CONCRETE);
        for (int u = 5; u <= 26; u++) {
            box(u, -1, 9, u, -1, 19, (u - 5) / 3 % 2 == 0 ? Blocks.GREEN_CONCRETE : Blocks.LIME_TERRACOTTA);
        }
        rim(5, -1, 9, 26, 19, Blocks.WHITE_CONCRETE);
        box(15, -1, 9, 15, -1, 19, Blocks.WHITE_CONCRETE);
        for (int u : new int[] {5, 26}) {
            box(u, 0, 12, u, 2, 12, Blocks.WHITE_CONCRETE);
            box(u, 0, 16, u, 2, 16, Blocks.WHITE_CONCRETE);
            box(u, 2, 13, u, 2, 15, Blocks.WHITE_CONCRETE);
        }
        // La grada, con asientos de colores y techo
        for (int row = 0; row < 4; row++) {
            box(5, 0, 4 - row, 26, row, 4 - row, Blocks.LIGHT_GRAY_CONCRETE);
            for (int u = 5; u <= 26; u++) {
                set(u, row, 4 - row, u / 4 % 2 == 0 ? Blocks.BLUE_CONCRETE : Blocks.LIGHT_BLUE_CONCRETE);
            }
        }
        for (int u : new int[] {5, 12, 19, 26}) {
            box(u, 0, 0, u, 7, 0, Blocks.IRON_BLOCK);
        }
        box(4, 8, 0, 27, 8, 4, Blocks.WHITE_CONCRETE);
        // Focos
        for (int u : new int[] {1, 30}) {
            for (int v : new int[] {6, 22}) {
                box(u, 0, v, u, 10, v, Blocks.IRON_BARS);
                box(u, 11, v, u, 12, v, Blocks.SEA_LANTERN);
            }
        }
    }

    private void wall(int u, int v) {
        box(u, 0, v, u, 5, v, Blocks.STONE_BRICKS);
        set(u, 6, v, (u + v) % 2 == 0 ? Blocks.IRON_BLOCK : Blocks.STONE_BRICKS);
    }

    /** Un mastil con su bandera. */
    private void flag(int u, int v, int height) {
        box(u, 0, v, u, height, v, Blocks.QUARTZ_PILLAR);
        box(u + 1, height - 1, v, u + 2, height, v, Blocks.BLUE_WOOL);
    }

    /** El foso donde descargan los camiones, la nave de los hornos y la chimenea. Mide 24 por 24. */
    private void incinerator() {
        box(0, -1, 0, 23, -1, 23, Blocks.GRAY_CONCRETE);
        // Foso
        walls(2, 0, 3, 12, 6, 9, Blocks.LIGHT_GRAY_CONCRETE, 7, 11);
        for (int gate : new int[] {3, 8}) {
            box(gate, 0, 3, gate + 3, 3, 3, Blocks.BLACK_CONCRETE);
            box(gate, 4, 3, gate + 3, 4, 3, Blocks.YELLOW_CONCRETE);
        }
        box(2, 7, 3, 12, 7, 9, Blocks.GRAY_TERRACOTTA);
        // Hornos
        walls(4, 0, 10, 16, 13, 21, Blocks.IRON_BLOCK, 7, 2);
        box(4, 13, 10, 16, 13, 21, Blocks.ORANGE_TERRACOTTA);
        box(4, 14, 10, 16, 14, 21, Blocks.LIGHT_GRAY_CONCRETE);
        for (int u = 6; u <= 14; u += 4) {
            box(u, 15, 12, u + 1, 15, 19, Blocks.GRAY_CONCRETE);
        }
        // Chimenea, con las franjas de aviso arriba
        for (int y = 0; y < FLUE; y++) {
            Block block = y < FLUE - 6 ? Blocks.LIGHT_GRAY_CONCRETE : y / 2 % 2 == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE;
            box(18, y, 18, 21, y, 21, block);
            box(19, y, 19, 20, y, 20, Blocks.BLACK_CONCRETE);
        }
        box(17, 8, 19, 17, 9, 20, Blocks.LIGHT_GRAY_CONCRETE);
        // Transformador y contenedores
        box(18, 0, 10, 21, 2, 13, Blocks.IRON_BLOCK);
        for (int u = 18; u <= 20; u += 2) {
            box(u, 3, 11, u, 4, 11, Blocks.WAXED_COPPER_BLOCK);
        }
        box(16, 0, 3, 18, 1, 7, Blocks.GREEN_CONCRETE);
        box(20, 0, 3, 22, 1, 7, Blocks.GREEN_CONCRETE);
    }
}
