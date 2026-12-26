package io.github.kikomola.citycraft.world;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.function.Consumer;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.MapKind;
import io.github.kikomola.citycraft.core.Terrain;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Las obras de todos los edificios: empiezan en el suelo, no bajan nunca, no se salen y acaban siendo el edificio. */
class RiseTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final Landscape EMPTY = new Landscape(PLAINS, City.found(PLAINS));
    private static final int GROUND = 70;

    /** Los chunks que pisa un edificio, con lo que pinta en ellos. */
    private static BlockState[][] paint(Building building, Consumer<Canvas> painter) {
        int west = building.x() * Grid.CELL >> 4;
        int north = building.z() * Grid.CELL >> 4;
        BlockState[][] all = new BlockState[16][];
        for (int i = 0; i < 16; i++) {
            Canvas.InMemory canvas = new Canvas.InMemory(new ChunkPos(west + i % 4, north + i / 4));
            painter.accept(canvas);
            all[i] = canvas.blocks;
        }
        return all;
    }

    private static int count(BlockState[][] all, Predicate<BlockState> which) {
        return (int) Arrays.stream(all).flatMap(Arrays::stream).filter(state -> !state.isAir() && which.test(state)).count();
    }

    @Test
    void everythingRisesAndEndsUpWhole() {
        for (BuildingKind kind : BuildingKind.values()) {
            for (int grade = 1; grade <= kind.grades(); grade += 2) {
                // Las centrales y lo del agua no se giran.
                int facing = kind.zone == null && kind.service == null && !kind.isTrade() ? 0 : kind.ordinal() % 4;
                Building building = new Building(kind, 40 + kind.ordinal() % 5, 41, GROUND, facing, false, grade);
                Rise rise = Rise.of(EMPTY, building, null);
                BlockState[][] whole = paint(building, canvas -> new WorksPainter(EMPTY).building(canvas, building));
                int last = rise.steps() - 1;
                assertArrayEquals(whole, paint(building, canvas -> rise.paint(canvas, last)), kind.id());
                assertEquals(0, rise.step(0));
                assertEquals(last, rise.step(0.99));
                int up = 0;
                int step = 0;
                for (double done = 0; done < 1; done += 0.01) {
                    assertTrue(rise.step(done) >= step && rise.step(done) <= step + 1, kind.id() + " se salta un paso en " + done);
                    step = rise.step(done);
                    assertTrue(rise.height(step) >= up, kind.id());
                    up = rise.height(step);
                }
                BlockState[][] start = paint(building, canvas -> rise.paint(canvas, 0));
                assertEquals(0, count(start, state -> state.is(Blocks.SCAFFOLDING)), kind.id());
                // Al empezar solo hay tierra y la valla.
                assertEquals(count(start, state -> true), count(start, state -> state.is(Blocks.OAK_FENCE) || state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.ROOTED_DIRT)), kind.id());
                for (int chunk = 0; chunk < 16; chunk++) {
                    for (int at = 0; at < start[chunk].length; at++) {
                        int x = (building.x() * Grid.CELL >> 4) * 16 + chunk % 4 * 16 + (at & 15);
                        int z = (building.z() * Grid.CELL >> 4) * 16 + chunk / 4 * 16 + (at >> 4 & 15);
                        assertTrue(start[chunk][at].isAir() || building.covers(Grid.cell(x), Grid.cell(z)), kind.id());
                    }
                }
            }
        }
    }

    /** Al subir de nivel se parte de lo que habia: ni se allana el solar ni vuelve la excavadora. */
    @Test
    void anUpgradeStartsFromWhatWasThere() {
        Building flats = new Building(BuildingKind.APARTMENTS, 40, 41, GROUND, 0, false, 1);
        Building taller = new Building(BuildingKind.APARTMENTS, 40, 41, GROUND, 0, false, 2);
        Rise rise = Rise.of(EMPTY, taller, flats);
        assertFalse(rise.digs(0));
        assertTrue(rise.hasCrane());
        assertTrue(rise.height(0) > 10 && rise.height(1) > rise.height(0) - 1);
        BlockState[][] before = paint(flats, canvas -> new WorksPainter(EMPTY).building(canvas, flats));
        BlockState[][] first = paint(taller, canvas -> rise.paint(canvas, 0));
        assertEquals(count(before, state -> true), count(first, state -> !state.is(Blocks.SCAFFOLDING)));
        assertTrue(count(first, state -> state.is(Blocks.SCAFFOLDING)) > 50);
        // Una fabrica que cambia de oficio si se tira y se hace de nuevo.
        Building factory = new Building(BuildingKind.FACTORY, 40, 41, GROUND, 0, false, 1);
        Building farm = new Building(BuildingKind.FARM, 40, 41, GROUND, 0, false, 1);
        assertTrue(Rise.of(EMPTY, farm, factory).digs(0));
    }
}
