package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

import io.github.kikomola.citycraft.game.GameCodecs;

class ParcelsTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    /** Al oeste del centro, y la que queda detras de la esquina. */
    private static final int WEST = Parcels.at(-1, 40);
    private static final int CORNER = Parcels.at(-1, -1);

    private static City rich() {
        return new City(0, 10_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).with(0, 10_000_000, 0, Budget.START.turn(0, 5_000));
    }

    @Test
    void theCentreIsYoursFromTheStart() {
        assertEquals(25, Parcels.COUNT);
        assertEquals(9, Integer.bitCount(Parcels.HOME.owned()));
        assertTrue(Parcels.HOME.contains(0, 0) && Parcels.HOME.contains(95, 95) && Parcels.HOME.contains(0, 0, 96, 96));
        assertFalse(Parcels.HOME.contains(-1, 40) || Parcels.HOME.contains(96, 40) || Parcels.HOME.contains(90, 40, 7, 1));
        assertEquals(-1, Parcels.at(Grid.MIN - 1, 0));
        for (int parcel = 0; parcel < Parcels.COUNT; parcel++) {
            assertEquals(parcel, Parcels.at(Parcels.cellX(parcel), Parcels.cellZ(parcel)));
            assertEquals(parcel, Parcels.at(Parcels.cellX(parcel) + Parcels.SIDE - 1, Parcels.cellZ(parcel) + Parcels.SIDE - 1));
        }
    }

    /** Solo se compra lo que esta al lado, una vez, y si llega el dinero; y cada una cuesta mas. */
    @Test
    void landIsBoughtNextToYours() {
        City city = rich();
        assertSame(city, city.buy(PLAINS, CORNER));
        assertSame(city, city.buy(PLAINS, Parcels.at(40, 40)));
        assertSame(city, city.buy(PLAINS, -1));
        assertSame(city, city.buy(PLAINS, Parcels.COUNT));
        City wider = city.buy(PLAINS, WEST);
        assertEquals(city.money() - city.parcels().price(PLAINS, WEST), wider.money());
        assertTrue(wider.parcels().contains(-1, 40) && wider.parcels().contains(-32, 32, 40, 32));
        assertFalse(wider.parcels().contains(-1, 0, 2, 40));
        assertSame(wider, wider.buy(PLAINS, WEST));
        int corner = Parcels.at(-1, 10);
        assertTrue(wider.parcels().price(PLAINS, corner) > city.parcels().price(PLAINS, corner));
        assertNotSame(wider, wider.buy(PLAINS, corner).buy(PLAINS, CORNER));
        City poor = city.with(0, 100, 0, city.budget());
        assertSame(poor, poor.buy(PLAINS, WEST));
        City read = GameCodecs.CITY.parse(JsonOps.INSTANCE, GameCodecs.CITY.encodeStart(JsonOps.INSTANCE, wider).getOrThrow()).getOrThrow();
        assertEquals(wider.parcels(), read.parcels());
        assertEquals(wider.roads(), city.roads().apply(city.roads().patchTo(wider.roads())));
    }

    /** El agua sale mas barata. */
    @Test
    void waterIsCheaper() {
        Terrain bay = new Terrain(MapKind.BAY, 1);
        List<Integer> open = IntStream.range(0, Parcels.COUNT).filter(Parcels.HOME::canReach).boxed().toList();
        int wet = open.stream().min(Comparator.comparingDouble(parcel -> bay.dry(parcel))).orElseThrow();
        int dry = open.stream().max(Comparator.comparingDouble(parcel -> bay.dry(parcel))).orElseThrow();
        assertTrue(bay.dry(wet) < 0.1, "agua " + bay.dry(wet));
        assertTrue(Parcels.HOME.price(bay, wet) * 2 < Parcels.HOME.price(bay, dry));
    }

    /** Fuera de lo que se tiene no se hace nada; al comprarlo, si. */
    @Test
    void nothingIsBuiltOnOtherLand() {
        City city = rich();
        RoadOrder order = new RoadOrder(RoadType.STREET, -20, 40, 10, 40, false);
        assertEquals(RoadDraft.Problem.OUTSIDE, RoadDraft.of(PLAINS, city, order).problem());
        assertSame(city, city.place(PLAINS, BuildingKind.WIND, -10, 40));
        City wider = city.buy(PLAINS, WEST);
        City built = wider.build(PLAINS, order);
        assertNotSame(wider, built);
        assertNotSame(built, built.place(PLAINS, BuildingKind.WIND, -10, 44));
        assertTrue(Zones.available(PLAINS, built.roads(), built.utilities()).stream().anyMatch(cell -> Road.nodeX(cell) < 0));
        assertNotSame(built, built.pipe(Road.node(-12, 44), Road.node(5, 44)));
        // De una casilla a otra en diagonal se pasa por terreno que no es de nadie.
        assertSame(built, built.pipe(Road.node(-12, 60), Road.node(0, 70)));
    }

    /** Una via que sale del terreno sigue hasta el borde del mapa. Al comprar por donde pasa, ese trozo es de la ciudad y sigue saliendo. */
    @Test
    void tracksKeepLeadingOutside() {
        City city = rich().build(PLAINS, new RoadOrder(RoadType.RAIL, 20, 45, 0, 45, false));
        assertEquals(List.of(Road.node(0, 45)), Rail.exits(city.roads()));
        City wider = city.buy(PLAINS, WEST);
        assertEquals(List.of(Road.node(Grid.MIN, 45)), Rail.exits(wider.roads()));
        assertEquals(city.roads().roads().size(), wider.roads().roads().size());
        Road bought = wider.roads().road(Road.between(-9, 45, -10, 45, RoadType.RAIL).key());
        assertFalse(city.canDemolish(bought));
        assertTrue(wider.canDemolish(bought));
        assertEquals(List.of(), Rail.exits(wider.demolish(bought.key()).roads()).stream().filter(exit -> Road.nodeX(exit) == 0).toList());
    }

    /** El terreno de siempre no cambia por que haya mas alrededor, y tambien en lo nuevo hay de todo. */
    @Test
    void thereIsSomethingToFindOutside() {
        for (MapKind kind : MapKind.values()) {
            Terrain terrain = new Terrain(kind, 7);
            int start = terrain.start();
            assertTrue(Parcels.HOME.contains(Grid.cellX(start), Grid.cellZ(start)));
            int found = 0;
            for (Resource resource : Resource.values()) {
                double best = 0;
                for (int x = Grid.MIN; x < Grid.MAX; x++) {
                    for (int z = Grid.MIN; z < Grid.MAX; z++) {
                        best = Parcels.HOME.contains(x, z) ? best : Math.max(best, terrain.deposit(resource, x, z));
                    }
                }
                found += best > 0.6 ? 1 : 0;
            }
            assertTrue(found >= 5, kind + ": " + found);
        }
    }
}
