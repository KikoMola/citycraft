package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class FreightTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int X = 50;
    private static final int Z = 40;
    private static final int STATION = Road.node(X + 5, Z);
    /** La calle de las fabricas, que sigue fuera del mapa como si fuera la autopista. */
    private static final int STREET = Z + 5;

    /** Una via hasta el borde, una terminal y una calle con fabricas. */
    private static City city(boolean outside, BuildingKind factory, int count) {
        City city = new City(0, 10_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).with(0, 10_000_000, 1_000, Budget.START.turn(0, 5_000));
        city = city.build(PLAINS, new RoadOrder(RoadType.RAIL, X, Z, outside ? Grid.SIZE - 1 : X + 20, Z, false));
        City built = city.addRailStation(PLAINS, STATION, new Rail.Station(Rail.Kind.CARGO, 1));
        assertEquals(1, built.utilities().buildings().size());
        assertEquals(city.money() - Rail.Kind.CARGO.cost, built.money());
        List<Road> street = new ArrayList<>();
        Map<Integer, Integer> levels = new HashMap<>();
        int level = built.roads().level(STATION);
        for (int x = X; x < Grid.SIZE + 20; x++) {
            street.add(Road.between(Road.node(x, STREET), Road.node(x + 1, STREET), RoadType.STREET));
            levels.put(Road.node(x, STREET), level);
            levels.put(Road.node(x + 1, STREET), level);
        }
        Utilities utilities = built.utilities();
        for (int i = 0; i < count; i++) {
            utilities = utilities.with(new Building(factory, X + 1 + i * 3, STREET + 1, level));
        }
        return new City(0, 1_000_000, 1_000, built.roads().with(street, levels), utilities).with(built.transit()).with(0, 1_000_000, 1_000, Budget.START.turn(0, 5_000));
    }

    private static City without(City city) {
        return city.removeRailStation(STATION);
    }

    private static int highway(City city) {
        return Traffic.of(city).load(city.roads().road(Road.between(Road.node(Grid.SIZE - 2, STREET), Road.node(Grid.SIZE - 1, STREET), RoadType.STREET).key()), true);
    }

    @Test
    void trucksGoToTheTerminalUntilItIsFull() {
        City few = city(true, BuildingKind.FACTORY, 3);
        assertTrue(highway(without(few)) > 0);
        assertTrue(highway(few) < highway(without(few)));
        int trucks = Traffic.of(few).cargo().values().iterator().next();
        assertTrue(trucks > 0 && trucks < Rail.CARGO, "" + trucks);
        assertEquals(highway(without(few)) - highway(few), trucks, 1);
        assertEquals(0, Traffic.of(without(few)).cargo().size());
    }

    /** Sin salida al exterior o sin calle no sirve de nada. */
    @Test
    void aTerminalNeedsATrackOutsideAndAStreet() {
        assertEquals(1, Freight.gates(city(true, BuildingKind.FACTORY, 1)).size());
        assertTrue(Freight.gates(city(false, BuildingKind.FACTORY, 1)).isEmpty());
        City city = city(true, BuildingKind.FACTORY, 1);
        City alone = city.build(PLAINS, new RoadOrder(RoadType.STREET, 2, 2, 8, 2, false));
        for (Road road : city.roads().roads()) {
            alone = road.type() == RoadType.STREET && road.x() < X + 14 ? alone.demolish(road.key()) : alone;
        }
        assertEquals(1, alone.rail().stations().size());
        assertTrue(Freight.gates(alone).isEmpty());
    }

    @Test
    void importingByTrainIsCheaper() {
        City city = city(true, BuildingKind.SAWMILL, 4);
        Trade train = Trade.of(city, Coverage.NONE);
        Trade road = Trade.of(without(city), Coverage.NONE);
        assertEquals(road.of(Good.LOGS), train.of(Good.LOGS));
        assertTrue(train.of(Good.LOGS).bought() > 0);
        assertEquals(Freight.Way.ROAD.price, road.importing());
        assertEquals(Freight.Way.TRAIN.price, train.importing());
        assertTrue(train.spent() < road.spent(), train.spent() + " " + road.spent());
        assertEquals(road.earned(), train.earned());
        assertEquals(0, road.moved(Freight.Way.TRAIN));
        assertEquals(0, train.moved(Freight.Way.ROAD));
    }

    @Test
    void passengersDoNotStopThere() {
        City city = city(true, BuildingKind.FACTORY, 1);
        // En el primer sitio llano que haya.
        int halt = X + 11;
        while (city.rail().stations().size() < 2) {
            city = city.addRailStation(PLAINS, Road.node(++halt, Z), new Rail.Station(Rail.Kind.HALT, -1));
        }
        assertSame(city, city.addRailLine(new Metro.Line(List.of(STATION, Road.node(halt, Z)))));
        assertTrue(city.rail().regionals(city.roads()).isEmpty());
        assertEquals(1, city.rail().freights(city.roads()).size());
    }
}
