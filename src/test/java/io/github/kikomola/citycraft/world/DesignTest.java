package io.github.kikomola.citycraft.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.Feat;
import io.github.kikomola.citycraft.core.Good;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Service;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.core.Zone;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Los dibujos de los edificios que crecen: todas las formas, en todos los niveles. */
class DesignTest {
    private static final int GROUND = 70;
    /** Lo mas que mide un edificio: por encima se saldria del mundo si esta en un alto. */
    private static final int TALLEST = 96;

    /** Un papel en el que se apunta todo, y lo que se sale. */
    private static final class Paper extends Canvas {
        final Building building;
        final Map<Integer, BlockState> blocks = new HashMap<>();
        int outside;
        int top;

        Paper(Building building) {
            super(ChunkPos.ZERO);
            this.building = building;
        }

        @Override
        boolean contains(int x, int z) {
            if (building.covers(Math.floorDiv(x, Grid.CELL), Math.floorDiv(z, Grid.CELL))) {
                return true;
            }
            outside++;
            return false;
        }

        private int at(int x, int y, int z) {
            return ((x - building.x() * Grid.CELL) * 128 + z - building.z() * Grid.CELL) * HEIGHT + y;
        }

        @Override
        BlockState read(int x, int y, int z) {
            return blocks.getOrDefault(at(x, y, z), Blocks.AIR.defaultBlockState());
        }

        @Override
        void write(int x, int y, int z, BlockState state) {
            assertTrue(y >= building.level() - 1, "por debajo del suelo");
            if (state.isAir()) {
                blocks.remove(at(x, y, z));
            } else {
                blocks.put(at(x, y, z), state);
                top = Math.max(top, y - building.level());
            }
        }
    }

    private static List<BuildingKind> kinds() {
        return Stream.concat(Zone.SHOWN.stream().map(BuildingKind::of), special().stream()).toList();
    }

    /** Las industrias especializadas. */
    private static List<BuildingKind> special() {
        return Arrays.stream(BuildingKind.values()).filter(kind -> kind.branch() != null).toList();
    }

    /** Un edificio de cada forma y de cada color. */
    private static List<Building> samples(BuildingKind kind, int grade, int facing, boolean abandoned) {
        Map<Integer, Building> found = new HashMap<>();
        for (int i = 0; found.size() < kind.designs() * 4; i++) {
            Building building = new Building(kind, 10 + i % 60, 10 + i / 60, GROUND, facing, abandoned, grade);
            found.putIfAbsent(building.design() * 4 + Math.floorMod(building.x() * 7 + building.z() * 13, 4), building);
        }
        return List.copyOf(found.values());
    }

    private static Paper paint(Building building) {
        Paper paper = new Paper(building);
        ZonePainter.paint(paper, building);
        return paper;
    }

    /** Ninguno se sale de su solar ni es demasiado alto, y todos ocupan algo. */
    @Test
    void everyDesignFitsItsLot() {
        List<String> wrong = new ArrayList<>();
        for (BuildingKind kind : kinds()) {
            for (int grade = 1; grade <= kind.grades(); grade++) {
                for (Building building : samples(kind, grade, grade % 4, false)) {
                    Paper paper = paint(building);
                    if (paper.outside > 0 || paper.top > TALLEST || paper.blocks.size() < 200) {
                        wrong.add(kind.id() + " nivel " + grade + " forma " + building.design() + ": fuera " + paper.outside + ", alto " + paper.top + ", bloques " + paper.blocks.size());
                    }
                }
            }
        }
        assertEquals(List.of(), wrong);
    }

    /** No hay dos formas iguales en el mismo nivel, y las cinco nuevas cambian al subir. */
    @Test
    void everyDesignIsDifferent() {
        int drawings = 0;
        for (BuildingKind kind : kinds()) {
            Set<Map<Integer, BlockState>> seen = new HashSet<>();
            for (int grade = 1; grade <= kind.grades(); grade++) {
                Set<Integer> designs = new HashSet<>();
                for (Building building : samples(kind, grade, 0, false)) {
                    if (designs.add(building.design())) {
                        assertTrue(seen.add(paint(building).blocks), kind.id() + " nivel " + grade + " forma " + building.design());
                        drawings++;
                    }
                }
            }
        }
        // Treinta de cada cosa, quince fabricas, veinticinco oficinas, los de la 0.1 y la industria especializada.
        assertEquals(4 * 30 + 15 + 25 + 5 * 9 + (12 * 2 + 5 * 3) * 3, drawings);
    }

    /** Miren hacia donde miren, tienen los mismos bloques. */
    @Test
    void turningDoesNotChangeThem() {
        for (BuildingKind kind : kinds()) {
            Building north = samples(kind, 3, 0, false).getFirst();
            for (int facing = 1; facing < 4; facing++) {
                Building turned = new Building(kind, north.x(), north.z(), GROUND, facing, false, 3);
                assertEquals(paint(north).blocks.size(), paint(turned).blocks.size(), kind.id());
            }
        }
    }

    /** Los parques, el deporte y los monumentos, miren hacia donde miren. */
    @Test
    void commonsFitTheirLot() {
        List<BuildingKind> commons = Arrays.stream(BuildingKind.values()).filter(kind -> kind.service == Service.LEISURE && kind.compareTo(BuildingKind.CULTURE_CENTRE) > 0).toList();
        assertEquals(21, commons.size());
        for (BuildingKind kind : commons) {
            assertTrue(kind.beauty() > 0, kind.id());
            for (int i = 0; i < 16; i++) {
                Building building = new Building(kind, 20 + i / 4, 20, GROUND, i % 4, false);
                Paper paper = new Paper(building);
                Commons.paint(paper, building);
                assertEquals(0, paper.outside, kind.id());
                assertTrue(paper.top > 3 && paper.top < TALLEST, kind.id() + " " + paper.top);
                assertTrue(Silhouette.of(building).size() > 1);
            }
        }
    }

    /** Las maravillas: caben, son grandes de verdad y cada una es la de un logro. */
    @Test
    void wondersFitTheirLot() {
        List<BuildingKind> wonders = Arrays.stream(BuildingKind.values()).filter(BuildingKind::isWonder).toList();
        assertEquals(Arrays.stream(Feat.values()).filter(feat -> feat.wonder() != null).count(), wonders.size());
        for (BuildingKind kind : wonders) {
            assertEquals(Service.Group.WONDERS, kind.group());
            assertEquals(kind, kind.feat().wonder());
            assertTrue(kind.beauty() > 0 && kind.cost >= 150_000, kind.id());
            Set<Integer> sizes = new HashSet<>();
            for (int i = 0; i < 16; i++) {
                Building building = new Building(kind, 20 + i / 4, 20, GROUND, i % 4, false);
                Paper paper = new Paper(building);
                Wonders.paint(paper, building);
                assertEquals(0, paper.outside, kind.id());
                assertTrue(paper.top > 30 && paper.top < TALLEST, kind.id() + " " + paper.top);
                assertTrue(Silhouette.of(building).size() > 5);
                sizes.add(paper.blocks.size());
            }
            assertEquals(1, sizes.size(), kind.id());
        }
    }

    /** Los almacenes y las tiendas: caben, son distintos y de lejos se ven. */
    @Test
    void depotsAndShopsFitTheirLot() {
        List<BuildingKind> depots = Arrays.stream(BuildingKind.values()).filter(BuildingKind::isTrade).toList();
        assertEquals(3 + Good.values().length + 6, depots.size());
        Set<Map<Integer, BlockState>> seen = new HashSet<>();
        for (BuildingKind kind : depots) {
            for (int i = 0; i < 16; i++) {
                Building building = new Building(kind, 20 + i / 4, 20, GROUND, i % 4, false);
                Paper paper = new Paper(building);
                Depots.paint(paper, building);
                assertEquals(0, paper.outside, kind.id());
                assertTrue(paper.top > 3 && paper.top < TALLEST, kind.id() + " " + paper.top);
                assertTrue(Silhouette.of(building).size() > 1);
                if (i == 0) {
                    assertTrue(seen.add(paper.blocks), kind.id());
                }
            }
        }
    }

    /** En lo mas alto del mapa caben enteros, y abandonados tambien se pintan. */
    @Test
    void theyFitInTheWorld() {
        for (BuildingKind kind : kinds()) {
            for (Building building : samples(kind, kind.grades(), 2, true)) {
                assertTrue(paint(building).blocks.size() > 100);
            }
        }
        assertTrue(Terrain.MAX_Y + 1 + TALLEST < Canvas.HEIGHT);
    }

    /** De lejos son unas pocas cajas, que tapan el solar justo. */
    @Test
    void silhouettesAreSmall() {
        assertTrue(boxes(Zone.SHOWN.stream().map(BuildingKind::of).toList()) < 30);
        // La industria especializada tiene mucho mas en el patio, pero son pocos edificios
        assertTrue(boxes(special()) < 55, "cajas por edificio: " + boxes(special()));
    }

    /** Cuantas cajas tiene cada edificio, de media. */
    private static int boxes(List<BuildingKind> kinds) {
        int boxes = 0;
        int count = 0;
        for (BuildingKind kind : kinds) {
            for (Building building : samples(kind, 2, 1, false)) {
                List<Silhouette> parts = Silhouette.of(building);
                assertEquals(kind.width * kind.depth * Grid.CELL * Grid.CELL, parts.stream().mapToInt(part -> part.width() * part.depth()).sum());
                assertTrue(parts.stream().anyMatch(part -> part.top() > 2), kind.id());
                boxes += parts.size();
                count++;
            }
        }
        return boxes / count;
    }

    /** De todo lo que se puede construir se sabe lo que mide, que los aviones pasan por encima. */
    @Test
    void everyBuildingHasAHeight() {
        for (BuildingKind kind : BuildingKind.values()) {
            int height = Silhouette.height(new Building(kind, 20, 20, 70));
            assertTrue(height >= 0 && height < 130, kind + " mide " + height);
        }
        assertTrue(Silhouette.height(new Building(BuildingKind.AIRPORT, 20, 20, 70)) > 30);
    }
}
